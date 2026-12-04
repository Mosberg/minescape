package dev.mosberg.minescape.minescape.neoforge;

import java.util.function.BiConsumer;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

public final class AgilityObstacleBlock extends Block {
    private final String obstacleType;
    private final BiConsumer<ServerPlayer, String> onObstacleCrossed;

    public AgilityObstacleBlock(
            BlockBehaviour.Properties properties,
            String obstacleType,
            BiConsumer<ServerPlayer, String> onObstacleCrossed) {
        super(properties);
        this.obstacleType = obstacleType;
        this.onObstacleCrossed = onObstacleCrossed;
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        super.stepOn(level, pos, state, entity);
        if (!level.isClientSide() && entity instanceof ServerPlayer player) {
            onObstacleCrossed.accept(player, obstacleType);
        }
    }
}
