package com.battleforge.domain.model;

/**
 * A spot on the field: which side, which active slot. Move targets are positions rather than
 * Pokemon, so a target stays meaningful when the Pokemon in that slot is switched out.
 */
public record BattlePosition(SideId side, int slot) {

    public BattlePosition {
        if (side == null) {
            throw new IllegalArgumentException("side is required");
        }
        if (slot < 0) {
            throw new IllegalArgumentException("slot must not be negative, was " + slot);
        }
    }
}
