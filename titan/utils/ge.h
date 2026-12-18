#pragma once
#include "../detail/backend.h"
#include <string>
#include <algorithm>
#include <optional>
#include <vector>

namespace titan::utils::Ge {
using BuyOptions = TitanPluginSdk::GeBuyOptions;
using RequestState = TitanPluginSdk::GeRequestState;
using Phase = TitanPluginSdk::GeRequestPhase;
inline bool isComplete(const RequestState& r) {
    return r.phase == Phase::Completed || r.phase == Phase::Cancelled || r.phase == Phase::Failed;
}
/// Enqueues in the C++ host; no script-side tick/worker is required. 0 = rejected.
inline uint64_t addBuyToQueue(const BuyOptions& options) {
    auto* b = titan::detail::backend(); return b ? b->geSubmitBuy(&options) : 0;
}
/// Apply 0..100 +5% button presses before the first offer (4 matches Java
/// ExchangeRequest.setAttempts(4)). Retries add one step without spending the
/// attempt budget on the initial increases. Nonzero steps require SDK 175's capability.
inline uint64_t addBuyToQueue(const BuyOptions& options, int32_t initialPriceSteps) {
    if (initialPriceSteps < 0 || initialPriceSteps > 100) return 0;
    if (!initialPriceSteps) return addBuyToQueue(options);
    auto* b = titan::detail::backend();
    return b ? b->geSubmitBuyWithPriceSteps(&options, initialPriceSteps) : 0;
}
inline uint64_t addBuyToQueue(int32_t itemId, int32_t quantity, bool toInventory,
                              bool webWalkToAndOpenGe, bool noted = true,
                              int32_t maxAttempts = 3, int32_t waitPerAttemptMs = 10000,
                              int32_t initialPriceSteps = 0) {
    BuyOptions o; o.itemId = itemId; o.quantity = quantity; o.toInventory = toInventory;
    o.autoOpen = webWalkToAndOpenGe; o.noted = noted; o.maxAttempts = maxAttempts; o.waitPerAttemptMs = waitPerAttemptMs;
    return addBuyToQueue(o, initialPriceSteps);
}
inline uint64_t addBuyToQueue(int32_t itemId, int32_t quantity, bool autoOpen = false) {
    return addBuyToQueue(itemId, quantity, true, autoOpen);
}
/// SDK 198. Explicitly bid maxUnitPrice on the last attempt. Older hosts reject the request.
inline uint64_t addBuyToQueue(const BuyOptions& options, int32_t initialPriceSteps, bool useMaxOnFinalAttempt) {
    if (!useMaxOnFinalAttempt) return addBuyToQueue(options, initialPriceSteps);
    if (options.maxUnitPrice <= 0 || options.maxUnitPrice > INT32_MAX || initialPriceSteps < 0 || initialPriceSteps > 100) return 0;
    auto* b = titan::detail::backend();
    return b ? b->geSubmitBuyAtLimit(&options, initialPriceSteps) : 0;
}
struct SellOptions {
    int32_t itemId = -1, quantity = 0;
    int64_t minUnitPrice = 0; // 0: guide; positive: explicit last-attempt ask, never sell below it
    int32_t maxAttempts = 1, waitPerAttemptMs = 10000, timeoutMs = 180000;
    bool autoOpen = false;
};
/// Sell from inventory only. Proceeds go to the bank. Poll the same request handle as a buy.
inline uint64_t addSellToQueue(const SellOptions& o) {
    auto* b = titan::detail::backend();
    return b ? b->geSubmitSell(o.itemId, o.quantity, o.minUnitPrice, o.maxAttempts,
                                o.waitPerAttemptMs, o.timeoutMs, o.autoOpen) : 0;
}
inline uint64_t addSellToQueue(int32_t itemId, int32_t quantity) {
    return addSellToQueue(SellOptions{itemId, quantity});
}
inline std::optional<RequestState> request(uint64_t id) {
    RequestState out; auto* b = titan::detail::backend();
    if (!b || !b->geGetRequest(id, &out)) return {};
    return out;
}
inline std::vector<RequestState> getRequests() {
    auto* b = titan::detail::backend(); if (!b) return {};
    const auto count = b->geGetRequests(nullptr, 0);
    if (count <= 0 || count > 256) return {};
    std::vector<RequestState> out(count);
    if (b->geGetRequests(out.data(), count) != count) return {};
    return out;
}
inline std::vector<RequestState> getExchangeQueue() {
    auto out = getRequests();
    out.erase(std::remove_if(out.begin(), out.end(), isComplete), out.end()); return out;
}
inline bool abortRequest(uint64_t id) { auto* b = titan::detail::backend(); return b && b->geCancelRequest(id); }
inline bool release(uint64_t id) { auto* b = titan::detail::backend(); return b && b->geReleaseRequest(id); }
inline void clearExchangeQueue() { for (const auto& r : getExchangeQueue()) if (!isComplete(r)) abortRequest(r.requestId); }
inline int32_t getQueueSize() { int count = 0; for (const auto& r : getExchangeQueue()) if (!isComplete(r)) ++count; return count; }
inline bool isExchanging() { return getQueueSize() != 0; }
inline std::string getStatus() { for (const auto& r : getExchangeQueue()) if (!isComplete(r)) return r.message; return {}; }
}
