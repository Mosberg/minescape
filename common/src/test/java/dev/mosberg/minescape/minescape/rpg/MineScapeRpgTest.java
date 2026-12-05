package dev.mosberg.minescape.minescape.rpg;

import dev.mosberg.minescape.minescape.content.ModContent;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class MineScapeRpgTest {
    @Test
    void clientActionRulesAcceptKnownActionsAndRejectUnknownPayloads() {
        assertTrue(ClientActionRules.isValid("prayer", "thick_skin"));
        assertTrue(ClientActionRules.isValid("spell", "wind_strike"));
        assertTrue(ClientActionRules.isValid("buy", "air_rune"));
        assertTrue(ClientActionRules.isValid("fletch_bow", "oak_shortbow"));
        assertTrue(ClientActionRules.isValid("fletch_arrows", "iron_arrows"));

        assertFalse(ClientActionRules.isValid("prayer", "unknown"));
        assertFalse(ClientActionRules.isValid("spell", "unknown"));
        assertFalse(ClientActionRules.isValid("buy", "unknown"));
        assertFalse(ClientActionRules.isValid("fletch_bow", "iron_arrows"));
        assertFalse(ClientActionRules.isValid("unknown", "anything"));
        assertFalse(ClientActionRules.isValid(null, "anything"));
        assertFalse(ClientActionRules.isValid("buy", null));
        assertFalse(ClientActionRules.isValid("buy", " "));
        assertFalse(ClientActionRules.isValid("x".repeat(ClientActionRules.MAX_ACTION_LENGTH + 1), "air_rune"));
        assertFalse(ClientActionRules.isValid("buy", "x".repeat(ClientActionRules.MAX_ARGUMENT_LENGTH + 1)));
    }

    @Test
    void configLampLightLevelBoundsAndFallbackAreStable() {
        assertEquals(12, MineScapeConfigDefaults.LAMP_LIGHT_LEVEL_DEFAULT);
        assertEquals(0, MineScapeConfigDefaults.clampLampLightLevel(-1));
        assertEquals(15, MineScapeConfigDefaults.clampLampLightLevel(16));
        assertEquals(7, MineScapeConfigDefaults.parseLampLightLevel("7"));
        assertEquals(12, MineScapeConfigDefaults.parseLampLightLevel("invalid"));
    }

    @Test
    void englishLanguageCoversRegisteredContentAndCoreUiKeys() throws IOException {
        String language;
        try (InputStream stream = MineScapeRpgTest.class.getResourceAsStream(
                "/assets/minescape/lang/en_us.json")) {
            assertNotNull(stream);
            language = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }

        for (String id : ModContent.ALL_BLOCK_IDS) {
            assertTrue(
                    language.contains("\"block.minescape." + id + "\""),
                    "Missing English block name: " + id);
        }
        for (String id : ModContent.ALL_ITEM_IDS) {
            assertTrue(
                    language.contains("\"item.minescape." + id + "\""),
                    "Missing English item name: " + id);
        }
        assertTrue(language.contains("\"itemGroup.minescape\""));
        assertTrue(language.contains("\"key.minescape.skills\""));
        assertTrue(language.contains("\"key.minescape.assets\""));
    }

    @Test
    void contentTagsClassifyRegisteredItemsAndBlockHarvestTools() throws IOException {
        assertTagContains("/data/minescape/tags/item/ores.json",
            "minescape:copper_ore", "minescape:tin_ore", "minescape:runite_ore");
        assertTagContains("/data/minescape/tags/item/weapons.json",
            "minescape:abyssal_whip", "#minescape:bows");
        assertTagContains("/data/minecraft/tags/item/arrows.json",
            "minescape:bronze_arrows", "minescape:rune_arrows");
        assertTagContains("/data/minecraft/tags/block/mineable/pickaxe.json",
            "minescape:copper_ore_vein", "minescape:runite_ore_vein");
        assertTagContains("/data/minecraft/tags/block/mineable/shovel.json",
            "minescape:farming_patch");
    }

    private static void assertTagContains(String resourcePath, String... values) throws IOException {
        String tag;
        try (InputStream stream = MineScapeRpgTest.class.getResourceAsStream(resourcePath)) {
            assertNotNull(stream, "Missing tag resource: " + resourcePath);
            tag = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
        for (String value : values) {
            assertTrue(tag.contains("\"" + value + "\""),
                "Missing tag value " + value + " in " + resourcePath);
        }
    }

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
    void farmingPatchRulesOnlyPlantOnceGrowToMaturityAndRewardHarvests() {
        assertEquals(1, FarmingPatchRules.plant(0).orElseThrow());
        assertTrue(FarmingPatchRules.plant(1).isEmpty());
        assertEquals(2, FarmingPatchRules.grow(1));
        assertEquals(FarmingPatchRules.MAX_AGE, FarmingPatchRules.grow(FarmingPatchRules.MAX_AGE));
        assertFalse(FarmingPatchRules.canHarvest(FarmingPatchRules.MAX_AGE - 1));
        assertTrue(FarmingPatchRules.canHarvest(FarmingPatchRules.MAX_AGE));
        assertEquals(25, FarmingPatchRules.HARVEST_XP);
    }

    @Test
    void agilityCourseRequiresOrderedObstaclesAndPersistsLapProgress() {
        PlayerSkillsData data = new PlayerSkillsData();

        assertTrue(data.progressAgilityCourse("balance").isEmpty());
        PlayerSkillsData.AgilityCourseProgress rope =
            data.progressAgilityCourse("rope").orElseThrow();
        assertEquals(5, rope.xpReward());
        assertFalse(rope.lapCompleted());
        assertEquals(1, rope.nextStep());
        assertTrue(data.progressAgilityCourse("rope").isEmpty());

        PlayerSkillsData restored = PlayerSkillsData.deserialize(data.serialize());
        assertEquals(1, restored.getAgilityCourseStep());
        assertTrue(restored.progressAgilityCourse("wall").isEmpty());
        PlayerSkillsData.AgilityCourseProgress balance =
            restored.progressAgilityCourse("balance").orElseThrow();
        assertEquals(5, balance.xpReward());
        assertEquals(2, balance.nextStep());

        PlayerSkillsData.AgilityCourseProgress wall =
            restored.progressAgilityCourse("wall").orElseThrow();
        assertEquals(35, wall.xpReward());
        assertTrue(wall.lapCompleted());
        assertEquals(0, restored.getAgilityCourseStep());
    }

    @Test
    void thievingAttemptsEnforceLevelsChanceAndBoundedLoot() {
        ThievingRules.Attempt easySuccess =
            ThievingRules.attempt(ThievingRules.Difficulty.EASY, 1, 0, 2);
        assertEquals(ThievingRules.Outcome.SUCCESS, easySuccess.outcome());
        assertEquals(15, easySuccess.xpReward());
        assertEquals(3, easySuccess.coins());

        ThievingRules.Attempt missedAttempt =
            ThievingRules.attempt(ThievingRules.Difficulty.EASY, 1, 99, 0);
        assertEquals(ThievingRules.Outcome.FAILURE, missedAttempt.outcome());
        assertEquals(0, missedAttempt.xpReward());
        assertEquals(0, missedAttempt.coins());

        ThievingRules.Attempt underLevel =
            ThievingRules.attempt(ThievingRules.Difficulty.MEDIUM, 19, 0, 0);
        assertEquals(ThievingRules.Outcome.LEVEL_TOO_LOW, underLevel.outcome());

        ThievingRules.Attempt mediumSuccess =
            ThievingRules.attempt(ThievingRules.Difficulty.MEDIUM, 30, 69, 3);
        assertEquals(ThievingRules.Outcome.SUCCESS, mediumSuccess.outcome());
        assertEquals(5, mediumSuccess.coins());
        assertTrue(ThievingRules.difficulty("unknown").isEmpty());
        assertEquals(40, ThievingRules.PICKPOCKET_COOLDOWN_TICKS);
        assertThrows(IllegalArgumentException.class,
            () -> ThievingRules.attempt(ThievingRules.Difficulty.EASY, 1, 100, 0));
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
        String[] parts = original.serialize().split("\\|", -1);
        String serializedV1 = "v1|" + String.join("|", Arrays.copyOfRange(parts, 1, 10));

        PlayerSkillsData restored = PlayerSkillsData.deserialize(serializedV1);

        assertEquals(original.getXp(Skill.MINING), restored.getXp(Skill.MINING));
        assertFalse(restored.hasSlayerTask());
        assertEquals("v4|", restored.serialize().substring(0, 3));
    }

    @Test
    void questProgressCompletesAndRewardsOnlyOnceAcrossPersistence() {
        PlayerSkillsData data = new PlayerSkillsData();
        QuestCatalog.Quest quest = QuestCatalog.find("a_copper_beginning").orElseThrow();

        assertFalse(data.startQuest("unknown"));
        assertTrue(data.startQuest(quest.id()));
        assertFalse(data.startQuest(quest.id()));
        assertTrue(data.progressQuest("minecraft:stone").isEmpty());

        PlayerSkillsData restored = PlayerSkillsData.deserialize(data.serialize());
        assertEquals(0, restored.getActiveQuestProgress());
        assertFalse(restored.isQuestCompleted(quest.id()));
        for (int i = 0; i < quest.targetCount() - 1; i++) {
            PlayerSkillsData.QuestProgress progress =
                    restored.progressQuest(quest.targetBlockId()).orElseThrow();
            assertEquals(i + 1, progress.progress());
            assertFalse(progress.completed());
        }

        PlayerSkillsData.QuestProgress completed =
                restored.progressQuest(quest.targetBlockId()).orElseThrow();
        assertTrue(completed.completed());
        assertEquals(quest.targetCount(), completed.progress());
        PlayerSkillsData.LevelUpResult reward = restored.addXp(
                completed.quest().rewardSkill(), completed.quest().rewardXp());
        assertEquals(completed.quest().rewardXp(), reward.xpGained());
        assertFalse(restored.hasActiveQuest());
        assertTrue(restored.isQuestCompleted(quest.id()));
        assertTrue(restored.progressQuest(quest.targetBlockId()).isEmpty());
        assertFalse(restored.startQuest(quest.id()));
        assertTrue(PlayerSkillsData.deserialize(restored.serialize()).isQuestCompleted(quest.id()));
    }

    @Test
    void playerDataMigratesV2ProfilesWithoutQuestState() {
        PlayerSkillsData original = new PlayerSkillsData();
        String[] parts = original.serialize().split("\\|", -1);
        String serializedV2 = "v2|" + String.join("|", Arrays.copyOfRange(parts, 1, 12));

        PlayerSkillsData restored = PlayerSkillsData.deserialize(serializedV2);

        assertFalse(restored.hasActiveQuest());
        assertTrue(restored.getCompletedQuestIds().isEmpty());
        assertEquals("v4|", restored.serialize().substring(0, 3));
    }

    @Test
    void playerDataMigratesV3ProfilesWithoutAgilityCourseState() {
        PlayerSkillsData original = new PlayerSkillsData();
        original.startQuest("a_copper_beginning");
        String[] parts = original.serialize().split("\\|", -1);
        String serializedV3 = "v3|" + String.join("|", Arrays.copyOfRange(parts, 1, 15));

        PlayerSkillsData restored = PlayerSkillsData.deserialize(serializedV3);

        assertTrue(restored.hasActiveQuest());
        assertEquals(0, restored.getAgilityCourseStep());
        assertEquals("v4|", restored.serialize().substring(0, 3));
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
