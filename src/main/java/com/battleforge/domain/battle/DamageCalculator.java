package com.battleforge.domain.battle;

import com.battleforge.domain.model.BattlePokemon;
import com.battleforge.domain.model.DamageClass;
import com.battleforge.domain.model.Move;
import com.battleforge.domain.model.StatStages;
import com.battleforge.domain.model.StatusCondition;
import java.util.random.RandomGenerator;

/**
 * Damage formula:
 * <pre>
 * base   = floor(floor(floor(2*Level/5 + 2) * Power * A/D) / 50) + 2
 * damage = base * Targets * Critical * Random * STAB * Type * Burn
 * </pre>
 * Modifiers apply in that order, each rounded as the games do: random and type effectiveness
 * floor, the others round half down. Held item modifiers arrive with the item hooks.
 */
public class DamageCalculator {

    static final int MIN_ROLL = 85;
    static final int MAX_ROLL = 100;
    private static final double SPREAD = 0.75;
    private static final double CRITICAL = 1.5;
    private static final double STAB = 1.5;
    private static final double BURN = 0.5;
    /** Critical hit odds by stage: 1/24, 1/8, 1/2, then always. Moves like Slash start at stage 1. */
    private static final int[] CRIT_ODDS = {24, 8, 2, 1};

    private final TypeChart typeChart;
    private final RandomGenerator random;

    public DamageCalculator(TypeChart typeChart, RandomGenerator random) {
        this.typeChart = typeChart;
        this.random = random;
    }

    /** Rolls the critical hit (first) and the 85-100% damage roll (second) from the injected random. */
    public DamageResult calculate(BattlePokemon attacker, BattlePokemon defender, Move move, int targetsHit) {
        int critStage = Math.min(move.getCritRate(), CRIT_ODDS.length - 1);
        boolean critical = random.nextInt(CRIT_ODDS[critStage]) == 0;
        int roll = MIN_ROLL + random.nextInt(MAX_ROLL - MIN_ROLL + 1);
        return calculate(attacker, defender, move, targetsHit, critical, roll);
    }

    /** Deterministic core: the caller decides the critical hit and the roll percentage. */
    public DamageResult calculate(BattlePokemon attacker, BattlePokemon defender, Move move, int targetsHit,
                                  boolean critical, int rollPercent) {
        DamageClass damageClass = move.getDamageClass();
        if (!damageClass.dealsDamage() || move.getPower() == null) {
            throw new IllegalArgumentException(move.getName() + " has no base power to calculate damage from");
        }
        if (targetsHit < 1) {
            throw new IllegalArgumentException("targetsHit must be at least 1, was " + targetsHit);
        }
        if (rollPercent < MIN_ROLL || rollPercent > MAX_ROLL) {
            throw new IllegalArgumentException("roll must be %d-%d, was %d".formatted(MIN_ROLL, MAX_ROLL, rollPercent));
        }

        double effectiveness = typeChart.effectiveness(move.getType(), defender.types());
        if (effectiveness == 0.0) {
            return DamageResult.immune();
        }

        // A critical hit ignores the attacker's drops and the defender's boosts.
        int attackStage = attacker.stage(damageClass.attackStat());
        int defenseStage = defender.stage(damageClass.defenseStat());
        int attack = StatStages.apply(attacker.stats().get(damageClass.attackStat()),
                critical ? Math.max(0, attackStage) : attackStage);
        int defense = StatStages.apply(defender.stats().get(damageClass.defenseStat()),
                critical ? Math.min(0, defenseStage) : defenseStage);

        int damage = (2 * attacker.level() / 5 + 2) * move.getPower() * attack / defense / 50 + 2;
        if (targetsHit > 1) {
            damage = roundHalfDown(damage * SPREAD);
        }
        if (critical) {
            damage = roundHalfDown(damage * CRITICAL);
        }
        damage = damage * rollPercent / 100;
        if (attacker.hasType(move.getType())) {
            damage = roundHalfDown(damage * STAB);
        }
        damage = (int) Math.floor(damage * effectiveness);
        if (damageClass == DamageClass.PHYSICAL && attacker.status() == StatusCondition.BURN) {
            damage = roundHalfDown(damage * BURN);
        }
        return new DamageResult(Math.max(1, damage), effectiveness, critical);
    }

    /** The games' rounding for modifiers: x.5 goes down, anything above goes up. */
    private static int roundHalfDown(double value) {
        return (int) Math.ceil(value - 0.5);
    }
}
