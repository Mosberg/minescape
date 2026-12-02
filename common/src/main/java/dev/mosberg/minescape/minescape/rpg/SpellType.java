package dev.mosberg.minescape.minescape.rpg;

/**
 * Standard RuneScape spellbook spells available in MineScape.
 */
public enum SpellType {
    WIND_STRIKE("wind_strike", "Wind Strike", 1, 6, 4.0f, "Fires a bolt of wind (1 Air + 1 Mind Rune)"),
    FIRE_STRIKE("fire_strike", "Fire Strike", 13, 12, 8.0f, "Fires a bolt of fire (3 Air + 2 Fire + 1 Mind Rune)"),
    HIGH_ALCHEMY("high_alchemy", "High Level Alchemy", 55, 65, 0.0f, "Turns offhand item into Gold Coins (5 Fire + 1 Nature Rune)"),
    HOME_TELEPORT("home_teleport", "Home Teleport", 1, 0, 0.0f, "Teleports to your Lodestone or world spawn");

    private final String id;
    private final String displayName;
    private final int requiredLevel;
    private final int xpReward;
    private final float baseDamage;
    private final String description;

    SpellType(String id, String displayName, int requiredLevel, int xpReward, float baseDamage, String description) {
        this.id = id;
        this.displayName = displayName;
        this.requiredLevel = requiredLevel;
        this.xpReward = xpReward;
        this.baseDamage = baseDamage;
        this.description = description;
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    public int requiredLevel() {
        return requiredLevel;
    }

    public int xpReward() {
        return xpReward;
    }

    public float baseDamage() {
        return baseDamage;
    }

    public String description() {
        return description;
    }

    public static SpellType byId(String id) {
        for (SpellType spell : values()) {
            if (spell.id.equalsIgnoreCase(id)) {
                return spell;
            }
        }
        return null;
    }
}
