package com.battleforge.domain.model;

public enum SideId {
    PLAYER, OPPONENT;

    public SideId opponent() {
        return this == PLAYER ? OPPONENT : PLAYER;
    }
}
