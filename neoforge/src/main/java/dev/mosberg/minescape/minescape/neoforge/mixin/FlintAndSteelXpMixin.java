package dev.mosberg.minescape.minescape.neoforge.mixin;

import dev.mosberg.minescape.minescape.neoforge.MineScapeNeoForgeGameplay;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FlintAndSteelItem.class)
abstract class FlintAndSteelXpMixin {
    @Inject(method = "useOn", at = @At("RETURN"))
    private void minescape$awardFiremakingXp(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        if (!(context.getPlayer() instanceof ServerPlayer player)
            || context.getLevel().isClientSide()
            || !cir.getReturnValue().consumesAction()) {
            return;
        }

        BlockPos logPos = context.getClickedPos();
        BlockState logState = context.getLevel().getBlockState(logPos);
        BlockPos firePos = logPos.relative(context.getClickedFace());
        if (logState.is(BlockTags.LOGS) && context.getLevel().getBlockState(firePos).is(Blocks.FIRE)) {
            MineScapeNeoForgeGameplay.onFireLit(player, logPos, logState);
        }
    }
}
