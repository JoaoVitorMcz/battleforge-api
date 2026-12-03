package com.battleforge.domain.battle;

import static com.battleforge.domain.DomainFixtures.battler;
import static com.battleforge.domain.DomainFixtures.move;
import static com.battleforge.domain.model.DamageClass.PHYSICAL;
import static com.battleforge.domain.model.DamageClass.SPECIAL;
import static com.battleforge.domain.model.DamageClass.STATUS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.battleforge.domain.model.BattlePokemon;
import com.battleforge.domain.model.Move;
import com.battleforge.domain.model.Stat;
import com.battleforge.domain.model.StatusCondition;
import com.battleforge.domain.model.Type;
import java.util.Random;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Every expected value is worked out by hand. The reference hit is a level 50 attacker with
 * 100 Attack/SpAtk using a 90 power move on a defender with 100 Defense/SpDef:
 * <pre>
 * base = floor(floor(floor(2*50/5 + 2) * 90 * 100/100) / 50) + 2
 *      = floor(floor(22 * 90) / 50) + 2 = floor(1980 / 50) + 2 = 39 + 2 = 41
 * </pre>
 * Modifiers then apply in order, rounding as the games do: x.5 rounds down for spread,
 * critical, STAB and burn; the random roll and type effectiveness floor.
 */
class DamageCalculatorTest {

    private static final TypeChart CHART = TypeChart.loadDefault();
    private static final DamageCalculator CALCULATOR = new DamageCalculator(CHART, new Random(0));

    private static final Move ICE_BEAM = move("ice-beam", Type.ICE, SPECIAL, 90);
    private static final Move FLAMETHROWER = move("flamethrower", Type.FIRE, SPECIAL, 90);
    private static final Move BODY_SLAM = move("body-slam", Type.NORMAL, PHYSICAL, 90);
    private static final Move PSYCHIC = move("psychic", Type.PSYCHIC, SPECIAL, 90);

    record Case(String description, BattlePokemon attacker, BattlePokemon defender, Move move,
                int targets, boolean critical, int roll, int expectedDamage, double expectedEffectiveness) {

        @Override
        public String toString() {
            return description;
        }
    }

    static Stream<Arguments> handCalculatedHits() {
        return Stream.of(
                hit("neutral, max roll: 41", neutral(), neutral(), BODY_SLAM, 1, false, 100, 41, 1.0),
                hit("neutral, min roll: floor(41 * 0.85) = 34", neutral(), neutral(), BODY_SLAM, 1, false, 85, 34, 1.0),
                hit("STAB: 41 * 1.5 = 61.5 -> 61", normalType(), neutral(), BODY_SLAM, 1, false, 100, 61, 1.0),
                hit("STAB, min roll: 34 * 1.5 = 51", normalType(), neutral(), BODY_SLAM, 1, false, 85, 51, 1.0),
                hit("super effective: 41 * 2 = 82", neutral(), battler("grass", 50, 100, Type.GRASS),
                        FLAMETHROWER, 1, false, 100, 82, 2.0),
                hit("4x Ice vs Dragonite: 41 * 4 = 164", neutral(), dragonite(), ICE_BEAM, 1, false, 100, 164, 4.0),
                hit("4x with STAB: 61 * 4 = 244", battler("ice", 50, 100, Type.ICE), dragonite(), ICE_BEAM,
                        1, false, 100, 244, 4.0),
                hit("resisted: floor(41 * 0.5) = 20", neutral(), battler("water", 50, 100, Type.WATER),
                        FLAMETHROWER, 1, false, 100, 20, 0.5),
                hit("double resisted: floor(41 * 0.25) = 10", neutral(), battler("kingdra", 50, 100, Type.WATER, Type.DRAGON),
                        FLAMETHROWER, 1, false, 100, 10, 0.25),
                hit("immune: Normal vs Gengar = 0", normalType(), gengar(), BODY_SLAM, 1, false, 100, 0, 0.0),
                hit("immune: Psychic vs Dark = 0", neutral(), battler("dark", 50, 100, Type.DARK), PSYCHIC,
                        1, false, 100, 0, 0.0),
                hit("burned physical: 41 * 0.5 = 20.5 -> 20", burned(), neutral(), BODY_SLAM, 1, false, 100, 20, 1.0),
                hit("burned special is unaffected: 41", burned(), neutral(), FLAMETHROWER, 1, false, 100, 41, 1.0),
                hit("critical: 41 * 1.5 = 61.5 -> 61", neutral(), neutral(), BODY_SLAM, 1, true, 100, 61, 1.0),
                hit("critical + STAB: 61 * 1.5 = 91.5 -> 91", normalType(), neutral(), BODY_SLAM, 1, true, 100, 91, 1.0),
                hit("critical, min roll: floor(61 * 0.85) = 51", neutral(), neutral(), BODY_SLAM, 1, true, 85, 51, 1.0),
                hit("spread on 2 targets: 41 * 0.75 = 30.75 -> 31", neutral(), neutral(), BODY_SLAM, 2, false, 100, 31, 1.0),
                hit("spread + critical: 31 * 1.5 = 46.5 -> 46", neutral(), neutral(), BODY_SLAM, 2, true, 100, 46, 1.0),
                hit("level 100: floor(42 * 90 / 50) + 2 = 77", battler("lv100", 100, 100), neutral(), BODY_SLAM,
                        1, false, 100, 77, 1.0),
                hit("minimum 1: base 2, roll -> 1, x0.25 -> 0 -> 1", weakling(), battler("kingdra", 50, 200, Type.WATER, Type.DRAGON),
                        move("ember", Type.FIRE, SPECIAL, 10), 1, false, 85, 1, 0.25));
    }

    private static Arguments hit(String description, BattlePokemon attacker, BattlePokemon defender, Move move,
                                 int targets, boolean critical, int roll, int damage, double effectiveness) {
        return Arguments.of(new Case(description, attacker, defender, move, targets, critical, roll, damage, effectiveness));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("handCalculatedHits")
    void matchesTheHandCalculation(Case c) {
        DamageResult result = CALCULATOR.calculate(c.attacker(), c.defender(), c.move(), c.targets(), c.critical(), c.roll());

        assertThat(result.amount()).isEqualTo(c.expectedDamage());
        assertThat(result.effectiveness()).isEqualTo(c.expectedEffectiveness());
    }

    @Test
    void boostsAndDropsChangeTheAttackAndDefenseUsed() {
        BattlePokemon dropped = neutral();
        dropped.changeStage(Stat.ATTACK, -2);
        BattlePokemon walled = neutral();
        walled.changeStage(Stat.DEFENSE, 2);

        // A = 100 * 2/4 = 50 -> floor(22 * 90 * 50 / 100) = 990 -> floor(990 / 50) + 2 = 21
        assertThat(CALCULATOR.calculate(dropped, neutral(), BODY_SLAM, 1, false, 100).amount()).isEqualTo(21);
        // D = 100 * 4/2 = 200 -> floor(22 * 90 * 100 / 200) = 990 -> 21
        assertThat(CALCULATOR.calculate(neutral(), walled, BODY_SLAM, 1, false, 100).amount()).isEqualTo(21);
    }

    @Test
    void aCriticalHitIgnoresAttackDropsAndDefenseBoosts() {
        BattlePokemon dropped = neutral();
        dropped.changeStage(Stat.ATTACK, -2);
        BattlePokemon walled = neutral();
        walled.changeStage(Stat.DEFENSE, 2);

        // Both fall back to stage 0: base 41, critical -> 61
        assertThat(CALCULATOR.calculate(dropped, walled, BODY_SLAM, 1, true, 100).amount()).isEqualTo(61);
    }

    @Test
    void aCriticalHitKeepsAttackBoosts() {
        BattlePokemon boosted = neutral();
        boosted.changeStage(Stat.ATTACK, 2);

        // A = 200 -> floor(22 * 90 * 200 / 100) = 3960 -> floor(3960 / 50) + 2 = 81 -> critical 121.5 -> 121
        assertThat(CALCULATOR.calculate(boosted, neutral(), BODY_SLAM, 1, true, 100).amount()).isEqualTo(121);
    }

    @Test
    void specialMovesUseSpecialStats() {
        BattlePokemon physicalWall = neutral();
        physicalWall.changeStage(Stat.DEFENSE, 6);

        assertThat(CALCULATOR.calculate(neutral(), physicalWall, FLAMETHROWER, 1, false, 100).amount()).isEqualTo(41);
    }

    @Test
    void randomPathStaysWithinTheRollAndCriticalBounds() {
        DamageCalculator seeded = new DamageCalculator(CHART, new Random(42));
        int criticals = 0;

        for (int i = 0; i < 24_000; i++) {
            DamageResult result = seeded.calculate(neutral(), neutral(), BODY_SLAM, 1);
            // Lowest: min roll without critical (34). Highest: critical at max roll (61).
            assertThat(result.amount()).isBetween(34, 61);
            if (result.critical()) {
                criticals++;
            }
        }
        // 1/24 odds over 24 000 hits: about 1000 critical hits.
        assertThat(criticals).isBetween(850, 1150);
    }

    @Test
    void theSameSeedReplaysTheSameBattle() {
        DamageCalculator first = new DamageCalculator(CHART, new Random(7));
        DamageCalculator second = new DamageCalculator(CHART, new Random(7));

        for (int i = 0; i < 100; i++) {
            assertThat(first.calculate(neutral(), neutral(), BODY_SLAM, 1))
                    .isEqualTo(second.calculate(neutral(), neutral(), BODY_SLAM, 1));
        }
    }

    @Test
    void highCriticalStagesAlwaysCrit() {
        DamageCalculator seeded = new DamageCalculator(CHART, new Random(1));
        Move alwaysCrits = move("frost-breath", Type.ICE, SPECIAL, 60, 3);

        for (int i = 0; i < 50; i++) {
            assertThat(seeded.calculate(neutral(), neutral(), alwaysCrits, 1).critical()).isTrue();
        }
    }

    @Test
    void invalidInputsAreRejected() {
        Move growl = move("growl", Type.NORMAL, STATUS, null);

        assertThatThrownBy(() -> CALCULATOR.calculate(neutral(), neutral(), growl, 1, false, 100))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> CALCULATOR.calculate(neutral(), neutral(), BODY_SLAM, 0, false, 100))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> CALCULATOR.calculate(neutral(), neutral(), BODY_SLAM, 1, false, 84))
                .isInstanceOf(IllegalArgumentException.class);
    }

    /** Electric: takes neutral damage from Normal, Fire, Ice and Psychic, and gets STAB from none of them. */
    private static BattlePokemon neutral() {
        return battler("neutral", 50, 100, Type.ELECTRIC);
    }

    private static BattlePokemon normalType() {
        return battler("normal", 50, 100, Type.NORMAL);
    }

    private static BattlePokemon burned() {
        BattlePokemon burned = neutral();
        burned.setStatus(StatusCondition.BURN);
        return burned;
    }

    private static BattlePokemon dragonite() {
        return battler("dragonite", 50, 100, Type.DRAGON, Type.FLYING);
    }

    private static BattlePokemon gengar() {
        return battler("gengar", 50, 100, Type.GHOST, Type.POISON);
    }

    /** Level 1, 10 SpAtk: floor(2/5) + 2 = 2 -> floor(2 * 10 * 10 / 200) = 1 -> floor(1/50) + 2 = 2. */
    private static BattlePokemon weakling() {
        return battler("weakling", 1, 10, Type.ELECTRIC);
    }
}
