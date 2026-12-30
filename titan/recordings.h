#pragma once

#include "plugin.h"
#include "detail/recordings_abi.h"
#include "detail/html_ui_contract.h"

#include <algorithm>
#include <charconv>
#include <cmath>
#include <initializer_list>
#include <iterator>
#include <optional>
#include <string>
#include <string_view>
#include <type_traits>
#include <utility>
#include <vector>

namespace titan {

/// Manual keeps recent activity in the tab until the customer sends a report.
enum class RecordingMode { Off, Manual, Auto };

/// Defaults for one registered plugin. The customer can always opt out.
struct RecordingPreferences {
    /// An explicitly empty list means plugin signals only. Keep it distinct
    /// from the omitted setting even when using .capture = {}.
    struct Capture {
        Capture(std::nullopt_t) noexcept {}
        Capture(std::initializer_list<std::string> types) : selected(std::in_place, types) {}
        Capture(std::vector<std::string> types) : selected(std::move(types)) {}
        std::optional<std::vector<std::string>> selected;
    };

    bool automatic = false; // Legacy shorthand for Off or Auto.
    /// Rolling history in seconds. Zero disables age expiry. Event and byte budgets still apply.
    int historySeconds = 120;
    bool includeGameEvents = true;
    int tailTicks = 0;
    int sampleEveryTicks = 1;
    std::vector<int> ignoreVarbits;
    /// Omit to request all supported data. includeGameEvents=false wins.
    Capture capture = std::nullopt;
    /// Empty ID lists allow all IDs. ignoreVarbits always takes priority.
    std::vector<int> varbitIds;
    std::vector<int> varpIds;
    std::vector<int> containerIds;
    /// Omit to use automatic. A conflicting automatic=true is rejected.
    std::optional<RecordingMode> defaultMode;
};

/// Signals for this plugin's current run. A true result means the host
/// accepted the signal. Only Titan controls capture and sharing.
class Recordings {
public:
    explicit Recordings(const Plugin& owner) noexcept : owner_(&owner) {}

    /// Use e.g. snapshot("bank", {{"free", 3}, {"open", true}, {"stage", "withdraw"}}).
    class Field {
    public:
        Field(std::string_view key, std::string_view value)
            : key_(validKey(key) ? key : std::string_view{}),
              value_(printable(value) ? TitanHtmlUi::quoteJson(value) : std::string{}) {}
        Field(std::string_view key, const char* value)
            : Field(key, value ? std::string_view(value) : std::string_view{}) {}
        template<class T> requires std::is_arithmetic_v<T>
        Field(std::string_view key, T value)
            : key_(validKey(key) ? key : std::string_view{}), value_(encodeNumber(value)) {}
    private:
        friend class Recordings;
        std::string key_, value_;
    };

    /// Call on enable, before checking available(). A true return only
    /// acknowledges the preferences. Check available() for actual capture.
    bool configure(const RecordingPreferences& preferences = {}) const {
        if (preferences.historySeconds < 0 ||
            preferences.tailTicks < 0 || preferences.tailTicks > 8 ||
            preferences.sampleEveryTicks < 1 || preferences.sampleEveryTicks > 20) return false;
        const auto mode = preferences.defaultMode.value_or(
            preferences.automatic ? RecordingMode::Auto : RecordingMode::Off);
        if ((preferences.automatic && mode != RecordingMode::Auto) ||
            (mode != RecordingMode::Off && mode != RecordingMode::Manual && mode != RecordingMode::Auto))
            return false;
        std::string value = R"({"automatic":)";
        value += mode == RecordingMode::Auto ? "true" : "false";
        if (mode == RecordingMode::Manual) value += R"(,"defaultMode":"manual")";
        value += R"(,"historySeconds":)" + std::to_string(preferences.historySeconds);
        value += R"(,"includeGameEvents":)";
        value += preferences.includeGameEvents ? "true" : "false";
        // Keep the original three-field request usable on older hosts.
        if (preferences.tailTicks != 0)
            value += R"(,"tailTicks":)" + std::to_string(preferences.tailTicks);
        if (preferences.sampleEveryTicks != 1)
            value += R"(,"sampleEveryTicks":)" + std::to_string(preferences.sampleEveryTicks);
        const auto addIds = [&](const char* field, const std::vector<int>& ids) {
            if (ids.empty()) return true;
            if (ids.size() > 64) return false;
            value += field;
            for (auto it = ids.begin(); it != ids.end(); ++it) {
                if (*it < 0 || *it > 65535 || std::find(ids.begin(), it, *it) != it) return false;
                if (it != ids.begin()) value += ',';
                value += std::to_string(*it);
            }
            value += ']';
            return true;
        };
        if (!addIds(R"(,"ignoreVarbits":[)", preferences.ignoreVarbits)) return false;
        if (preferences.capture.selected) {
            const auto& names = *preferences.capture.selected;
            using detail::recordings::kCaptureTypes;
            if (names.size() > std::size(kCaptureTypes)) return false;
            value += R"(,"capture":[)";
            for (auto it = names.begin(); it != names.end(); ++it) {
                if (std::find(std::begin(kCaptureTypes), std::end(kCaptureTypes), *it) == std::end(kCaptureTypes) ||
                    std::find(names.begin(), it, *it) != it) return false;
                if (it != names.begin()) value += ',';
                value += TitanHtmlUi::quoteJson(*it);
            }
            value += ']';
        }
        if (!addIds(R"(,"varbitIds":[)", preferences.varbitIds) ||
            !addIds(R"(,"varpIds":[)", preferences.varpIds) ||
            !addIds(R"(,"containerIds":[)", preferences.containerIds)) return false;
        value += '}';
        return value.size() <= detail::recordings::kMaxPreferences && send("configure", "preferences", value);
    }
    bool available() const { return send("available"); }
    /// True if the host can queue an automatic report at this moment.
    bool canReport() const { return send("canReport"); }
    bool startRun(std::string_view name) const { return note("start", name); }
    bool log(std::string_view message) const { return note("log", message); }
    bool checkpoint(std::string_view label) const { return note("checkpoint", label); }
    /// Call every game tick. One unchanged label and counter can trigger one failure.
    template<class Value, class Ticks> requires (std::is_integral_v<Value> && std::is_integral_v<Ticks> &&
        !std::is_same_v<Value, bool> && !std::is_same_v<Ticks, bool>)
    bool watchProgress(std::string_view label, Value value, Ticks stallTicks) const {
        if (!printable(label) || static_cast<std::uint64_t>(value) > 2147483647u ||
            stallTicks < 2 || stallTicks > 2000)
            return false;
        return send("watch", label, R"({"value":)" + std::to_string(value) +
            R"(,"stallTicks":)" + std::to_string(stallTicks) + "}");
    }
    bool snapshot(std::string_view label, std::initializer_list<Field> fields) const {
        return event("snapshot", label, fields);
    }
    bool decision(std::string_view label, std::initializer_list<Field> fields) const {
        return event("decision", label, fields);
    }
    bool action(std::string_view label, std::initializer_list<Field> fields) const {
        return event("action", label, fields);
    }
    bool outcome(std::string_view label, std::initializer_list<Field> fields) const {
        return event("outcome", label, fields);
    }
    bool failure(std::string_view reason) const { return note("failure", reason); }
    bool reportProblem(std::string_view reason) const { return note("report", reason); }
    bool endRun(std::string_view outcome) const { return note("end", outcome); }
    /// Clears this plugin's run history. Already queued uploads are unaffected.
    bool discardRun() const { return send("discard"); }

    bool set(std::string_view key, std::string_view value) const {
        return validKey(key) && printable(value) && send("set", key, TitanHtmlUi::quoteJson(value));
    }
    bool set(std::string_view key, const char* value) const {
        return value && set(key, std::string_view(value));
    }
    template<class T> requires std::is_arithmetic_v<T>
    bool set(std::string_view key, T value) const {
        if (!validKey(key)) return false;
        const auto encoded = encodeNumber(value);
        return !encoded.empty() && send("set", key, encoded);
    }

private:
    const Plugin* owner_;

    template<class T>
    static std::string encodeNumber(T value) {
        if constexpr (std::is_same_v<T, bool>) {
            return value ? "true" : "false";
        } else {
            const auto magnitude = std::abs(static_cast<long double>(value));
            if (!std::isfinite(magnitude) || magnitude > 9007199254740991.L) return {};
            char buffer[64];
            const auto result = std::to_chars(buffer, buffer + sizeof(buffer), value);
            return result.ec == std::errc{} ? std::string(buffer, result.ptr) : std::string{};
        }
    }
    bool event(const char* op, std::string_view label, std::initializer_list<Field> fields) const {
        if (!printable(label) || fields.size() == 0 || fields.size() > 24) return false;
        std::string data = "{";
        for (auto it = fields.begin(); it != fields.end(); ++it) {
            if (it->key_.empty() || it->value_.empty() ||
                std::any_of(fields.begin(), it, [&](const Field& field) { return field.key_ == it->key_; }))
                return false;
            if (it != fields.begin()) data += ',';
            data += TitanHtmlUi::quoteJson(it->key_) + ":" + it->value_;
            if (data.size() >= detail::recordings::kMaxStructured) return false;
        }
        data += '}';
        return send(op, label, data);
    }

    static bool validKey(std::string_view key) noexcept {
        const auto letter = [](char c) { return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z'); };
        if (key.empty() || key.size() > detail::recordings::kMaxKey || !letter(key.front())) return false;
        for (const auto c : key)
            if (!letter(c) && !(c >= '0' && c <= '9') && c != '_' && c != '-' && c != '.') return false;
        return true;
    }
    static bool printable(std::string_view text) noexcept {
        if (text.size() > detail::recordings::kMaxText || text.find_first_not_of(' ') == text.npos) return false;
        for (unsigned char c : text) if (c < 32 || c > 126 || c == '@' || c == '/' || c == '\\') return false;
        return true;
    }
    bool note(const char* op, std::string_view text) const {
        return printable(text) && send(op, text);
    }
    bool send(const char* op, std::string_view key = {}, std::string_view value = {}) const {
        using namespace detail::recordings;
        const auto* host = owner_->host();
        if (!host || !host->getHostService) return false;
        const auto* service = static_cast<const ServiceV1*>(host->getHostService(kServiceId));
        return service && service->version == 1 && service->size >= sizeof(ServiceV1) &&
            service->signal && service->signal(owner_, op, key.data(), static_cast<std::uint32_t>(key.size()),
                                              value.data(), static_cast<std::uint32_t>(value.size())) != 0;
    }
};

inline Recordings recordings(const Plugin& owner) noexcept { return Recordings(owner); }
} // namespace titan
