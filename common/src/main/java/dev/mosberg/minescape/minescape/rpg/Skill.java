package dev.mosberg.minescape.minescape.rpg;

/**
 * Core RuneScape skills implemented in MineScape.
 */
public enum Skill {
    ATTACK("attack", "Attack", "ATT", 0xFF9E1F1F, 1),
    STRENGTH("strength", "Strength", "STR", 0xFFF57C00, 1),
    DEFENCE("defence", "Defence", "DEF", 0xFF5D8AA8, 1),
    RANGED("ranged", "Ranged", "RNG", 0xFF4CAF50, 1),
    PRAYER("prayer", "Prayer", "PRAY", 0xFFE6E6FA, 1),
    MAGIC("magic", "Magic", "MAGE", 0xFF4B7BEC, 1),
    COOKING("cooking", "Cooking", "COOK", 0xFF9B59B6, 1),
    WOODCUTTING("woodcutting", "Woodcutting", "WC", 0xFF3E8E41, 1),
    FLETCHING("fletching", "Fletching", "FLT", 0xFF795548, 1),
    FARMING("farming", "Farming", "FARM", 0xFF8BC34A, 1),
    FISHING("fishing", "Fishing", "FSH", 0xFF03A9F4, 1),
    FIREMAKING("firemaking", "Firemaking", "FM", 0xFFFF9800, 1),
    CRAFTING("crafting", "Crafting", "CRT", 0xFF8D6E63, 1),
    SMITHING("smithing", "Smithing", "SMITH", 0xFF7F8C8D, 1),
    MINING("mining", "Mining", "MINE", 0xFF8C7A6B, 1),
    HERBLORE("herblore", "Herblore", "HER", 0xFF009688, 1),
    AGILITY("agility", "Agility", "AGL", 0xFFF44336, 1),
    THIEVING("thieving", "Thieving", "THV", 0xFF673AB7, 1),
    SLAYER("slayer", "Slayer", "SLY", 0xFF33691E, 1),
    HUNTER("hunter", "Hunter", "HNT", 0xFF8D6E63, 1),
    CONSTRUCTION("construction", "Construction", "CON", 0xFF5D4037, 1),
    RUNECRAFT("runecraft", "Runecraft", "RC", 0xFF9C27B0, 1),
    SAILING("sailing", "Sailing", "SAIL", 0xFF0288D1, 1),
    HITPOINTS("hitpoints", "Hitpoints", "HP", 0xFFD93838, 10);

    private final String id;
    private final String displayName;
    private final String shortName;
    private final int color;
    private final int startingLevel;

    Skill(String id, String displayName, String shortName, int color, int startingLevel) {
        this.id = id;
        this.displayName = displayName;
        this.shortName = shortName;
        this.color = color;
        this.startingLevel = startingLevel;
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    public String shortName() {
        return shortName;
    }

    public int color() {
        return color;
    }

    public int startingLevel() {
        return startingLevel;
    }

    public int startingXp() {
        return XpTable.xpForLevel(startingLevel);
    }

    public static Skill byId(String id) {
        for (Skill skill : values()) {
            if (skill.id.equalsIgnoreCase(id)) {
                return skill;
            }
        }
        return null;
    }
}
