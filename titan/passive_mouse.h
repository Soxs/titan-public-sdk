#pragma once

#include "detail/passive_mouse_abi.h"
#include "mouse_preview.h"
#include "plugin.h"

#include <type_traits>

namespace titan {

/// Signal a short wait during a running activity. The user's Moves and
/// passive mouse settings govern whether the plugin may move or aim.
class PassiveMouse final {
public:
    PassiveMouse() = delete;

    /// Auto uses this preference. A fixed user frequency takes priority.
    /// Omit it for Normal, or change it on the next renewal.
    enum class Frequency : std::uint32_t { Low = 1, Normal = 2, High = 3 };

    /// Renew once per game tick while waiting. The optional user-visible
    /// reason fits on one line (80 UTF-8 bytes). Duration is 1 to 10,000 ms.
    /// True means registered. It does not indicate permission or movement.
    static bool request(const Plugin& owner, std::string_view reason = {},
                        std::uint32_t durationMs = detail::passive_mouse::kDefaultDurationMs) noexcept {
        return request(owner, Frequency::Normal, reason, durationMs);
    }

    /// Older hosts use their existing frequency. A rejected request is final.
    // Deduce the enum so existing calls with an empty reason ({}) stay unambiguous.
    template<class F> requires std::is_same_v<F, Frequency>
    static bool request(const Plugin& owner, F frequency, std::string_view reason = {},
                        std::uint32_t durationMs = detail::passive_mouse::kDefaultDurationMs) noexcept {
        const auto level = static_cast<std::uint32_t>(frequency);
        if (!detail::passive_mouse::validFrequency(level) ||
            !detail::passive_mouse::validRequest(reason, durationMs)) return false;
        if (const auto* api = frequencyService(owner))
            return api->request(&owner, owner.id(), nullptr, reason.data(),
                                static_cast<std::uint32_t>(reason.size()), durationMs, level) != 0;
        const auto* api = service(owner);
        return api && api->request(&owner, owner.id(), reason.data(),
                                   static_cast<std::uint32_t>(reason.size()), durationMs) != 0;
    }

    /// Aim at the resolved destination between actions. An unavailable target
    /// skips the opportunity. If targeting is off by default, individual
    /// targeting approvals last until sign-out. Movement stays untargeted
    /// if the plugin cannot aim.
    /// Requires host targeting support. Renew without a target to clear it.
    template<class T>
        requires requires(const T& value) { MousePreview::encode(value); }
    static bool request(const Plugin& owner, const T& target, std::string_view reason = {},
                        std::uint32_t durationMs = detail::passive_mouse::kDefaultDurationMs) noexcept {
        return request(owner, target, Frequency::Normal, reason, durationMs);
    }

    /// The fallback retains the destination and requires host targeting support.
    template<class T, class F>
        requires std::is_same_v<F, Frequency> && requires(const T& value) { MousePreview::encode(value); }
    static bool request(const Plugin& owner, const T& target, F frequency, std::string_view reason = {},
                        std::uint32_t durationMs = detail::passive_mouse::kDefaultDurationMs) noexcept {
        const auto level = static_cast<std::uint32_t>(frequency);
        if (!detail::passive_mouse::validFrequency(level)) return false;
        const auto* api = frequencyService(owner);
        const auto* legacy = api ? nullptr : targetService(owner);
        if (!api && !legacy) return false;
        try {
            const auto value = MousePreview::encode(target);
            if (!detail::passive_mouse::validTargetRequest(value, reason, durationMs)) return false;
            const auto size = static_cast<std::uint32_t>(reason.size());
            if (api) return api->request(&owner, owner.id(), &value, reason.data(), size, durationMs, level) != 0;
            return legacy->request(&owner, owner.id(), &value, reason.data(), size, durationMs) != 0;
        } catch (...) {
            return false;
        }
    }

    /// Cancel when the wait ends or the activity stops. Safe to repeat.
    static bool cancel(const Plugin& owner) noexcept {
        if (const auto* api = frequencyService(owner)) return api->cancel(&owner, owner.id()) != 0;
        if (const auto* api = service(owner)) return api->cancel(&owner, owner.id()) != 0;
        // All service tables are independently optional and share one wait.
        const auto* targeted = targetService(owner);
        return targeted && targeted->cancel(&owner, owner.id()) != 0;
    }

private:
    using Service = detail::passive_mouse::ServiceV1;
    using TargetService = detail::passive_mouse::ServiceTargetV1;
    using FrequencyService = detail::passive_mouse::ServiceFrequencyV1;
    template<class Api>
    static const Api* lookup(const Plugin& owner, const char* id) noexcept {
        const auto* host = owner.host();
        if (!host || !host->getHostService) return nullptr;
        const auto* api = static_cast<const Api*>(host->getHostService(id));
        return api && api->size >= sizeof(Api) && api->version == 1 &&
               api->request && api->cancel ? api : nullptr;
    }
    static const Service* service(const Plugin& owner) noexcept {
        return lookup<Service>(owner, detail::passive_mouse::kServiceId);
    }
    static const TargetService* targetService(const Plugin& owner) noexcept {
        return lookup<TargetService>(owner, detail::passive_mouse::kTargetServiceId);
    }
    static const FrequencyService* frequencyService(const Plugin& owner) noexcept {
        return lookup<FrequencyService>(owner, detail::passive_mouse::kFrequencyServiceId);
    }
};

} // namespace titan
