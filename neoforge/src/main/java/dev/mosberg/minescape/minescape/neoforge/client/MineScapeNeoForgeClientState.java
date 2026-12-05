package dev.mosberg.minescape.minescape.neoforge.client;

import dev.mosberg.minescape.minescape.rpg.PlayerSkillsData;
import dev.mosberg.minescape.minescape.rpg.Skill;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class MineScapeNeoForgeClientState {
    public static final class XpDrop {
        private final Skill skill;
        private final int xpGained;
        private final boolean leveledUp;
        private final int newLevel;
        private final long createdAtMs;

        private XpDrop(Skill skill, int xpGained, boolean leveledUp, int newLevel) {
            this.skill = skill;
            this.xpGained = xpGained;
            this.leveledUp = leveledUp;
            this.newLevel = newLevel;
            this.createdAtMs = System.currentTimeMillis();
        }

        public Skill skill() {
            return skill;
        }

        public int xpGained() {
            return xpGained;
        }

        public boolean leveledUp() {
            return leveledUp;
        }

        public int newLevel() {
            return newLevel;
        }
    }

    private static PlayerSkillsData skills = new PlayerSkillsData();
    private static final List<XpDrop> XP_DROPS = new ArrayList<>();
    private static boolean hudVisible = true;

    private MineScapeNeoForgeClientState() {}

    public static PlayerSkillsData skills() {
        return skills;
    }

    public static boolean isHudVisible() {
        return hudVisible;
    }

    public static boolean toggleHud() {
        hudVisible = !hudVisible;
        return hudVisible;
    }

    public static void updateSkills(String serialized) {
        skills = PlayerSkillsData.deserialize(serialized);
    }

    public static void addXpDrop(String skillId, int xpGained, int oldLevel, int newLevel) {
        Skill skill = Skill.byId(skillId);
        if (skill == null) {
            return;
        }
        XP_DROPS.add(0, new XpDrop(skill, xpGained, newLevel > oldLevel, newLevel));
        while (XP_DROPS.size() > 6) {
            XP_DROPS.remove(XP_DROPS.size() - 1);
        }
    }

    public static List<XpDrop> activeXpDrops() {
        long now = System.currentTimeMillis();
        Iterator<XpDrop> iterator = XP_DROPS.iterator();
        while (iterator.hasNext()) {
            if (now - iterator.next().createdAtMs > 3200L) {
                iterator.remove();
            }
        }
        return List.copyOf(XP_DROPS);
    }

    public static void reset() {
        skills = new PlayerSkillsData();
        XP_DROPS.clear();
    }
}
