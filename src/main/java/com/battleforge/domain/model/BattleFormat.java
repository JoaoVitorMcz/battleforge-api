package com.battleforge.domain.model;

/** How many Pokemon each side has on the field at once. */
public enum BattleFormat {
    SINGLE(1), DOUBLE(2);

    private final int activeSlots;

    BattleFormat(int activeSlots) {
        this.activeSlots = activeSlots;
    }

    public int activeSlots() {
        return activeSlots;
    }
}
