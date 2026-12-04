package dev.mosberg.minescape.minescape.rpg;

import java.util.OptionalInt;

public final class FarmingPatchRules {
    public static final int MAX_AGE = 7;
    public static final int HARVEST_XP = 25;

    public static OptionalInt plant(int age) {
        return age == 0 ? OptionalInt.of(1) : OptionalInt.empty();
    }

    public static int grow(int age) {
        return age > 0 && age < MAX_AGE ? age + 1 : age;
    }

    public static boolean canHarvest(int age) {
        return age >= MAX_AGE;
    }

    private FarmingPatchRules() {
    }
}
