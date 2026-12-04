package dev.mosberg.minescape.minescape.rpg;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class RunecraftingCatalog {
    public record Recipe(String id, String inputItemId, String outputItemId, int requiredLevel, int xpReward) {
    }

    private static final List<Recipe> RECIPES = List.of(
            new Recipe("air", "rune_essence", "air_rune", 1, 5));
    private static final Map<String, Recipe> RECIPES_BY_ID = Map.of(RECIPES.getFirst().id(), RECIPES.getFirst());

    private RunecraftingCatalog() {
    }

    public static List<Recipe> recipes() {
        return RECIPES;
    }

    public static Optional<Recipe> find(String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(RECIPES_BY_ID.get(id));
    }
}
