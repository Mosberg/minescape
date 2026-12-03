package dev.mosberg.minescape.minescape.rpg;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class FletchingRecipes {
    public enum Category {
        BOWS,
        ARROWS
    }

    public record Recipe(
        String outputId,
        String displayName,
        Category category,
        int requiredLevel,
        String firstInputId,
        int firstInputCount,
        String secondInputId,
        int secondInputCount,
        int outputCount,
        int xpReward
    ) {
        public Recipe {
            Objects.requireNonNull(outputId);
            Objects.requireNonNull(displayName);
            Objects.requireNonNull(category);
            Objects.requireNonNull(firstInputId);
            Objects.requireNonNull(secondInputId);
            if (requiredLevel < 1 || firstInputCount < 1 || secondInputCount < 1 || outputCount < 1 || xpReward < 1) {
                throw new IllegalArgumentException("Fletching recipe quantities and requirements must be positive");
            }
        }

        public String requirementSummary() {
            return formatInput(firstInputId, firstInputCount) + " + "
                + formatInput(secondInputId, secondInputCount);
        }

        private static String formatInput(String inputId, int count) {
            return (count == 1 ? "" : count + " ") + inputId;
        }
    }

    private static final List<Recipe> BOWS = List.of(
        bow("shortbow", "Shortbow", 1, "logs"),
        bow("oak_shortbow", "Oak Shortbow", 5, "oak_logs"),
        bow("willow_shortbow", "Willow Shortbow", 10, "willow_logs"),
        bow("maple_shortbow", "Maple Shortbow", 20, "maple_logs"),
        bow("yew_shortbow", "Yew Shortbow", 30, "yew_logs"),
        bow("magic_shortbow", "Magic Shortbow", 50, "magic_logs"),
        bow("longbow", "Longbow", 1, "logs"),
        bow("oak_longbow", "Oak Longbow", 10, "oak_logs"),
        bow("willow_longbow", "Willow Longbow", 15, "willow_logs"),
        bow("maple_longbow", "Maple Longbow", 25, "maple_logs"),
        bow("yew_longbow", "Yew Longbow", 35, "yew_logs"),
        bow("magic_longbow", "Magic Longbow", 55, "magic_logs")
    );

    private static final List<Recipe> ARROWS = List.of(
        arrows("bronze_arrows", "Bronze Arrows (x15)", 1),
        arrows("iron_arrows", "Iron Arrows (x15)", 15),
        arrows("steel_arrows", "Steel Arrows (x15)", 30),
        arrows("mithril_arrows", "Mithril Arrows (x15)", 45),
        arrows("adamant_arrows", "Adamant Arrows (x15)", 60),
        arrows("rune_arrows", "Rune Arrows (x15)", 75)
    );

    private static final List<Recipe> ALL = List.of(
        java.util.stream.Stream.concat(BOWS.stream(), ARROWS.stream()).toArray(Recipe[]::new)
    );
    private static final Map<String, Recipe> BY_OUTPUT_ID = ALL.stream().collect(
        Collectors.toUnmodifiableMap(Recipe::outputId, Function.identity()));

    private FletchingRecipes() {}

    public static List<Recipe> bows() {
        return BOWS;
    }

    public static List<Recipe> arrows() {
        return ARROWS;
    }

    public static List<Recipe> all() {
        return ALL;
    }

    public static Optional<Recipe> find(String outputId) {
        return Optional.ofNullable(BY_OUTPUT_ID.get(outputId));
    }

    private static Recipe bow(String outputId, String displayName, int requiredLevel, String logId) {
        return new Recipe(
            outputId, displayName, Category.BOWS, requiredLevel,
            logId, 1, "bow_string", 1, 1, 8
        );
    }

    private static Recipe arrows(String outputId, String displayName, int requiredLevel) {
        return new Recipe(
            outputId, displayName, Category.ARROWS, requiredLevel,
            "arrow_shafts", 15, "feathers", 15, 15, 60
        );
    }
}
