package net.titan.api;

/** State of one user-controlled pointer assist. No state indicates a click. */
public enum MouseAssistStatus {
    /** Unknown or replaced ticket, different owner, or older host without this service. */
    UNAVAILABLE(0),
    /** The destination is available for the user to choose. */
    OFFERED(1),
    /** The user started the move in the game window. */
    MOVING(2),
    /** The pointer finished the move. */
    COMPLETED(3),
    /** The move stopped early. It cannot resume on its own. */
    INTERRUPTED(4),
    /** The time limit elapsed. */
    EXPIRED(5),
    /** The plugin withdrew its offer. */
    CANCELED(6),
    /** The user dismissed the offer. */
    DISMISSED(7);

    private final int value;
    MouseAssistStatus(int value) { this.value = value; }
    public int value() { return value; }
    public static MouseAssistStatus fromValue(int value) {
        for (MouseAssistStatus status : values()) if (status.value == value) return status;
        return UNAVAILABLE;
    }
}
