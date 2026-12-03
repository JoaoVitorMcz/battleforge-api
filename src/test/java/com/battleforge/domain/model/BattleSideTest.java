package com.battleforge.domain.model;

import static com.battleforge.domain.DomainFixtures.battler;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class BattleSideTest {

    private final BattlePokemon lead = battler("lead", 50, 100);
    private final BattlePokemon second = battler("second", 50, 100);
    private final BattlePokemon third = battler("third", 50, 100);

    @Test
    void singlesPutsOnePokemonOnTheField() {
        BattleSide side = new BattleSide(SideId.PLAYER, BattleFormat.SINGLE, List.of(lead, second, third));

        assertThat(side.activeSlots()).containsExactly(lead);
        assertThat(side.bench()).containsExactly(second, third);
    }

    @Test
    void doublesPutsTwoPokemonOnTheField() {
        BattleSide side = new BattleSide(SideId.PLAYER, BattleFormat.DOUBLE, List.of(lead, second, third));

        assertThat(side.activeSlots()).containsExactly(lead, second);
        assertThat(side.active(1)).isSameAs(second);
        assertThat(side.bench()).containsExactly(third);
    }

    @Test
    void aOnePokemonTeamInDoublesFillsOnlyOneSlot() {
        BattleSide side = new BattleSide(SideId.OPPONENT, BattleFormat.DOUBLE, List.of(lead));

        assertThat(side.activeSlots()).containsExactly(lead);
        assertThat(side.bench()).isEmpty();
    }

    @Test
    void teamSizeIsOneToSix() {
        assertThatThrownBy(() -> new BattleSide(SideId.PLAYER, BattleFormat.SINGLE, List.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new BattleSide(SideId.PLAYER, BattleFormat.SINGLE, Collections.nCopies(7, lead)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void switchingSwapsFieldAndBenchAndResetsTheOutgoingBoosts() {
        BattleSide side = new BattleSide(SideId.PLAYER, BattleFormat.SINGLE, List.of(lead, second, third));
        lead.changeStage(Stat.ATTACK, 2);

        BattlePokemon outgoing = side.switchIn(0, 1);

        assertThat(outgoing).isSameAs(lead);
        assertThat(side.active(0)).isSameAs(third);
        assertThat(side.bench()).containsExactly(second, lead);
        assertThat(lead.stage(Stat.ATTACK)).isZero();
    }

    @Test
    void aFaintedPokemonCannotSwitchIn() {
        BattleSide side = new BattleSide(SideId.PLAYER, BattleFormat.SINGLE, List.of(lead, second));
        second.applyDamage(second.maxHp());

        assertThatThrownBy(() -> side.switchIn(0, 0)).hasMessageContaining("fainted");
        assertThat(side.hasUsableBench()).isFalse();
    }

    @Test
    void invalidSlotsAreRejected() {
        BattleSide side = new BattleSide(SideId.PLAYER, BattleFormat.SINGLE, List.of(lead, second));

        assertThatThrownBy(() -> side.active(1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> side.switchIn(0, 5)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void theSideLosesWhenEveryPokemonHasFainted() {
        BattleSide side = new BattleSide(SideId.OPPONENT, BattleFormat.SINGLE, List.of(lead, second));

        lead.applyDamage(lead.maxHp());
        assertThat(side.hasUsablePokemon()).isTrue();

        second.applyDamage(second.maxHp());
        assertThat(side.hasUsablePokemon()).isFalse();
    }

    @Test
    void positionsNameASideAndASlot() {
        assertThat(new BattlePosition(SideId.PLAYER, 1).side().opponent()).isEqualTo(SideId.OPPONENT);
        assertThatThrownBy(() -> new BattlePosition(SideId.PLAYER, -1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new BattlePosition(null, 0)).isInstanceOf(IllegalArgumentException.class);
    }
}
