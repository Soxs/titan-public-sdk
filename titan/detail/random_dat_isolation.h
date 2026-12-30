#pragma once

#include <cstdint>
#include <string_view>

namespace titan::random_dat {

inline bool validProfileId(std::string_view id) noexcept {
    if (id.size() != 36) return false;
    for (std::size_t i = 0; i < id.size(); ++i) {
        const bool dash = i == 8 || i == 13 || i == 18 || i == 23;
        if (dash ? id[i] != '-' : !((id[i] >= '0' && id[i] <= '9') ||
                (id[i] >= 'a' && id[i] <= 'f'))) return false;
    }
    return true;
}

// Optional host capability. Existing native payloads and ABI tables are unchanged.
enum class Status : std::int32_t {
    Ready = 0,
    Pending = 1,
    Unavailable = 2,
    Busy = 3,
    Failed = 4,
    Cancelled = 5,
};

// Begin binds a stable vault UUID before credentials are staged. Rebinding is
// allowed only on the login screen. Repeating the current binding is harmless.
// Cancel cancels a pending operation only. A committed binding stays in effect
// until another successful Begin, including across plugin disable or reload.
using BeginFn = std::int32_t (*)(const char* profileId, std::uint8_t isolated,
    std::uint64_t* token, char* error, std::uint32_t errorCapacity);
using PollFn = std::int32_t (*)(std::uint64_t token, char* error,
    std::uint32_t errorCapacity);
using CancelFn = void (*)(std::uint64_t token);

} // namespace titan::random_dat
