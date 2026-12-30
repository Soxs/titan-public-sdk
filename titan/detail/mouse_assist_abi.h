#pragma once

#include "abi.h"
#include "mouse_preview_abi.h"

namespace titan::detail::mouse_assist {

inline constexpr char kServiceId[] = "titan.mouse-assist.v1";
using Target = mouse_preview::Target;

// An illustration can show a definition without a live actor index, or a
// widget path deeper than the host can follow. An assist needs an address
// the game can resolve. Share this guard across the SDK and every runtime.
inline bool validRequest(const Target& target, std::string_view reason, std::uint32_t durationMs) noexcept {
    if (!mouse_preview::validRequest(target, reason, durationMs) ||
        target.pathLength > static_cast<std::int32_t>(TitanPluginSdk::kMaxWidgetAddressDepth) ||
        target.viewId < -1) return false;
    if (target.kind == 1) return target.slot >= 0;
    if (target.kind == 2) return target.id <= 65535;
    return true;
}

// Offers use the same copied values as previews. Only the local client UI
// can start a move. No activation function crosses the SDK boundary.
struct ServiceV1 {
    std::uint32_t size = sizeof(ServiceV1);
    std::uint32_t version = 1;
    std::int32_t (*offer)(const void*, const char*, const Target*, const char*,
                          std::uint32_t, std::uint32_t) = nullptr;
    std::int32_t (*status)(const void*, const char*, std::int32_t) = nullptr;
    std::uint8_t (*cancel)(const void*, const char*, std::int32_t) = nullptr;
};
static_assert(std::is_standard_layout_v<ServiceV1>);

} // namespace titan::detail::mouse_assist
