package net.titan.api;

/** The user's preview lifecycle. No state indicates mouse movement, hovering or a click. */
public enum MousePreviewStatus {
    /** Unsupported host, unknown owner or ticket, or a request that was replaced. */
    UNAVAILABLE(0),
    /** Waiting for the user to open the preview. */
    PENDING(1),
    /** The user opened the illustration. */
    OPENED(2),
    /** The user dismissed the preview. */
    DISMISSED(3),
    /** The request's time limit elapsed. */
    EXPIRED(4),
    /** The request was canceled. */
    CANCELED(5);

    private final int value;
    MousePreviewStatus(int value) { this.value = value; }
    public int value() { return value; }
    public static MousePreviewStatus fromValue(int value) {
        for (MousePreviewStatus status : values()) if (status.value == value) return status;
        return UNAVAILABLE;
    }
}
