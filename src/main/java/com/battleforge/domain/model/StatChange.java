package com.battleforge.domain.model;

/** A stage change a move applies, e.g. Swords Dance is (ATTACK, +2). */
public record StatChange(Stat stat, int change) {
}
