package com.battleforge.domain.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * How the player built one team member. Validated on construction, so an instance is always a
 * legal build; whether the species can learn the moves is checked by BattlePokemonFactory,
 * which knows the species.
 */
public record BuildConfig(int level, Nature nature, Stats ivs, Stats evs, List<Move> moves, String item) {

    public static final Set<Integer> LEVELS = Set.of(50, 100);
    public static final int MAX_IV = 31;
    public static final int MAX_EV_PER_STAT = 252;
    public static final int MAX_EV_TOTAL = 508;
    public static final int MAX_MOVES = 4;

    public BuildConfig {
        List<String> violations = new ArrayList<>();
        if (!LEVELS.contains(level)) {
            violations.add("level must be 50 or 100, was " + level);
        }
        if (nature == null) {
            violations.add("nature is required");
        }
        if (ivs == null || evs == null) {
            violations.add("ivs and evs are required");
        } else {
            for (Stat stat : Stat.PERMANENT) {
                if (ivs.get(stat) < 0 || ivs.get(stat) > MAX_IV) {
                    violations.add("%s IV must be 0-%d, was %d".formatted(stat, MAX_IV, ivs.get(stat)));
                }
                if (evs.get(stat) < 0 || evs.get(stat) > MAX_EV_PER_STAT) {
                    violations.add("%s EV must be 0-%d, was %d".formatted(stat, MAX_EV_PER_STAT, evs.get(stat)));
                }
            }
            if (evs.total() > MAX_EV_TOTAL) {
                violations.add("EVs must total at most %d, was %d".formatted(MAX_EV_TOTAL, evs.total()));
            }
        }
        if (moves == null || moves.isEmpty() || moves.size() > MAX_MOVES) {
            violations.add("a Pokemon needs 1 to %d moves".formatted(MAX_MOVES));
        } else if (moves.stream().map(Move::getName).distinct().count() < moves.size()) {
            violations.add("moves must not repeat");
        }
        if (!violations.isEmpty()) {
            throw new InvalidBuildException(violations);
        }
        moves = List.copyOf(moves);
    }

    /** Perfect IVs, no EVs, no item: the starting point the team builder offers. */
    public static BuildConfig withDefaults(int level, Nature nature, List<Move> moves) {
        return new BuildConfig(level, nature, Stats.uniform(MAX_IV), Stats.uniform(0), moves, null);
    }
}
