package net.titan.api;

/** Sell from inventory. A positive floor is also the last attempt's asking price. */
public final class GeSellOptions {
    public final int itemId, quantity, maxAttempts, waitPerAttemptMs, timeoutMs;
    public final long minUnitPrice;
    public final boolean autoOpen;

    public GeSellOptions(int itemId, int quantity) {
        this(itemId, quantity, 0, 1, 10000, 180000, false);
    }

    public GeSellOptions(int itemId, int quantity, long minUnitPrice, int maxAttempts,
                         int waitPerAttemptMs, int timeoutMs, boolean autoOpen) {
        this.itemId = itemId; this.quantity = quantity; this.minUnitPrice = minUnitPrice;
        this.maxAttempts = maxAttempts; this.waitPerAttemptMs = waitPerAttemptMs;
        this.timeoutMs = timeoutMs; this.autoOpen = autoOpen;
    }
}
