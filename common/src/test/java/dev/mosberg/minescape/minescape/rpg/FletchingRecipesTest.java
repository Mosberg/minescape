package dev.mosberg.minescape.minescape.rpg;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import org.junit.jupiter.api.Test;

class FletchingRecipesTest {
    @Test
    void catalogHasUniqueOutputsAndCoversBothCategories() {
        assertEquals(18, FletchingRecipes.all().size());
        assertEquals(12, FletchingRecipes.bows().size());
        assertEquals(6, FletchingRecipes.arrows().size());
        assertEquals(
            FletchingRecipes.all().size(),
            new HashSet<>(FletchingRecipes.all().stream().map(FletchingRecipes.Recipe::outputId).toList()).size()
        );
    }

    @Test
    void recipeLookupAndRequirementsMatchCraftingBatches() {
        FletchingRecipes.Recipe bow = FletchingRecipes.find("shortbow").orElseThrow();
        assertEquals(FletchingRecipes.Category.BOWS, bow.category());
        assertEquals("logs + bow_string", bow.requirementSummary());
        assertEquals(1, bow.outputCount());
        assertEquals(8, bow.xpReward());

        FletchingRecipes.Recipe arrows = FletchingRecipes.find("bronze_arrows").orElseThrow();
        assertEquals(FletchingRecipes.Category.ARROWS, arrows.category());
        assertEquals("15 arrow_shafts + 15 feathers", arrows.requirementSummary());
        assertEquals(15, arrows.outputCount());
        assertEquals(60, arrows.xpReward());
        assertFalse(FletchingRecipes.find("not_a_fletching_item").isPresent());
    }
}
