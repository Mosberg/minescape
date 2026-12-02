package dev.mosberg.minescape.minescape.rpg;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MineScapeRpgTest {
    @Test
    void xpTableMatchesAuthenticRunescapeCurve() {
        assertEquals(0, XpTable.xpForLevel(1));
        assertEquals(83, XpTable.xpForLevel(2));
        assertEquals(1154, XpTable.xpForLevel(10));
        assertEquals(13_034_431, XpTable.xpForLevel(99));

        assertEquals(1, XpTable.levelForXp(0));
        assertEquals(1, XpTable.levelForXp(82));
        assertEquals(2, XpTable.levelForXp(83));
        assertEquals(10, XpTable.levelForXp(1154));
        assertEquals(99, XpTable.levelForXp(13_034_431));
        assertEquals(99, XpTable.levelForXp(200_000_000));
    }

    @Test
    void combatLevelStartsAtThreeAndScalesWithStats() {
        PlayerSkillsData fresh = new PlayerSkillsData();
        assertEquals(10, fresh.getLevel(Skill.HITPOINTS));
        assertEquals(1, fresh.getLevel(Skill.ATTACK));
        assertEquals(3, fresh.getCombatLevel());
        assertEquals(19, fresh.getTotalLevel());

        // Maxed combat (99 all combat stats) = 126
        for (Skill skill : new Skill[]{Skill.ATTACK, Skill.STRENGTH, Skill.DEFENCE, Skill.HITPOINTS, Skill.PRAYER, Skill.MAGIC}) {
            fresh.setXp(skill, XpTable.xpForLevel(99));
        }
        assertEquals(126, fresh.getCombatLevel());
    }

    @Test
    void levelingAndSerializationRoundTrip() {
        PlayerSkillsData data = new PlayerSkillsData();
        PlayerSkillsData.LevelUpResult res = data.addXp(Skill.MINING, 100);
        assertTrue(res.leveledUp());
        assertEquals(1, res.oldLevel());
        assertEquals(2, res.newLevel());

        data.addXp(Skill.PRAYER, XpTable.xpForLevel(43));
        assertTrue(data.setActivePrayer(PrayerType.PROTECT_FROM_MELEE));
        data.addCoins(15_000L);
        assertTrue(data.spendCoins(500L));
        data.setLodestone(100, 65, -200, "minecraft:overworld");

        String serialized = data.serialize();
        PlayerSkillsData restored = PlayerSkillsData.deserialize(serialized);

        assertEquals(data.getXp(Skill.MINING), restored.getXp(Skill.MINING));
        assertEquals(43, restored.getLevel(Skill.PRAYER));
        assertEquals(PrayerType.PROTECT_FROM_MELEE, restored.getActivePrayer());
        assertEquals(14_525L, restored.getCoins());
        assertTrue(restored.hasLodestone());
        assertEquals(100, restored.getLodestoneX());
        assertEquals(65, restored.getLodestoneY());
        assertEquals(-200, restored.getLodestoneZ());
    }

    @Test
    void economyValuesAndShopCatalogAreValid() {
        assertEquals(15360, MineScapeEconomy.highAlchemyValue("rune_scimitar"));
        assertEquals(60000, MineScapeEconomy.highAlchemyValue("dragon_scimitar"));
        assertNotNull(MineScapeEconomy.getOffer("abyssal_whip"));
        assertTrue(MineScapeEconomy.shopOffers().size() >= 10);
    }
}
