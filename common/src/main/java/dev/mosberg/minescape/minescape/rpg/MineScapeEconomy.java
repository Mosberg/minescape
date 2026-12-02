package dev.mosberg.minescape.minescape.rpg;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * High Level Alchemy values and General Store catalog for MineScape's GP economy.
 */
public final class MineScapeEconomy {
    public record ShopOffer(String itemId, String displayName, int priceGp) {}

    private static final Map<String, Integer> ALCHEMY_VALUES = new LinkedHashMap<>();
    private static final Map<String, ShopOffer> SHOP_OFFERS = new LinkedHashMap<>();

    static {
        ALCHEMY_VALUES.put("bronze_scimitar", 32);
        ALCHEMY_VALUES.put("iron_scimitar", 112);
        ALCHEMY_VALUES.put("steel_scimitar", 400);
        ALCHEMY_VALUES.put("mithril_scimitar", 1040);
        ALCHEMY_VALUES.put("adamant_scimitar", 2560);
        ALCHEMY_VALUES.put("rune_scimitar", 15360);
        ALCHEMY_VALUES.put("dragon_scimitar", 60000);
        ALCHEMY_VALUES.put("abyssal_whip", 72000);
        ALCHEMY_VALUES.put("bronze_pickaxe", 15);
        ALCHEMY_VALUES.put("rune_pickaxe", 19200);
        ALCHEMY_VALUES.put("dragon_pickaxe", 55000);
        ALCHEMY_VALUES.put("rune_helmet", 11520);
        ALCHEMY_VALUES.put("rune_platebody", 39000);
        ALCHEMY_VALUES.put("rune_platelegs", 38400);
        ALCHEMY_VALUES.put("rune_boots", 12500);
        ALCHEMY_VALUES.put("cooked_shrimp", 5);
        ALCHEMY_VALUES.put("cooked_lobster", 60);
        ALCHEMY_VALUES.put("cooked_shark", 240);
        ALCHEMY_VALUES.put("air_rune", 4);
        ALCHEMY_VALUES.put("fire_rune", 4);
        ALCHEMY_VALUES.put("mind_rune", 3);
        ALCHEMY_VALUES.put("nature_rune", 180);
        ALCHEMY_VALUES.put("law_rune", 240);
        ALCHEMY_VALUES.put("staff_of_fire", 900);

        registerOffer("cooked_shrimp", "Cooked Shrimp", 15);
        registerOffer("cooked_lobster", "Cooked Lobster", 150);
        registerOffer("cooked_shark", "Cooked Shark", 500);
        registerOffer("air_rune", "Air Rune", 10);
        registerOffer("fire_rune", "Fire Rune", 10);
        registerOffer("mind_rune", "Mind Rune", 8);
        registerOffer("nature_rune", "Nature Rune", 250);
        registerOffer("law_rune", "Law Rune", 350);
        registerOffer("staff_of_fire", "Staff of Fire", 1500);
        registerOffer("bronze_scimitar", "Bronze Scimitar", 60);
        registerOffer("rune_scimitar", "Rune Scimitar", 25000);
        registerOffer("dragon_scimitar", "Dragon Scimitar", 100000);
        registerOffer("abyssal_whip", "Abyssal Whip", 150000);
        registerOffer("rune_pickaxe", "Rune Pickaxe", 32000);
        registerOffer("magic_spellbook", "Magic Spellbook", 500);
    }

    private MineScapeEconomy() {}

    private static void registerOffer(String id, String displayName, int priceGp) {
        SHOP_OFFERS.put(id, new ShopOffer(id, displayName, priceGp));
    }

    public static int highAlchemyValue(String itemPath) {
        if (itemPath == null || itemPath.isBlank()) {
            return 10;
        }
        return ALCHEMY_VALUES.getOrDefault(itemPath, 15);
    }

    public static Map<String, ShopOffer> shopOffers() {
        return Collections.unmodifiableMap(SHOP_OFFERS);
    }

    public static ShopOffer getOffer(String itemId) {
        if (itemId == null) {
            return null;
        }
        return SHOP_OFFERS.get(itemId.toLowerCase());
    }
}
