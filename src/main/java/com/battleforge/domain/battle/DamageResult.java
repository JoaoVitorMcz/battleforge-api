package com.battleforge.domain.battle;

/** Outcome of one hit, before it is applied to the target's HP. */
public record DamageResult(int amount, double effectiveness, boolean critical) {

    public static DamageResult immune() {
        return new DamageResult(0, 0.0, false);
    }
}
