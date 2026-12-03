package com.battleforge.domain.model;

/** Boost stages for Attack through Speed: +1 is 3/2, +2 is 4/2, -1 is 2/3, -2 is 2/4, and so on. */
public final class StatStages {

    public static final int MIN = -6;
    public static final int MAX = 6;

    private StatStages() {
    }

    public static int apply(int value, int stage) {
        if (stage < MIN || stage > MAX) {
            throw new IllegalArgumentException("Stage must be between %d and %d, was %d".formatted(MIN, MAX, stage));
        }
        return stage >= 0 ? value * (2 + stage) / 2 : value * 2 / (2 - stage);
    }
}
