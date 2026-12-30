#pragma once

#include <cstdint>
#include <string_view>
#include <type_traits>

namespace titan::detail::recordings {
inline constexpr char kServiceId[] = "titan.cloud-recordings.v1";
inline constexpr std::uint32_t kMaxText = 160;
inline constexpr std::uint32_t kMaxKey = 48;
// Worst-case JSON quoting (one escape per printable character and two quotes).
inline constexpr std::uint32_t kMaxScalar = 2 * kMaxText + 2;
inline constexpr std::uint32_t kMaxPreferences = 4096;
inline constexpr std::uint32_t kMaxStructured = 2048;
inline constexpr std::uint32_t kMaxPayload = kMaxPreferences;

// Names are shared between SDK validation and the native recorder. The first
// six select state samples. The rest select individual projected game events.
inline constexpr std::string_view kCaptureTypes[] = {
    "position", "combat", "vitals", "inventory", "equipment", "nearby_npcs",
    "baseline", "chat", "menu_action", "varbit", "game_state", "container", "ge_offer",
    "npc_spawn", "npc_despawn", "player_spawn", "player_despawn", "object_spawn", "object_despawn",
    "target", "animation", "hitsplat", "spot_animation", "projectile_spawn", "projectile_despawn",
    "projectile_moved", "graphics_spawn", "graphics_despawn", "sound", "varp", "player_moved",
    "npc_moved", "interface_open", "interface_close", "dialogue", "dialogue_choice"
};

// Optional host-owned service. No plugin-supplied ID, generation or upload data.
// Input views are borrowed for this call only. For "set", value is a JSON scalar.
// For "configure", key is "preferences" and value is a bounded JSON object.
// Snapshot, decision, action and outcome use a label and a flat JSON object.
struct ServiceV1 {
    std::uint32_t size = sizeof(ServiceV1);
    std::uint32_t version = 1;
    std::uint8_t (*signal)(const void* owner, const char* operation,
                           const char* key, std::uint32_t keyBytes,
                           const char* value, std::uint32_t valueBytes) = nullptr;
};
static_assert(std::is_standard_layout_v<ServiceV1>);
} // namespace titan::detail::recordings
