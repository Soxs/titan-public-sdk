package net.titan.api;

/**
 * Preferred frequency of passive paths during a wait. The user's Auto setting
 * follows this preference. The user can override it or turn movement off.
 */
public enum PassiveMouseFrequency {
    LOW(1),
    NORMAL(2),
    HIGH(3);

    private final int value;
    PassiveMouseFrequency(int value) { this.value = value; }
    public int value() { return value; }
}
