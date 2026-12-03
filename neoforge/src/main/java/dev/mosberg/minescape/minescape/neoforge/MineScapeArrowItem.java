package dev.mosberg.minescape.minescape.neoforge;

import dev.mosberg.minescape.minescape.rpg.RangedCombatRules;
import dev.mosberg.minescape.minescape.rpg.Skill;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class MineScapeArrowItem extends ArrowItem {
    public MineScapeArrowItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public AbstractArrow createArrow(Level level, ItemStack stack, LivingEntity shooter, ItemStack weapon) {
        AbstractArrow arrow = super.createArrow(level, stack, shooter, weapon);
        if (shooter instanceof ServerPlayer player) {
            String arrowPath = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            int rangedLevel = MineScapeNeoForgeGameplay.getSkills(player).getLevel(Skill.RANGED);
            arrow.setBaseDamage(RangedCombatRules.arrowBaseDamage(rangedLevel, arrowPath));
        }
        return arrow;
    }
}
