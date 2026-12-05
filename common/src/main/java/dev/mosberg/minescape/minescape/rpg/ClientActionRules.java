package dev.mosberg.minescape.minescape.rpg;

public final class ClientActionRules {
    public static final int MAX_ACTION_LENGTH = 32;
    public static final int MAX_ARGUMENT_LENGTH = 128;

    private ClientActionRules() {}

    public static boolean isValid(String action, String argument) {
        if (action == null || argument == null) {
            return false;
        }
        if (action.isBlank() || argument.isBlank()
            || action.length() > MAX_ACTION_LENGTH
            || argument.length() > MAX_ARGUMENT_LENGTH) {
            return false;
        }

        return switch (action) {
            case "prayer" -> PrayerType.byId(argument) != null;
            case "spell" -> SpellType.byId(argument) != null;
            case "buy" -> MineScapeEconomy.getOffer(argument) != null;
            case "fletch_bow" -> FletchingRecipes.find(argument)
                .filter(recipe -> recipe.category() == FletchingRecipes.Category.BOWS)
                .isPresent();
            case "fletch_arrows" -> FletchingRecipes.find(argument)
                .filter(recipe -> recipe.category() == FletchingRecipes.Category.ARROWS)
                .isPresent();
            default -> false;
        };
    }
}
