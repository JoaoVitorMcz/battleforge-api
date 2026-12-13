package com.battleforge.domain.model;

/** Six values, one per permanent stat. Used for IVs, EVs and computed battle stats alike. */
public record Stats(int hp, int attack, int defense, int specialAttack, int specialDefense, int speed) {

    public static Stats uniform(int value) {
        return new Stats(value, value, value, value, value, value);
    }

    public int get(Stat stat) {
        return switch (stat) {
            case HP -> hp;
            case ATTACK -> attack;
            case DEFENSE -> defense;
            case SPECIAL_ATTACK -> specialAttack;
            case SPECIAL_DEFENSE -> specialDefense;
            case SPEED -> speed;
            case ACCURACY, EVASION -> throw new IllegalArgumentException(stat + " is a battle stage, not a stat value");
        };
    }

    public int total() {
        return hp + attack + defense + specialAttack + specialDefense + speed;
    }
}
