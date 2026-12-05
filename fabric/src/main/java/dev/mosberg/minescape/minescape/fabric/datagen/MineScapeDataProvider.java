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

    private static final Set<String> ARMOR_ITEMS = Set.of(
        "rune_helmet", "rune_platebody", "rune_platelegs", "rune_boots"
    );

    private static final Map<String, String> VANILLA_ITEM_TEXTURES = Map.ofEntries(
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
        lang.addProperty("key.minescape.toggle_hud", "Toggle MineScape HUD");
        lang.addProperty("message.minescape.hud_enabled", "MineScape HUD enabled");
        lang.addProperty("message.minescape.hud_disabled", "MineScape HUD hidden");

        for (String blockId : ModContent.ALL_BLOCK_IDS) {
            lang.addProperty("block.minescape." + blockId, toTitleCase(blockId));
            lang.addProperty("item.minescape." + blockId, toTitleCase(blockId));

            JsonObject blockModel = blockModel(blockId, 7);
            futures.add(DataProvider.saveStable(cache, blockModel, blockModelProvider.json(id(blockId))));

            JsonObject variants = new JsonObject();
            if ("farming_patch".equals(blockId)) {
                for (int age = 0; age <= 7; age++) {
                    futures.add(DataProvider.saveStable(
                        cache,
                        blockModel(blockId, age),
                        blockModelProvider.json(id("farming_patch_stage_" + age))));
                    JsonObject variant = new JsonObject();
                    variant.addProperty("model", "minescape:block/farming_patch_stage_" + age);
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

            String texture = VANILLA_ITEM_TEXTURES.getOrDefault(itemId, "minescape:item/" + itemId);
            if (BOW_ITEMS.contains(itemId)) {
                futures.add(DataProvider.saveStable(cache, bowItemDefinition(itemId),
                    itemDefProvider.json(id(itemId))));
                futures.add(DataProvider.saveStable(
                    cache,
                    itemModel(itemId, texture, -1),
                    itemModelProvider.json(id(itemId))));
                for (int drawState = 0; drawState <= 2; drawState++) {
                    futures.add(DataProvider.saveStable(
                        cache,
                        itemModel(itemId, texture, drawState),
                        itemModelProvider.json(id(itemId + "_pulling_" + drawState))));
                }
                continue;
            }

            futures.add(DataProvider.saveStable(
                cache,
                itemModel(itemId, texture, -1),
                itemModelProvider.json(id(itemId))));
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

    private static JsonObject itemModel(String itemId, String texture, int drawState) {
        JsonObject model = new JsonObject();
        model.addProperty("gui_light", "front");
        model.addProperty("ambientocclusion", false);

        JsonObject textures = new JsonObject();
        textures.addProperty("layer0", texture);
        model.add("textures", textures);

        float depth = BOW_ITEMS.contains(itemId) ? 1.5f
            : HANDHELD_ITEMS.contains(itemId) ? 2.25f
            : ARMOR_ITEMS.contains(itemId) ? 3.5f
            : itemId.endsWith("_arrows") ? 1.5f
            : 3.0f;
        float inset = drawState == 2 ? 1.0f : drawState == 1 ? 0.5f : 0.0f;
        JsonArray elements = new JsonArray();
        elements.add(spriteElement(inset, depth));
        model.add("elements", elements);
        addItemDisplayTransforms(model, HANDHELD_ITEMS.contains(itemId) || BOW_ITEMS.contains(itemId));
        return model;
    }

    private static JsonObject spriteElement(float inset, float depth) {
        JsonObject element = new JsonObject();
        element.add("from", vector(inset, inset, 8.0f - depth / 2.0f));
        element.add("to", vector(16.0f - inset, 16.0f - inset, 8.0f + depth / 2.0f));

        JsonObject faces = new JsonObject();
        addFace(faces, "north", "#layer0", 0, 0, 16, 16);
        addFace(faces, "south", "#layer0", 0, 0, 16, 16);
        addFace(faces, "east", "#layer0", 15, 0, 16, 16);
        addFace(faces, "west", "#layer0", 0, 0, 1, 16);
        addFace(faces, "up", "#layer0", 0, 0, 16, 1);
        addFace(faces, "down", "#layer0", 0, 15, 16, 16);
        element.add("faces", faces);
        return element;
    }

    private static JsonObject blockModel(String blockId, int cropStage) {
        JsonObject model = new JsonObject();
        JsonObject textures = new JsonObject();
        JsonArray elements = new JsonArray();

        if (blockId.endsWith("_ore_vein")) {
            addTexture(textures, "stone", "minecraft:block/stone");
            addTexture(textures, "ore", "minescape:block/" + blockId);
            addCuboid(elements, 0, 0, 0, 16, 8, 16, "#stone");
            addCuboid(elements, 2, 7, 3, 7, 13, 9, "#ore");
            addCuboid(elements, 8, 7, 1, 13, 14, 8, "#ore");
            addCuboid(elements, 6, 7, 9, 12, 12, 15, "#ore");
        } else if ("runescape_anvil".equals(blockId)) {
            addTexture(textures, "metal", "minecraft:block/iron_block");
            addTexture(textures, "anvil", "minescape:block/runescape_anvil");
            addCuboid(elements, 3, 0, 4, 13, 4, 12, "#metal");
            addCuboid(elements, 5, 4, 6, 11, 11, 10, "#metal");
            addCuboid(elements, 1, 11, 3, 15, 15, 13, "#anvil");
            addCuboid(elements, 0, 12, 6, 4, 14, 10, "#anvil");
        } else if ("prayer_altar".equals(blockId)) {
            addTexture(textures, "stone", "minecraft:block/chiseled_stone_bricks");
            addTexture(textures, "altar", "minescape:block/prayer_altar");
            addCuboid(elements, 1, 0, 1, 15, 4, 15, "#stone");
            addCuboid(elements, 2, 4, 2, 14, 6, 14, "#altar");
            addCuboid(elements, 5, 6, 5, 11, 12, 11, "#altar");
            addCuboid(elements, 3, 12, 3, 13, 14, 13, "#stone");
            addCuboid(elements, 4, 14, 4, 12, 16, 12, "#altar");
        } else if ("lumbridge_lodestone".equals(blockId)) {
            addTexture(textures, "stone", "minecraft:block/stone_bricks");
            addTexture(textures, "lodestone", "minescape:block/lumbridge_lodestone");
            addTexture(textures, "core", "minecraft:block/amethyst_block");
            addCuboid(elements, 1, 0, 1, 15, 4, 15, "#stone");
            addCuboid(elements, 3, 4, 3, 13, 8, 13, "#lodestone");
            addCuboid(elements, 5, 8, 5, 11, 13, 11, "#core");
            addCuboid(elements, 4, 13, 4, 12, 15, 12, "#lodestone");
        } else if ("fletching_table".equals(blockId)) {
            addTexture(textures, "wood", "minecraft:block/oak_planks");
            addTexture(textures, "top", "minecraft:block/crafting_table_top");
            addTexture(textures, "side", "minecraft:block/crafting_table_side");
            addCuboid(elements, 1, 10, 1, 15, 16, 15, "#top");
            addCuboid(elements, 2, 0, 2, 5, 10, 5, "#wood");
            addCuboid(elements, 11, 0, 2, 14, 10, 5, "#wood");
            addCuboid(elements, 2, 0, 11, 5, 10, 14, "#wood");
            addCuboid(elements, 11, 0, 11, 14, 10, 14, "#wood");
            addCuboid(elements, 1, 9, 1, 15, 11, 15, "#side");
        } else if ("runecrafting_altar".equals(blockId)) {
            addTexture(textures, "stone", "minecraft:block/chiseled_stone_bricks");
            addTexture(textures, "rune", "minecraft:block/amethyst_block");
            addCuboid(elements, 1, 0, 1, 15, 3, 15, "#stone");
            addCuboid(elements, 3, 3, 3, 13, 6, 13, "#stone");
            addCuboid(elements, 5, 6, 5, 11, 11, 11, "#stone");
            addCuboid(elements, 6, 11, 6, 10, 15, 10, "#rune");
            addCuboid(elements, 4, 14, 4, 12, 16, 12, "#stone");
        } else if ("farming_patch".equals(blockId)) {
            return farmingPatchModel(cropStage);
        } else if ("agility_rope".equals(blockId)) {
            addTexture(textures, "wood", "minecraft:block/oak_planks");
            addTexture(textures, "rope", "minecraft:block/stripped_oak_log");
            addCuboid(elements, 0, 0, 6, 3, 16, 10, "#wood");
            addCuboid(elements, 13, 0, 6, 16, 16, 10, "#wood");
            addCuboid(elements, 3, 4, 7, 13, 6, 9, "#wood");
            addCuboid(elements, 3, 13, 5, 13, 14, 6, "#rope");
            addCuboid(elements, 3, 13, 10, 13, 14, 11, "#rope");
            for (int x = 4; x <= 12; x += 2) {
                addCuboid(elements, x, 4, 6, x + 1, 5, 10, "#wood");
            }
        } else if ("agility_balance".equals(blockId)) {
            addTexture(textures, "wood", "minecraft:block/stripped_oak_log");
            addTexture(textures, "top", "minecraft:block/oak_planks");
            addCuboid(elements, 2, 0, 5, 5, 7, 11, "#wood");
            addCuboid(elements, 11, 0, 5, 14, 7, 11, "#wood");
            addCuboid(elements, 0, 7, 6, 16, 10, 10, "#top");
        } else if ("agility_wall".equals(blockId)) {
            addTexture(textures, "brick", "minecraft:block/mossy_stone_bricks");
            addCuboid(elements, 2, 0, 4, 14, 4, 12, "#brick");
            addCuboid(elements, 1, 4, 4, 15, 8, 12, "#brick");
            addCuboid(elements, 2, 8, 4, 14, 12, 12, "#brick");
            addCuboid(elements, 1, 12, 4, 15, 15, 12, "#brick");
        } else {
            throw new IllegalArgumentException("No custom block model for " + blockId);
        }

        model.add("textures", textures);
        model.add("elements", elements);
        addBlockDisplayTransforms(model);
        return model;
    }

    private static JsonObject farmingPatchModel(int age) {
        JsonObject model = new JsonObject();
        JsonObject textures = new JsonObject();
        addTexture(textures, "soil_side", "minecraft:block/farmland_side");
        addTexture(textures, "soil_top", "minecraft:block/farmland_top");
        addTexture(textures, "soil_bottom", "minecraft:block/dirt");
        addTexture(textures, "crop", "minecraft:block/wheat_stage" + age);

        JsonArray elements = new JsonArray();
        JsonObject soil = cuboid(0, 0, 0, 16, 3, 16, "#soil_side");
        JsonObject soilFaces = soil.getAsJsonObject("faces");
        soilFaces.getAsJsonObject("up").addProperty("texture", "#soil_top");
        soilFaces.getAsJsonObject("down").addProperty("texture", "#soil_bottom");
        elements.add(soil);

        if (age > 0) {
            float height = 4.0f + age * 1.25f;
            addCuboid(elements, 7, 3, 7, 9, height, 9, "#crop");
            int leafCount = Math.min(3, (age + 1) / 2);
            for (int leaf = 0; leaf < leafCount; leaf++) {
                float y = 4.0f + leaf * 2.5f;
                addCuboid(elements, 3, y, 7, 13, y + 1.0f, 9, "#crop");
                addCuboid(elements, 7, y, 3, 9, y + 1.0f, 13, "#crop");
            }
            if (age >= 6) {
                addTexture(textures, "harvest", "minescape:item/guam_leaf");
                addCuboid(elements, 5, height - 1.5f, 5, 7, height, 7, "#harvest");
                addCuboid(elements, 9, height - 1.5f, 9, 11, height, 11, "#harvest");
            }
        }

        model.add("textures", textures);
        model.add("elements", elements);
        addBlockDisplayTransforms(model);
        return model;
    }

    private static void addTexture(JsonObject textures, String key, String texture) {
        textures.addProperty(key, texture);
    }

    private static void addCuboid(
        JsonArray elements,
        float fromX,
        float fromY,
        float fromZ,
        float toX,
        float toY,
        float toZ,
        String texture
    ) {
        elements.add(cuboid(fromX, fromY, fromZ, toX, toY, toZ, texture));
    }

    private static JsonObject cuboid(
        float fromX,
        float fromY,
        float fromZ,
        float toX,
        float toY,
        float toZ,
        String texture
    ) {
        JsonObject element = new JsonObject();
        element.add("from", vector(fromX, fromY, fromZ));
        element.add("to", vector(toX, toY, toZ));
        JsonObject faces = new JsonObject();
        for (String face : List.of("north", "south", "east", "west", "up", "down")) {
            addFace(faces, face, texture, 0, 0, 16, 16);
        }
        element.add("faces", faces);
        return element;
    }

    private static void addFace(
        JsonObject faces,
        String side,
        String texture,
        float u1,
        float v1,
        float u2,
        float v2
    ) {
        JsonObject face = new JsonObject();
        face.addProperty("texture", texture);
        face.add("uv", vector(u1, v1, u2, v2));
        faces.add(side, face);
    }

    private static JsonArray vector(float... values) {
        JsonArray result = new JsonArray();
        for (float value : values) {
            result.add(value);
        }
        return result;
    }

    private static void addItemDisplayTransforms(JsonObject model, boolean handheld) {
        JsonObject display = new JsonObject();
        display.add("gui", displayTransform(new float[] {30, 225, 0}, new float[] {0, 0, 0},
            new float[] {0.82f, 0.82f, 0.82f}));
        display.add("ground", displayTransform(new float[] {0, 0, 0}, new float[] {0, 2.2f, 0},
            new float[] {0.58f, 0.58f, 0.58f}));
        display.add("fixed", displayTransform(new float[] {0, 180, 0}, new float[] {0, 0, 0},
            new float[] {0.82f, 0.82f, 0.82f}));
        display.add("thirdperson_righthand", displayTransform(new float[] {0, -90, 55},
            new float[] {0, 3.5f, 0}, new float[] {handheld ? 0.72f : 0.58f, handheld ? 0.72f : 0.58f,
                handheld ? 0.72f : 0.58f}));
        display.add("thirdperson_lefthand", displayTransform(new float[] {0, 90, -55},
            new float[] {0, 3.5f, 0}, new float[] {handheld ? 0.72f : 0.58f, handheld ? 0.72f : 0.58f,
                handheld ? 0.72f : 0.58f}));
        display.add("firstperson_righthand", displayTransform(new float[] {0, -90, 25},
            new float[] {1.13f, 3.2f, 1.13f}, new float[] {handheld ? 0.68f : 0.52f,
                handheld ? 0.68f : 0.52f, handheld ? 0.68f : 0.52f}));
        display.add("firstperson_lefthand", displayTransform(new float[] {0, 90, -25},
            new float[] {1.13f, 3.2f, 1.13f}, new float[] {handheld ? 0.68f : 0.52f,
                handheld ? 0.68f : 0.52f, handheld ? 0.68f : 0.52f}));
        model.add("display", display);
    }

    private static void addBlockDisplayTransforms(JsonObject model) {
        JsonObject display = new JsonObject();
        display.add("gui", displayTransform(new float[] {30, 225, 0}, new float[] {0, 0, 0},
            new float[] {0.62f, 0.62f, 0.62f}));
        display.add("ground", displayTransform(new float[] {0, 0, 0}, new float[] {0, 2, 0},
            new float[] {0.35f, 0.35f, 0.35f}));
        display.add("fixed", displayTransform(new float[] {0, 180, 0}, new float[] {0, 0, 0},
            new float[] {0.62f, 0.62f, 0.62f}));
        display.add("thirdperson_righthand", displayTransform(new float[] {75, 45, 0},
            new float[] {0, 2.5f, 0}, new float[] {0.42f, 0.42f, 0.42f}));
        display.add("thirdperson_lefthand", displayTransform(new float[] {75, 45, 0},
            new float[] {0, 2.5f, 0}, new float[] {0.42f, 0.42f, 0.42f}));
        display.add("firstperson_righthand", displayTransform(new float[] {0, 45, 0},
            new float[] {0, 0, 0}, new float[] {0.4f, 0.4f, 0.4f}));
        display.add("firstperson_lefthand", displayTransform(new float[] {0, 45, 0},
            new float[] {0, 0, 0}, new float[] {0.4f, 0.4f, 0.4f}));
        model.add("display", display);
    }

    private static JsonObject displayTransform(float[] rotation, float[] translation, float[] scale) {
        JsonObject transform = new JsonObject();
        transform.add("rotation", vector(rotation));
        transform.add("translation", vector(translation));
        transform.add("scale", vector(scale));
        return transform;
    }

    private static JsonObject bowItemDefinition(String itemId) {
        JsonArray entries = new JsonArray();
        entries.add(rangeEntry("minescape:item/" + itemId + "_pulling_1", 0.65f));
        entries.add(rangeEntry("minescape:item/" + itemId + "_pulling_2", 0.9f));

        JsonObject range = new JsonObject();
        range.addProperty("type", "minecraft:range_dispatch");
        range.add("entries", entries);
        range.add("fallback", modelReference("minescape:item/" + itemId + "_pulling_0"));
        range.addProperty("property", "minecraft:use_duration");
        range.addProperty("scale", 0.05f);

        JsonObject condition = new JsonObject();
        condition.addProperty("type", "minecraft:condition");
        condition.add("on_false", modelReference("minescape:item/" + itemId));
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
