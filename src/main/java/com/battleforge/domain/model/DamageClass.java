package com.battleforge.domain.model;

/**
 * Selects the stat pair used by the damage formula: each constant is the strategy for its
 * class of move. STATUS moves deal no direct damage and have no pair.
 */
public enum DamageClass {
    PHYSICAL(Stat.ATTACK, Stat.DEFENSE),
    SPECIAL(Stat.SPECIAL_ATTACK, Stat.SPECIAL_DEFENSE),
    STATUS(null, null);

    private final Stat attackStat;
    private final Stat defenseStat;

    DamageClass(Stat attackStat, Stat defenseStat) {
        this.attackStat = attackStat;
        this.defenseStat = defenseStat;
    }

    public boolean dealsDamage() {
        return this != STATUS;
    }

    public Stat attackStat() {
        requireDamaging();
        return attackStat;
    }

    public Stat defenseStat() {
        requireDamaging();
        return defenseStat;
    }

    private void requireDamaging() {
        if (!dealsDamage()) {
            throw new IllegalStateException("STATUS moves do not use attack or defense stats");
        }
    }
}
