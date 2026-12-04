package dev.mosberg.minescape.minescape.fabric;

import dev.mosberg.minescape.minescape.CommonClass;
import dev.mosberg.minescape.minescape.Constants;
import dev.mosberg.minescape.minescape.content.ModContent;
import dev.mosberg.minescape.minescape.fabric.network.MineScapeNetworking;
import dev.mosberg.minescape.minescape.rpg.MeleeCombatRules;
import dev.mosberg.minescape.minescape.rpg.FletchingRecipes;
import dev.mosberg.minescape.minescape.rpg.PlayerSkillsData;
import dev.mosberg.minescape.minescape.rpg.Skill;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

import java.util.function.Consumer;

public final class MineScapeFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        CommonClass.init();
        ModContent.register(new MineScapeContent());
        MineScapeContent.registerCreativeTab();
        MineScapeNetworking.registerServer();
        MineScapeCommands.register();

        ServerTickEvents.END_SERVER_TICK.register(MineScapeGameplay::onServerTick);

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
            MineScapeNetworking.sendSkills(handler.getPlayer(), MineScapePlayerAttachment.get(handler.getPlayer())));

        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) ->
            MineScapeNetworking.sendSkills(newPlayer, MineScapePlayerAttachment.get(newPlayer)));

        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            if (player instanceof ServerPlayer serverPlayer) {
                return MineScapeGameplay.canBreakBlock(world, serverPlayer, pos, state);
            }
            return true;
        });

        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (player instanceof ServerPlayer serverPlayer) {
                MineScapeGameplay.onBlockBroken(world, serverPlayer, pos, state);
            }
        });

        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClientSide()
                    || hand != InteractionHand.MAIN_HAND
                    || !player.isShiftKeyDown()
                    || player.isSpectator()
                    || !(player instanceof ServerPlayer serverPlayer)) {
                return InteractionResult.PASS;
            }
            String difficulty;
            if (entity instanceof Villager villager && !villager.isBaby()) {
                difficulty = "easy";
            } else if (entity instanceof WanderingTrader) {
                difficulty = "medium";
            } else {
                return InteractionResult.PASS;
            }
            MineScapeGameplay.onPickpocketNPC(serverPlayer, difficulty);
            return InteractionResult.SUCCESS;
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (entity instanceof LivingEntity) {
                if (world.isClientSide()) {
                    boolean ready = MineScapePlayerAttachment.getMeleeCombatState(player).tryStartAttack(
                        world.getGameTime(), MeleeCombatRules.ATTACK_COOLDOWN_TICKS);
                    return ready ? InteractionResult.PASS : InteractionResult.FAIL;
                }
                if (player instanceof ServerPlayer serverPlayer) {
                    MineScapeGameplay.onPlayerAttackEntity(serverPlayer, entity);
                    return InteractionResult.FAIL;
                }
            }
            return InteractionResult.PASS;
        });

        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayer serverPlayer) {
                if (MineScapeGameplay.blocksIncomingDamage(serverPlayer, source)) {
                    return false;
                }
            }
            return true;
        });

        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damageTaken, blocked) -> {
            if (damageTaken > 0.0F) {
                MineScapeGameplay.awardRangedHitXp(source);
            }
        });

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (damageSource.getEntity() instanceof ServerPlayer killer) {
                MineScapeGameplay.onMobKilled(killer, entity);
            }
        });

        Registry.register(BuiltInRegistries.TEST_FUNCTION,
            Identifier.fromNamespaceAndPath(Constants.MOD_ID, "minescape_altar_and_ores"),
            (Consumer<GameTestHelper>) helper -> {
                BlockPos pos = new BlockPos(1, 1, 1);
                helper.setBlock(pos, MineScapeGameplay.block("prayer_altar"));
                helper.assertTrue(
                    helper.getBlockState(pos).getLightEmission() >= 8,
                    "Prayer Altar must emit light level 8 or higher");
                helper.assertTrue(
                    MineScapeGameplay.block("runecrafting_altar").defaultBlockState().getLightEmission() >= 8,
                    "Runecrafting Altar must emit light level 8 or higher");
                helper.assertTrue(
                    MineScapeGameplay.item("rune_essence") != net.minecraft.world.item.Items.AIR,
                    "Rune Essence must be registered");

                PlayerSkillsData data = new PlayerSkillsData();
                data.addXp(Skill.MINING, 100);
                helper.assertTrue(data.getLevel(Skill.MINING) == 2, "100 Mining XP should reach level 2");
                helper.succeed();
            });

        Registry.register(BuiltInRegistries.TEST_FUNCTION,
            Identifier.fromNamespaceAndPath(Constants.MOD_ID, "minescape_fletching"),
            (Consumer<GameTestHelper>) helper -> {
                Player player = helper.makeMockServerPlayer(GameType.SURVIVAL);
                PlayerSkillsData data = new PlayerSkillsData();
                Item oakLogs = MineScapeGameplay.item("oak_logs");
                Item logs = MineScapeGameplay.item("logs");
                Item bowString = MineScapeGameplay.item("bow_string");
                Item arrowShafts = MineScapeGameplay.item("arrow_shafts");
                Item feathers = MineScapeGameplay.item("feathers");

                player.getInventory().add(new ItemStack(oakLogs));
                player.getInventory().add(new ItemStack(bowString));
                MineScapeGameplay.FletchingResult underLevel = MineScapeGameplay.craftFletching(
                    player.getInventory(), data, "oak_shortbow", FletchingRecipes.Category.BOWS);
                helper.assertTrue(
                    underLevel.failure() == MineScapeGameplay.FletchingFailure.LEVEL_TOO_LOW
                        && MineScapeGameplay.countItem(player.getInventory(), oakLogs) == 1
                        && MineScapeGameplay.countItem(player.getInventory(), bowString) == 1
                        && data.getXp(Skill.FLETCHING) == 0,
                    "A player below the recipe level must keep the required materials");

                MineScapeGameplay.FletchingResult wrongCategory = MineScapeGameplay.craftFletching(
                    player.getInventory(), data, "shortbow", FletchingRecipes.Category.ARROWS);
                helper.assertTrue(
                    wrongCategory.failure() == MineScapeGameplay.FletchingFailure.WRONG_CATEGORY
                        && MineScapeGameplay.countItem(player.getInventory(), oakLogs) == 1
                        && data.getXp(Skill.FLETCHING) == 0,
                    "A recipe submitted to the wrong category must not consume materials");

                MineScapeGameplay.FletchingResult missingMaterials = MineScapeGameplay.craftFletching(
                    player.getInventory(), data, "shortbow", FletchingRecipes.Category.BOWS);
                helper.assertTrue(
                    missingMaterials.failure() == MineScapeGameplay.FletchingFailure.MISSING_MATERIALS
                        && MineScapeGameplay.countItem(player.getInventory(), oakLogs) == 1
                        && MineScapeGameplay.countItem(player.getInventory(), bowString) == 1
                        && data.getXp(Skill.FLETCHING) == 0,
                    "A recipe missing materials must not consume the materials it does have");

                player.getInventory().add(new ItemStack(logs));
                MineScapeGameplay.FletchingResult shortbow = MineScapeGameplay.craftFletching(
                    player.getInventory(), data, "shortbow", FletchingRecipes.Category.BOWS);
                helper.assertTrue(
                    shortbow.succeeded()
                        && MineScapeGameplay.countItem(player.getInventory(), logs) == 0
                        && MineScapeGameplay.countItem(player.getInventory(), bowString) == 0
                        && MineScapeGameplay.countItem(
                            player.getInventory(), MineScapeGameplay.item("shortbow")) == 1
                        && data.getXp(Skill.FLETCHING) == 8,
                    "A valid shortbow action must consume inputs, create output, and award XP");

                player.getInventory().add(new ItemStack(arrowShafts, 15));
                player.getInventory().add(new ItemStack(feathers, 15));
                MineScapeGameplay.FletchingResult arrows = MineScapeGameplay.craftFletching(
                    player.getInventory(), data, "bronze_arrows", FletchingRecipes.Category.ARROWS);
                helper.assertTrue(
                    arrows.succeeded()
                        && MineScapeGameplay.countItem(player.getInventory(), arrowShafts) == 0
                        && MineScapeGameplay.countItem(player.getInventory(), feathers) == 0
                        && MineScapeGameplay.countItem(
                            player.getInventory(), MineScapeGameplay.item("bronze_arrows")) == 15
                        && data.getXp(Skill.FLETCHING) == 68,
                    "A valid arrow action must consume materials, create a batch, and award XP");
                helper.succeed();
            });
    }
}
