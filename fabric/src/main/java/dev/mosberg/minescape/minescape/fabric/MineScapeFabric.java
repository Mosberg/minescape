package dev.mosberg.minescape.minescape.fabric;

import dev.mosberg.minescape.minescape.CommonClass;
import dev.mosberg.minescape.minescape.Constants;
import dev.mosberg.minescape.minescape.content.ModContent;
import dev.mosberg.minescape.minescape.fabric.dev.MineScapeBridge;
import dev.mosberg.minescape.minescape.fabric.network.MineScapeNetworking;
import dev.mosberg.minescape.minescape.rpg.PlayerSkillsData;
import dev.mosberg.minescape.minescape.rpg.Skill;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.entity.EntityItemPickupEvent;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.PlayerInteractEvent.RightClickBlock;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.tags.BlockTags;

import java.util.function.Consumer;

public final class MineScapeFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        CommonClass.init();
        ModContent.register(new MineScapeContent());
        MineScapeContent.registerCreativeTab();
        MineScapeNetworking.registerServer();
        MineScapeCommands.register();
        MineScapeBridge.startIfDevelopment();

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

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (!world.isClientSide() && player instanceof ServerPlayer serverPlayer) {
                MineScapeGameplay.onPlayerAttackEntity(serverPlayer, entity);
            }
            return InteractionResult.PASS;
        });

        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayer serverPlayer) {
                float modified = MineScapeGameplay.modifyIncomingDamage(serverPlayer, source, amount);
                if (modified < amount && modified > 0.0f) {
                    entity.heal(amount - modified);
                }
            }
            return true;
        });

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (damageSource.getEntity() instanceof ServerPlayer killer) {
                MineScapeGameplay.onMobKilled(killer, entity);
            }
        });

        // Firemaking: right-click with flint and steel on logs
        RightClickBlock.EVENT.register((world, player, hand, pos, state, hitResult) -> {
            if (player instanceof ServerPlayer serverPlayer && !world.isClientSide()) {
                ItemStack held = player.getItemInHand(hand);
                if (held.is(Items.FLINT_AND_STEEL) && state.is(BlockTags.LOGS)) {
                    MineScapeGameplay.onFireLit(serverPlayer, pos, state);
                }
            }
            return InteractionResult.PASS;
        });

        // Fishing: picking up raw fish items awards Fishing XP
        // Cooking: picking up cooked fish items awards Cooking XP
        EntityItemPickupEvent.EVENT.register((player, item) -> {
            if (player instanceof ServerPlayer serverPlayer) {
                ItemStack stack = item.getStack();
                Item fishItem = stack.getItem();
                String path = BuiltInRegistries.ITEM.getKey(fishItem).getPath();
                if (path.startsWith("raw_")) {
                    MineScapeGameplay.onFishCaught(serverPlayer, fishItem);
                } else if (path.startsWith("cooked_")) {
                    MineScapeGameplay.onFoodCooked(serverPlayer, fishItem);
                }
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

                PlayerSkillsData data = new PlayerSkillsData();
                data.addXp(Skill.MINING, 100);
                helper.assertTrue(data.getLevel(Skill.MINING) == 2, "100 Mining XP should reach level 2");
                helper.succeed();
            });
    }
}
