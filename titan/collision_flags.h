/// @file titan/collision_flags.h
/// @brief Wall bits and step masks on the per-tile collision map.

#pragma once

#include <cstdint>

namespace titan::CollisionFlag {

// WALL_* names the edge or corner of the tile holding the flag.
inline constexpr int32_t WALL_NW_CORNER         = 0x00000001;
inline constexpr int32_t WALL_NORTH             = 0x00000002;
inline constexpr int32_t WALL_NE_CORNER         = 0x00000004;
inline constexpr int32_t WALL_EAST              = 0x00000008;
inline constexpr int32_t WALL_SE_CORNER         = 0x00000010;
inline constexpr int32_t WALL_SOUTH             = 0x00000020;
inline constexpr int32_t WALL_SW_CORNER         = 0x00000040;
inline constexpr int32_t WALL_WEST              = 0x00000080;
inline constexpr int32_t BLOCK_OBJECT           = 0x00000100;
inline constexpr int32_t BLOCK_FLOOR_DECORATION = 0x00040000;
inline constexpr int32_t BLOCK_FLOOR            = 0x00200000;
inline constexpr int32_t BLOCK_FULL             = 0x01000000;

inline constexpr int32_t BLOCK_MOVE = BLOCK_FULL | BLOCK_OBJECT
    | BLOCK_FLOOR_DECORATION | BLOCK_FLOOR;

// BLOCKED_* names the direction of travel. A step west enters the
// destination across its east edge. Diagonals also check its near corner.
inline constexpr int32_t BLOCKED_WEST  = BLOCK_MOVE | WALL_EAST;
inline constexpr int32_t BLOCKED_EAST  = BLOCK_MOVE | WALL_WEST;
inline constexpr int32_t BLOCKED_SOUTH = BLOCK_MOVE | WALL_NORTH;
inline constexpr int32_t BLOCKED_NORTH = BLOCK_MOVE | WALL_SOUTH;

inline constexpr int32_t BLOCKED_SW = BLOCK_MOVE | WALL_NORTH | WALL_NE_CORNER | WALL_EAST;
inline constexpr int32_t BLOCKED_SE = BLOCK_MOVE | WALL_NORTH | WALL_NW_CORNER | WALL_WEST;
inline constexpr int32_t BLOCKED_NW = BLOCK_MOVE | WALL_SOUTH | WALL_SE_CORNER | WALL_EAST;
inline constexpr int32_t BLOCKED_NE = BLOCK_MOVE | WALL_SOUTH | WALL_SW_CORNER | WALL_WEST;

}  // namespace titan::CollisionFlag
