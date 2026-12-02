package com.battleforge.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Catalog move as cached from PokeAPI. Carries the effect metadata (ailment, stat changes,
 * category) that the battle engine maps to a MoveEffectStrategy.
 */
@Entity
@Table(name = "moves")
public class Move {

    @Id
    private Integer id;

    private String name;

    @Enumerated(EnumType.STRING)
    private Type type;

    @Enumerated(EnumType.STRING)
    private DamageClass damageClass;

    /** Null for moves without a fixed base power (status moves, OHKOs, variable power). */
    private Integer power;

    /** Null for moves that never miss. */
    private Integer accuracy;

    private int pp;

    private int priority;

    /** PokeAPI target slug, e.g. "selected-pokemon", "user", "all-opponents". */
    private String target;

    /** PokeAPI move category, e.g. "damage", "damage-ailment", "net-good-stats". */
    private String category;

    /** Null when the move inflicts no ailment. */
    private String ailment;

    private int ailmentChance;

    private int critRate;

    /** Chance of the stat changes applying; 0 means they always apply. */
    private int statChance;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<StatChange> statChanges;

    protected Move() {
    }

    public Move(Integer id, String name, Type type, DamageClass damageClass, Integer power, Integer accuracy,
                int pp, int priority, String target, String category, String ailment, int ailmentChance,
                int critRate, int statChance, List<StatChange> statChanges) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.damageClass = damageClass;
        this.power = power;
        this.accuracy = accuracy;
        this.pp = pp;
        this.priority = priority;
        this.target = target;
        this.category = category;
        this.ailment = ailment;
        this.ailmentChance = ailmentChance;
        this.critRate = critRate;
        this.statChance = statChance;
        this.statChanges = List.copyOf(statChanges);
    }

    public Integer getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Type getType() {
        return type;
    }

    public DamageClass getDamageClass() {
        return damageClass;
    }

    public Integer getPower() {
        return power;
    }

    public Integer getAccuracy() {
        return accuracy;
    }

    public int getPp() {
        return pp;
    }

    public int getPriority() {
        return priority;
    }

    public String getTarget() {
        return target;
    }

    public String getCategory() {
        return category;
    }

    public String getAilment() {
        return ailment;
    }

    public int getAilmentChance() {
        return ailmentChance;
    }

    public int getCritRate() {
        return critRate;
    }

    public int getStatChance() {
        return statChance;
    }

    public List<StatChange> getStatChanges() {
        return List.copyOf(statChanges);
    }
}
