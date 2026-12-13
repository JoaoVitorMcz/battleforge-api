package com.battleforge.domain.model;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * One Pokemon inside one battle. Unlike the Pokemon catalog entity, everything here changes
 * turn by turn: HP, PP, status and boost stages. Built by BattlePokemonFactory.
 */
public class BattlePokemon {

    private final int speciesId;
    private final String name;
    private final List<Type> types;
    private final int level;
    private final Stats stats;
    private final List<BattleMove> moves;
    private final String item;

    private int currentHp;
    private StatusCondition status = StatusCondition.NONE;
    private final Map<Stat, Integer> stages = new EnumMap<>(Stat.class);

    public BattlePokemon(int speciesId, String name, List<Type> types, int level, Stats stats,
                         List<BattleMove> moves, String item) {
        this.speciesId = speciesId;
        this.name = name;
        this.types = List.copyOf(types);
        this.level = level;
        this.stats = stats;
        this.moves = List.copyOf(moves);
        this.item = item;
        this.currentHp = stats.hp();
    }

    public int speciesId() {
        return speciesId;
    }

    public String name() {
        return name;
    }

    public List<Type> types() {
        return types;
    }

    public boolean hasType(Type type) {
        return types.contains(type);
    }

    public int level() {
        return level;
    }

    /** Computed stats before boosts. */
    public Stats stats() {
        return stats;
    }

    public List<BattleMove> moves() {
        return moves;
    }

    public String item() {
        return item;
    }

    public int maxHp() {
        return stats.hp();
    }

    public int currentHp() {
        return currentHp;
    }

    public boolean isFainted() {
        return currentHp == 0;
    }

    /** Returns the HP actually lost, which is less than amount when the Pokemon faints. */
    public int applyDamage(int amount) {
        requireNonNegative(amount);
        int lost = Math.min(amount, currentHp);
        currentHp -= lost;
        return lost;
    }

    /** Returns the HP actually restored. A fainted Pokemon cannot be healed. */
    public int heal(int amount) {
        requireNonNegative(amount);
        if (isFainted()) {
            return 0;
        }
        int restored = Math.min(amount, maxHp() - currentHp);
        currentHp += restored;
        return restored;
    }

    public StatusCondition status() {
        return status;
    }

    public void setStatus(StatusCondition status) {
        this.status = status;
    }

    public int stage(Stat stat) {
        return stages.getOrDefault(stat, 0);
    }

    /** Clamps to -6..+6 and returns the change actually applied (0 when already at the limit). */
    public int changeStage(Stat stat, int delta) {
        int before = stage(stat);
        int after = Math.clamp(before + delta, StatStages.MIN, StatStages.MAX);
        stages.put(stat, after);
        return after - before;
    }

    /** Boosts are lost when a Pokemon leaves the field. */
    public void clearStages() {
        stages.clear();
    }

    /** Stat value with its current boost stage applied. */
    public int effectiveStat(Stat stat) {
        return StatStages.apply(stats.get(stat), stage(stat));
    }

    private static void requireNonNegative(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Amount must not be negative, was " + amount);
        }
    }
}
