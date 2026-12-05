package dev.mosberg.minescape.minescape.content;

import java.util.List;

/** Loader-neutral content declaration shared by Fabric and NeoForge. */
public final class ModContent {
    public static final List<String> ALL_BLOCK_IDS = List.of(
        "copper_ore_vein",
        "tin_ore_vein",
        "mithril_ore_vein",
        "adamantite_ore_vein",
        "runite_ore_vein",
        "runescape_anvil",
        "prayer_altar",
        "lumbridge_lodestone",
        "fletching_table",
        "runecrafting_altar",
        "farming_patch",
        "agility_rope",
        "agility_balance",
        "agility_wall"
    );

    public static final List<String> ALL_ITEM_IDS = List.of(
        "copper_ore_vein",
        "tin_ore_vein",
        "mithril_ore_vein",
        "adamantite_ore_vein",
        "runite_ore_vein",
        "runescape_anvil",
        "prayer_altar",
        "lumbridge_lodestone",
        "fletching_table",
        "runecrafting_altar",
        "farming_patch",
        "agility_rope",
        "agility_balance",
        "agility_wall",
        "copper_ore",
        "tin_ore",
        "mithril_ore",
        "adamantite_ore",
        "runite_ore",
        "bronze_bar",
        "mithril_bar",
        "adamantite_bar",
        "runite_bar",
        "gold_coins",
        "bones",
        "big_bones",
        "dragon_bones",
        "air_rune",
        "fire_rune",
        "mind_rune",
        "nature_rune",
        "law_rune",
        "rune_essence",
        "guam_seed",
        "guam_leaf",
        "staff_of_fire",
        "magic_spellbook",
        "raw_shrimp",
        "cooked_shrimp",
        "raw_lobster",
        "cooked_lobster",
        "raw_shark",
        "cooked_shark",
        "bronze_scimitar",
        "iron_scimitar",
        "steel_scimitar",
        "mithril_scimitar",
        "adamant_scimitar",
        "rune_scimitar",
        "dragon_scimitar",
        "abyssal_whip",
        "bronze_pickaxe",
        "rune_pickaxe",
        "dragon_pickaxe",
        "rune_helmet",
        "rune_platebody",
        "rune_platelegs",
        "rune_boots",
        // Fletching items
        "logs",
        "oak_logs",
        "willow_logs",
        "maple_logs",
        "yew_logs",
        "magic_logs",
        "shortbow",
        "oak_shortbow",
        "willow_shortbow",
        "maple_shortbow",
        "yew_shortbow",
        "magic_shortbow",
        "longbow",
        "oak_longbow",
        "willow_longbow",
        "maple_longbow",
        "yew_longbow",
        "magic_longbow",
        "arrow_shafts",
        "feathers",
        "bronze_arrows",
        "iron_arrows",
        "steel_arrows",
        "mithril_arrows",
        "adamant_arrows",
        "rune_arrows",
        "bow_string"
    );

    public static void register(IContentRegistrar registrar) {
        // Ore veins (blocks + block items)
        registrar.registerOreVein("copper_ore_vein", 2.0f, 1);
        registrar.registerOreVein("tin_ore_vein", 2.0f, 1);
        registrar.registerOreVein("mithril_ore_vein", 3.5f, 55);
        registrar.registerOreVein("adamantite_ore_vein", 4.5f, 70);
        registrar.registerOreVein("runite_ore_vein", 6.0f, 85);

        // Functional blocks
        registrar.registerFunctionalBlock("runescape_anvil", 3.5f, 0);
        registrar.registerFunctionalBlock("prayer_altar", 3.0f, 8);
        registrar.registerFunctionalBlock("lumbridge_lodestone", 4.0f, 12);
        registrar.registerFunctionalBlock("fletching_table", 2.0f, 0);
        registrar.registerFunctionalBlock("runecrafting_altar", 3.0f, 8);
        registrar.registerFarmingPatch("farming_patch", 1.0f);
        registrar.registerAgilityObstacle("agility_rope", "rope");
        registrar.registerAgilityObstacle("agility_balance", "balance");
        registrar.registerAgilityObstacle("agility_wall", "wall");

        // Ores & Bars
        registrar.registerSimpleItem("copper_ore", 64);
        registrar.registerSimpleItem("tin_ore", 64);
        registrar.registerSimpleItem("mithril_ore", 64);
        registrar.registerSimpleItem("adamantite_ore", 64);
        registrar.registerSimpleItem("runite_ore", 64);
        registrar.registerSimpleItem("bronze_bar", 64);
        registrar.registerSimpleItem("mithril_bar", 64);
        registrar.registerSimpleItem("adamantite_bar", 64);
        registrar.registerSimpleItem("runite_bar", 64);

        // Currency
        registrar.registerCoins("gold_coins");

        // Bones (Prayer)
        registrar.registerBones("bones", 5);
        registrar.registerBones("big_bones", 15);
        registrar.registerBones("dragon_bones", 72);

        // Runes & Magic
        registrar.registerSimpleItem("air_rune", 64);
        registrar.registerSimpleItem("fire_rune", 64);
        registrar.registerSimpleItem("mind_rune", 64);
        registrar.registerSimpleItem("nature_rune", 64);
        registrar.registerSimpleItem("law_rune", 64);
        registrar.registerSimpleItem("rune_essence", 64);
        registrar.registerSimpleItem("guam_seed", 64);
        registrar.registerSimpleItem("guam_leaf", 64);
        registrar.registerFireStaff("staff_of_fire");
        registrar.registerSpellbook("magic_spellbook");

        // Food
        registrar.registerSimpleItem("raw_shrimp", 64);
        registrar.registerFood("cooked_shrimp", 3, 0.4f, 3.0f);
        registrar.registerSimpleItem("raw_lobster", 64);
        registrar.registerFood("cooked_lobster", 6, 0.7f, 8.0f);
        registrar.registerSimpleItem("raw_shark", 64);
        registrar.registerFood("cooked_shark", 10, 0.9f, 14.0f);

        // Scimitars & Abyssal Whip (tierIndex: 0=copper, 1=iron, 2=iron+, 3=diamond, 4=diamond+, 5=netherite, 6=netherite+)
        registrar.registerScimitar("bronze_scimitar", 0, 3.0f, -2.2f, 1);
        registrar.registerScimitar("iron_scimitar", 1, 3.5f, -2.2f, 1);
        registrar.registerScimitar("steel_scimitar", 2, 4.0f, -2.2f, 5);
        registrar.registerScimitar("mithril_scimitar", 3, 4.5f, -2.1f, 20);
        registrar.registerScimitar("adamant_scimitar", 4, 5.5f, -2.1f, 30);
        registrar.registerScimitar("rune_scimitar", 5, 6.5f, -2.0f, 40);
        registrar.registerScimitar("dragon_scimitar", 6, 8.0f, -1.9f, 60);
        registrar.registerScimitar("abyssal_whip", 6, 9.5f, -1.7f, 70);

        // Pickaxes
        registrar.registerPickaxe("bronze_pickaxe", 0, 1.0f, -2.8f);
        registrar.registerPickaxe("rune_pickaxe", 3, 2.0f, -2.6f);
        registrar.registerPickaxe("dragon_pickaxe", 6, 2.5f, -2.4f);

        // Rune Armor
        registrar.registerRuneArmor("rune_helmet", "helmet");
        registrar.registerRuneArmor("rune_platebody", "chestplate");
        registrar.registerRuneArmor("rune_platelegs", "leggings");
        registrar.registerRuneArmor("rune_boots", "boots");

        // Fletching items
        // Logs
        registrar.registerSimpleItem("logs", 64);
        registrar.registerSimpleItem("oak_logs", 64);
        registrar.registerSimpleItem("willow_logs", 64);
        registrar.registerSimpleItem("maple_logs", 64);
        registrar.registerSimpleItem("yew_logs", 64);
        registrar.registerSimpleItem("magic_logs", 64);

        // Arrow shafts and feathers
        registrar.registerSimpleItem("arrow_shafts", 64);
        registrar.registerSimpleItem("feathers", 64);
        registrar.registerSimpleItem("bow_string", 64);

        // Shortbows (require fletching level: 1, 5, 10, 20, 30, 50)
        registrar.registerBow("shortbow", 1, 1);
        registrar.registerBow("oak_shortbow", 1, 5);
        registrar.registerBow("willow_shortbow", 1, 10);
        registrar.registerBow("maple_shortbow", 1, 20);
        registrar.registerBow("yew_shortbow", 1, 30);
        registrar.registerBow("magic_shortbow", 1, 50);

        // Longbows (require fletching level: 1, 10, 15, 25, 35, 55)
        registrar.registerBow("longbow", 1, 1);
        registrar.registerBow("oak_longbow", 1, 10);
        registrar.registerBow("willow_longbow", 1, 15);
        registrar.registerBow("maple_longbow", 1, 25);
        registrar.registerBow("yew_longbow", 1, 35);
        registrar.registerBow("magic_longbow", 1, 55);

        // Arrows (require fletching level: 1, 15, 30, 45, 60, 75)
        registrar.registerArrow("bronze_arrows", 64, 1);
        registrar.registerArrow("iron_arrows", 64, 15);
        registrar.registerArrow("steel_arrows", 64, 30);
        registrar.registerArrow("mithril_arrows", 64, 45);
        registrar.registerArrow("adamant_arrows", 64, 60);
        registrar.registerArrow("rune_arrows", 64, 75);
    }

    private ModContent() {}
}
