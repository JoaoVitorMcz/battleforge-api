package com.battleforge.domain.model;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Catalog species as cached from PokeAPI. Immutable once stored; in-battle state
 * (current HP, boosts, PP) belongs to BattlePokemon, never here.
 */
@Entity
@Table(name = "pokemon")
public class Pokemon {

    @Id
    private Integer id;

    private String name;

    @Enumerated(EnumType.STRING)
    private Type primaryType;

    @Enumerated(EnumType.STRING)
    private Type secondaryType;

    @Embedded
    private BaseStats baseStats;

    private String frontSpriteUrl;

    private String backSpriteUrl;

    // Move names rather than foreign keys: move details are fetched lazily, one request each.
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "pokemon_moves", joinColumns = @JoinColumn(name = "pokemon_id"))
    @Column(name = "move_name")
    private Set<String> learnableMoves = new TreeSet<>();

    protected Pokemon() {
    }

    public Pokemon(Integer id, String name, Type primaryType, Type secondaryType, BaseStats baseStats,
                   String frontSpriteUrl, String backSpriteUrl, Set<String> learnableMoves) {
        this.id = id;
        this.name = name;
        this.primaryType = primaryType;
        this.secondaryType = secondaryType;
        this.baseStats = baseStats;
        this.frontSpriteUrl = frontSpriteUrl;
        this.backSpriteUrl = backSpriteUrl;
        this.learnableMoves = new TreeSet<>(learnableMoves);
    }

    public Integer getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public List<Type> getTypes() {
        return secondaryType == null ? List.of(primaryType) : List.of(primaryType, secondaryType);
    }

    public BaseStats getBaseStats() {
        return baseStats;
    }

    public String getFrontSpriteUrl() {
        return frontSpriteUrl;
    }

    public String getBackSpriteUrl() {
        return backSpriteUrl;
    }

    /** Sorted, so API responses list moves alphabetically. */
    public List<String> getLearnableMoves() {
        return List.copyOf(new TreeSet<>(learnableMoves));
    }

    public boolean canLearn(String moveName) {
        return learnableMoves.contains(moveName);
    }
}
