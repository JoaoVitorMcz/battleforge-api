package com.battleforge.domain.model;

import static com.battleforge.domain.model.Stat.ATTACK;
import static com.battleforge.domain.model.Stat.DEFENSE;
import static com.battleforge.domain.model.Stat.SPECIAL_ATTACK;
import static com.battleforge.domain.model.Stat.SPECIAL_DEFENSE;
import static com.battleforge.domain.model.Stat.SPEED;

/**
 * The 25 natures. Each raises one stat by 10% and lowers another by 10%; the five where
 * both are the same stat are neutral.
 */
public enum Nature {
    HARDY(ATTACK, ATTACK), LONELY(ATTACK, DEFENSE), BRAVE(ATTACK, SPEED), ADAMANT(ATTACK, SPECIAL_ATTACK),
    NAUGHTY(ATTACK, SPECIAL_DEFENSE),
    BOLD(DEFENSE, ATTACK), DOCILE(DEFENSE, DEFENSE), RELAXED(DEFENSE, SPEED), IMPISH(DEFENSE, SPECIAL_ATTACK),
    LAX(DEFENSE, SPECIAL_DEFENSE),
    TIMID(SPEED, ATTACK), HASTY(SPEED, DEFENSE), SERIOUS(SPEED, SPEED), JOLLY(SPEED, SPECIAL_ATTACK),
    NAIVE(SPEED, SPECIAL_DEFENSE),
    MODEST(SPECIAL_ATTACK, ATTACK), MILD(SPECIAL_ATTACK, DEFENSE), QUIET(SPECIAL_ATTACK, SPEED),
    BASHFUL(SPECIAL_ATTACK, SPECIAL_ATTACK), RASH(SPECIAL_ATTACK, SPECIAL_DEFENSE),
    CALM(SPECIAL_DEFENSE, ATTACK), GENTLE(SPECIAL_DEFENSE, DEFENSE), SASSY(SPECIAL_DEFENSE, SPEED),
    CAREFUL(SPECIAL_DEFENSE, SPECIAL_ATTACK), QUIRKY(SPECIAL_DEFENSE, SPECIAL_DEFENSE);

    private final Stat raised;
    private final Stat lowered;

    Nature(Stat raised, Stat lowered) {
        this.raised = raised;
        this.lowered = lowered;
    }

    /** Multiplier as a percentage (110, 100 or 90), so stat math stays in integers. */
    public int percentFor(Stat stat) {
        if (raised == lowered) {
            return 100;
        }
        return stat == raised ? 110 : stat == lowered ? 90 : 100;
    }
}
