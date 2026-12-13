package com.battleforge.domain.model;

import java.util.List;

/** Battle stats. ACCURACY and EVASION exist only as in-battle boost stages, never as base stats. */
public enum Stat {
    HP, ATTACK, DEFENSE, SPECIAL_ATTACK, SPECIAL_DEFENSE, SPEED, ACCURACY, EVASION;

    /** The six stats a Pokemon has outside battle: base stats, IVs, EVs and natures apply to these. */
    public static final List<Stat> PERMANENT =
            List.of(HP, ATTACK, DEFENSE, SPECIAL_ATTACK, SPECIAL_DEFENSE, SPEED);
}
