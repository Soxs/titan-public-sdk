/// @file titan/account_profiles.h
/// @brief Versioned, POD-only Account Profiles service contract.
///
/// The service is owned by the native `account_profiles` plugin and is
/// published for that plugin instance's complete load lifetime.  Consumers
/// provide all output storage; no STL value, exception, callback, credential,
/// or language-runtime object crosses the DLL boundary.

#pragma once

#include "detail/account_profiles_service.h"
#include "plugins.h"

namespace titan::account_profiles {

inline titan::ServiceRef<ServiceV1> service() {
    auto value = titan::service<ServiceV1>(kServiceId);
    if (!value || value->apiVersion != kApiVersion ||
        value->structSize < sizeof(ServiceV1)) {
        return nullptr;
    }
    return value;
}

inline titan::ServiceRef<SelectionServiceV1> selectionService() {
    auto value = titan::service<SelectionServiceV1>(kSelectionServiceId);
    if (!value || value->apiVersion != kSelectionApiVersion ||
        value->structSize < sizeof(SelectionServiceV1)) {
        return nullptr;
    }
    return value;
}

inline titan::ServiceRef<CredentialServiceV1> credentialService() {
    auto value = titan::service<CredentialServiceV1>(kCredentialServiceId);
    if (!value || value->apiVersion != kCredentialApiVersion ||
        value->structSize < sizeof(CredentialServiceV1)) {
        return nullptr;
    }
    return value;
}

}  // namespace titan::account_profiles
