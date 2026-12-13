package com.battleforge.domain.model;

import static com.battleforge.domain.DomainFixtures.move;
import static com.battleforge.domain.DomainFixtures.species;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Expected values worked out by hand from the formulas in BattlePokemonFactory, and checked
 * against well-known competitive numbers (Jolly Garchomp's 169 Speed at level 50, Adamant
 * 252 Atk's 200 Attack, 252 HP's 215 HP).
 */
class StatCalculationTest {

    // Garchomp: 108 / 130 / 95 / 80 / 85 / 102
    private static final Pokemon GARCHOMP = species("garchomp", new BaseStats(108, 130, 95, 80, 85, 102),
            Set.of("earthquake"), Type.DRAGON, Type.GROUND);
    private static final List<Move> MOVES = List.of(move("earthquake", Type.GROUND, DamageClass.PHYSICAL, 100));

    static Stream<Arguments> garchompStats() {
        Stats perfect = Stats.uniform(31);
        Stats noEvs = Stats.uniform(0);
        Stats jollySweeper = new Stats(0, 252, 4, 0, 0, 252);
        Stats bulky = new Stats(252, 0, 0, 0, 4, 252);
        return Stream.of(
                // level 100, neutral nature, 31 IVs, no EVs
                Arguments.of(100, Nature.HARDY, perfect, noEvs, new Stats(357, 296, 226, 196, 206, 240)),
                // level 50, Jolly (+Spe -SpA), 252 Atk / 4 Def / 252 Spe
                Arguments.of(50, Nature.JOLLY, perfect, jollySweeper, new Stats(183, 182, 116, 90, 105, 169)),
                // level 50, Adamant (+Atk -SpA), 252 Atk / 4 Def / 252 Spe
                Arguments.of(50, Nature.ADAMANT, perfect, jollySweeper, new Stats(183, 200, 116, 90, 105, 154)),
                // level 100, Jolly, 252 Atk / 4 Def / 252 Spe
                Arguments.of(100, Nature.JOLLY, perfect, jollySweeper, new Stats(357, 359, 227, 176, 206, 333)),
                // level 50, Timid (+Spe -Atk), 252 HP / 4 SpD / 252 Spe
                Arguments.of(50, Nature.TIMID, perfect, bulky, new Stats(215, 135, 115, 100, 106, 169)),
                // level 100, neutral, 0 IVs, no EVs
                Arguments.of(100, Nature.SERIOUS, Stats.uniform(0), noEvs, new Stats(326, 265, 195, 165, 175, 209)),
                // level 50, neutral, 0 IVs, no EVs
                Arguments.of(50, Nature.QUIRKY, Stats.uniform(0), noEvs, new Stats(168, 135, 100, 85, 90, 107)));
    }

    @ParameterizedTest(name = "lv{0} {1} IVs {2} EVs {3} -> {4}")
    @MethodSource("garchompStats")
    void computesEveryStatFromTheOfficialFormula(int level, Nature nature, Stats ivs, Stats evs, Stats expected) {
        BattlePokemon garchomp = BattlePokemonFactory.create(GARCHOMP,
                new BuildConfig(level, nature, ivs, evs, MOVES, null));

        assertThat(garchomp.stats()).isEqualTo(expected);
        assertThat(garchomp.currentHp()).isEqualTo(expected.hp());
    }

    @Test
    void evsBelowAMultipleOfFourAreWasted() {
        Stats threeEvs = new Stats(0, 3, 0, 0, 0, 0);
        BattlePokemon garchomp = BattlePokemonFactory.create(GARCHOMP,
                new BuildConfig(100, Nature.HARDY, Stats.uniform(31), threeEvs, MOVES, null));

        assertThat(garchomp.stats().attack()).isEqualTo(296);
    }

    @Test
    void shedinjaAlwaysHasOneHp() {
        Pokemon shedinja = species("shedinja", new BaseStats(1, 90, 45, 30, 30, 40),
                Set.of("earthquake"), Type.BUG, Type.GHOST);

        BattlePokemon battler = BattlePokemonFactory.create(shedinja,
                new BuildConfig(100, Nature.ADAMANT, Stats.uniform(31), new Stats(252, 252, 0, 0, 4, 0), MOVES, null));

        assertThat(battler.maxHp()).isEqualTo(1);
        assertThat(battler.stats().attack()).isEqualTo(306);
    }

    @Test
    void natureRaisesOneStatAndLowersAnother() {
        assertThat(Nature.ADAMANT.percentFor(Stat.ATTACK)).isEqualTo(110);
        assertThat(Nature.ADAMANT.percentFor(Stat.SPECIAL_ATTACK)).isEqualTo(90);
        assertThat(Nature.ADAMANT.percentFor(Stat.SPEED)).isEqualTo(100);
        assertThat(Nature.HARDY.percentFor(Stat.ATTACK)).isEqualTo(100);
        assertThat(Nature.values()).hasSize(25);
    }

    @Test
    void battlerCarriesSpeciesTypesLevelMovesAndItem() {
        BattlePokemon garchomp = BattlePokemonFactory.create(GARCHOMP,
                new BuildConfig(50, Nature.JOLLY, Stats.uniform(31), Stats.uniform(0), MOVES, "life-orb"));

        assertThat(garchomp.name()).isEqualTo("garchomp");
        assertThat(garchomp.types()).containsExactly(Type.DRAGON, Type.GROUND);
        assertThat(garchomp.level()).isEqualTo(50);
        assertThat(garchomp.item()).isEqualTo("life-orb");
        assertThat(garchomp.moves()).singleElement()
                .satisfies(slot -> assertThat(slot.remainingPp()).isEqualTo(10));
    }
}
