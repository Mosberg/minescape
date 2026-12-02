package dev.mosberg.minescape.minescape.neoforge;

import dev.mosberg.minescape.minescape.Constants;
import dev.mosberg.minescape.minescape.neoforge.network.MineScapeNetworking;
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

/**
 * Core server-side RuneScape gameplay mechanics on NeoForge.
 */
public final class MineScapeNeoForgeGameplay {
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

    private static int tickCounter = 0;

    // Special attack system
    private static final int SPECIAL_ATTACK_MAX = 100;
    private static int specialAttackLevel = SPECIAL_ATTACK_MAX; // Start at max for testing

    private MineScapeNeoForgeGameplay() {}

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
        if (result.xpGained() > 0) {
            MineScapeNetworking.sendXpDrop(player, skill, result.xpGained(), result.oldLevel(), result.newLevel());
        }
        if (result.leveledUp()) {
            player.sendSystemMessage(Component.literal(
                "Congratulations, you just advanced a " + skill.displayName()
                    + " level! Your " + skill.displayName() + " level is now " + result.newLevel() + ".")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.1f);
        }
        return result;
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
        if (Constants.MOD_ID.equals(itemId.getNamespace())) {
            Integer req = WEAPON_ATTACK_LEVELS.get(itemId.getPath());
            if (req != null && data.getLevel(Skill.ATTACK) < req) {
                player.sendSystemMessage(Component.literal(
                    "You need Attack level " + req + " to wield this weapon effectively!")
                    .withStyle(ChatFormatting.RED));
                return;
            }
        }
        int bonus = data.getActivePrayer() == PrayerType.SUPERHUMAN_STRENGTH ? 4
            : data.getActivePrayer() == PrayerType.BURST_OF_STRENGTH ? 2 : 0;
        if (bonus > 0 && living.isAlive()) {
            living.hurtServer((ServerLevel) player.level(), player.damageSources().playerAttack(player), bonus);
        }
        awardXp(player, Skill.ATTACK, 8);
        awardXp(player, Skill.STRENGTH, 8);
        awardXp(player, Skill.HITPOINTS, 4);
    }

    public static float modifyIncomingDamage(ServerPlayer player, DamageSource source, float amount) {
        PrayerType prayer = getSkills(player).getActivePrayer();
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
        int coinCount = 5 + level.getRandom().nextInt(21);
        level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
            new ItemStack(item("gold_coins"), coinCount)));
        level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
            new ItemStack(item("bones"), 1)));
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
        int xp = switch (BuiltInRegistries.ITEM.getKey(herbItem.getItem()).getPath()) {
            "ranarr_white_leguard", "marentill", "tarromin", "harralander", "irit" -> 5;
            "kwirius", "ferntube" -> 10;
            default -> 1;
        };
        awardXp(player, Skill.HERBLORE, xp);
    }

    /**
     * Award Herblore XP from secondary herb sources.
     * Some herbs can be obtained from monster drops or other activities.
     */
    public static void onHerbSecondaryXp(ServerPlayer player, String herbPath, int amount) {
        int xp = amount switch {
            "ranarr_white_leguard", "marentill", "tarromin", "harralander", "irit" -> 3;
            "kwirius", "ferntube" -> 5;
            default -> 1;
        };
        awardXp(player, Skill.HERBLORE, xp);
    }

    /**
     * Award Herblore XP from cleaned grimy herbs in noted form.
     */
    public static void onHerbNotedXp(ServerPlayer player, String herbPath, int amount) {
        int xp = amount switch {
            "ranarr_white_leguard", "marentill", "tarromin", "harralander", "irit" -> 2;
            "kwirius", "ferntube" -> 3;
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
     * Award Runecraft XP from rune crafting.
     * Rune crafting is done at altars using essence.
     */
    public static void onRuneCrafted(ServerPlayer player, int essenceCount) {
        int xp = essenceCount * 8;
        awardXp(player, Skill.RUNECRAFT, xp);
    }

    /**
     * Award Agility XP from completing course obstacles.
     * Agility courses contain various obstacles that grant XP when crossed.
     */
    public static void onAgilityObstacleCrossed(ServerPlayer player, String obstacleType) {
        int xp = obstacleType switch {
            "rope", "balance" -> 5;
            "jar" -> 10;
            "wall" -> 15;
            "dying" -> 20;
            default -> 1;
        };
        awardXp(player, Skill.AGILITY, xp);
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
    public static void onPickpocketNPC(ServerPlayer player, int difficulty) {
        int xp = difficulty switch {
            "easy" -> 15;
            "medium" -> 25;
            "hard" -> 40;
            "master" -> 60;
            default -> 1;
        };
        awardXp(player, Skill.THIEVING, xp);
    }

    /**
     * Award Thieving XP from clearing stalls.
     * Clearing market stalls grants Thieving XP based on stall value.
     */
    public static void onStallCleared(ServerPlayer player, int stallValue) {
        int xp = stallValue / 10;
        if (xp < 1) xp = 1;
        awardXp(player, Skill.THIEVING, xp);
    }

    /**
     * Award Fishing XP when a player catches a fish.
     * Call this from the loader-specific fishing hook.
     */
    public static void onFishCaught(ServerPlayer player, Item fishItem) {
        int xp = switch (BuiltInRegistries.ITEM.getKey(fishItem.getItem()).getPath()) {
            case "raw_shrimp" -> 20;
            case "raw_lobster" -> 30;
            case "raw_shark" -> 50;
            default -> 10;
        };
        awardXp(player, Skill.FISHING, xp);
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
    public static void onFoodCooked(ServerPlayer player, Item cookedItem) {
        int xp = switch (BuiltInRegistries.ITEM.getKey(cookedItem.getItem()).getPath()) {
            case "cooked_shrimp" -> 20;
            case "cooked_lobster" -> 30;
            case "cooked_shark" -> 50;
            default -> 10;
        };
        awardXp(player, Skill.COOKING, xp);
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
        player.level().playSound(null, player.blockPosition(), SoundEvents.BONE_MEAL_USE, SoundSource.PLAYERS, 0.8f, 1.0f);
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
                if (!consumeRunes(player, Map.of("air_rune", 1, "mind_rune", 1))) return false;
                return castCombatBolt(player, spell, false);
            }
            case FIRE_STRIKE -> {
                Map<String, Integer> cost = hasFireStaff
                    ? Map.of("air_rune", 3, "mind_rune", 1)
                    : Map.of("air_rune", 3, "fire_rune", 2, "mind_rune", 1);
                if (!consumeRunes(player, cost)) return false;
                return castCombatBolt(player, spell, true);
            }
            case HIGH_ALCHEMY -> {
                ItemStack offhand = player.getOffhandItem();
                if (offhand.isEmpty()) return false;
                Map<String, Integer> cost = hasFireStaff
                    ? Map.of("nature_rune", 1)
                    : Map.of("fire_rune", 5, "nature_rune", 1);
                if (!consumeRunes(player, cost)) return false;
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
                level.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1.0, player.getZ(), 24, 0.4, 0.6, 0.4, 0.1);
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
            player, eye, end, box, entity -> entity instanceof LivingEntity && !entity.isSpectator() && entity != player, 576.0);
        ServerLevel level = (ServerLevel) player.level();
        if (hit != null && hit.getEntity() instanceof LivingEntity target) {
            target.hurtServer(level, player.damageSources().magic(), spell.baseDamage());
            if (fiery) target.igniteForSeconds(3);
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
                if (stack.is(rune)) total += stack.getCount();
            }
            if (total < entry.getValue()) return false;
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
        if (offer == null) return false;
        int clamped = Math.clamp(count, 1, 64);
        long totalCost = (long) offer.priceGp() * clamped;
        PlayerSkillsData data = getSkills(player);
        if (!data.spendCoins(totalCost)) return false;
        saveSkills(player, data);
        ItemStack bought = new ItemStack(item(offer.itemId()), clamped);
        if (!player.getInventory().add(bought)) {
            player.level().addFreshEntity(new ItemEntity(
                player.level(), player.getX(), player.getY() + 0.5, player.getZ(), bought));
        }
        return true;
    }

    public static void handleClientAction(ServerPlayer player, String action, String argument) {
        switch (action) {
            case "prayer" -> {
                PrayerType prayer = PrayerType.byId(argument);
                if (prayer != null) togglePrayer(player, prayer);
            }
            case "spell" -> {
                SpellType spell = SpellType.byId(argument);
                if (spell != null) castSpell(player, spell);
            }
            case "buy" -> buyFromShop(player, argument, 1);
            default -> {}
        }
    }

    public static Item item(String path) {
        return BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(Constants.MOD_ID, path));
    }

    public static Block block(String path) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(Constants.MOD_ID, path));
    }
}
public static void onBowCrafted(ServerPlayer player, int bowCount) {\n        int xp = bowCount * 8;\n        awardXp(player, Skill.FLETCHING, xp);\n    }\n\n    public static void onArrowCrafted(ServerPlayer player, int arrowCount) {\n        int xp = arrowCount * 4;\n        awardXp(player, Skill.FLETCHING, xp);\n    }
