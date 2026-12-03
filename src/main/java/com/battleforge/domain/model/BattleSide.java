package com.battleforge.domain.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

/**
 * One trainer's half of the field. Active slots are a list sized by the format (1 in singles,
 * 2 in doubles) so no caller ever assumes a single Pokemon per side.
 */
public class BattleSide {

    public static final int MAX_TEAM_SIZE = 6;

    private final SideId id;
    private final List<BattlePokemon> activeSlots;
    private final List<BattlePokemon> bench;

    /** The first Pokemon of the team, in order, start on the field. */
    public BattleSide(SideId id, BattleFormat format, List<BattlePokemon> team) {
        if (team.isEmpty() || team.size() > MAX_TEAM_SIZE) {
            throw new IllegalArgumentException("A team has 1 to %d Pokemon, was %d".formatted(MAX_TEAM_SIZE, team.size()));
        }
        int onField = Math.min(format.activeSlots(), team.size());
        this.id = id;
        this.activeSlots = new ArrayList<>(team.subList(0, onField));
        this.bench = new ArrayList<>(team.subList(onField, team.size()));
    }

    public SideId id() {
        return id;
    }

    public List<BattlePokemon> activeSlots() {
        return Collections.unmodifiableList(activeSlots);
    }

    public List<BattlePokemon> bench() {
        return Collections.unmodifiableList(bench);
    }

    public BattlePokemon active(int slot) {
        if (slot < 0 || slot >= activeSlots.size()) {
            throw new IllegalArgumentException("No active slot %d on %s".formatted(slot, id));
        }
        return activeSlots.get(slot);
    }

    /**
     * Puts a benched Pokemon into an active slot and the outgoing one on the bench, in the
     * replaced Pokemon's bench position. Returns the outgoing Pokemon.
     */
    public BattlePokemon switchIn(int slot, int benchIndex) {
        BattlePokemon outgoing = active(slot);
        if (benchIndex < 0 || benchIndex >= bench.size()) {
            throw new IllegalArgumentException("No bench Pokemon at %d on %s".formatted(benchIndex, id));
        }
        BattlePokemon incoming = bench.get(benchIndex);
        if (incoming.isFainted()) {
            throw new IllegalArgumentException(incoming.name() + " has fainted and cannot switch in");
        }
        outgoing.clearStages();
        activeSlots.set(slot, incoming);
        bench.set(benchIndex, outgoing);
        return outgoing;
    }

    /** False once every Pokemon on this side has fainted: the side has lost. */
    public boolean hasUsablePokemon() {
        return Stream.concat(activeSlots.stream(), bench.stream()).anyMatch(pokemon -> !pokemon.isFainted());
    }

    public boolean hasUsableBench() {
        return bench.stream().anyMatch(pokemon -> !pokemon.isFainted());
    }
}
