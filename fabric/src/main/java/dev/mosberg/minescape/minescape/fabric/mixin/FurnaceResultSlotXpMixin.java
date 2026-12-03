package dev.mosberg.minescape.minescape.fabric.mixin;

import dev.mosberg.minescape.minescape.fabric.MineScapeGameplay;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.FurnaceResultSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FurnaceResultSlot.class)
abstract class FurnaceResultSlotXpMixin {
    @Inject(method = "onTake", at = @At("RETURN"))
    private void minescape$awardCookingXp(Player player, ItemStack stack, CallbackInfo ci) {
        if (player instanceof ServerPlayer serverPlayer) {
            MineScapeGameplay.onFoodCooked(serverPlayer, stack);
        }
    }
}
