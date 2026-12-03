package dev.mosberg.minescape.minescape.neoforge;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public final class MineScapeBowItem extends BowItem {
    private final int requiredFletchingLevel;

    public MineScapeBowItem(Item.Properties properties, int requiredFletchingLevel) {
        super(properties);
        this.requiredFletchingLevel = requiredFletchingLevel;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer
            && !MineScapeNeoForgeGameplay.canUseBow(serverPlayer, requiredFletchingLevel)) {
            return InteractionResult.FAIL;
        }
        return super.use(level, player, hand);
    }
}
