package com.battleforge.dto;

import com.battleforge.domain.model.BaseStats;
import com.battleforge.domain.model.Pokemon;
import com.battleforge.domain.model.Type;
import java.util.List;

public record PokemonDetailResponse(
        int id,
        String name,
        List<Type> types,
        BaseStatsResponse baseStats,
        SpritesResponse sprites,
        List<String> learnableMoves) {

    public record BaseStatsResponse(int hp, int attack, int defense, int specialAttack, int specialDefense,
                                    int speed) {
    }

    public record SpritesResponse(String front, String back) {
    }

    public static PokemonDetailResponse from(Pokemon pokemon) {
        BaseStats stats = pokemon.getBaseStats();
        return new PokemonDetailResponse(
                pokemon.getId(),
                pokemon.getName(),
                pokemon.getTypes(),
                new BaseStatsResponse(stats.hp(), stats.attack(), stats.defense(),
                        stats.specialAttack(), stats.specialDefense(), stats.speed()),
                new SpritesResponse(pokemon.getFrontSpriteUrl(), pokemon.getBackSpriteUrl()),
                pokemon.getLearnableMoves());
    }
}
