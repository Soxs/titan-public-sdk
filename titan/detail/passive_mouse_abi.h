#pragma once

#include "abi.h"
#include "html_ui_contract.h"
#include "mouse_preview_abi.h"
#include <cstdint>
#include <string_view>
#include <type_traits>

namespace titan::detail::passive_mouse {

inline constexpr char kServiceId[] = "titan.passive-mouse.v1";
inline constexpr char kTargetServiceId[] = "titan.passive-mouse.target.v1";
inline constexpr char kFrequencyServiceId[] = "titan.passive-mouse.frequency.v1";
inline constexpr std::uint32_t kMaxReasonBytes = 80;
inline constexpr std::uint32_t kDefaultDurationMs = 1'800;
inline constexpr std::uint32_t kMaxDurationMs = 10'000;

inline constexpr bool validFrequency(std::uint32_t frequency) noexcept {
    return frequency >= 1 && frequency <= 3;
}

inline bool validRequest(std::string_view reason, std::uint32_t durationMs) noexcept {
    if (!durationMs || durationMs > kMaxDurationMs || reason.size() > kMaxReasonBytes ||
        !TitanHtmlUi::validUtf8(reason)) return false;
    for (const unsigned char c : reason)
        if (c < 0x20 || c == 0x7f) return false;
    return true;
}

// A passive target needs an address the game can resolve, like an assist
// offer, while the wait keeps the passive duration and reason limits.
inline bool validTargetRequest(const mouse_preview::Target& target, std::string_view reason,
                               std::uint32_t durationMs) noexcept {
    if (!validRequest(reason, durationMs) || !mouse_preview::validTarget(target) ||
        target.pathLength > static_cast<std::int32_t>(TitanPluginSdk::kMaxWidgetAddressDepth) ||
        target.viewId < -1) return false;
    if (target.kind == 1) return target.slot >= 0;
    if (target.kind == 2) return target.id <= 65535;
    return true;
}

// Optional, permanent host service. The host verifies the instance and ID
// together and copies the reason before returning. No plugin owns the cursor.
struct ServiceV1 {
    std::uint32_t size = sizeof(ServiceV1);
    std::uint32_t version = 1;
    std::uint8_t (*request)(const void* instance, const char* pluginId,
                            const char* reason, std::uint32_t reasonBytes,
                            std::uint32_t durationMs) = nullptr;
    std::uint8_t (*cancel)(const void* instance, const char* pluginId) = nullptr;
};
static_assert(std::is_standard_layout_v<ServiceV1>);

// Independent optional service; no field is added to the passive input ABI.
// A request stores the copied target with the wait. The controller's current
// policy determines whether an eligible plugin can aim or only move untargeted.
struct ServiceTargetV1 {
    std::uint32_t size = sizeof(ServiceTargetV1);
    std::uint32_t version = 1;
    std::uint8_t (*request)(const void* instance, const char* pluginId,
                            const mouse_preview::Target* target, const char* reason,
                            std::uint32_t reasonBytes, std::uint32_t durationMs) = nullptr;
    std::uint8_t (*cancel)(const void* instance, const char* pluginId) = nullptr;
};
static_assert(std::is_standard_layout_v<ServiceTargetV1>);

// A null target renews an untargeted wait. All three services share one
// cancellable request per plugin instance. Older services use Normal.
struct ServiceFrequencyV1 {
    std::uint32_t size = sizeof(ServiceFrequencyV1);
    std::uint32_t version = 1;
    std::uint8_t (*request)(const void* instance, const char* pluginId,
                            const mouse_preview::Target* target, const char* reason,
                            std::uint32_t reasonBytes, std::uint32_t durationMs,
                            std::uint32_t frequency) = nullptr;
    std::uint8_t (*cancel)(const void* instance, const char* pluginId) = nullptr;
};
static_assert(std::is_standard_layout_v<ServiceFrequencyV1>);
} // namespace titan::detail::passive_mouse
