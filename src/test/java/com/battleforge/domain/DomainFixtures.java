package com.battleforge.domain;

import com.battleforge.domain.model.BaseStats;
import com.battleforge.domain.model.BattleMove;
import com.battleforge.domain.model.BattlePokemon;
import com.battleforge.domain.model.DamageClass;
import com.battleforge.domain.model.Move;
import com.battleforge.domain.model.Pokemon;
import com.battleforge.domain.model.Stats;
import com.battleforge.domain.model.Type;
import java.util.List;
import java.util.Set;

/** Hand-built domain objects for tests. Numbers are chosen so damage can be worked out on paper. */
public final class DomainFixtures {

    private DomainFixtures() {
    }

    public static Move move(String name, Type type, DamageClass damageClass, Integer power) {
        return move(name, type, damageClass, power, 0);
    }

    public static Move move(String name, Type type, DamageClass damageClass, Integer power, int critRate) {
        return new Move(1, name, type, damageClass, power, 100, 10, 0, "selected-pokemon", "damage",
                null, 0, critRate, 0, List.of());
    }

    /** A battler whose every stat (HP included) equals statValue. */
    public static BattlePokemon battler(String name, int level, int statValue, Type... types) {
        return new BattlePokemon(1, name, List.of(types), level, Stats.uniform(statValue),
                List.of(new BattleMove(move("tackle", Type.NORMAL, DamageClass.PHYSICAL, 40))), null);
    }

    public static Pokemon species(String name, BaseStats baseStats, Set<String> learnableMoves, Type... types) {
        return new Pokemon(1, name, types[0], types.length > 1 ? types[1] : null, baseStats,
                null, null, learnableMoves);
    }
}
