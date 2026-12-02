package com.battleforge.integration.pokeapi;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * PokeAPI payload shapes, trimmed to the fields we use. They never leave this package:
 * PokeApiMapper turns them into domain objects.
 */
final class PokeApiDtos {

    private PokeApiDtos() {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record NamedResource(String name, String url) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ResourceList(int count, List<NamedResource> results) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record PokemonDto(int id, String name, List<TypeSlot> types, List<StatSlot> stats,
                      Sprites sprites, List<MoveSlot> moves) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record TypeSlot(int slot, NamedResource type) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record StatSlot(@JsonProperty("base_stat") int baseStat, NamedResource stat) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record MoveSlot(NamedResource move) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Sprites(@JsonProperty("front_default") String frontDefault,
                   @JsonProperty("back_default") String backDefault,
                   OtherSprites other) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record OtherSprites(Sprites showdown) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record MoveDto(int id, String name, Integer accuracy, Integer power, int pp, int priority,
                   NamedResource type,
                   @JsonProperty("damage_class") NamedResource damageClass,
                   NamedResource target,
                   @JsonProperty("stat_changes") List<StatChangeDto> statChanges,
                   MoveMeta meta) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record StatChangeDto(int change, NamedResource stat) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record MoveMeta(NamedResource ailment, NamedResource category,
                    @JsonProperty("ailment_chance") int ailmentChance,
                    @JsonProperty("crit_rate") int critRate,
                    @JsonProperty("stat_chance") int statChance) {
    }
}
