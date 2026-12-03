package dev.mosberg.minescape.minescape.rpg;

/**
 * Active RuneScape prayers with Prayer level requirements and drain rates.
 */
public enum PrayerType {
    NONE("none", "None", 1, 0, "No prayer active"),
    THICK_SKIN("thick_skin", "Thick Skin", 1, 1, "Increases Defence by 5%"),
    BURST_OF_STRENGTH("burst_of_strength", "Burst of Strength", 4, 1, "Increases melee damage by 5%"),
    CLARITY_OF_THOUGHT("clarity_of_thought", "Clarity of Thought", 7, 1, "Increases melee accuracy by 5%"),
    SUPERHUMAN_STRENGTH("superhuman_strength", "Superhuman Strength", 13, 2, "Increases melee damage by 10%"),
    PROTECT_FROM_MELEE("protect_from_melee", "Protect from Melee", 43, 4, "Blocks mob melee hits and reduces PvP melee damage");

    private final String id;
    private final String displayName;
    private final int requiredLevel;
    private final int drainPerInterval;
    private final String description;

    PrayerType(String id, String displayName, int requiredLevel, int drainPerInterval, String description) {
        this.id = id;
        this.displayName = displayName;
        this.requiredLevel = requiredLevel;
        this.drainPerInterval = drainPerInterval;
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

    public int drainPerInterval() {
        return drainPerInterval;
    }

    public String description() {
        return description;
    }

    public static PrayerType byId(String id) {
        for (PrayerType prayer : values()) {
            if (prayer.id.equalsIgnoreCase(id)) {
                return prayer;
            }
        }
        return null;
    }
}
