package dev.mosberg.minescape.minescape.fabric.client;

import dev.mosberg.minescape.minescape.rpg.PlayerSkillsData;
import dev.mosberg.minescape.minescape.rpg.Skill;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Client-side cache of the local player's RuneScape profile and floating XP drops. */
public final class MineScapeClientState {
    public static final class XpDrop {
        public final Skill skill;
        public final int xpGained;
        public final boolean leveledUp;
        public final int newLevel;
        public final long createdAtMs;

        public XpDrop(Skill skill, int xpGained, boolean leveledUp, int newLevel) {
            this.skill = skill;
            this.xpGained = xpGained;
            this.leveledUp = leveledUp;
            this.newLevel = newLevel;
            this.createdAtMs = System.currentTimeMillis();
        }
    }

    private static PlayerSkillsData skills = new PlayerSkillsData();
    private static final List<XpDrop> XP_DROPS = new ArrayList<>();
    private static boolean hudVisible = true;

    private MineScapeClientState() {}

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
        synchronized (XP_DROPS) {
            XP_DROPS.add(0, new XpDrop(skill, xpGained, newLevel > oldLevel, newLevel));
            while (XP_DROPS.size() > 6) {
                XP_DROPS.remove(XP_DROPS.size() - 1);
            }
        }
    }

    public static List<XpDrop> activeXpDrops() {
        long now = System.currentTimeMillis();
        synchronized (XP_DROPS) {
            Iterator<XpDrop> it = XP_DROPS.iterator();
            while (it.hasNext()) {
                if (now - it.next().createdAtMs > 3200L) {
                    it.remove();
                }
            }
            return List.copyOf(XP_DROPS);
        }
    }
}
