package com.battleforge.domain.model;

/** A move slot of a Pokemon in battle: the catalog move plus the PP it has left. */
public class BattleMove {

    private final Move move;
    private int remainingPp;

    public BattleMove(Move move) {
        this.move = move;
        this.remainingPp = move.getPp();
    }

    public Move move() {
        return move;
    }

    public int remainingPp() {
        return remainingPp;
    }

    public boolean hasPp() {
        return remainingPp > 0;
    }

    public void consumePp() {
        if (!hasPp()) {
            throw new IllegalStateException(move.getName() + " has no PP left");
        }
        remainingPp--;
    }
}
