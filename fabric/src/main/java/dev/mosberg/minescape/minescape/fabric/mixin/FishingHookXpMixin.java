package dev.mosberg.minescape.minescape.fabric.mixin;

import dev.mosberg.minescape.minescape.fabric.MineScapeGameplay;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FishingHook.class)
abstract class FishingHookXpMixin {
    @Inject(method = "retrieve", at = @At("HEAD"))
    private void minescape$awardFishingXp(ItemStack rodStack, CallbackInfoReturnable<Integer> cir) {
        FishingHook hook = (FishingHook) (Object) this;
        if (hook.getPlayerOwner() instanceof ServerPlayer player
            && hook.getHookedIn() instanceof ItemEntity caughtItem) {
            MineScapeGameplay.onFishCaught(player, caughtItem.getItem());
        }
    }
}
