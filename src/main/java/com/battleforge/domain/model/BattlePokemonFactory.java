package com.battleforge.domain.model;

import java.util.List;

/** The one place battle stats are computed from base stats, IVs, EVs, level and nature. */
public final class BattlePokemonFactory {

    // Shedinja's HP is fixed at 1 by game rule, whatever the formula says.
    private static final String SHEDINJA = "shedinja";

    private BattlePokemonFactory() {
    }

    public static BattlePokemon create(Pokemon catalog, BuildConfig build) {
        List<String> unlearnable = build.moves().stream()
                .map(Move::getName)
                .filter(move -> !catalog.canLearn(move))
                .toList();
        if (!unlearnable.isEmpty()) {
            throw new InvalidBuildException(List.of(
                    "%s cannot learn %s".formatted(catalog.getName(), String.join(", ", unlearnable))));
        }

        Stats stats = new Stats(
                SHEDINJA.equals(catalog.getName()) ? 1 : hp(catalog, build),
                other(catalog, build, Stat.ATTACK),
                other(catalog, build, Stat.DEFENSE),
                other(catalog, build, Stat.SPECIAL_ATTACK),
                other(catalog, build, Stat.SPECIAL_DEFENSE),
                other(catalog, build, Stat.SPEED));

        List<BattleMove> moves = build.moves().stream().map(BattleMove::new).toList();
        return new BattlePokemon(catalog.getId(), catalog.getName(), catalog.getTypes(), build.level(), stats,
                moves, build.item());
    }

    /** HP = floor((2*Base + IV + floor(EV/4)) * Level / 100) + Level + 10 */
    private static int hp(Pokemon catalog, BuildConfig build) {
        return core(catalog, build, Stat.HP) + build.level() + 10;
    }

    /** Other = floor((floor((2*Base + IV + floor(EV/4)) * Level / 100) + 5) * Nature) */
    private static int other(Pokemon catalog, BuildConfig build, Stat stat) {
        return (core(catalog, build, stat) + 5) * build.nature().percentFor(stat) / 100;
    }

    private static int core(Pokemon catalog, BuildConfig build, Stat stat) {
        int base = catalog.getBaseStats().get(stat);
        return (2 * base + build.ivs().get(stat) + build.evs().get(stat) / 4) * build.level() / 100;
    }
}
