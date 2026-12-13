package com.battleforge.domain.model;

import static com.battleforge.domain.DomainFixtures.move;
import static com.battleforge.domain.DomainFixtures.species;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class BuildValidationTest {

    private static final Stats IVS = Stats.uniform(31);
    private static final Stats NO_EVS = Stats.uniform(0);
    private static final Move TACKLE = move("tackle", Type.NORMAL, DamageClass.PHYSICAL, 40);
    private static final List<Move> ONE_MOVE = List.of(TACKLE);

    @ParameterizedTest
    @ValueSource(ints = {1, 49, 51, 75, 99, 101})
    void onlyLevels50And100AreAllowed(int level) {
        assertThatThrownBy(() -> new BuildConfig(level, Nature.HARDY, IVS, NO_EVS, ONE_MOVE, null))
                .isInstanceOf(InvalidBuildException.class)
                .hasMessageContaining("level must be 50 or 100");
    }

    @Test
    void ivsMustBeZeroToThirtyOne() {
        assertThatThrownBy(() -> new BuildConfig(50, Nature.HARDY, new Stats(32, 31, 31, 31, 31, -1), NO_EVS, ONE_MOVE, null))
                .isInstanceOfSatisfying(InvalidBuildException.class, e -> assertThat(e.violations())
                        .containsExactlyInAnyOrder("HP IV must be 0-31, was 32", "SPEED IV must be 0-31, was -1"));
    }

    @Test
    void evsAreCappedAt252PerStat() {
        assertThatThrownBy(() -> new BuildConfig(50, Nature.HARDY, IVS, new Stats(0, 253, 0, 0, 0, 0), ONE_MOVE, null))
                .hasMessageContaining("ATTACK EV must be 0-252, was 253");
    }

    @Test
    void evsAreCappedAt508InTotal() {
        Stats tooMany = new Stats(252, 252, 6, 0, 0, 0);

        assertThatThrownBy(() -> new BuildConfig(50, Nature.HARDY, IVS, tooMany, ONE_MOVE, null))
                .hasMessageContaining("EVs must total at most 508, was 510");
    }

    @Test
    void exactly508EvsIsLegal() {
        Stats max = new Stats(252, 252, 4, 0, 0, 0);

        assertThat(new BuildConfig(50, Nature.HARDY, IVS, max, ONE_MOVE, null).evs().total()).isEqualTo(508);
    }

    @Test
    void needsOneToFourDistinctMoves() {
        List<Move> five = List.of(TACKLE, move("a", Type.NORMAL, DamageClass.PHYSICAL, 1),
                move("b", Type.NORMAL, DamageClass.PHYSICAL, 1), move("c", Type.NORMAL, DamageClass.PHYSICAL, 1),
                move("d", Type.NORMAL, DamageClass.PHYSICAL, 1));

        assertThatThrownBy(() -> new BuildConfig(50, Nature.HARDY, IVS, NO_EVS, List.of(), null))
                .hasMessageContaining("1 to 4 moves");
        assertThatThrownBy(() -> new BuildConfig(50, Nature.HARDY, IVS, NO_EVS, five, null))
                .hasMessageContaining("1 to 4 moves");
        assertThatThrownBy(() -> new BuildConfig(50, Nature.HARDY, IVS, NO_EVS, List.of(TACKLE, TACKLE), null))
                .hasMessageContaining("moves must not repeat");
    }

    @Test
    void reportsEveryViolationAtOnce() {
        assertThatThrownBy(() -> new BuildConfig(42, null, IVS, new Stats(0, 300, 0, 0, 0, 0), List.of(), null))
                .isInstanceOfSatisfying(InvalidBuildException.class, e -> assertThat(e.violations()).hasSize(4));
    }

    @Test
    void factoryRejectsMovesTheSpeciesCannotLearn() {
        Pokemon pikachu = species("pikachu", new BaseStats(35, 55, 40, 50, 50, 90), Set.of("tackle"), Type.ELECTRIC);
        Move surf = move("surf", Type.WATER, DamageClass.SPECIAL, 90);
        Move fly = move("fly", Type.FLYING, DamageClass.PHYSICAL, 90);

        assertThatThrownBy(() -> BattlePokemonFactory.create(pikachu,
                BuildConfig.withDefaults(50, Nature.TIMID, List.of(TACKLE, surf, fly))))
                .isInstanceOf(InvalidBuildException.class)
                .hasMessageContaining("pikachu cannot learn surf, fly");
    }

    @Test
    void defaultsArePerfectIvsAndNoEvs() {
        BuildConfig build = BuildConfig.withDefaults(100, Nature.MODEST, ONE_MOVE);

        assertThat(build.ivs()).isEqualTo(Stats.uniform(31));
        assertThat(build.evs()).isEqualTo(Stats.uniform(0));
        assertThat(build.item()).isNull();
    }
}
