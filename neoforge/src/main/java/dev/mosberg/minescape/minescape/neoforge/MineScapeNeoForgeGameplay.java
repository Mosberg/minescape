package dev.mosberg.minescape.minescape.neoforge;

import java.util.Map;
import java.util.WeakHashMap;

import java.util.Map;

import dev.mosberg.minescape.minescape.Constants;
import dev.mosberg.minescape.minescape.neoforge.network.MineScapeNetworking;
import dev.mosberg.minescape.minescape.rpg.CombatCalculator;
import dev.mosberg.minescape.minescape.rpg.FletchingRecipes;
import dev.mosberg.minescape.minescape.rpg.MineScapeEconomy;
import dev.mosberg.minescape.minescape.rpg.MeleeCombatRules;
import dev.mosberg.minescape.minescape.rpg.MeleeWeaponRules;
import dev.mosberg.minescape.minescape.rpg.PlayerSkillsData;
import dev.mosberg.minescape.minescape.rpg.QuestCatalog;
import dev.mosberg.minescape.minescape.rpg.RangedCombatRules;
import dev.mosberg.minescape.minescape.rpg.PrayerType;
import dev.mosberg.minescape.minescape.rpg.RunecraftingCatalog;
import dev.mosberg.minescape.minescape.rpg.SlayerTaskCatalog;
import dev.mosberg.minescape.minescape.rpg.Skill;
import dev.mosberg.minescape.minescape.rpg.SkillActivityXp;
import dev.mosberg.minescape.minescape.rpg.SpellType;
import dev.mosberg.minescape.minescape.rpg.ThievingRules;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Core server-side RuneScape gameplay mechanics on NeoForge.
 */
public final class MineScapeNeoForgeGameplay {
    private static final Map<ServerPlayer, Long> PICKPOCKET_COOLDOWNS = new WeakHashMap<>();

    enum FletchingFailure {
        NONE,
        UNKNOWN_RECIPE,
        WRONG_CATEGORY,
        LEVEL_TOO_LOW,
        MISSING_MATERIALS
    }

    record FletchingResult(
            FletchingFailure failure,
            FletchingRecipes.Recipe recipe,
            PlayerSkillsData.LevelUpResult xpResult,
            ItemStack remainder) {
        boolean succeeded() {
            return failure == FletchingFailure.NONE;
        }
    }

    enum RunecraftingFailure {
        NONE,
        UNKNOWN_RECIPE,
        LEVEL_TOO_LOW,
        MISSING_ESSENCE
    }

    record RunecraftingResult(
            RunecraftingFailure failure,
            RunecraftingCatalog.Recipe recipe,
            PlayerSkillsData.LevelUpResult xpResult,
            ItemStack remainder) {
        boolean succeeded() {
            return failure == RunecraftingFailure.NONE;
        }
    }

    private static final Map<String, Integer> ORE_MINING_LEVELS = Map.of(
            "copper_ore_vein", 1,
            "tin_ore_vein", 1,
            "mithril_ore_vein", 55,
            "adamantite_ore_vein", 70,
            "runite_ore_vein", 85);

    private static final Map<String, Integer> ORE_MINING_XP = Map.of(
            "copper_ore_vein", 18,
            "tin_ore_vein", 18,
            "mithril_ore_vein", 80,
            "adamantite_ore_vein", 95,
            "runite_ore_vein", 125);

    private static int tickCounter = 0;

    private MineScapeNeoForgeGameplay() {
    }

    public static PlayerSkillsData getSkills(ServerPlayer player) {
        return PlayerSkillsData.deserialize(player.getData(MineScapeNeoForge.SKILLS_DATA.get()));
    }

    public static void saveSkills(ServerPlayer player, PlayerSkillsData data) {
        player.setData(MineScapeNeoForge.SKILLS_DATA.get(), data.serialize());
        MineScapeNetworking.sendSkills(player, data);
    }

    public static PlayerSkillsData.LevelUpResult awardXp(ServerPlayer player, Skill skill, int amount) {
        PlayerSkillsData data = getSkills(player);
        PlayerSkillsData.LevelUpResult result = data.addXp(skill, amount);
        saveSkills(player, data);
        showXpAward(player, skill, result);
        return result;
    }

    private static void showXpAward(
            ServerPlayer player, Skill skill, PlayerSkillsData.LevelUpResult result) {
        if (result.xpGained() > 0) {
            MineScapeNetworking.sendXpDrop(player, skill, result.xpGained(), result.oldLevel(), result.newLevel());
        }
        if (result.leveledUp()) {
            player.sendSystemMessage(Component.literal(
                    "Congratulations, you just advanced a " + skill.displayName()
                            + " level! Your " + skill.displayName() + " level is now " + result.newLevel() + ".")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS,
                    0.8f, 1.1f);
        }
    }

    public static boolean canUseBow(ServerPlayer player, int requiredFletchingLevel) {
        int fletchingLevel = getSkills(player).getLevel(Skill.FLETCHING);
        if (fletchingLevel >= requiredFletchingLevel) {
            return true;
        }
        player.sendSystemMessage(Component.literal(
                "You need Fletching level " + requiredFletchingLevel + " to use this bow.")
                .withStyle(ChatFormatting.RED));
        return false;
    }

    public static void awardRangedHitXp(DamageSource source) {
        if (!(source.getEntity() instanceof ServerPlayer player)
                || !(source.getDirectEntity() instanceof AbstractArrow arrow)
                || !RangedCombatRules.isMineScapeBow(
                        BuiltInRegistries.ITEM.getKey(arrow.getWeaponItem().getItem()).toString())) {
            return;
        }
        awardXp(player, Skill.RANGED, 4);
        awardXp(player, Skill.HITPOINTS, 2);
    }

    public static void onServerTick(MinecraftServer server) {
        tickCounter++;
        if (tickCounter % 40 != 0) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            PlayerSkillsData data = getSkills(player);
            PrayerType active = data.getActivePrayer();
            if (active != PrayerType.NONE) {
                boolean stillActive = data.drainPrayer(active.drainPerInterval());
                if (!stillActive) {
                    player.sendSystemMessage(Component.literal(
                            "You have run out of Prayer points. Recharge at a Prayer Altar.")
                            .withStyle(ChatFormatting.RED));
                }
                saveSkills(player, data);
            }
        }
    }

    public static boolean canBreakBlock(ServerPlayer player, BlockState state) {
        Identifier blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (Constants.MOD_ID.equals(blockId.getNamespace())) {
            Integer req = ORE_MINING_LEVELS.get(blockId.getPath());
            if (req != null && getSkills(player).getLevel(Skill.MINING) < req) {
                player.sendSystemMessage(Component.literal(
                        "You need Mining level " + req + " to mine this ore vein.")
                        .withStyle(ChatFormatting.RED));
                return false;
            }
        }
        return true;
    }

    public static void onBlockBroken(ServerPlayer player, BlockState state) {
        Identifier blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        progressQuest(player, blockId.toString());
        if (Constants.MOD_ID.equals(blockId.getNamespace())) {
            Integer xp = ORE_MINING_XP.get(blockId.getPath());
            if (xp != null) {
                awardXp(player, Skill.MINING, xp);
                return;
            }
        }
        Block block = state.getBlock();
        if (state.is(BlockTags.LOGS)) {
            awardWoodcuttingXp(player, state);
        } else if (block == Blocks.COAL_ORE || block == Blocks.DEEPSLATE_COAL_ORE) {
            awardXp(player, Skill.MINING, 50);
        } else if (block == Blocks.IRON_ORE || block == Blocks.DEEPSLATE_IRON_ORE) {
            awardXp(player, Skill.MINING, 35);
        } else if (block == Blocks.COPPER_ORE || block == Blocks.DEEPSLATE_COPPER_ORE) {
            awardXp(player, Skill.MINING, 18);
        } else if (block == Blocks.GOLD_ORE || block == Blocks.DEEPSLATE_GOLD_ORE) {
            awardXp(player, Skill.MINING, 65);
        } else if (block == Blocks.DIAMOND_ORE || block == Blocks.DEEPSLATE_DIAMOND_ORE) {
            awardXp(player, Skill.MINING, 105);
        }
    }

    public static boolean startQuest(ServerPlayer player, String questId) {
        QuestCatalog.Quest quest = QuestCatalog.find(questId).orElse(null);
        if (quest == null) {
            player.sendSystemMessage(Component.literal("Unknown quest. Use /minescape quest to see available quests.")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        PlayerSkillsData data = getSkills(player);
        if (!data.startQuest(questId)) {
            player.sendSystemMessage(Component.literal(
                    data.isQuestCompleted(questId)
                            ? "You have already completed that quest."
                            : "Finish your active quest before starting another.")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        saveSkills(player, data);
        player.sendSystemMessage(Component.literal("Quest started: " + quest.name())
                .withStyle(ChatFormatting.GREEN));
        player.sendSystemMessage(Component.literal(
                "Objective: mine " + quest.targetCount() + " MineScape copper ore veins.")
                .withStyle(ChatFormatting.YELLOW));
        return true;
    }

    private static void progressQuest(ServerPlayer player, String targetBlockId) {
        PlayerSkillsData data = getSkills(player);
        data.progressQuest(targetBlockId).ifPresent(progress -> {
            if (progress.completed()) {
                PlayerSkillsData.LevelUpResult reward = data.addXp(
                        progress.quest().rewardSkill(), progress.quest().rewardXp());
                saveSkills(player, data);
                showXpAward(player, progress.quest().rewardSkill(), reward);
                player.sendSystemMessage(Component.literal("Quest complete: " + progress.quest().name())
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            } else {
                saveSkills(player, data);
                player.sendSystemMessage(Component.literal(
                        progress.quest().name() + ": " + progress.progress() + "/" + progress.quest().targetCount())
                        .withStyle(ChatFormatting.YELLOW));
            }
        });
    }

    /**
     * Award Woodcutting XP based on tree type, matching OSRS progression where
     * higher-tier trees require higher Woodcutting levels and give more XP.
     */
    private static void awardWoodcuttingXp(ServerPlayer player, BlockState state) {
        String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        int xp = switch (path) {
            case "oak_log", "stripped_oak_log" -> 25;
            case "spruce_log", "stripped_spruce_log" -> 25;
            case "birch_log", "stripped_birch_log" -> 25;
            case "jungle_log", "stripped_jungle_log" -> 30;
            case "acacia_log", "stripped_acacia_log" -> 35;
            case "dark_oak_log", "stripped_dark_oak_log" -> 40;
            case "mangrove_log", "stripped_mangrove_log" -> 45;
            case "cherry_log", "stripped_cherry_log" -> 50;
            default -> 25;
        };
        awardXp(player, Skill.WOODCUTTING, xp);
    }

    public static void onPlayerAttackEntity(ServerPlayer player, Entity target) {
        if (!(target instanceof LivingEntity living)) {
            return;
        }
        ItemStack held = player.getMainHandItem();
        Identifier itemId = BuiltInRegistries.ITEM.getKey(held.getItem());
        PlayerSkillsData data = getSkills(player);
        MeleeWeaponRules.Profile weapon = MeleeWeaponRules.profileFor(itemId.toString()).orElse(null);
        if (weapon != null && data.getLevel(Skill.ATTACK) < weapon.requiredAttackLevel()) {
            player.sendSystemMessage(Component.literal(
                    "You need Attack level " + weapon.requiredAttackLevel() + " to wield this weapon effectively!")
                    .withStyle(ChatFormatting.RED));
            return;
        }
        if (!player.getData(MineScapeNeoForge.MELEE_COMBAT_STATE.get()).tryStartAttack(
                player.level().getGameTime(), MeleeCombatRules.ATTACK_COOLDOWN_TICKS)) {
            return;
        }

        int attackLevel = data.getLevel(Skill.ATTACK);
        int strengthLevel = data.getLevel(Skill.STRENGTH);
        double attackPrayerMultiplier = 1.0;
        double strengthPrayerMultiplier = 1.0;
        switch (data.getActivePrayer()) {
            case CLARITY_OF_THOUGHT -> attackPrayerMultiplier = 1.05;
            case SUPERHUMAN_STRENGTH -> strengthPrayerMultiplier = 1.10;
            case BURST_OF_STRENGTH -> strengthPrayerMultiplier = 1.05;
            default -> {
            }
        }

        CombatCalculator.Stance stance = CombatCalculator.Stance.ACCURATE;
        int weaponAttackBonus = weapon == null ? 0 : weapon.attackBonus();
        int weaponStrengthBonus = weapon == null ? 0 : weapon.strengthBonus();
        int effectiveAttack = CombatCalculator.effectiveAttackLevel(
                attackLevel, attackPrayerMultiplier, stance, 0);
        int attackRoll = CombatCalculator.maxAttackRoll(effectiveAttack, weaponAttackBonus);

        int targetDefence = MeleeCombatRules.npcDefenceLevel(living.getMaxHealth());
        double defencePrayerMultiplier = 1.0;
        if (target instanceof ServerPlayer targetPlayer) {
            PlayerSkillsData targetData = getSkills(targetPlayer);
            targetDefence = targetData.getLevel(Skill.DEFENCE);
            if (targetData.getActivePrayer() == PrayerType.THICK_SKIN) {
                defencePrayerMultiplier = 1.05;
            }
        }
        int effectiveDefence = CombatCalculator.effectiveDefenceLevel(
                targetDefence, defencePrayerMultiplier, stance);
        int defenceRoll = CombatCalculator.defenceRoll(effectiveDefence, living.getArmorValue());
        double hitChance = CombatCalculator.hitChance(attackRoll, defenceRoll);
        java.util.Random random = new java.util.Random(player.level().getRandom().nextLong());
        if (!CombatCalculator.rollHit(hitChance, random)) {
            player.sendSystemMessage(Component.literal("You miss!").withStyle(ChatFormatting.GRAY));
            awardMeleeCombatXp(player, false);
            return;
        }

        int effectiveStrength = (int) Math.floor(strengthLevel * strengthPrayerMultiplier)
                + stance.strengthBonus + 8;
        int maxHit = CombatCalculator.baseMaxHit(effectiveStrength, weaponStrengthBonus);
        if (target instanceof ServerPlayer targetPlayer
                && getSkills(targetPlayer).getActivePrayer() == PrayerType.PROTECT_FROM_MELEE) {
            maxHit = CombatCalculator.applyPvpProtection(maxHit);
        }
        int damage = CombatCalculator.rollDamage(maxHit, random, true);
        if (damage > 0 && living.isAlive()
                && living.hurtServer((ServerLevel) player.level(), player.damageSources().playerAttack(player), damage)) {
            player.sendSystemMessage(Component.literal("You hit " + damage + " damage!")
                    .withStyle(ChatFormatting.GREEN));
            awardMeleeCombatXp(player, true);
        }
    }

    private static void awardMeleeCombatXp(ServerPlayer player, boolean hit) {
        MeleeCombatRules.XpAward xp = MeleeCombatRules.xpForAttack(hit);
        if (xp.attack() > 0) {
            awardXp(player, Skill.ATTACK, xp.attack());
        }
        if (xp.strength() > 0) {
            awardXp(player, Skill.STRENGTH, xp.strength());
        }
        if (xp.hitpoints() > 0) {
            awardXp(player, Skill.HITPOINTS, xp.hitpoints());
        }
    }

    public static float modifyIncomingDamage(ServerPlayer player, DamageSource source, float amount) {
        PrayerType prayer = getSkills(player).getActivePrayer();
        if (prayer == PrayerType.PROTECT_FROM_MELEE
                && source.getEntity() != null
                && source.getEntity() == source.getDirectEntity()
                && !(source.getEntity() instanceof ServerPlayer)) {
            return 0.0f;
        }
        return amount;
    }

    public static boolean blocksIncomingDamage(ServerPlayer player, DamageSource source) {
        return modifyIncomingDamage(player, source, 1.0f) == 0.0f;
    }

    public static void onMobKilled(ServerPlayer killer, LivingEntity killed) {
        if (!(killed instanceof Monster)) {
            return;
        }
        Level level = killer.level();
        BlockPos pos = killed.blockPosition();
        int coinCount = 5 + level.getRandom().nextInt(21);
        level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                new ItemStack(item("gold_coins"), coinCount)));
        level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                new ItemStack(item("bones"), 1)));
        String entityId = BuiltInRegistries.ENTITY_TYPE.getKey(killed.getType()).toString();
        PlayerSkillsData data = getSkills(killer);
        data.progressSlayerTask(entityId).ifPresent(progress -> {
            saveSkills(killer, data);
            awardXp(killer, Skill.SLAYER, progress.task().xpPerKill());
            if (progress.completed()) {
                killer.sendSystemMessage(Component.literal("Slayer task complete: ")
                        .append(Component.translatable(progress.task().entityTranslationKey()))
                        .withStyle(ChatFormatting.GOLD));
            } else {
                killer.sendSystemMessage(Component.literal(
                        "Slayer task progress: " + progress.remaining() + " kills remaining.")
                        .withStyle(ChatFormatting.YELLOW));
            }
        });
    }

    public static boolean assignSlayerTask(ServerPlayer player, String taskId) {
        SlayerTaskCatalog.Task task = SlayerTaskCatalog.find(taskId).orElse(null);
        if (task == null) {
            player.sendSystemMessage(Component.literal("Unknown Slayer task. Use /minescape slayer tasks.")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        PlayerSkillsData data = getSkills(player);
        if (data.hasSlayerTask()) {
            player.sendSystemMessage(Component.literal("Complete your active Slayer task first.")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        if (!data.assignSlayerTask(task)) {
            player.sendSystemMessage(Component.literal(
                    "You need Slayer level " + task.requiredSlayerLevel() + " for that task.")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        saveSkills(player, data);
        player.sendSystemMessage(Component.literal("Slayer task assigned: ")
                .append(Component.translatable(task.entityTranslationKey()))
                .append(Component.literal(" (" + task.killCount() + " kills)."))
                .withStyle(ChatFormatting.GREEN));
        return true;
    }

    /**
     * Award Herblore XP when cleaned grimy herbs.
     * Cleaning herbs awards Herblore XP based on herb type.
     */
    public static void onHerbCleaned(ServerPlayer player, Item herbItem) {
        String herbPath = BuiltInRegistries.ITEM.getKey(herbItem).getPath();
        int xp = switch (herbPath) {
            case "ranarr_white_leguard", "marentill", "tarromin", "harralander", "irit" -> 5;
            case "kwirius", "ferntube" -> 10;
            default -> 1;
        };
        awardXp(player, Skill.HERBLORE, xp);
    }

    /**
     * Award Herblore XP from secondary herb sources.
     * Some herbs can be obtained from monster drops or other activities.
     */
    public static void onHerbSecondaryXp(ServerPlayer player, String herbPath, int amount) {
        int xp = switch (herbPath) {
            case "ranarr_white_leguard", "marentill", "tarromin", "harralander", "irit" -> 3;
            case "kwirius", "ferntube" -> 5;
            default -> 1;
        };
        awardXp(player, Skill.HERBLORE, xp);
    }

    /**
     * Award Herblore XP from cleaned grimy herbs in noted form.
     */
    public static void onHerbNotedXp(ServerPlayer player, String herbPath, int amount) {
        int xp = switch (herbPath) {
            case "ranarr_white_leguard", "marentill", "tarromin", "harralander", "irit" -> 2;
            case "kwirius", "ferntube" -> 3;
            default -> 0;
        };
        if (xp > 0) {
            awardXp(player, Skill.HERBLORE, xp);
        }
    }

    /**
     * Award Crafting XP from leather working.
     * Leather is obtained from animal hides and processed into leather.
     */
    public static void onLeatherWorked(ServerPlayer player, int leatherCount) {
        int xp = leatherCount * 4;
        awardXp(player, Skill.CRAFTING, xp);
    }

    /**
     * Award Crafting XP from jewelry crafting.
     * Jewelry is crafted from bars and gemstones.
     */
    public static void onJewelryCrafted(ServerPlayer player, int pieceCount) {
        int xp = pieceCount * 15;
        awardXp(player, Skill.CRAFTING, xp);
    }

    /**
     * Award Agility XP from completing course obstacles.
     * Agility courses contain various obstacles that grant XP when crossed.
     */
    public static void onAgilityObstacleCrossed(ServerPlayer player, String obstacleType) {
        PlayerSkillsData data = getSkills(player);
        PlayerSkillsData.AgilityCourseProgress progress =
                data.progressAgilityCourse(obstacleType).orElse(null);
        if (progress == null) {
            return;
        }
        PlayerSkillsData.LevelUpResult result = data.addXp(Skill.AGILITY, progress.xpReward());
        saveSkills(player, data);
        showXpAward(player, Skill.AGILITY, result);
    }

    public static void onBowCrafted(ServerPlayer player, int bowCount) {
        int xp = bowCount * 8;
        awardXp(player, Skill.FLETCHING, xp);
    }

    public static void onArrowCrafted(ServerPlayer player, int arrowCount) {
        int xp = arrowCount * 4;
        awardXp(player, Skill.FLETCHING, xp);
    }

    /**
     * Award Thieving XP from pickpocketing NPCs.
     * Pickpocketing NPCs has a chance to grant Thieving XP based on NPC difficulty.
     */
    public static void onPickpocketNPC(ServerPlayer player, String difficultyId) {
        ThievingRules.Difficulty difficulty = ThievingRules.difficulty(difficultyId).orElse(null);
        if (difficulty == null) {
            return;
        }
        long gameTime = player.level().getGameTime();
        if (gameTime < PICKPOCKET_COOLDOWNS.getOrDefault(player, Long.MIN_VALUE)) {
            return;
        }
        PICKPOCKET_COOLDOWNS.put(player, gameTime + ThievingRules.PICKPOCKET_COOLDOWN_TICKS);

        PlayerSkillsData data = getSkills(player);
        ThievingRules.Attempt attempt = ThievingRules.attempt(
                difficulty,
                data.getLevel(Skill.THIEVING),
                player.getRandom().nextInt(100),
                player.getRandom().nextInt(100));
        if (attempt.outcome() == ThievingRules.Outcome.LEVEL_TOO_LOW) {
            player.sendSystemMessage(Component.literal(
                    "You need Thieving level " + difficulty.requiredLevel() + " to pickpocket this trader.")
                    .withStyle(ChatFormatting.RED));
            return;
        }
        if (attempt.outcome() == ThievingRules.Outcome.FAILURE) {
            player.sendSystemMessage(Component.literal("The trader noticed your attempt.")
                    .withStyle(ChatFormatting.RED));
            return;
        }

        ItemStack coins = new ItemStack(item("gold_coins"), attempt.coins());
        if (!player.getInventory().add(coins)) {
            player.drop(coins, false, net.minecraft.util.Prediction.SERVER_ONLY);
        }
        awardXp(player, Skill.THIEVING, attempt.xpReward());
        player.sendSystemMessage(Component.literal("You stole " + attempt.coins() + " MineScape coins.")
                .withStyle(ChatFormatting.GREEN));
    }

    /**
     * Award Thieving XP from clearing stalls.
     * Clearing market stalls grants Thieving XP based on stall value.
     */
    public static void onStallCleared(ServerPlayer player, int stallValue) {
        int xp = stallValue / 10;
        if (xp < 1)
            xp = 1;
        awardXp(player, Skill.THIEVING, xp);
    }

    /**
     * Award Fishing XP when a player catches a fish.
     * Call this from the loader-specific fishing hook.
     */
    public static void onFishCaught(ServerPlayer player, ItemStack fish) {
        int xp = SkillActivityXp.fishingXp(
                BuiltInRegistries.ITEM.getKey(fish.getItem()).getPath(),
                fish.is(ItemTags.FISHES),
                fish.getCount());
        if (xp > 0) {
            awardXp(player, Skill.FISHING, xp);
        }
    }

    /**
     * Award Firemaking XP when a player lights a fire on a log.
     * Call this from the loader-specific fire-lighting hook.
     */
    public static void onFireLit(ServerPlayer player, BlockPos pos, BlockState state) {
        if (state.is(BlockTags.LOGS)) {
            awardXp(player, Skill.FIREMAKING, 30);
        }
    }

    /**
     * Award Cooking XP when food is cooked.
     * Call this from the loader-specific smelting/cooking hook.
     */
    public static void onFoodCooked(ServerPlayer player, ItemStack cookedFood) {
        int xp = SkillActivityXp.cookingXp(
                BuiltInRegistries.ITEM.getKey(cookedFood.getItem()).getPath(),
                cookedFood.has(DataComponents.FOOD),
                cookedFood.getCount());
        if (xp > 0) {
            awardXp(player, Skill.COOKING, xp);
        }
    }

    public static void usePrayerAltar(ServerPlayer player, BlockPos pos) {
        PlayerSkillsData data = getSkills(player);
        data.restorePrayer();
        saveSkills(player, data);
        player.sendSystemMessage(Component.literal(
                "You recharge your Prayer points (" + data.getPrayerPoints() + "/" + data.getMaxPrayerPoints() + ").")
                .withStyle(ChatFormatting.AQUA));
        player.level().playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.9f, 1.3f);
    }

    public static void useLodestone(ServerPlayer player, BlockPos pos) {
        PlayerSkillsData data = getSkills(player);
        data.setLodestone(pos.getX(), pos.getY() + 1, pos.getZ(), player.level().dimension().identifier().toString());
        saveSkills(player, data);
        player.sendSystemMessage(Component.literal(
                "Lumbridge Lodestone bound at " + pos.getX() + ", " + (pos.getY() + 1) + ", " + pos.getZ() + ".")
                .withStyle(ChatFormatting.GREEN));
        player.level().playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8f, 1.2f);
    }

    /** Awards Farming XP when crops are harvested. */
    public static void onCropHarvested(ServerPlayer player, String cropPath, int xp) {
        awardXp(player, Skill.FARMING, xp);
    }

    public static boolean useAnvil(ServerPlayer player, InteractionHand hand, BlockPos pos) {
        ItemStack held = player.getItemInHand(hand);
        String path = BuiltInRegistries.ITEM.getKey(held.getItem()).getPath();
        String resultItem = null;
        int reqSmithing = 1;
        int xp = 25;

        if ("bronze_bar".equals(path)) {
            resultItem = player.isShiftKeyDown() ? "bronze_pickaxe" : "bronze_scimitar";
        } else if (held.is(Items.IRON_INGOT)) {
            resultItem = "iron_scimitar";
            reqSmithing = 15;
            xp = 50;
        } else if ("mithril_bar".equals(path)) {
            resultItem = "mithril_scimitar";
            reqSmithing = 55;
            xp = 100;
        } else if ("adamantite_bar".equals(path)) {
            resultItem = "adamant_scimitar";
            reqSmithing = 70;
            xp = 150;
        } else if ("runite_bar".equals(path)) {
            resultItem = player.isShiftKeyDown() ? "rune_pickaxe" : "rune_scimitar";
            reqSmithing = 85;
            xp = 225;
        }

        if (resultItem == null) {
            player.sendSystemMessage(Component.literal(
                    "Hold a Bronze, Iron, Mithril, Adamantite, or Runite bar to smith gear here.")
                    .withStyle(ChatFormatting.YELLOW));
            return false;
        }
        if (getSkills(player).getLevel(Skill.SMITHING) < reqSmithing) {
            player.sendSystemMessage(Component.literal(
                    "You need Smithing level " + reqSmithing + " to smith this bar.")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        held.shrink(1);
        ItemStack crafted = new ItemStack(item(resultItem), 1);
        if (!player.getInventory().add(crafted)) {
            player.level().addFreshEntity(new ItemEntity(
                    player.level(), player.getX(), player.getY() + 0.5, player.getZ(), crafted));
        }
        awardXp(player, Skill.SMITHING, xp);
        player.level().playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.9f, 1.0f);
        return true;
    }

    public static void buryBones(ServerPlayer player, InteractionHand hand, int prayerXp) {
        player.getItemInHand(hand).shrink(1);
        awardXp(player, Skill.PRAYER, prayerXp);
        player.level().playSound(null, player.blockPosition(), SoundEvents.BONE_MEAL_USE, SoundSource.PLAYERS, 0.8f,
                1.0f);
    }

    public static void depositCoins(ServerPlayer player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        int count = stack.getCount();
        if (count <= 0) {
            return;
        }
        stack.setCount(0);
        PlayerSkillsData data = getSkills(player);
        data.addCoins(count);
        saveSkills(player, data);
        player.sendSystemMessage(Component.literal(
                "Deposited " + count + " gp into your coin pouch (Total: " + data.getCoins() + " gp).")
                .withStyle(ChatFormatting.GOLD));
    }

    public static boolean togglePrayer(ServerPlayer player, PrayerType prayer) {
        PlayerSkillsData data = getSkills(player);
        if (prayer == PrayerType.NONE || data.getActivePrayer() == prayer) {
            data.setActivePrayer(PrayerType.NONE);
            saveSkills(player, data);
            return true;
        }
        if (data.getLevel(Skill.PRAYER) < prayer.requiredLevel() || data.getPrayerPoints() <= 0) {
            return false;
        }
        data.setActivePrayer(prayer);
        saveSkills(player, data);
        return true;
    }

    public static boolean castSpell(ServerPlayer player, SpellType spell) {
        PlayerSkillsData data = getSkills(player);
        if (data.getLevel(Skill.MAGIC) < spell.requiredLevel()) {
            return false;
        }
        boolean hasFireStaff = player.getMainHandItem().is(item("staff_of_fire"))
                || player.getOffhandItem().is(item("staff_of_fire"));

        switch (spell) {
            case WIND_STRIKE -> {
                if (!consumeRunes(player, Map.of("air_rune", 1, "mind_rune", 1)))
                    return false;
                return castCombatBolt(player, spell, false);
            }
            case FIRE_STRIKE -> {
                Map<String, Integer> cost = hasFireStaff
                        ? Map.of("air_rune", 3, "mind_rune", 1)
                        : Map.of("air_rune", 3, "fire_rune", 2, "mind_rune", 1);
                if (!consumeRunes(player, cost))
                    return false;
                return castCombatBolt(player, spell, true);
            }
            case HIGH_ALCHEMY -> {
                ItemStack offhand = player.getOffhandItem();
                if (offhand.isEmpty())
                    return false;
                Map<String, Integer> cost = hasFireStaff
                        ? Map.of("nature_rune", 1)
                        : Map.of("fire_rune", 5, "nature_rune", 1);
                if (!consumeRunes(player, cost))
                    return false;
                int gp = MineScapeEconomy.highAlchemyValue(BuiltInRegistries.ITEM.getKey(offhand.getItem()).getPath());
                offhand.shrink(1);
                data = getSkills(player);
                data.addCoins(gp);
                saveSkills(player, data);
                awardXp(player, Skill.MAGIC, spell.xpReward());
                return true;
            }
            case HOME_TELEPORT -> {
                ServerLevel level = (ServerLevel) player.level();
                if (data.hasLodestone()) {
                    player.teleportTo(data.getLodestoneX() + 0.5, data.getLodestoneY(), data.getLodestoneZ() + 0.5);
                } else {
                    BlockPos spawn = level.getRespawnData().pos();
                    player.teleportTo(spawn.getX() + 0.5, spawn.getY() + 1.0, spawn.getZ() + 0.5);
                }
                level.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1.0, player.getZ(), 24, 0.4,
                        0.6, 0.4, 0.1);
                return true;
            }
        }
        return false;
    }

    private static boolean castCombatBolt(ServerPlayer player, SpellType spell, boolean fiery) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0f);
        Vec3 end = eye.add(look.scale(24.0));
        AABB box = player.getBoundingBox().expandTowards(look.scale(24.0)).inflate(1.2);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(
                player, eye, end, box,
                entity -> entity instanceof LivingEntity && !entity.isSpectator() && entity != player, 576.0);
        ServerLevel level = (ServerLevel) player.level();
        if (hit != null && hit.getEntity() instanceof LivingEntity target) {
            target.hurtServer(level, player.damageSources().indirectMagic(player, player), spell.baseDamage());
            if (fiery)
                target.igniteForSeconds(3);
            awardXp(player, Skill.MAGIC, spell.xpReward());
            awardXp(player, Skill.HITPOINTS, 2);
            return true;
        }
        awardXp(player, Skill.MAGIC, Math.max(1, spell.xpReward() / 2));
        return true;
    }

    private static boolean consumeRunes(ServerPlayer player, Map<String, Integer> cost) {
        for (Map.Entry<String, Integer> entry : cost.entrySet()) {
            Item rune = item(entry.getKey());
            int total = 0;
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack stack = player.getInventory().getItem(i);
                if (stack.is(rune))
                    total += stack.getCount();
            }
            if (total < entry.getValue())
                return false;
        }
        for (Map.Entry<String, Integer> entry : cost.entrySet()) {
            Item rune = item(entry.getKey());
            int rem = entry.getValue();
            for (int i = 0; i < player.getInventory().getContainerSize() && rem > 0; i++) {
                ItemStack stack = player.getInventory().getItem(i);
                if (stack.is(rune)) {
                    int take = Math.min(rem, stack.getCount());
                    stack.shrink(take);
                    rem -= take;
                }
            }
        }
        return true;
    }

    public static boolean buyFromShop(ServerPlayer player, String itemId, int count) {
        MineScapeEconomy.ShopOffer offer = MineScapeEconomy.getOffer(itemId);
        if (offer == null)
            return false;
        int clamped = Math.clamp(count, 1, 64);
        long totalCost = (long) offer.priceGp() * clamped;
        PlayerSkillsData data = getSkills(player);
        if (!data.spendCoins(totalCost))
            return false;
        saveSkills(player, data);
        ItemStack bought = new ItemStack(item(offer.itemId()), clamped);
        if (!player.getInventory().add(bought)) {
            player.level().addFreshEntity(new ItemEntity(
                    player.level(), player.getX(), player.getY() + 0.5, player.getZ(), bought));
        }
        return true;
    }

    public static void openFletchingTable(ServerPlayer player) {
        int fletchingLevel = getSkills(player).getLevel(Skill.FLETCHING);
        if (fletchingLevel < 1) {
            player.sendSystemMessage(Component.literal("You need Fletching level 1 to use this table.")
                    .withStyle(ChatFormatting.RED));
            return;
        }
        MineScapeNetworking.sendOpenFletchingTable(player);
    }

    public static void handleClientAction(ServerPlayer player, String action, String argument) {
        if (!dev.mosberg.minescape.minescape.rpg.ClientActionRules.isValid(action, argument)) {
            return;
        }
        switch (action) {
            case "prayer" -> {
                PrayerType prayer = PrayerType.byId(argument);
                if (prayer != null)
                    togglePrayer(player, prayer);
            }
            case "spell" -> {
                SpellType spell = SpellType.byId(argument);
                if (spell != null)
                    castSpell(player, spell);
            }
            case "buy" -> buyFromShop(player, argument, 1);
            case "fletch_bow" -> fletch(player, argument, FletchingRecipes.Category.BOWS);
            case "fletch_arrows" -> fletch(player, argument, FletchingRecipes.Category.ARROWS);
            default -> {
            }
        }
    }

    private static void fletch(ServerPlayer player, String outputId, FletchingRecipes.Category category) {
        PlayerSkillsData data = getSkills(player);
        FletchingResult result = craftFletching(player.getInventory(), data, outputId, category);
        if (!result.succeeded()) {
            String message = switch (result.failure()) {
                case UNKNOWN_RECIPE -> "Unknown fletching recipe: " + outputId;
                case WRONG_CATEGORY -> "That recipe is not available in this category.";
                case LEVEL_TOO_LOW -> "You need Fletching level " + result.recipe().requiredLevel()
                        + " to make " + result.recipe().displayName() + ".";
                case MISSING_MATERIALS -> "You need " + result.recipe().requirementSummary()
                        + " to make " + result.recipe().displayName() + ".";
                case NONE -> throw new IllegalStateException("Successful Fletching result handled as a failure");
            };
            player.sendSystemMessage(Component.literal(message).withStyle(ChatFormatting.RED));
            return;
        }

        if (!result.remainder().isEmpty()) {
            player.level().addFreshEntity(new ItemEntity(
                    player.level(), player.getX(), player.getY() + 0.5, player.getZ(), result.remainder()));
        }

        saveSkills(player, data);
        showXpAward(player, Skill.FLETCHING, result.xpResult());
        player.sendSystemMessage(Component.literal(
                "You craft " + result.recipe().displayName()
                        + " (+" + result.xpResult().xpGained() + " Fletching XP).")
                .withStyle(ChatFormatting.GREEN));
        player.level().playSound(
                null, player.blockPosition(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT,
                SoundSource.BLOCKS, 0.8f, 1.0f);
    }

    public static void useRunecraftingAltar(ServerPlayer player) {
        PlayerSkillsData data = getSkills(player);
        RunecraftingResult result = craftRunecrafting(player.getInventory(), data, "air");
        if (!result.succeeded()) {
            String message = switch (result.failure()) {
                case UNKNOWN_RECIPE -> "This altar cannot craft that rune.";
                case LEVEL_TOO_LOW -> "You need Runecrafting level " + result.recipe().requiredLevel() + ".";
                case MISSING_ESSENCE -> "You need rune essence to craft air runes.";
                case NONE -> throw new IllegalStateException("Successful Runecrafting result handled as a failure");
            };
            player.sendSystemMessage(Component.literal(message).withStyle(ChatFormatting.RED));
            return;
        }
        if (!result.remainder().isEmpty()) {
            player.level().addFreshEntity(new ItemEntity(
                    player.level(), player.getX(), player.getY() + 0.5, player.getZ(), result.remainder()));
        }
        saveSkills(player, data);
        showXpAward(player, Skill.RUNECRAFT, result.xpResult());
        player.sendSystemMessage(Component.literal("You craft an Air rune (+"
                + result.xpResult().xpGained() + " Runecrafting XP).").withStyle(ChatFormatting.GREEN));
        player.level().playSound(null, player.blockPosition(), SoundEvents.UI_STONECUTTER_TAKE_RESULT,
                SoundSource.BLOCKS, 0.8f, 1.0f);
    }

    static RunecraftingResult craftRunecrafting(
            Inventory inventory,
            PlayerSkillsData data,
            String recipeId) {
        RunecraftingCatalog.Recipe recipe = RunecraftingCatalog.find(recipeId).orElse(null);
        if (recipe == null) {
            return new RunecraftingResult(RunecraftingFailure.UNKNOWN_RECIPE, null, null, ItemStack.EMPTY);
        }
        if (data.getLevel(Skill.RUNECRAFT) < recipe.requiredLevel()) {
            return new RunecraftingResult(RunecraftingFailure.LEVEL_TOO_LOW, recipe, null, ItemStack.EMPTY);
        }
        Item essence = item(recipe.inputItemId());
        if (countItem(inventory, essence) == 0) {
            return new RunecraftingResult(RunecraftingFailure.MISSING_ESSENCE, recipe, null, ItemStack.EMPTY);
        }
        removeItem(inventory, essence, 1);
        ItemStack output = new ItemStack(item(recipe.outputItemId()), 1);
        ItemStack remainder = inventory.add(output) ? ItemStack.EMPTY : output;
        PlayerSkillsData.LevelUpResult xpResult = data.addXp(Skill.RUNECRAFT, recipe.xpReward());
        return new RunecraftingResult(RunecraftingFailure.NONE, recipe, xpResult, remainder);
    }

    static FletchingResult craftFletching(
            Inventory inventory,
            PlayerSkillsData data,
            String outputId,
            FletchingRecipes.Category category) {
        FletchingRecipes.Recipe recipe = FletchingRecipes.find(outputId).orElse(null);
        if (recipe == null) {
            return new FletchingResult(FletchingFailure.UNKNOWN_RECIPE, null, null, ItemStack.EMPTY);
        }
        if (recipe.category() != category) {
            return new FletchingResult(FletchingFailure.WRONG_CATEGORY, recipe, null, ItemStack.EMPTY);
        }
        if (data.getLevel(Skill.FLETCHING) < recipe.requiredLevel()) {
            return new FletchingResult(FletchingFailure.LEVEL_TOO_LOW, recipe, null, ItemStack.EMPTY);
        }

        Item firstInput = item(recipe.firstInputId());
        Item secondInput = item(recipe.secondInputId());
        if (countItem(inventory, firstInput) < recipe.firstInputCount()
                || countItem(inventory, secondInput) < recipe.secondInputCount()) {
            return new FletchingResult(FletchingFailure.MISSING_MATERIALS, recipe, null, ItemStack.EMPTY);
        }

        removeItem(inventory, firstInput, recipe.firstInputCount());
        removeItem(inventory, secondInput, recipe.secondInputCount());

        ItemStack output = new ItemStack(item(recipe.outputId()), recipe.outputCount());
        ItemStack remainder = inventory.add(output) ? ItemStack.EMPTY : output;
        PlayerSkillsData.LevelUpResult xpResult = data.addXp(Skill.FLETCHING, recipe.xpReward());
        return new FletchingResult(FletchingFailure.NONE, recipe, xpResult, remainder);
    }

    private static int countItem(Inventory inventory, Item item) {
        int total = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static void removeItem(Inventory inventory, Item item, int amount) {
        int remaining = amount;
        for (int slot = 0; slot < inventory.getContainerSize() && remaining > 0; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(item)) {
                int consumed = Math.min(remaining, stack.getCount());
                stack.shrink(consumed);
                remaining -= consumed;
            }
        }
    }

    public static Item item(String path) {
        return BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(Constants.MOD_ID, path));
    }

    public static Block block(String path) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(Constants.MOD_ID, path));
    }

}
