package com.battleforge.dto;

import com.battleforge.domain.model.PokemonIndexEntry;

public record PokemonSummaryResponse(int id, String name, String spriteUrl) {

    public static PokemonSummaryResponse from(PokemonIndexEntry entry) {
        return new PokemonSummaryResponse(entry.getId(), entry.getName(), entry.getSpriteUrl());
    }
}
