#pragma once

#include <cstddef>
#include <cstdint>

namespace titan::account_profiles {
// Shared POD-only activation vocabulary. Keep values stable across optional
// service and IPC consumers without importing the SDK service facade.
inline constexpr std::size_t kActivationMessageCapacity = 192;

enum class ActivationPhase : std::uint32_t {
    Pending = 0,
    CredentialsApplied,
    Submitted,
    Succeeded,
    Failed,
    Cancelled,
};

/// Sanitized terminal result. `None` is used while an operation is pending.
enum class ActivationResult : std::uint32_t {
    None = 0,
    Succeeded,
    VaultLocked,
    ProfileMissing,
    RevisionChanged,
    MissingProxy,
    ProxyFailed,
    CredentialsRejectedOrExpired,
    Requires2FA,
    RequiresUserAction,
    Unsupported,
    TimedOut,
    Cancelled,
};
} // namespace titan::account_profiles
