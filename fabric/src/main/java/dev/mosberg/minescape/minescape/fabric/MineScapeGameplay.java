package dev.mosberg.minescape.minescape.fabric;

import dev.mosberg.minescape.minescape.Constants;
import dev.mosberg.minescape.minescape.fabric.network.MineScapeNetworking;
import dev.mosberg.minescape.minescape.rpg.CombatCalculator;
import dev.mosberg.minescape.minescape.rpg.MineScapeEconomy;
import dev.mosberg.minescape.minescape.rpg.PlayerSkillsData;
import dev.mosberg.minescape.minescape.rpg.PrayerType;
import dev.mosberg.minescape.minescape.rpg.Skill;
import dev.mosberg.minescape.minescape.rpg.SpellType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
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

import java.util.Map;
import java.util.HashMap;

/**
 * Core server-side RuneScape gameplay mechanics on Fabric.
 */
public final class MineScapeGameplay {
    private static final Map<String, Integer> ORE_MINING_LEVELS = Map.of(
        "copper_ore_vein", 1,
        "tin_ore_vein", 1,
        "mithril_ore_vein", 55,
        "adamantite_ore_vein", 70,
        "runite_ore_vein", 85
    );

    private static final Map<String, Integer> ORE_MINING_XP = Map.of(
        "copper_ore_vein", 18,
        "tin_ore_vein", 18,
        "mithril_ore_vein", 80,
        "adamantite_ore_vein", 95,
        "runite_ore_vein", 125
    );

    private static final Map<String, Integer> WEAPON_ATTACK_LEVELS = Map.of(
        "bronze_scimitar", 1,
        "iron_scimitar", 1,
        "steel_scimitar", 5,
        "mithril_scimitar", 20,
        "adamant_scimitar", 30,
        "rune_scimitar", 40,
        "dragon_scimitar", 60,
        "abyssal_whip", 70
    );

    /** Equipment attack bonus (slash) for MineScape weapons. */
    private static final Map<String, Integer> WEAPON_ATTACK_BONUS = Map.of(
        "bronze_scimitar", 14,
        "iron_scimitar", 21,
        "steel_scimitar", 27,
        "mithril_scimitar", 35,
        "adamant_scimitar", 45,
        "rune_scimitar", 58,
        "dragon_scimitar", 67,
        "abyssal_whip", 70
    );

    /** Equipment strength bonus for MineScape weapons. */
    private static final Map<String, Integer> WEAPON_STRENGTH_BONUS = Map.of(
        "bronze_scimitar", 3,
        "iron_scimitar", 8,
        "steel_scimitar", 13,
        "mithril_scimitar", 18,
        "adamant_scimitar", 25,
        "rune_scimitar", 33,
        "dragon_scimitar", 40,
        "abyssal_whip", 42
    );

    /** Special attack multiplier for MineScape weapons. */
    private static final Map<String, Double> WEAPON_SPECIAL_MULTIPLIER = Map.of(
        "dragon_scimitar", 1.15,
        "abyssal_whip", 1.0
    );

    private static int tickCounter = 0;

    // Special attack system
    private static final int SPECIAL_ATTACK_MAX = 100;
    private static int specialAttackLevel = SPECIAL_ATTACK_MAX; // Start at max for testing

    private MineScapeGameplay() {}

    public static void onServerTick(MinecraftServer server) {
        tickCounter++;
        if (tickCounter % 40 != 0) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            PlayerSkillsData data = MineScapePlayerAttachment.get(player);
            PrayerType active = data.getActivePrayer();
            if (active != PrayerType.NONE) {
                boolean stillActive = data.drainPrayer(active.drainPerInterval());
                if (!stillActive) {
                    player.sendSystemMessage(Component.literal(
                        "You have run out of Prayer points. Recharge at a Prayer Altar.")
                        .withStyle(ChatFormatting.RED));
                }
                MineScapePlayerAttachment.save(player, data);
            }
        }
    }

    public static boolean canBreakBlock(Level level, ServerPlayer player, BlockPos pos, BlockState state) {
        Identifier blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (Constants.MOD_ID.equals(blockId.getNamespace())) {
            Integer req = ORE_MINING_LEVELS.get(blockId.getPath());
            if (req != null) {
                PlayerSkillsData data = MineScapePlayerAttachment.get(player);
                if (data.getLevel(Skill.MINING) < req) {
                    player.sendSystemMessage(Component.literal(
                        "You need Mining level " + req + " to mine this ore vein.")
                        .withStyle(ChatFormatting.RED));
                    return false;
                }
            }
        }
        return true;
    }

    public static void onBlockBroken(Level level, ServerPlayer player, BlockPos pos, BlockState state) {
        Identifier blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (Constants.MOD_ID.equals(blockId.getNamespace())) {
            Integer xp = ORE_MINING_XP.get(blockId.getPath());
            if (xp != null) {
                MineScapePlayerAttachment.awardXp(player, Skill.MINING, xp);
                return;
            }
        }
        Block block = state.getBlock();
        if (state.is(BlockTags.LOGS)) {
            awardWoodcuttingXp(player, state);
        } else if (block == Blocks.COAL_ORE || block == Blocks.DEEPSLATE_COAL_ORE) {
            MineScapePlayerAttachment.awardXp(player, Skill.MINING, 50);
        } else if (block == Blocks.IRON_ORE || block == Blocks.DEEPSLATE_IRON_ORE) {
            MineScapePlayerAttachment.awardXp(player, Skill.MINING, 35);
        } else if (block == Blocks.COPPER_ORE || block == Blocks.DEEPSLATE_COPPER_ORE) {
            MineScapePlayerAttachment.awardXp(player, Skill.MINING, 18);
        } else if (block == Blocks.GOLD_ORE || block == Blocks.DEEPSLATE_GOLD_ORE) {
            MineScapePlayerAttachment.awardXp(player, Skill.MINING, 65);
        } else if (block == Blocks.DIAMOND_ORE || block == Blocks.DEEPSLATE_DIAMOND_ORE) {
            MineScapePlayerAttachment.awardXp(player, Skill.MINING, 105);
        }
    }

    /**
     * Award Woodcutting XP based on tree type, matching OSRS progression where
     * higher-tier trees require higher Woodcutting levels and give more XP.
     */
    private static void awardWoodcuttingXp(ServerPlayer player, BlockState state) {
        String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
            int xp = 25;
            switch (path) {
                case "oak_log", "stripped_oak_log":
                case "spruce_log", "stripped_spruce_log":
                case "birch_log", "stripped_birch_log":
                    xp = 25;
                    break;
                case "jungle_log", "stripped_jungle_log":
                    xp = 30;
                    break;
                case "acacia_log", "stripped_acacia_log":
                    xp = 35;
                    break;
                case "dark_oak_log", "stripped_dark_oak_log":
                    xp = 40;
                    break;
                case "mangrove_log", "stripped_mangrove_log":
                    xp = 45;
                    break;
                case "cherry_log", "stripped_cherry_log":
                    xp = 50;
                    break;
            }
        MineScapePlayerAttachment.awardXp(player, Skill.WOODCUTTING, xp);
    }

    public static void onPlayerAttackEntity(ServerPlayer player, Entity target) {
        if (!(target instanceof LivingEntity living)) {
            return;
        }
        ItemStack held = player.getMainHandItem();
        Identifier itemId = BuiltInRegistries.ITEM.getKey(held.getItem());
        PlayerSkillsData data = MineScapePlayerAttachment.get(player);

        if (Constants.MOD_ID.equals(itemId.getNamespace())) {
            Integer req = WEAPON_ATTACK_LEVELS.get(itemId.getPath());
            if (req != null && data.getLevel(Skill.ATTACK) < req) {
                player.sendSystemMessage(Component.literal(
                    "You need Attack level " + req + " to wield this weapon effectively!")
                    .withStyle(ChatFormatting.RED));
                return;
            }
        }

        // OSRS combat calculation
        int attackLevel = data.getLevel(Skill.ATTACK);
        int strengthLevel = data.getLevel(Skill.STRENGTH);
        int defenceLevel = data.getLevel(Skill.DEFENCE);

        // Prayer multipliers
        double attackPrayerMult = 1.0;
        double strengthPrayerMult = 1.0;
        PrayerType active = data.getActivePrayer();
        switch (active) {
            case CLARITY_OF_THOUGHT -> attackPrayerMult = 1.05;
            case SUPERHUMAN_STRENGTH -> strengthPrayerMult = 1.10;
            case BURST_OF_STRENGTH -> strengthPrayerMult = 1.05;
            default -> {}
        }

        // Stance: default Accurate (+3 attack)
        CombatCalculator.Stance stance = CombatCalculator.Stance.ACCURATE;

        int weaponAtkBonus = WEAPON_ATTACK_BONUS.getOrDefault(itemId.getPath(), 0);
        int weaponStrBonus = WEAPON_STRENGTH_BONUS.getOrDefault(itemId.getPath(), 0);

        int effectiveAttack = CombatCalculator.effectiveAttackLevel(
            attackLevel, attackPrayerMult, stance, 3); // +3 for Accurate stance
        int attackRoll = CombatCalculator.maxAttackRoll(effectiveAttack, weaponAtkBonus);

        // Target defence: use target's defence level if it's a player, otherwise default 1
        int targetDefence = 1;
        if (target instanceof ServerPlayer targetPlayer) {
            PlayerSkillsData targetData = MineScapePlayerAttachment.get(targetPlayer);
            targetDefence = targetData.getLevel(Skill.DEFENCE);
        }
        int effectiveDefence = CombatCalculator.effectiveDefenceLevel(targetDefence, 1.0, stance);
        int defenceRoll = CombatCalculator.defenceRoll(effectiveDefence, 0); // NPCs have no equipment bonus

        double hitChance = CombatCalculator.hitChance(attackRoll, defenceRoll);
                java.util.Random random = new java.util.Random(player.level().getRandom().nextLong());
        boolean hit = CombatCalculator.rollHit(hitChance, random);

        if (!hit) {
            player.sendSystemMessage(Component.literal("You miss!").withStyle(ChatFormatting.GRAY));
            // Award partial XP on miss (OSRS gives reduced XP)
            MineScapePlayerAttachment.awardXp(player, Skill.ATTACK, 2);
            return;
        }

        // Calculate max hit and roll damage
        int baseMaxHit = CombatCalculator.baseMaxHit(strengthLevel, weaponStrBonus);
        int maxHit = baseMaxHit;

        // Apply prayer strength multiplier
        if (strengthPrayerMult > 1.0) {
            maxHit = (int) Math.floor(maxHit * strengthPrayerMult);
        }

        // Apply special attack multiplier
        Double specialMult = WEAPON_SPECIAL_MULTIPLIER.get(itemId.getPath());
        if (specialMult != null && specialMult > 1.0) {
            maxHit = CombatCalculator.applySpecialAttack(maxHit, specialMult);
        }

        int damage = CombatCalculator.rollDamage(maxHit, random, true);

        // Apply damage to target
        if (damage > 0 && living.isAlive()) {
            living.hurtServer((ServerLevel) player.level(), player.damageSources().playerAttack(player), damage);
            player.sendSystemMessage(Component.literal(
                "You hit " + damage + " damage!").withStyle(ChatFormatting.GREEN));
        }

        // Award XP on successful hit
        MineScapePlayerAttachment.awardXp(player, Skill.ATTACK, 4);
        MineScapePlayerAttachment.awardXp(player, Skill.STRENGTH, 4);
        MineScapePlayerAttachment.awardXp(player, Skill.HITPOINTS, 2);
    }

    public static float modifyIncomingDamage(ServerPlayer player, DamageSource source, float amount) {
        PlayerSkillsData data = MineScapePlayerAttachment.get(player);
        PrayerType prayer = data.getActivePrayer();
        if (prayer == PrayerType.PROTECT_FROM_MELEE && source.getEntity() != null) {
            return amount * 0.5f;
        }
        if (prayer == PrayerType.THICK_SKIN) {
            return amount * 0.9f;
        }
        // PvP damage scaling: reduce damage by 50% in PvP areas (Wilderness-like)
        if (source.getEntity() instanceof ServerPlayer attacker && 
            attacker != player && 
                    player.getAbilities().pvpEnable) {
            return amount * 0.5f;
        }
        return amount;
    }

    public static void onMobKilled(ServerPlayer killer, LivingEntity killed) {
        if (!(killed instanceof Monster)) {
            return;
        }
        Level level = killer.level();
        BlockPos pos = killed.blockPosition();
        Item coinsItem = item("gold_coins");
        Item bonesItem = item("bones");
        int coinCount = 5 + level.getRandom().nextInt(21);
        level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
            new ItemStack(coinsItem, coinCount)));
        level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
            new ItemStack(bonesItem, 1)));
    }

    /***
     * Drains special attack energy by the given amount.
     * Returns the remaining energy after draining.
     */
    public static int drainSpecialAttack(int amount) {
        specialAttackLevel = Math.max(0, specialAttackLevel - amount);
        return specialAttackLevel;
    }

    /***
     * Checks if special attack is available (energy > 0).
     * @return true if special attack can be used
     */
    public static boolean isSpecialAttackAvailable() {
        return specialAttackLevel > 0;
    }

    /***
     * Performs a special attack with the given weapon.
     * Drains special attack energy and applies the special attack effect.
     * @param player The player performing the special attack
     * @param weaponId The item ID of the weapon being used
     * @param target The target entity
     * @return true if special attack was successful
     */
    public static boolean performSpecialAttack(ServerPlayer player, String weaponId, Entity target) {
        if (!isSpecialAttackAvailable()) {
            player.sendSystemMessage(Component.literal("Special attack energy is too low!").withStyle(ChatFormatting.GRAY));
            return false;
        }
        
        // Drain special attack energy
        specialAttackLevel = drainSpecialAttack(10);
        
        // Apply special attack effect based on weapon
        if (weaponId.contains("scimitar") || weaponId.contains("whip")) {
            // Special attack deals bonus damage
            int bonusDamage = 15;
            if (target instanceof LivingEntity livingTarget) {
                livingTarget.hurtServer(player.level(), player.damageSources().playerAttack(player), bonusDamage);
                player.sendSystemMessage(Component.literal("Special attack dealt 15 bonus damage!").withStyle(ChatFormatting.GREEN));
            }
        }
        
        // Send feedback to player
        player.sendSystemMessage(Component.literal("Special attack used! Energy: " + specialAttackLevel + "/100").withStyle(ChatFormatting.AQUA));
        return true;
    }

    /**
     * Award Herblore XP when cleaned grimy herbs.
     * Cleaning herbs awards Herblore XP based on herb type.
     */
    public static void onHerbCleaned(ServerPlayer player, Item herbItem) {
                String path = BuiltInRegistries.ITEM.getKey(herbItem).getPath();
            int xp = 1;
            switch (path) {
                    case "ranarr_white_leguard":
                    case "marentill":
                    case "tarromin":
                    case "harralander":
                    case "irit":
                    xp = 5;
                    break;
                    case "kwirius":
                    case "ferntube":
                    xp = 10;
                    break;
            }
        MineScapePlayerAttachment.awardXp(player, Skill.HERBLORE, xp);
    }

    /**
     * Award Herblore XP from secondary herb sources.
     * Some herbs can be obtained from monster drops or other activities.
     */
    public static void onHerbSecondaryXp(ServerPlayer player, String herbPath, int amount) {
            int xp = 1;
            switch (herbPath) {
                    case "ranarr_white_leguard":
                    case "marentill":
                    case "tarromin":
                    case "harralander":
                    case "irit":
                    xp = 3;
                    break;
                    case "kwirius":
                    case "ferntube":
                        xp = 5;
                        break;
            }
        MineScapePlayerAttachment.awardXp(player, Skill.HERBLORE, xp);
    }

    /**
     * Award Herblore XP from cleaned grimy herbs in noted form.
     */
    public static void onHerbNotedXp(ServerPlayer player, String herbPath, int amount) {
            int xp = 0;
            switch (herbPath) {
                case "ranarr_white_leguard", "marentill", "tarromin", "harralander", "irit" -> xp = 2;
                case "kwirius", "ferntube" -> xp = 3;
            }
        if (xp > 0) {
            MineScapePlayerAttachment.awardXp(player, Skill.HERBLORE, xp);
        }
    }

    /**
     * Award Crafting XP from leather working.
     * Leather is obtained from animal hides and processed into leather.
     */
    public static void onLeatherWorked(ServerPlayer player, int leatherCount) {
        int xp = leatherCount * 4;
        MineScapePlayerAttachment.awardXp(player, Skill.CRAFTING, xp);
    }

    /**
     * Award Crafting XP from jewelry crafting.
     * Jewelry is crafted from bars and gemstones.
     */
    public static void onJewelryCrafted(ServerPlayer player, int pieceCount) {
        int xp = pieceCount * 15;
        MineScapePlayerAttachment.awardXp(player, Skill.CRAFTING, xp);
    }

    /**
     * Award Runecraft XP from rune crafting.
     * Rune crafting is done at altars using essence.
     */
    public static void onRuneCrafted(ServerPlayer player, int essenceCount) {
        int xp = essenceCount * 8;
        MineScapePlayerAttachment.awardXp(player, Skill.RUNECRAFT, xp);
    }

    /**
     * Award Agility XP from completing course obstacles.
     * Agility courses contain various obstacles that grant XP when crossed.
     */
    public static void onAgilityObstacleCrossed(ServerPlayer player, String obstacleType) {
            int xp = 1;
            switch (obstacleType) {
                case "rope", "balance" -> xp = 5;
                case "jar" -> xp = 10;
                case "wall" -> xp = 15;
                case "dying" -> xp = 20;
            }
        MineScapePlayerAttachment.awardXp(player, Skill.AGILITY, xp);
    }

    /**
     * Award Thieving XP from pickpocketing NPCs.
     * Pickpocketing NPCs has a chance to grant Thieving XP based on NPC difficulty.
     */
        public static void onPickpocketNPC(ServerPlayer player, String difficulty) {
            int xp = 0;
            switch (difficulty) {
                case "easy" -> xp = 15;
                case "medium" -> xp = 25;
                case "hard" -> xp = 40;
                case "master" -> xp = 60;
                default -> xp = 1;
            }
        MineScapePlayerAttachment.awardXp(player, Skill.THIEVING, xp);
    }

    /**
     * Award Thieving XP from clearing stalls.
     * Clearing market stalls grants Thieving XP based on stall value.
     */
    public static void onStallCleared(ServerPlayer player, int stallValue) {
        int xp = stallValue / 10;
        if (xp < 1) xp = 1;
        MineScapePlayerAttachment.awardXp(player, Skill.THIEVING, xp);
    }

    /**
     * Award Fletching XP from crafting bows.
     * Bows are crafted from logs and string.
     */
    public static void onBowCrafted(ServerPlayer player, int bowCount) {
        int xp = bowCount * 8;
        MineScapePlayerAttachment.awardXp(player, Skill.FLETCHING, xp);
    }

    /**
     * Award Fletching XP from crafting arrows.
     * Arrows are crafted from sticks and feathers.
     */
    public static void onArrowCrafted(ServerPlayer player, int arrowCount) {
        int xp = arrowCount * 4;
        MineScapePlayerAttachment.awardXp(player, Skill.FLETCHING, xp);
    }

    /**
     * Award Fishing XP when a player catches a fish.
     * Call this from the loader-specific fishing hook.
     */
    public static void onFishCaught(ServerPlayer player, Item fishItem) {
                String path = BuiltInRegistries.ITEM.getKey(fishItem).getPath();
            int xp = 10;
            switch (path) {
                case "raw_shrimp":
                    xp = 20;
                    break;
                case "raw_lobster":
                    xp = 30;
                    break;
                case "raw_shark":
                    xp = 50;
                    break;
            }
        MineScapePlayerAttachment.awardXp(player, Skill.FISHING, xp);
    }

    /**
     * Award Firemaking XP when a player lights a fire on a log.
     * Call this from the loader-specific fire-lighting hook.
     */
    public static void onFireLit(ServerPlayer player, BlockPos pos, BlockState state) {
        if (state.is(BlockTags.LOGS)) {
            MineScapePlayerAttachment.awardXp(player, Skill.FIREMAKING, 30);
        }
    }

    /**
     * Award Cooking XP when food is cooked.
     * Call this from the loader-specific smelting/cooking hook.
     */
    public static void onFoodCooked(ServerPlayer player, Item cookedItem) {
                String path = BuiltInRegistries.ITEM.getKey(cookedItem).getPath();
            int xp = 10;
            switch (path) {
                case "cooked_shrimp":
                    xp = 20;
                    break;
                case "cooked_lobster":
                    xp = 30;
                    break;
                case "cooked_shark":
                    xp = 50;
                    break;
            }
        MineScapePlayerAttachment.awardXp(player, Skill.COOKING, xp);
    }

    public static void usePrayerAltar(ServerPlayer player, BlockPos pos) {
        PlayerSkillsData data = MineScapePlayerAttachment.get(player);
        data.restorePrayer();
        MineScapePlayerAttachment.save(player, data);
        player.sendSystemMessage(Component.literal(
            "You recharge your Prayer points (" + data.getPrayerPoints() + "/" + data.getMaxPrayerPoints() + ").")
            .withStyle(ChatFormatting.AQUA));
        player.level().playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.9f, 1.3f);
    }

    public static void useLodestone(ServerPlayer player, BlockPos pos) {
        PlayerSkillsData data = MineScapePlayerAttachment.get(player);
        String dim = player.level().dimension().identifier().toString();
        data.setLodestone(pos.getX(), pos.getY() + 1, pos.getZ(), dim);
        MineScapePlayerAttachment.save(player, data);
        player.sendSystemMessage(Component.literal(
            "Lumbridge Lodestone bound at " + pos.getX() + ", " + (pos.getY() + 1) + ", " + pos.getZ() + ".")
            .withStyle(ChatFormatting.GREEN));
        player.level().playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8f, 1.2f);
    }

    public static void openFletchingTable(ServerPlayer player) {
        PlayerSkillsData data = MineScapePlayerAttachment.get(player);
        if (data.getLevel(Skill.FLETCHING) < 1) {
            player.sendSystemMessage(Component.literal(
                "You need Fletching level 1 to use this table.")             .withStyle(ChatFormatting.RED));
            return;
        }
        player.sendSystemMessage(Component.literal(
            "Fletching Table opened. Fletching level: " + data.getLevel(Skill.FLETCHING) + " (XP: " + data.getXp(Skill.FLETCHING) + ").")
            .withStyle(ChatFormatting.AQUA));
        player.level().playSound(null, player.blockPosition(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.BLOCKS, 0.8f, 1.0f);
        
            // Send packet to client to open the FletchingScreen
            MineScapeNetworking.sendOpenFletchingTable(player);
    }

    public static boolean useAnvil(ServerPlayer player, InteractionHand hand, BlockPos pos) {
        ItemStack held = player.getItemInHand(hand);
        Identifier id = BuiltInRegistries.ITEM.getKey(held.getItem());
        String path = id.getPath();

        String resultItem = null;
        int reqSmithing = 1;
        int xp = 25;

        if ("bronze_bar".equals(path)) {
            resultItem = player.isShiftKeyDown() ? "bronze_pickaxe" : "bronze_scimitar";
            reqSmithing = 1;
            xp = 25;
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

        PlayerSkillsData data = MineScapePlayerAttachment.get(player);
        if (data.getLevel(Skill.SMITHING) < reqSmithing) {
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
        MineScapePlayerAttachment.awardXp(player, Skill.SMITHING, xp);
        player.level().playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.9f, 1.0f);
        player.sendSystemMessage(Component.literal(
            "You smith a " + crafted.getHoverName().getString() + " (+" + xp + " Smithing XP).")
            .withStyle(ChatFormatting.GREEN));
        return true;
    }

    public static void buryBones(ServerPlayer player, InteractionHand hand, int prayerXp) {
        ItemStack stack = player.getItemInHand(hand);
        stack.shrink(1);
        MineScapePlayerAttachment.awardXp(player, Skill.PRAYER, prayerXp);
        player.level().playSound(null, player.blockPosition(), SoundEvents.BONE_MEAL_USE, SoundSource.PLAYERS, 0.8f, 1.0f);
        player.sendSystemMessage(Component.literal(
            "You bury the bones (+" + prayerXp + " Prayer XP).")
            .withStyle(ChatFormatting.GRAY));
    }

    public static void depositCoins(ServerPlayer player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        int count = stack.getCount();
        if (count <= 0) {
            return;
        }
        stack.setCount(0);
        PlayerSkillsData data = MineScapePlayerAttachment.get(player);
        data.addCoins(count);
        MineScapePlayerAttachment.save(player, data);
        player.sendSystemMessage(Component.literal(
            "Deposited " + count + " gp into your coin pouch (Total: " + data.getCoins() + " gp).")
            .withStyle(ChatFormatting.GOLD));
    }

    public static boolean togglePrayer(ServerPlayer player, PrayerType prayer) {
        PlayerSkillsData data = MineScapePlayerAttachment.get(player);
        if (prayer == PrayerType.NONE || data.getActivePrayer() == prayer) {
            data.setActivePrayer(PrayerType.NONE);
            MineScapePlayerAttachment.save(player, data);
            player.sendSystemMessage(Component.literal("Prayer deactivated.").withStyle(ChatFormatting.GRAY));
            return true;
        }
        if (data.getLevel(Skill.PRAYER) < prayer.requiredLevel()) {
            player.sendSystemMessage(Component.literal(
                "You need Prayer level " + prayer.requiredLevel() + " to use " + prayer.displayName() + ".")
                .withStyle(ChatFormatting.RED));
            return false;
        }
        if (data.getPrayerPoints() <= 0) {
            player.sendSystemMessage(Component.literal(
                "You have 0 Prayer points. Recharge at a Prayer Altar.")
                .withStyle(ChatFormatting.RED));
            return false;
        }
        data.setActivePrayer(prayer);
        MineScapePlayerAttachment.save(player, data);
        player.sendSystemMessage(Component.literal(
            "Activated Prayer: " + prayer.displayName() + " (" + prayer.description() + ").")
            .withStyle(ChatFormatting.AQUA));
        return true;
    }

    public static boolean castSpell(ServerPlayer player, SpellType spell) {
        PlayerSkillsData data = MineScapePlayerAttachment.get(player);
        if (data.getLevel(Skill.MAGIC) < spell.requiredLevel()) {
            player.sendSystemMessage(Component.literal(
                "You need Magic level " + spell.requiredLevel() + " to cast " + spell.displayName() + ".")
                .withStyle(ChatFormatting.RED));
            return false;
        }

        boolean hasFireStaff = player.getMainHandItem().is(item("staff_of_fire"))
            || player.getOffhandItem().is(item("staff_of_fire"));

        switch (spell) {
            case WIND_STRIKE -> {
                if (!consumeRunes(player, Map.of("air_rune", 1, "mind_rune", 1))) {
                    return false;
                }
                return castCombatBolt(player, spell, false);
            }
            case FIRE_STRIKE -> {
                Map<String, Integer> cost = hasFireStaff
                    ? Map.of("air_rune", 3, "mind_rune", 1)
                    : Map.of("air_rune", 3, "fire_rune", 2, "mind_rune", 1);
                if (!consumeRunes(player, cost)) {
                    return false;
                }
                return castCombatBolt(player, spell, true);
            }
            case HIGH_ALCHEMY -> {
                ItemStack offhand = player.getOffhandItem();
                if (offhand.isEmpty()) {
                    player.sendSystemMessage(Component.literal(
                        "Place the item you want to alchemize in your offhand.")
                        .withStyle(ChatFormatting.RED));
                    return false;
                }
                Map<String, Integer> cost = hasFireStaff
                    ? Map.of("nature_rune", 1)
                    : Map.of("fire_rune", 5, "nature_rune", 1);
                if (!consumeRunes(player, cost)) {
                    return false;
                }
                String path = BuiltInRegistries.ITEM.getKey(offhand.getItem()).getPath();
                int gp = MineScapeEconomy.highAlchemyValue(path);
                offhand.shrink(1);
                data = MineScapePlayerAttachment.get(player);
                data.addCoins(gp);
                MineScapePlayerAttachment.save(player, data);
                MineScapePlayerAttachment.awardXp(player, Skill.MAGIC, spell.xpReward());
                player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.4f);
                player.sendSystemMessage(Component.literal(
                    "High Level Alchemy converted the item into " + gp + " gp!")
                    .withStyle(ChatFormatting.GOLD));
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
                level.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1.0, player.getZ(), 24, 0.4, 0.6, 0.4, 0.1);
                level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.9f, 1.0f);
                player.sendSystemMessage(Component.literal("Home Teleport complete!").withStyle(ChatFormatting.LIGHT_PURPLE));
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
            player, eye, end, box, entity -> entity instanceof LivingEntity && !entity.isSpectator() && entity != player, 24.0 * 24.0);

        ServerLevel level = (ServerLevel) player.level();
        for (int step = 1; step <= 12; step++) {
            Vec3 p = eye.add(look.scale(step * 1.5));
            level.sendParticles(fiery ? ParticleTypes.FLAME : ParticleTypes.CLOUD, p.x, p.y, p.z, 2, 0.05, 0.05, 0.05, 0.01);
        }

        if (hit != null && hit.getEntity() instanceof LivingEntity target) {
            target.hurtServer(level, player.damageSources().magic(), spell.baseDamage());
            if (fiery) {
                target.igniteForSeconds(3);
            }
            MineScapePlayerAttachment.awardXp(player, Skill.MAGIC, spell.xpReward());
            MineScapePlayerAttachment.awardXp(player, Skill.HITPOINTS, 2);
            level.playSound(null, target.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.8f, fiery ? 1.0f : 1.4f);
            return true;
        }
        MineScapePlayerAttachment.awardXp(player, Skill.MAGIC, Math.max(1, spell.xpReward() / 2));
        level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.6f, 1.3f);
        return true;
    }

    private static boolean consumeRunes(ServerPlayer player, Map<String, Integer> cost) {
        for (Map.Entry<String, Integer> entry : cost.entrySet()) {
            Item rune = item(entry.getKey());
            if (countItem(player, rune) < entry.getValue()) {
                player.sendSystemMessage(Component.literal(
                    "You need " + entry.getValue() + "x " + entry.getKey().replace('_', ' ') + " to cast this spell.")
                    .withStyle(ChatFormatting.RED));
                return false;
            }
        }
        for (Map.Entry<String, Integer> entry : cost.entrySet()) {
            removeItem(player, item(entry.getKey()), entry.getValue());
        }
        return true;
    }

    private static int countItem(ServerPlayer player, Item item) {
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static void removeItem(ServerPlayer player, Item item, int amount) {
        int remaining = amount;
        for (int i = 0; i < player.getInventory().getContainerSize() && remaining > 0; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(item)) {
                int take = Math.min(remaining, stack.getCount());
                stack.shrink(take);
                remaining -= take;
            }
        }
    }

    public static boolean buyFromShop(ServerPlayer player, String itemId, int count) {
        MineScapeEconomy.ShopOffer offer = MineScapeEconomy.getOffer(itemId);
        if (offer == null) {
            player.sendSystemMessage(Component.literal("Unknown shop item: " + itemId).withStyle(ChatFormatting.RED));
            return false;
        }
        int clamped = Math.clamp(count, 1, 64);
        long totalCost = (long) offer.priceGp() * clamped;
        PlayerSkillsData data = MineScapePlayerAttachment.get(player);
        if (!data.spendCoins(totalCost)) {
            player.sendSystemMessage(Component.literal(
                "Not enough GP! Need " + totalCost + " gp, you have " + data.getCoins() + " gp.")
                .withStyle(ChatFormatting.RED));
            return false;
        }
        MineScapePlayerAttachment.save(player, data);
        ItemStack bought = new ItemStack(item(offer.itemId()), clamped);
        if (!player.getInventory().add(bought)) {
            player.level().addFreshEntity(new ItemEntity(
                player.level(), player.getX(), player.getY() + 0.5, player.getZ(), bought));
        }
        player.sendSystemMessage(Component.literal(
            "Purchased " + clamped + "x " + offer.displayName() + " for " + totalCost + " gp.")
            .withStyle(ChatFormatting.GOLD));
        return true;
    }

    public static void handleClientAction(ServerPlayer player, String action, String argument) {
        switch (action) {
            case "prayer" -> {
                PrayerType prayer = PrayerType.byId(argument);
                if (prayer != null) {
                    togglePrayer(player, prayer);
                }
            }
            case "spell" -> {
                SpellType spell = SpellType.byId(argument);
                if (spell != null) {
                    castSpell(player, spell);
                }
            }
            case "buy" -> buyFromShop(player, argument, 1);
                case "fletch_bow" -> fletchBow(player, argument);
                case "fletch_arrows" -> fletchArrows(player, argument);
            default -> {
            }
        }
    }

        /**
         * Handle bow fletching from the fletching table.
         * argument format: "bow_type" (e.g., "shortbow", "oak_shortbow", "magic_longbow")
         */
        public static void fletchBow(ServerPlayer player, String bowType) {
            PlayerSkillsData data = MineScapePlayerAttachment.get(player);
        
            // Map of bow types to required logs, bow string, and fletching level
                    var bowRequirements = new java.util.HashMap<String, Object[]>();
                    bowRequirements.put("shortbow", new Object[]{"logs", "bow_string", 1});
                    bowRequirements.put("oak_shortbow", new Object[]{"oak_logs", "bow_string", 5});
                    bowRequirements.put("willow_shortbow", new Object[]{"willow_logs", "bow_string", 10});
                    bowRequirements.put("maple_shortbow", new Object[]{"maple_logs", "bow_string", 20});
                    bowRequirements.put("yew_shortbow", new Object[]{"yew_logs", "bow_string", 30});
                    bowRequirements.put("magic_shortbow", new Object[]{"magic_logs", "bow_string", 50});
                    bowRequirements.put("longbow", new Object[]{"logs", "bow_string", 1});
                    bowRequirements.put("oak_longbow", new Object[]{"oak_logs", "bow_string", 10});
                    bowRequirements.put("willow_longbow", new Object[]{"willow_logs", "bow_string", 15});
                    bowRequirements.put("maple_longbow", new Object[]{"maple_logs", "bow_string", 25});
                    bowRequirements.put("yew_longbow", new Object[]{"yew_logs", "bow_string", 35});
                    bowRequirements.put("magic_longbow", new Object[]{"magic_logs", "bow_string", 55});

            Object[] req = bowRequirements.get(bowType);
            if (req == null) {
                player.sendSystemMessage(Component.literal("Unknown bow type: " + bowType).withStyle(ChatFormatting.RED));
                return;
            }

            String logItem = (String) req[0];
            String stringItem = (String) req[1];
            int requiredLevel = (int) req[2];

            if (data.getLevel(Skill.FLETCHING) < requiredLevel) {
                player.sendSystemMessage(Component.literal(
                    "You need Fletching level " + requiredLevel + " to make a " + bowType + ".")
                    .withStyle(ChatFormatting.RED));
                return;
            }

            // Check for required items in inventory
            Item logStack = item(logItem);
            Item stringStack = item(stringItem);
        
            if (!player.getInventory().contains(logStack) || !player.getInventory().contains(stringStack)) {
                player.sendSystemMessage(Component.literal(
                    "You need " + logItem.replace("_", " ") + " and " + stringItem.replace("_", " ") + " to make a " + bowType + ".")
                    .withStyle(ChatFormatting.RED));
                return;
            }

            // Consume items
            player.getInventory().removeItem(logStack, 1);
            player.getInventory().removeItem(stringStack, 1);

            // Give crafted bow
            Item craftedBow = item(bowType);
            ItemStack crafted = new ItemStack(craftedBow, 1);
            if (!player.getInventory().add(crafted)) {
                player.level().addFreshEntity(new ItemEntity(
                    player.level(), player.getX(), player.getY() + 0.5, player.getZ(), crafted));
            }

            // Award XP
            onBowCrafted(player, 1);
        
            player.sendSystemMessage(Component.literal(
                "You craft a " + crafted.getHoverName().getString() + " (+8 Fletching XP).")
                .withStyle(ChatFormatting.GREEN));
            player.level().playSound(null, player.blockPosition(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.BLOCKS, 0.8f, 1.0f);
        }

        /**
         * Handle arrow fletching from the fletching table.
         * argument format: "arrow_type" (e.g., "bronze_arrows", "iron_arrows", "rune_arrows")
         */
        public static void fletchArrows(ServerPlayer player, String arrowType) {
            PlayerSkillsData data = MineScapePlayerAttachment.get(player);
        
            // Map of arrow types to required shafts, feathers, and fletching level
                    var arrowRequirements = new java.util.HashMap<String, Object[]>();
                    arrowRequirements.put("bronze_arrows", new Object[]{"arrow_shafts", "feathers", 1});
                    arrowRequirements.put("iron_arrows", new Object[]{"arrow_shafts", "feathers", 15});
                    arrowRequirements.put("steel_arrows", new Object[]{"arrow_shafts", "feathers", 30});
                    arrowRequirements.put("mithril_arrows", new Object[]{"arrow_shafts", "feathers", 45});
                    arrowRequirements.put("adamant_arrows", new Object[]{"arrow_shafts", "feathers", 60});
                    arrowRequirements.put("rune_arrows", new Object[]{"arrow_shafts", "feathers", 75});

            Object[] req = arrowRequirements.get(arrowType);
            if (req == null) {
                player.sendSystemMessage(Component.literal("Unknown arrow type: " + arrowType).withStyle(ChatFormatting.RED));
                return;
            }

            String shaftItem = (String) req[0];
            String featherItem = (String) req[1];
            int requiredLevel = (int) req[2];

            if (data.getLevel(Skill.FLETCHING) < requiredLevel) {
                player.sendSystemMessage(Component.literal(
                    "You need Fletching level " + requiredLevel + " to make " + arrowType + ".")
                    .withStyle(ChatFormatting.RED));
                return;
            }

            // Check for required items in inventory (15 shafts + 15 feathers = 15 arrows)
            Item shaftStack = item(shaftItem);
            Item featherStack = item(featherItem);
        
            if (!player.getInventory().contains(shaftStack, 15) || !player.getInventory().contains(featherStack, 15)) {
                player.sendSystemMessage(Component.literal(
                    "You need 15 " + shaftItem.replace("_", " ") + " and 15 " + featherItem.replace("_", " ") + " to make " + arrowType + ".")
                    .withStyle(ChatFormatting.RED));
                return;
            }

            // Consume items
            player.getInventory().removeItem(shaftStack, 15);
            player.getInventory().removeItem(featherStack, 15);

            // Give crafted arrows (15 arrows per batch)
            Item craftedArrows = item(arrowType);
            ItemStack crafted = new ItemStack(craftedArrows, 15);
            if (!player.getInventory().add(crafted)) {
                player.level().addFreshEntity(new ItemEntity(
                    player.level(), player.getX(), player.getY() + 0.5, player.getZ(), crafted));
            }

            // Award XP (4 XP per arrow = 60 XP per batch of 15)
            onArrowCrafted(player, 15);
        
            player.sendSystemMessage(Component.literal(
                "You craft 15x " + crafted.getHoverName().getString() + " (+60 Fletching XP).")
                .withStyle(ChatFormatting.GREEN));
            player.level().playSound(null, player.blockPosition(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.BLOCKS, 0.8f, 1.0f);
        }

        /**
         * Called when using a bow item (right-click) - opens fletching table if on one, otherwise no-op
         */
        public static void useBow(ServerPlayer player, InteractionHand hand, String bowType, int requiredFletchingLevel) {
            // Just a placeholder for potential bow usage mechanics
            // For now, opening the fletching table is handled by the block interaction
        }

        /**
         * Called when using an arrow item (right-click) - placeholder
         */
        public static void useArrow(ServerPlayer player, InteractionHand hand, String arrowType, int requiredFletchingLevel) {
            // Placeholder for arrow usage
        }

    public static Item item(String path) {
        return BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(Constants.MOD_ID, path));
    }

    public static Block block(String path) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(Constants.MOD_ID, path));
    }
}
