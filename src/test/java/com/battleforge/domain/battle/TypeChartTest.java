package com.battleforge.domain.battle;

import static com.battleforge.domain.model.Type.BUG;
import static com.battleforge.domain.model.Type.DARK;
import static com.battleforge.domain.model.Type.DRAGON;
import static com.battleforge.domain.model.Type.ELECTRIC;
import static com.battleforge.domain.model.Type.FAIRY;
import static com.battleforge.domain.model.Type.FIGHTING;
import static com.battleforge.domain.model.Type.FIRE;
import static com.battleforge.domain.model.Type.FLYING;
import static com.battleforge.domain.model.Type.GHOST;
import static com.battleforge.domain.model.Type.GRASS;
import static com.battleforge.domain.model.Type.GROUND;
import static com.battleforge.domain.model.Type.ICE;
import static com.battleforge.domain.model.Type.NORMAL;
import static com.battleforge.domain.model.Type.POISON;
import static com.battleforge.domain.model.Type.PSYCHIC;
import static com.battleforge.domain.model.Type.ROCK;
import static com.battleforge.domain.model.Type.STEEL;
import static com.battleforge.domain.model.Type.WATER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.battleforge.domain.model.Type;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Checks type-chart.json against an oracle written independently, as per-attacker lists in the
 * shape the games' type tables are usually published in. The same lists were cross-checked
 * against PokeAPI's damage_relations (324 of 324 cells equal) when the JSON was produced.
 */
class TypeChartTest {

    private record Matchups(List<Type> superEffective, List<Type> notVeryEffective, List<Type> immune) {
    }

    private static final Map<Type, Matchups> ORACLE = new EnumMap<>(Type.class);

    static {
        oracle(NORMAL, List.of(), List.of(ROCK, STEEL), List.of(GHOST));
        oracle(FIRE, List.of(GRASS, ICE, BUG, STEEL), List.of(FIRE, WATER, ROCK, DRAGON), List.of());
        oracle(WATER, List.of(FIRE, GROUND, ROCK), List.of(WATER, GRASS, DRAGON), List.of());
        oracle(ELECTRIC, List.of(WATER, FLYING), List.of(ELECTRIC, GRASS, DRAGON), List.of(GROUND));
        oracle(GRASS, List.of(WATER, GROUND, ROCK), List.of(FIRE, GRASS, POISON, FLYING, BUG, DRAGON, STEEL), List.of());
        oracle(ICE, List.of(GRASS, GROUND, FLYING, DRAGON), List.of(FIRE, WATER, ICE, STEEL), List.of());
        oracle(FIGHTING, List.of(NORMAL, ICE, ROCK, DARK, STEEL), List.of(POISON, FLYING, PSYCHIC, BUG, FAIRY), List.of(GHOST));
        oracle(POISON, List.of(GRASS, FAIRY), List.of(POISON, GROUND, ROCK, GHOST), List.of(STEEL));
        oracle(GROUND, List.of(FIRE, ELECTRIC, POISON, ROCK, STEEL), List.of(GRASS, BUG), List.of(FLYING));
        oracle(FLYING, List.of(GRASS, FIGHTING, BUG), List.of(ELECTRIC, ROCK, STEEL), List.of());
        oracle(PSYCHIC, List.of(FIGHTING, POISON), List.of(PSYCHIC, STEEL), List.of(DARK));
        oracle(BUG, List.of(GRASS, PSYCHIC, DARK), List.of(FIRE, FIGHTING, POISON, FLYING, GHOST, STEEL, FAIRY), List.of());
        oracle(ROCK, List.of(FIRE, ICE, FLYING, BUG), List.of(FIGHTING, GROUND, STEEL), List.of());
        oracle(GHOST, List.of(PSYCHIC, GHOST), List.of(DARK), List.of(NORMAL));
        oracle(DRAGON, List.of(DRAGON), List.of(STEEL), List.of(FAIRY));
        oracle(DARK, List.of(PSYCHIC, GHOST), List.of(FIGHTING, DARK, FAIRY), List.of());
        oracle(STEEL, List.of(ICE, ROCK, FAIRY), List.of(FIRE, WATER, ELECTRIC, STEEL), List.of());
        oracle(FAIRY, List.of(FIGHTING, DRAGON, DARK), List.of(FIRE, POISON, STEEL), List.of());
    }

    private static void oracle(Type attacking, List<Type> superEffective, List<Type> notVeryEffective,
                               List<Type> immune) {
        ORACLE.put(attacking, new Matchups(superEffective, notVeryEffective, immune));
    }

    private static final TypeChart CHART = TypeChart.loadDefault();

    static Stream<Arguments> everySingleTypePair() {
        return Stream.of(Type.values()).flatMap(attacking -> Stream.of(Type.values()).map(defending -> {
            Matchups m = ORACLE.get(attacking);
            double expected = m.superEffective().contains(defending) ? 2.0
                    : m.notVeryEffective().contains(defending) ? 0.5
                    : m.immune().contains(defending) ? 0.0
                    : 1.0;
            return Arguments.of(attacking, defending, expected);
        }));
    }

    @ParameterizedTest(name = "{0} -> {1} = {2}")
    @MethodSource("everySingleTypePair")
    void all324SingleTypeMatchupsMatchTheOracle(Type attacking, Type defending, double expected) {
        assertThat(CHART.effectiveness(attacking, defending)).isEqualTo(expected);
    }

    static Stream<Arguments> everyImmunity() {
        return ORACLE.entrySet().stream().flatMap(entry ->
                entry.getValue().immune().stream().map(immune -> Arguments.of(entry.getKey(), immune)));
    }

    @ParameterizedTest(name = "{0} -> {1} = 0")
    @MethodSource("everyImmunity")
    void everyImmunityIsZeroAloneAndWithAnySecondType(Type attacking, Type immune) {
        assertThat(CHART.effectiveness(attacking, List.of(immune))).isZero();
        for (Type other : Type.values()) {
            if (other != immune) {
                assertThat(CHART.effectiveness(attacking, List.of(immune, other)))
                        .as("%s -> %s/%s", attacking, immune, other)
                        .isZero();
            }
        }
    }

    @Test
    void thereAreExactlyEightSingleTypeImmunities() {
        assertThat(everyImmunity()).hasSize(8);
    }

    /** Both defending types weak: every pair drawn from the attacker's super-effective list. */
    static Stream<Arguments> everyQuadrupleWeakness() {
        return pairs(Matchups::superEffective);
    }

    @ParameterizedTest(name = "{0} -> {1}/{2} = 4")
    @MethodSource("everyQuadrupleWeakness")
    void everyDoubleWeaknessIsFourTimes(Type attacking, Type first, Type second) {
        assertThat(CHART.effectiveness(attacking, List.of(first, second))).isEqualTo(4.0);
    }

    /** Both defending types resist: every pair drawn from the attacker's not-very-effective list. */
    static Stream<Arguments> everyQuarterResistance() {
        return pairs(Matchups::notVeryEffective);
    }

    @ParameterizedTest(name = "{0} -> {1}/{2} = 0.25")
    @MethodSource("everyQuarterResistance")
    void everyDoubleResistanceIsOneQuarter(Type attacking, Type first, Type second) {
        assertThat(CHART.effectiveness(attacking, List.of(first, second))).isEqualTo(0.25);
    }

    private static Stream<Arguments> pairs(java.util.function.Function<Matchups, List<Type>> list) {
        List<Arguments> pairs = new ArrayList<>();
        ORACLE.forEach((attacking, matchups) -> {
            List<Type> types = list.apply(matchups);
            for (int i = 0; i < types.size(); i++) {
                for (int j = i + 1; j < types.size(); j++) {
                    pairs.add(Arguments.of(attacking, types.get(i), types.get(j)));
                }
            }
        });
        return pairs.stream();
    }

    @ParameterizedTest(name = "{0} -> {1}/{2} = {3}")
    @CsvSource({
            "ICE,      DRAGON, FLYING, 4.0",   // Dragonite
            "ELECTRIC, WATER,  FLYING, 4.0",   // Gyarados
            "GROUND,   FIRE,   STEEL,  4.0",   // Heatran
            "FIGHTING, NORMAL, ICE,    4.0",
            "GRASS,    FIRE,   FLYING, 0.25",  // Charizard
            "WATER,    GRASS,  DRAGON, 0.25",
            "NORMAL,   GHOST,  POISON, 0.0",   // Gengar
            "GROUND,   ELECTRIC, FLYING, 0.0", // Zapdos
            "FIRE,     WATER,  GRASS,  1.0",   // 2 x 0.5 cancels out
            "ROCK,     FIRE,   GROUND, 1.0",
            "FIRE,     GRASS,  WATER,  1.0",
            "WATER,    FIRE,   GROUND, 4.0",
            "DRAGON,   DRAGON, FAIRY,  0.0"
    })
    void dualTypeSamples(Type attacking, Type first, Type second, double expected) {
        assertThat(CHART.effectiveness(attacking, List.of(first, second))).isEqualTo(expected);
    }

    @Test
    void anIncompleteChartIsRejected() {
        Map<Type, Map<Type, Double>> incomplete = new EnumMap<>(Type.class);
        incomplete.put(FIRE, Map.of(GRASS, 2.0));

        assertThatThrownBy(() -> new TypeChart(incomplete))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("NORMAL -> NORMAL");
    }

    @Test
    void aMultiplierOutsideTheGameValuesIsRejected() {
        Map<Type, Map<Type, Double>> chart = new EnumMap<>(Type.class);
        for (Type attacking : Type.values()) {
            Map<Type, Double> row = new EnumMap<>(Type.class);
            for (Type defending : Type.values()) {
                row.put(defending, 1.0);
            }
            chart.put(attacking, row);
        }
        chart.get(FIRE).put(GRASS, 3.0);

        assertThatThrownBy(() -> new TypeChart(chart)).hasMessageContaining("FIRE -> GRASS: 3.0");
    }
}
