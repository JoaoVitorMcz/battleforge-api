package com.battleforge.dto;

import com.battleforge.domain.model.DamageClass;
import com.battleforge.domain.model.Move;
import com.battleforge.domain.model.StatChange;
import com.battleforge.domain.model.Type;
import java.util.List;

public record MoveResponse(
        int id,
        String name,
        Type type,
        DamageClass damageClass,
        Integer power,
        Integer accuracy,
        int pp,
        int priority,
        String target,
        String category,
        String ailment,
        int ailmentChance,
        int critRate,
        int statChance,
        List<StatChange> statChanges) {

    public static MoveResponse from(Move move) {
        return new MoveResponse(move.getId(), move.getName(), move.getType(), move.getDamageClass(),
                move.getPower(), move.getAccuracy(), move.getPp(), move.getPriority(), move.getTarget(),
                move.getCategory(), move.getAilment(), move.getAilmentChance(), move.getCritRate(),
                move.getStatChance(), move.getStatChanges());
    }
}
