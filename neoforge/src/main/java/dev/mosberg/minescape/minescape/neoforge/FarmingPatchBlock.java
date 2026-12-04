package dev.mosberg.minescape.minescape.neoforge;

import java.util.function.BiConsumer;

import dev.mosberg.minescape.minescape.Constants;
import dev.mosberg.minescape.minescape.rpg.FarmingPatchRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.NonNull;

public final class FarmingPatchBlock extends Block {
    public static final IntegerProperty AGE = BlockStateProperties.AGE_7;

    private final BiConsumer<Player, Integer> harvestReward;

    public FarmingPatchBlock(
            BlockBehaviour.Properties properties,
            BiConsumer<Player, Integer> harvestReward) {
        super(properties);
        this.harvestReward = harvestReward;
        registerDefaultState(stateDefinition.any().setValue(AGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        int age = state.getValue(AGE);
        return age > 0 && age < FarmingPatchRules.MAX_AGE;
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource random) {
        if (random.nextInt(3) != 0) {
            return;
        }
        int age = state.getValue(AGE);
        int grownAge = FarmingPatchRules.grow(age);
        if (grownAge != age) {
            level.setBlock(pos, state.setValue(AGE, grownAge), 2);
        }
    }

    @Override
    protected @NonNull InteractionResult useItemOn(
            @NonNull ItemStack stack,
            @NonNull BlockState state,
            @NonNull Level level,
            @NonNull BlockPos pos,
            @NonNull Player player,
            @NonNull InteractionHand hand,
            @NonNull BlockHitResult hit) {
        if (!stack.is(item("guam_seed")) || state.getValue(AGE) != 0) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        FarmingPatchRules.plant(state.getValue(AGE)).ifPresent(age -> {
            if (!player.isCreative()) {
                stack.shrink(1);
            }
            level.setBlock(pos, state.setValue(AGE, age), 3);
        });
        return InteractionResult.CONSUME;
    }

    @Override
    protected @NonNull InteractionResult useWithoutItem(
            @NonNull BlockState state,
            @NonNull Level level,
            @NonNull BlockPos pos,
            @NonNull Player player,
            @NonNull BlockHitResult hit) {
        if (!FarmingPatchRules.canHarvest(state.getValue(AGE))) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        level.setBlock(pos, state.setValue(AGE, 0), 3);
        popResource(level, pos, new ItemStack(item("guam_leaf")));
        popResource(level, pos, new ItemStack(item("guam_seed")));
        harvestReward.accept(player, FarmingPatchRules.HARVEST_XP);
        return InteractionResult.CONSUME;
    }

    private static Item item(String path) {
        return BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(Constants.MOD_ID, path));
    }
}
