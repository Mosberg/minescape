package dev.mosberg.minescape.minescape.rpg;

public final class SkillActivityXp {
    private SkillActivityXp() {}

    public static int fishingXp(String itemPath, boolean isFish, int count) {
        if (count <= 0) {
            return 0;
        }

        boolean knownFish = isFish || switch (itemPath) {
            case "cod", "salmon", "tropical_fish", "pufferfish",
                "raw_shrimp", "raw_lobster", "raw_shark" -> true;
            default -> false;
        };
        if (!knownFish) {
            return 0;
        }

        int xpPerItem = switch (itemPath) {
            case "raw_shrimp" -> 20;
            case "raw_lobster" -> 30;
            case "raw_shark" -> 50;
            default -> 10;
        };
        return xpPerItem * count;
    }

    public static int cookingXp(String itemPath, boolean isFood, int count) {
        if (!isFood || count <= 0) {
            return 0;
        }

        int xpPerItem = switch (itemPath) {
            case "cooked_shrimp" -> 20;
            case "cooked_lobster" -> 30;
            case "cooked_shark" -> 50;
            default -> 10;
        };
        return xpPerItem * count;
    }
}
