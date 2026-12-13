package com.battleforge.domain.model;

import static com.battleforge.domain.DomainFixtures.battler;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BattlePokemonTest {

    @Test
    void damageNeverTakesHpBelowZeroAndReportsWhatWasLost() {
        BattlePokemon pokemon = battler("target", 50, 100);

        assertThat(pokemon.applyDamage(30)).isEqualTo(30);
        assertThat(pokemon.applyDamage(500)).isEqualTo(70);
        assertThat(pokemon.currentHp()).isZero();
        assertThat(pokemon.isFainted()).isTrue();
    }

    @Test
    void healingStopsAtMaxHpAndNeverRevives() {
        BattlePokemon pokemon = battler("target", 50, 100);
        pokemon.applyDamage(10);

        assertThat(pokemon.heal(50)).isEqualTo(10);
        assertThat(pokemon.currentHp()).isEqualTo(100);

        pokemon.applyDamage(100);
        assertThat(pokemon.heal(50)).isZero();
        assertThat(pokemon.isFainted()).isTrue();
    }

    @Test
    void negativeAmountsAreRejected() {
        BattlePokemon pokemon = battler("target", 50, 100);

        assertThatThrownBy(() -> pokemon.applyDamage(-1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> pokemon.heal(-1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void stagesClampAtSixAndReportTheAppliedChange() {
        BattlePokemon pokemon = battler("booster", 50, 100);

        assertThat(pokemon.changeStage(Stat.ATTACK, 2)).isEqualTo(2);
        assertThat(pokemon.changeStage(Stat.ATTACK, 6)).isEqualTo(4);
        assertThat(pokemon.changeStage(Stat.ATTACK, 1)).isZero();
        assertThat(pokemon.stage(Stat.ATTACK)).isEqualTo(6);

        assertThat(pokemon.changeStage(Stat.SPEED, -8)).isEqualTo(-6);
        pokemon.clearStages();
        assertThat(pokemon.stage(Stat.ATTACK)).isZero();
    }

    @ParameterizedTest(name = "stage {0}: 100 -> {1}")
    @CsvSource({"0,100", "1,150", "2,200", "6,400", "-1,66", "-2,50", "-6,25"})
    void effectiveStatAppliesTheStageMultiplier(int stage, int expected) {
        BattlePokemon pokemon = battler("booster", 50, 100);
        pokemon.changeStage(Stat.SPEED, stage);

        assertThat(pokemon.effectiveStat(Stat.SPEED)).isEqualTo(expected);
    }

    @Test
    void stageOutsideRangeIsRejected() {
        assertThatThrownBy(() -> StatStages.apply(100, 7)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void movesSpendPpUntilEmpty() {
        BattleMove slot = battler("user", 50, 100).moves().getFirst();

        for (int i = 0; i < 10; i++) {
            slot.consumePp();
        }
        assertThat(slot.hasPp()).isFalse();
        assertThatThrownBy(slot::consumePp).isInstanceOf(IllegalStateException.class);
    }
}
