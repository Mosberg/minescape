package dev.mosberg.minescape.minescape.rpg;

import org.junit.jupiter.api.Test;

import java.util.Random;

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
        assertEquals(33, fresh.getTotalLevel()); // 23 skills at level 1 + Hitpoints at level 10

        // Maxed combat (99 all combat stats) = 126
        for (Skill skill : new Skill[]{Skill.ATTACK, Skill.STRENGTH, Skill.DEFENCE, Skill.HITPOINTS, Skill.PRAYER, Skill.MAGIC}) {
            fresh.setXp(skill, XpTable.xpForLevel(99));
        }
        assertEquals(126, fresh.getCombatLevel());
    }

    @Test
    void rangedCombatLevelAndCombatRollsUseOsrsFormulas() {
        assertEquals(109, XpTable.combatLevel(1, 1, 99, 99, 99, 99, 1));
        assertEquals(0.0, CombatCalculator.hitChance(0, 0));
        assertEquals(100.0 / 202.0, CombatCalculator.hitChance(100, 100));
        assertEquals(0.5, CombatCalculator.hitChance(101, 100));
        assertEquals(110 * (58 + 64), CombatCalculator.maxAttackRoll(110, 58));
        assertEquals(107 * (64 + 64), CombatCalculator.defenceRoll(107, 64));
        assertEquals(25, CombatCalculator.baseMaxHit(110, 80));
        assertEquals(27, CombatCalculator.baseRangedMaxHit(107, 100));
        assertEquals(2, CombatCalculator.applyPvpProtection(4));
        assertEquals(1, CombatCalculator.rollDamage(5, new Random() {
            @Override
            public long nextLong(long bound) {
                return 0;
            }
        }, true));
        assertEquals(0, CombatCalculator.rollDamage(5, new Random(0), false));
        assertEquals(Integer.MAX_VALUE, CombatCalculator.rollDamage(Integer.MAX_VALUE, new Random() {
            @Override
            public long nextLong(long bound) {
                return bound - 1;
            }
        }, true));
    }

    @Test
    void rangedArrowsScaleDamageBySkillAndArrowTier() {
        assertEquals(7, RangedCombatRules.arrowStrengthBonus("bronze_arrows"));
        assertEquals(49, RangedCombatRules.arrowStrengthBonus("rune_arrows"));
        assertEquals(1.0 / 3.0, RangedCombatRules.arrowBaseDamage(1, "bronze_arrows"), 0.0001);
        assertTrue(RangedCombatRules.arrowBaseDamage(99, "rune_arrows")
            > RangedCombatRules.arrowBaseDamage(99, "bronze_arrows"));
        assertTrue(RangedCombatRules.arrowBaseDamage(99, "bronze_arrows")
            > RangedCombatRules.arrowBaseDamage(1, "bronze_arrows"));
        assertTrue(RangedCombatRules.isMineScapeBow("minescape:magic_shortbow"));
        assertFalse(RangedCombatRules.isMineScapeBow("minecraft:magic_shortbow"));
        assertFalse(RangedCombatRules.isMineScapeBow("minescape:bow"));
        assertThrows(IllegalArgumentException.class,
            () -> RangedCombatRules.arrowStrengthBonus("unrecognized_arrows"));
        assertThrows(IllegalArgumentException.class,
            () -> RangedCombatRules.arrowBaseDamage(0, "bronze_arrows"));
    }

    @Test
    void meleeHitAndMissXpAreConsistent() {
        assertEquals(new MeleeCombatRules.XpAward(2, 0, 0), MeleeCombatRules.xpForAttack(false));
        assertEquals(new MeleeCombatRules.XpAward(4, 4, 2), MeleeCombatRules.xpForAttack(true));
    }

    @Test
    void meleeAttacksRespectOneRunescapeCombatTickCooldown() {
        assertEquals(12, MeleeCombatRules.ATTACK_COOLDOWN_TICKS);
        MeleeCombatState state = new MeleeCombatState();

        assertTrue(state.tryStartAttack(100, MeleeCombatRules.ATTACK_COOLDOWN_TICKS));
        assertFalse(state.tryStartAttack(111, MeleeCombatRules.ATTACK_COOLDOWN_TICKS));
        assertTrue(state.tryStartAttack(112, MeleeCombatRules.ATTACK_COOLDOWN_TICKS));
        assertThrows(IllegalArgumentException.class, () -> state.tryStartAttack(124, 0));
    }

    @Test
    void npcDefenceFallbackScalesWithMaxHealthAndIsBounded() {
        assertEquals(1, MeleeCombatRules.npcDefenceLevel(0));
        assertEquals(1, MeleeCombatRules.npcDefenceLevel(1));
        assertEquals(10, MeleeCombatRules.npcDefenceLevel(20));
        assertEquals(99, MeleeCombatRules.npcDefenceLevel(2_000));
        assertEquals(1, MeleeCombatRules.npcDefenceLevel(Double.NaN));
    }

    @Test
    void slayerTasksRequireLevelsTrackMatchingKillsAndPersistProgress() {
        PlayerSkillsData data = new PlayerSkillsData();
        SlayerTaskCatalog.Task zombieTask = SlayerTaskCatalog.find("zombie").orElseThrow();
        SlayerTaskCatalog.Task endermanTask = SlayerTaskCatalog.find("enderman").orElseThrow();

        assertFalse(data.assignSlayerTask(endermanTask));
        assertTrue(data.assignSlayerTask(zombieTask));
        assertFalse(data.assignSlayerTask(zombieTask));
        assertTrue(data.progressSlayerTask("minecraft:skeleton").isEmpty());

        PlayerSkillsData.SlayerTaskProgress firstKill =
            data.progressSlayerTask("minecraft:zombie").orElseThrow();
        assertEquals(9, firstKill.remaining());
        assertFalse(firstKill.completed());
        assertEquals(20, firstKill.task().xpPerKill());

        PlayerSkillsData restored = PlayerSkillsData.deserialize(data.serialize());
        assertEquals("zombie", restored.getSlayerTaskId());
        assertEquals(9, restored.getSlayerTaskRemaining());
        for (int i = 0; i < 9; i++) {
            PlayerSkillsData.SlayerTaskProgress progress =
                restored.progressSlayerTask("minecraft:zombie").orElseThrow();
            assertEquals(8 - i, progress.remaining());
            assertEquals(i == 8, progress.completed());
        }
        assertFalse(restored.hasSlayerTask());
        assertTrue(restored.progressSlayerTask("minecraft:zombie").isEmpty());
    }

    @Test
    void playerDataMigratesV1ProfilesWithoutSlayerState() {
        PlayerSkillsData original = new PlayerSkillsData();
        original.addXp(Skill.MINING, 100);
        String serializedV2 = original.serialize();
        int taskFieldSeparator = serializedV2.lastIndexOf('|', serializedV2.lastIndexOf('|') - 1);
        String serializedV1 = "v1|" + serializedV2.substring(3, taskFieldSeparator);

        PlayerSkillsData restored = PlayerSkillsData.deserialize(serializedV1);

        assertEquals(original.getXp(Skill.MINING), restored.getXp(Skill.MINING));
        assertFalse(restored.hasSlayerTask());
        assertEquals("v2|", restored.serialize().substring(0, 3));
    }

    @Test
    void meleeWeaponProfilesShareRequirementsBonusesAndStyles() {
        MeleeWeaponRules.Profile bronze = MeleeWeaponRules.profileFor("minescape:bronze_scimitar").orElseThrow();
        assertEquals(1, bronze.requiredAttackLevel());
        assertEquals(14, bronze.attackBonus());
        assertEquals(3, bronze.strengthBonus());
        assertEquals(CombatCalculator.CombatStyle.MELEE_SLASH, bronze.combatStyle());

        MeleeWeaponRules.Profile whip = MeleeWeaponRules.profileFor("minescape:abyssal_whip").orElseThrow();
        assertEquals(70, whip.requiredAttackLevel());
        assertEquals(70, whip.attackBonus());
        assertEquals(42, whip.strengthBonus());
        assertTrue(MeleeWeaponRules.profileFor("minecraft:bronze_scimitar").isEmpty());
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
    void xpAndCoinsClampWithoutReportingOrCreatingOverflow() {
        PlayerSkillsData data = new PlayerSkillsData();
        data.setXp(Skill.MINING, XpTable.MAX_XP - 1);

        PlayerSkillsData.LevelUpResult result = data.addXp(Skill.MINING, 10);
        assertEquals(1, result.xpGained());
        assertEquals(XpTable.MAX_XP, data.getXp(Skill.MINING));
        assertEquals(0, data.addXp(Skill.MINING, 10).xpGained());

        data.addCoins(Long.MAX_VALUE);
        assertEquals(Long.MAX_VALUE / 2, data.getCoins());
        assertTrue(data.spendCoins(Long.MAX_VALUE / 2));
        assertEquals(0L, data.getCoins());
    }

    @Test
    void invalidSerializedNumbersFallBackToFreshProfile() {
        PlayerSkillsData restored = PlayerSkillsData.deserialize("v1|not-a-number|1|none|25|0|0|0|0|minecraft:overworld");

        assertEquals(1, restored.getLevel(Skill.MINING));
        assertEquals(25L, restored.getCoins());
    }

    @Test
    void economyValuesAndShopCatalogAreValid() {
        assertEquals(15360, MineScapeEconomy.highAlchemyValue("rune_scimitar"));
        assertEquals(60000, MineScapeEconomy.highAlchemyValue("dragon_scimitar"));
        assertNotNull(MineScapeEconomy.getOffer("abyssal_whip"));
        assertTrue(MineScapeEconomy.shopOffers().size() >= 10);
    }

    @Test
    void fishingAndCookingXpOnlyAwardForTheirExpectedOutputs() {
        assertEquals(10, SkillActivityXp.fishingXp("cod", true, 1));
        assertEquals(30, SkillActivityXp.fishingXp("cod", true, 3));
        assertEquals(0, SkillActivityXp.fishingXp("stick", false, 1));

        assertEquals(10, SkillActivityXp.cookingXp("cooked_cod", true, 1));
        assertEquals(20, SkillActivityXp.cookingXp("cooked_cod", true, 2));
        assertEquals(0, SkillActivityXp.cookingXp("iron_ingot", false, 1));
    }
}
