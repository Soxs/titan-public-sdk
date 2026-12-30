#pragma once

#include "html_ui_contract.h"
#include <cstdint>
#include <string_view>
#include <type_traits>

namespace titan::detail::mouse_preview {

inline constexpr char kServiceId[] = "titan.mouse-preview.v1";
inline constexpr std::uint32_t kDefaultDurationMs = 30'000;
inline constexpr std::uint32_t kMaxDurationMs = 120'000;
inline constexpr std::uint32_t kMaxReasonBytes = 80;
inline constexpr std::int32_t kMaxPath = 32;

// Frozen values only. No client handles, memory addresses, player names,
// callbacks or action data cross the preview service boundary.
struct Target {
    std::int32_t kind = 0, id = -1, x = 0, y = 0, plane = 0, viewId = -1;
    std::int32_t width = 1, height = 1, slot = -1, itemId = -1;
    std::int32_t rootId = 0, pathLength = 0, path[kMaxPath]{};
};
static_assert(std::is_standard_layout_v<Target> && std::is_trivially_copyable_v<Target>);
static_assert(sizeof(Target) == (12 + kMaxPath) * sizeof(std::int32_t));

inline bool validTarget(const Target& t) noexcept {
    if (t.pathLength < 0 || t.pathLength > kMaxPath || (t.kind != 6 && t.pathLength)) return false;
    for (int i = 0; i < t.pathLength; ++i)
        if (t.path[i] < 0 || t.path[i] > 65535) return false;
    if (t.width < 1 || t.height < 1 || t.width > 32768 || t.height > 32768) return false;
    switch (t.kind) {
    case 1: case 2: case 3: case 4: case 7: // World tile, with optional footprint.
        return (t.kind == 7 || t.id >= 0) && t.x >= 0 && t.x <= 65535 &&
            t.y >= 0 && t.y <= 65535 && t.plane >= 0 && t.plane <= 3 &&
            t.width <= 256 && t.height <= 256 && t.slot >= -1 && t.slot <= 65535;
    case 5: return t.id >= 0 && t.slot >= 0 && t.slot < 28;
    case 6: // A visible widget may extend partially outside the canvas.
        if (t.id == -1 || (t.pathLength && t.rootId == -1)) return false;
        return t.x >= -32768 && t.y >= -32768 && t.x <= 32768 - t.width &&
            t.y <= 32768 - t.height && t.x + t.width > 0 && t.y + t.height > 0;
    case 8: case 9:
        return t.x >= 0 && t.y >= 0 && t.x <= 32768 - t.width && t.y <= 32768 - t.height;
    default: return false;
    }
}

inline bool validReason(std::string_view reason) noexcept {
    if (reason.size() > kMaxReasonBytes || !TitanHtmlUi::validUtf8(reason)) return false;
    for (const unsigned char c : reason) if (c < 0x20 || c == 0x7f) return false;
    return true;
}

inline bool validRequest(const Target& t, std::string_view reason, std::uint32_t durationMs) noexcept {
    return durationMs >= 1000 && durationMs <= kMaxDurationMs && validTarget(t) && validReason(reason);
}

// Independent optional service. No field is added to the passive input ABI.
struct ServiceV1 {
    std::uint32_t size = sizeof(ServiceV1);
    std::uint32_t version = 1;
    std::int32_t (*submit)(const void*, const char*, const Target*, const char*,
                           std::uint32_t, std::uint32_t) = nullptr;
    std::int32_t (*status)(const void*, const char*, std::int32_t) = nullptr;
    std::uint8_t (*cancel)(const void*, const char*, std::int32_t) = nullptr;
};
static_assert(std::is_standard_layout_v<ServiceV1>);
} // namespace titan::detail::mouse_preview
