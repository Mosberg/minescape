package dev.mosberg.minescape.minescape.rpg;

/**
 * Authentic Old School RuneScape XP curve (levels 1-99, cap 200M XP) and combat level formula.
 */
public final class XpTable {
    public static final int MAX_LEVEL = 99;
    public static final int MAX_XP = 200_000_000;

    private static final int[] XP_FOR_LEVEL = new int[MAX_LEVEL + 1];

    static {
        double points = 0.0;
        XP_FOR_LEVEL[1] = 0;
        for (int level = 1; level < MAX_LEVEL; level++) {
            points += Math.floor(level + 300.0 * Math.pow(2.0, level / 7.0));
            XP_FOR_LEVEL[level + 1] = (int) Math.floor(points / 4.0);
        }
    }

    private XpTable() {}

    public static int xpForLevel(int level) {
        if (level <= 1) {
            return 0;
        }
        if (level >= MAX_LEVEL) {
            return XP_FOR_LEVEL[MAX_LEVEL];
        }
        return XP_FOR_LEVEL[level];
    }

    public static int levelForXp(int xp) {
        if (xp <= 0) {
            return 1;
        }
        for (int level = MAX_LEVEL; level >= 1; level--) {
            if (xp >= XP_FOR_LEVEL[level]) {
                return level;
            }
        }
        return 1;
    }

    public static int xpToNextLevel(int xp) {
        int level = levelForXp(xp);
        if (level >= MAX_LEVEL) {
            return 0;
        }
        return Math.max(0, XP_FOR_LEVEL[level + 1] - xp);
    }

    public static float progressToNextLevel(int xp) {
        int level = levelForXp(xp);
        if (level >= MAX_LEVEL) {
            return 1.0f;
        }
        int currentFloor = XP_FOR_LEVEL[level];
        int nextFloor = XP_FOR_LEVEL[level + 1];
        int span = Math.max(1, nextFloor - currentFloor);
        return Math.clamp((float) (xp - currentFloor) / span, 0.0f, 1.0f);
    }

    public static int combatLevel(
            int attack, int strength, int defence, int hitpoints, int prayer, int ranged, int magic) {
        double base = 0.25 * (defence + hitpoints + Math.floor(prayer / 2.0));
        double melee = 0.325 * (attack + strength);
        double rangedCombat = 0.325 * Math.floor(ranged * 1.5);
        double mage = 0.325 * Math.floor(magic * 1.5);
        return (int) Math.floor(base + Math.max(melee, Math.max(rangedCombat, mage)));
    }
}
