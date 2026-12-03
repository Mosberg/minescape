package dev.mosberg.minescape.minescape.fabric;

import dev.mosberg.minescape.minescape.rpg.MeleeCombatRules;
import dev.mosberg.minescape.minescape.rpg.MeleeCombatState;
import dev.mosberg.minescape.minescape.rpg.PlayerSkillsData;
import dev.mosberg.minescape.minescape.rpg.SlayerTaskCatalog;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;

public final class MineScapeFabricGameTests {
    @GameTest
    public void playerStateAttachments(GameTestHelper helper) {
        Player player = helper.makeMockServerPlayer(GameType.SURVIVAL);
        PlayerSkillsData data = new PlayerSkillsData();
        helper.assertTrue(
            data.assignSlayerTask(SlayerTaskCatalog.find("zombie").orElseThrow()),
            "A level-1 player must be able to accept a zombie Slayer task");
        player.setAttached(MineScapePlayerAttachment.SKILLS_DATA, data.serialize());
        PlayerSkillsData restored = PlayerSkillsData.deserialize(
            player.getAttachedOrCreate(MineScapePlayerAttachment.SKILLS_DATA));
        helper.assertTrue(
            "zombie".equals(restored.getSlayerTaskId()) && restored.getSlayerTaskRemaining() == 10,
            "Fabric player attachments must persist Slayer task progress");

        MeleeCombatState combatState = MineScapePlayerAttachment.getMeleeCombatState(player);
        helper.assertTrue(
            combatState.tryStartAttack(100, MeleeCombatRules.ATTACK_COOLDOWN_TICKS)
                && !combatState.tryStartAttack(111, MeleeCombatRules.ATTACK_COOLDOWN_TICKS),
            "Fabric player attachments must enforce melee cooldowns");
        helper.succeed();
    }
}
