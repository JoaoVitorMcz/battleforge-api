package com.battleforge.domain.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * One name in the species list. Searching needs every name up front, while full details are
 * fetched per species on demand, so the two live in separate tables.
 */
@Entity
@Table(name = "pokemon_index")
public class PokemonIndexEntry {

    @Id
    private Integer id;

    private String name;

    private String spriteUrl;

    protected PokemonIndexEntry() {
    }

    public PokemonIndexEntry(Integer id, String name, String spriteUrl) {
        this.id = id;
        this.name = name;
        this.spriteUrl = spriteUrl;
    }

    public Integer getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getSpriteUrl() {
        return spriteUrl;
    }
}
