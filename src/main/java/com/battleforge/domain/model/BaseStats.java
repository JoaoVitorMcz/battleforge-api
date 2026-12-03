package com.battleforge.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** Species base stats, the input to the stat formula in BattlePokemonFactory. */
@Embeddable
public record BaseStats(
        @Column(name = "base_hp") int hp,
        @Column(name = "base_attack") int attack,
        @Column(name = "base_defense") int defense,
        @Column(name = "base_special_attack") int specialAttack,
        @Column(name = "base_special_defense") int specialDefense,
        @Column(name = "base_speed") int speed) {

    public int get(Stat stat) {
        return new Stats(hp, attack, defense, specialAttack, specialDefense, speed).get(stat);
    }
}
