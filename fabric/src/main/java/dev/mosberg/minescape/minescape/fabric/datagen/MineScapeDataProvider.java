package dev.mosberg.minescape.minescape.fabric.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.mosberg.minescape.minescape.Constants;
import dev.mosberg.minescape.minescape.content.ModContent;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

public final class MineScapeDataProvider implements DataProvider {
    private static final Set<String> HANDHELD_ITEMS = Set.of(
        "bronze_scimitar", "iron_scimitar", "steel_scimitar", "mithril_scimitar",
        "adamant_scimitar", "rune_scimitar", "dragon_scimitar", "abyssal_whip",
        "bronze_pickaxe", "rune_pickaxe", "dragon_pickaxe", "staff_of_fire"
    );

    private static final Set<String> BOW_ITEMS = Set.of(
        "shortbow", "oak_shortbow", "willow_shortbow", "maple_shortbow", "yew_shortbow",
        "magic_shortbow", "longbow", "oak_longbow", "willow_longbow", "maple_longbow",
        "yew_longbow", "magic_longbow"
    );

    private static final Map<String, String> VANILLA_ITEM_MODELS = Map.ofEntries(
        Map.entry("logs", "minecraft:block/oak_log"),
        Map.entry("oak_logs", "minecraft:block/oak_log"),
        Map.entry("willow_logs", "minecraft:block/birch_log"),
        Map.entry("maple_logs", "minecraft:block/oak_log"),
        Map.entry("yew_logs", "minecraft:block/dark_oak_log"),
        Map.entry("magic_logs", "minecraft:block/warped_stem"),
        Map.entry("arrow_shafts", "minecraft:item/stick"),
        Map.entry("feathers", "minecraft:item/feather"),
        Map.entry("rune_essence", "minecraft:item/amethyst_shard"),
        Map.entry("guam_seed", "minecraft:item/wheat_seeds"),
        Map.entry("guam_leaf", "minecraft:item/wheat"),
        Map.entry("bronze_arrows", "minecraft:item/arrow"),
        Map.entry("iron_arrows", "minecraft:item/arrow"),
        Map.entry("steel_arrows", "minecraft:item/arrow"),
        Map.entry("mithril_arrows", "minecraft:item/arrow"),
        Map.entry("adamant_arrows", "minecraft:item/arrow"),
        Map.entry("rune_arrows", "minecraft:item/arrow"),
        Map.entry("bow_string", "minecraft:item/string")
    );

    private static final Map<String, String> ORE_DROPS = Map.of(
        "copper_ore_vein", "minescape:copper_ore",
        "tin_ore_vein", "minescape:tin_ore",
        "mithril_ore_vein", "minescape:mithril_ore",
        "adamantite_ore_vein", "minescape:adamantite_ore",
        "runite_ore_vein", "minescape:runite_ore"
    );
    private static final Map<String, String> VANILLA_BLOCK_MODELS = Map.of(
        "agility_rope", "minecraft:block/scaffolding",
        "agility_balance", "minecraft:block/stripped_oak_log",
        "agility_wall", "minecraft:block/mossy_stone_bricks"
    );

    private final FabricPackOutput output;

    public MineScapeDataProvider(FabricPackOutput output) {
        this.output = output;
    }

    @Override
    public @NonNull CompletableFuture<?> run(@NonNull CachedOutput cache) {
        List<CompletableFuture<?>> futures = new ArrayList<>();

        PackOutput.PathProvider langProvider =
            output.createPathProvider(PackOutput.Target.RESOURCE_PACK, "lang");
        PackOutput.PathProvider blockModelProvider =
            output.createPathProvider(PackOutput.Target.RESOURCE_PACK, "models/block");
        PackOutput.PathProvider blockStateProvider =
            output.createPathProvider(PackOutput.Target.RESOURCE_PACK, "blockstates");
        PackOutput.PathProvider itemModelProvider =
            output.createPathProvider(PackOutput.Target.RESOURCE_PACK, "models/item");
        PackOutput.PathProvider itemDefProvider =
            output.createPathProvider(PackOutput.Target.RESOURCE_PACK, "items");
        PackOutput.PathProvider lootProvider =
            output.createPathProvider(PackOutput.Target.DATA_PACK, "loot_table/blocks");
        PackOutput.PathProvider recipeProvider =
            output.createPathProvider(PackOutput.Target.DATA_PACK, "recipe");

        JsonObject lang = new JsonObject();
        lang.addProperty("itemGroup.minescape", "MineScape");
        lang.addProperty("key.minescape.skills", "Open MineScape Journal");
        lang.addProperty("key.minescape.assets", "Open MineScape Sprite Library");

        for (String blockId : ModContent.ALL_BLOCK_IDS) {
            lang.addProperty("block.minescape." + blockId, toTitleCase(blockId));
            lang.addProperty("item.minescape." + blockId, toTitleCase(blockId));

            JsonObject blockModel = new JsonObject();
            if ("fletching_table".equals(blockId)) {
                blockModel.addProperty("parent", "minecraft:block/crafting_table");
            } else if ("runecrafting_altar".equals(blockId)) {
                blockModel.addProperty("parent", "minecraft:block/cube_all");
                JsonObject textures = new JsonObject();
                textures.addProperty("all", "minecraft:block/chiseled_stone_bricks");
                blockModel.add("textures", textures);
            } else if ("farming_patch".equals(blockId)) {
                blockModel.addProperty("parent", "minecraft:block/crop");
                JsonObject textures = new JsonObject();
                textures.addProperty("crop", "minecraft:block/wheat_stage7");
                blockModel.add("textures", textures);
            } else if (VANILLA_BLOCK_MODELS.containsKey(blockId)) {
                blockModel.addProperty("parent", VANILLA_BLOCK_MODELS.get(blockId));
            } else {
                blockModel.addProperty("parent", "minecraft:block/cube_all");
                JsonObject textures = new JsonObject();
                textures.addProperty("all", "minescape:block/" + blockId);
                blockModel.add("textures", textures);
            }
            futures.add(DataProvider.saveStable(cache, blockModel, blockModelProvider.json(id(blockId))));

            JsonObject variants = new JsonObject();
            if ("farming_patch".equals(blockId)) {
                for (int age = 0; age <= 7; age++) {
                    JsonObject variant = new JsonObject();
                    variant.addProperty(
                        "model",
                        age == 0 ? "minecraft:block/farmland" : "minescape:block/farming_patch");
                    variants.add("age=" + age, variant);
                }
            } else {
                JsonObject variant = new JsonObject();
                variant.addProperty("model", "minescape:block/" + blockId);
                variants.add("", variant);
            }
            JsonObject state = new JsonObject();
            state.add("variants", variants);
            futures.add(DataProvider.saveStable(cache, state, blockStateProvider.json(id(blockId))));

            futures.add(DataProvider.saveStable(cache, itemDefinition("minescape:block/" + blockId),
                itemDefProvider.json(id(blockId))));

            String dropId = ORE_DROPS.getOrDefault(blockId, "minescape:" + blockId);
            futures.add(DataProvider.saveStable(cache, simpleDropLoot(dropId), lootProvider.json(id(blockId))));
        }

        for (String itemId : ModContent.ALL_ITEM_IDS) {
            if (ModContent.ALL_BLOCK_IDS.contains(itemId)) {
                continue;
            }
            lang.addProperty("item.minescape." + itemId, toTitleCase(itemId));

            if (BOW_ITEMS.contains(itemId)) {
                futures.add(DataProvider.saveStable(cache, bowItemDefinition(),
                    itemDefProvider.json(id(itemId))));
                continue;
            }

            String vanillaModel = VANILLA_ITEM_MODELS.get(itemId);
            if (vanillaModel != null) {
                futures.add(DataProvider.saveStable(cache, itemDefinition(vanillaModel),
                    itemDefProvider.json(id(itemId))));
                continue;
            }

            JsonObject itemModel = new JsonObject();
            itemModel.addProperty("parent", HANDHELD_ITEMS.contains(itemId)
                ? "minecraft:item/handheld"
                : "minecraft:item/generated");
            JsonObject textures = new JsonObject();
            textures.addProperty("layer0", "minescape:item/" + itemId);
            itemModel.add("textures", textures);
            futures.add(DataProvider.saveStable(cache, itemModel, itemModelProvider.json(id(itemId))));

            futures.add(DataProvider.saveStable(cache, itemDefinition("minescape:item/" + itemId),
                itemDefProvider.json(id(itemId))));
        }

        futures.add(DataProvider.saveStable(cache, lang, langProvider.json(id("en_us"))));

        // Smelting & Cooking recipes
        futures.add(DataProvider.saveStable(cache,
            smeltingRecipe("minescape:mithril_ore", "minescape:mithril_bar", 0.9f),
            recipeProvider.json(id("mithril_bar_smelting"))));
        futures.add(DataProvider.saveStable(cache,
            smeltingRecipe("minescape:adamantite_ore", "minescape:adamantite_bar", 1.2f),
            recipeProvider.json(id("adamantite_bar_smelting"))));
        futures.add(DataProvider.saveStable(cache,
            smeltingRecipe("minescape:runite_ore", "minescape:runite_bar", 1.5f),
            recipeProvider.json(id("runite_bar_smelting"))));
        futures.add(DataProvider.saveStable(cache,
            smeltingRecipe("minescape:raw_shrimp", "minescape:cooked_shrimp", 0.35f),
            recipeProvider.json(id("cooked_shrimp_smelting"))));
        futures.add(DataProvider.saveStable(cache,
            smeltingRecipe("minescape:raw_lobster", "minescape:cooked_lobster", 0.65f),
            recipeProvider.json(id("cooked_lobster_smelting"))));
        futures.add(DataProvider.saveStable(cache,
            smeltingRecipe("minescape:raw_shark", "minescape:cooked_shark", 1.0f),
            recipeProvider.json(id("cooked_shark_smelting"))));

        // Shapeless Bronze Bar (Copper Ore + Tin Ore -> 2 Bronze Bars)
        futures.add(DataProvider.saveStable(cache,
            shapelessRecipe(List.of("minescape:copper_ore", "minescape:tin_ore"), "minescape:bronze_bar", 2),
            recipeProvider.json(id("bronze_bar"))));

        // Functional blocks & Spellbook
        futures.add(DataProvider.saveStable(cache,
            shapelessRecipe(List.of("minecraft:stone_bricks", "minescape:bones", "minecraft:gold_ingot"), "minescape:prayer_altar", 1),
            recipeProvider.json(id("prayer_altar"))));
        futures.add(DataProvider.saveStable(cache,
            shapelessRecipe(List.of("minecraft:anvil", "minescape:bronze_bar"), "minescape:runescape_anvil", 1),
            recipeProvider.json(id("runescape_anvil"))));
        futures.add(DataProvider.saveStable(cache,
            shapelessRecipe(List.of("minecraft:lodestone", "minescape:law_rune"), "minescape:lumbridge_lodestone", 1),
            recipeProvider.json(id("lumbridge_lodestone"))));
        futures.add(DataProvider.saveStable(cache,
            shapelessRecipe(List.of("minecraft:book", "minescape:air_rune", "minescape:mind_rune"), "minescape:magic_spellbook", 1),
            recipeProvider.json(id("magic_spellbook"))));
        futures.add(DataProvider.saveStable(cache,
            shapelessRecipe(List.of("minecraft:stone_bricks", "minecraft:amethyst_shard"), "minescape:runecrafting_altar", 1),
            recipeProvider.json(id("runecrafting_altar"))));
        futures.add(DataProvider.saveStable(cache,
            shapelessRecipe(List.of("minecraft:dirt", "minecraft:wheat_seeds"), "minescape:farming_patch", 1),
            recipeProvider.json(id("farming_patch"))));
        futures.add(DataProvider.saveStable(cache,
            shapelessRecipe(List.of("minecraft:wheat_seeds", "minecraft:bone_meal"), "minescape:guam_seed", 2),
            recipeProvider.json(id("guam_seed"))));
        futures.add(DataProvider.saveStable(cache,
            shapelessRecipe(List.of("minecraft:scaffolding", "minecraft:lead"), "minescape:agility_rope", 1),
            recipeProvider.json(id("agility_rope"))));
        futures.add(DataProvider.saveStable(cache,
            shapelessRecipe(List.of("minecraft:stripped_oak_log", "minecraft:stick"), "minescape:agility_balance", 1),
            recipeProvider.json(id("agility_balance"))));
        futures.add(DataProvider.saveStable(cache,
            shapelessRecipe(List.of("minecraft:mossy_stone_bricks", "minecraft:vine"), "minescape:agility_wall", 1),
            recipeProvider.json(id("agility_wall"))));
        futures.add(DataProvider.saveStable(cache,
            shapelessRecipe(List.of("minecraft:amethyst_shard", "minescape:copper_ore"), "minescape:rune_essence", 2),
            recipeProvider.json(id("rune_essence"))));

        return CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new));
    }

    @Override
    public @NonNull String getName() {
        return "MineScape content";
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Constants.MOD_ID, path);
    }

    private static JsonObject itemDefinition(String modelPath) {
        JsonObject root = new JsonObject();
        root.add("model", modelReference(modelPath));
        return root;
    }

    private static JsonObject bowItemDefinition() {
        JsonArray entries = new JsonArray();
        entries.add(rangeEntry("minecraft:item/bow_pulling_1", 0.65f));
        entries.add(rangeEntry("minecraft:item/bow_pulling_2", 0.9f));

        JsonObject range = new JsonObject();
        range.addProperty("type", "minecraft:range_dispatch");
        range.add("entries", entries);
        range.add("fallback", modelReference("minecraft:item/bow_pulling_0"));
        range.addProperty("property", "minecraft:use_duration");
        range.addProperty("scale", 0.05f);

        JsonObject condition = new JsonObject();
        condition.addProperty("type", "minecraft:condition");
        condition.add("on_false", modelReference("minecraft:item/bow"));
        condition.add("on_true", range);
        condition.addProperty("property", "minecraft:using_item");

        JsonObject root = new JsonObject();
        root.add("model", condition);
        return root;
    }

    private static JsonObject rangeEntry(String modelPath, float threshold) {
        JsonObject entry = new JsonObject();
        entry.add("model", modelReference(modelPath));
        entry.addProperty("threshold", threshold);
        return entry;
    }

    private static JsonObject modelReference(String modelPath) {
        JsonObject model = new JsonObject();
        model.addProperty("type", "minecraft:model");
        model.addProperty("model", modelPath);
        return model;
    }

    private static JsonObject simpleDropLoot(String itemId) {
        JsonObject entry = new JsonObject();
        entry.addProperty("type", "minecraft:item");
        entry.addProperty("name", itemId);
        JsonArray entries = new JsonArray();
        entries.add(entry);

        JsonObject pool = new JsonObject();
        pool.addProperty("rolls", 1);
        pool.add("entries", entries);
        JsonArray pools = new JsonArray();
        pools.add(pool);

        JsonObject root = new JsonObject();
        root.addProperty("type", "minecraft:block");
        root.add("pools", pools);
        return root;
    }

    private static JsonObject smeltingRecipe(String ingredient, String resultId, float xp) {
        JsonObject result = new JsonObject();
        result.addProperty("id", resultId);
        result.addProperty("count", 1);

        JsonObject root = new JsonObject();
        root.addProperty("type", "minecraft:smelting");
        root.addProperty("category", "misc");
        root.addProperty("ingredient", ingredient);
        root.add("result", result);
        root.addProperty("experience", xp);
        root.addProperty("cookingtime", 120);
        return root;
    }

    private static JsonObject shapelessRecipe(List<String> ingredientsList, String resultId, int count) {
        JsonArray ingredients = new JsonArray();
        for (String ing : ingredientsList) {
            ingredients.add(ing);
        }
        JsonObject result = new JsonObject();
        result.addProperty("id", resultId);
        result.addProperty("count", count);

        JsonObject root = new JsonObject();
        root.addProperty("type", "minecraft:crafting_shapeless");
        root.addProperty("category", "misc");
        root.add("ingredients", ingredients);
        root.add("result", result);
        return root;
    }

    private static String toTitleCase(String snakeCase) {
        String[] parts = snakeCase.split("_");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) sb.append(' ');
            String p = parts[i];
            if (!p.isEmpty()) {
                sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1));
            }
        }
        return sb.toString();
    }
}
