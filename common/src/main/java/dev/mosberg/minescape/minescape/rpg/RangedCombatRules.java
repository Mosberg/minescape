package dev.mosberg.minescape.minescape.rpg;

public final class RangedCombatRules {
    private RangedCombatRules() {}

    public static int arrowStrengthBonus(String arrowItemPath) {
        return switch (arrowItemPath) {
            case "bronze_arrows" -> 7;
            case "iron_arrows" -> 10;
            case "steel_arrows" -> 16;
            case "mithril_arrows" -> 22;
            case "adamant_arrows" -> 31;
            case "rune_arrows" -> 49;
            default -> throw new IllegalArgumentException("Unknown MineScape arrow: " + arrowItemPath);
        };
    }

    public static double arrowBaseDamage(int rangedLevel, String arrowItemPath) {
        if (rangedLevel < 1) {
            throw new IllegalArgumentException("Ranged level must be positive");
        }
        int maxHit = CombatCalculator.baseRangedMaxHit(
            rangedLevel + 8,
            arrowStrengthBonus(arrowItemPath)
        );
        return maxHit / 3.0;
    }

    public static boolean isMineScapeBow(String itemId) {
        return switch (itemId) {
            case "minescape:shortbow", "minescape:oak_shortbow", "minescape:willow_shortbow",
                 "minescape:maple_shortbow", "minescape:yew_shortbow", "minescape:magic_shortbow",
                 "minescape:longbow", "minescape:oak_longbow", "minescape:willow_longbow",
                 "minescape:maple_longbow", "minescape:yew_longbow", "minescape:magic_longbow" -> true;
            default -> false;
        };
    }
}
