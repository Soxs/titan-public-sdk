#pragma once

#include "detail/mouse_assist_abi.h"
#include "mouse_preview.h"

namespace titan {

/// Offer one destination for the user to choose in the game window.
/// Only the user can initiate the move. Pointer assistance never clicks.
class MouseAssist final {
    using Service = detail::mouse_assist::ServiceV1;

    static const Service* service(const Plugin& owner) {
        const auto* host = owner.host();
        if (!host || !host->getHostService) return nullptr;
        const auto* api = static_cast<const Service*>(host->getHostService(detail::mouse_assist::kServiceId));
        return api && api->size >= sizeof(Service) && api->version == 1 &&
               api->offer && api->status && api->cancel ? api : nullptr;
    }

public:
    MouseAssist() = delete;
    using Rect = MousePreview::Rect;

    enum class Status : std::int32_t {
        Unavailable = 0, Offered = 1, Moving = 2, Completed = 3,
        Interrupted = 4, Expired = 5, Canceled = 6, Dismissed = 7
    };

    /// Accepts preview target types. Live widget addresses allow up to 12 child slots.
    /// Returns an instance-bound ticket or zero for unsupported or invalid offers. The duration
    /// (1,000 to 120,000 ms) controls offer lifetime, never movement speed.
    template<class T>
        requires requires(const T& value) { MousePreview::encode(value); }
    static std::int32_t offer(const Plugin& owner, const T& target, std::string_view reason = {},
                              std::uint32_t durationMs = detail::mouse_preview::kDefaultDurationMs) noexcept {
        try {
            const auto* api = service(owner);
            if (!api) return 0;
            const auto value = MousePreview::encode(target);
            if (!detail::mouse_assist::validRequest(value, reason, durationMs)) return 0;
            const auto ticket = api->offer(&owner, owner.id(), &value, reason.data(),
                                           static_cast<std::uint32_t>(reason.size()), durationMs);
            return ticket > 0 ? ticket : 0;
        } catch (...) { return 0; }
    }

    static Status status(const Plugin& owner, std::int32_t ticket) noexcept {
        if (ticket <= 0) return Status::Unavailable;
        try {
            const auto* api = service(owner);
            if (!api) return Status::Unavailable;
            const auto state = api->status(&owner, owner.id(), ticket);
            return state >= 1 && state <= static_cast<std::int32_t>(Status::Dismissed)
                ? static_cast<Status>(state) : Status::Unavailable;
        } catch (...) { return Status::Unavailable; }
    }

    static bool cancel(const Plugin& owner, std::int32_t ticket) noexcept {
        if (ticket <= 0) return false;
        try {
            const auto* api = service(owner);
            return api && api->cancel(&owner, owner.id(), ticket) != 0;
        } catch (...) { return false; }
    }
};

} // namespace titan
