package net.titan.api.events;

public final class VarbitChanged {
    private final int varbitId;
    private final int varpId;
    private final int oldValue;
    private final int newValue;
    private final int gameTick;

    public VarbitChanged(int varbitId, int oldValue, int newValue, int gameTick) {
        this(varbitId, -1, oldValue, newValue, gameTick);
    }

    public VarbitChanged(int varbitId, int varpId, int oldValue, int newValue, int gameTick) {
        this.varpId = varpId;
        this.varbitId = varbitId;
        this.oldValue = oldValue;
        this.newValue = newValue;
        this.gameTick = gameTick;
    }

    /** Parent variable, or -1 when unavailable. */
    public int varpId() { return varpId; }
    public boolean isWholeVarp() { return varbitId == -1 && varpId >= 0; }
    public int varbitId() { return varbitId; }
    public int oldValue() { return oldValue; }
    public int newValue() { return newValue; }
    public int gameTick() { return gameTick; }
    public int delta() { return newValue - oldValue; }
}
