package dev.mosberg.minescape.minescape.fabric;

import dev.mosberg.minescape.minescape.rpg.MeleeCombatRules;
import dev.mosberg.minescape.minescape.rpg.MeleeCombatState;
import dev.mosberg.minescape.minescape.rpg.ClientActionRules;
import dev.mosberg.minescape.minescape.rpg.PlayerSkillsData;
import dev.mosberg.minescape.minescape.rpg.SlayerTaskCatalog;
import dev.mosberg.minescape.minescape.rpg.Skill;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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

        helper.assertTrue(restored.startQuest("a_copper_beginning"),
            "A new player must be able to start the copper quest");
        for (int i = 0; i < 3; i++) {
            restored.progressQuest("minescape:copper_ore_vein");
        }
        restored.addXp(Skill.MINING, 60);
        player.setAttached(MineScapePlayerAttachment.SKILLS_DATA, restored.serialize());
        restored = PlayerSkillsData.deserialize(
            player.getAttachedOrCreate(MineScapePlayerAttachment.SKILLS_DATA));
        helper.assertTrue(
            restored.isQuestCompleted("a_copper_beginning")
                && restored.getXp(Skill.MINING) == 60
                && restored.progressQuest("minescape:copper_ore_vein").isEmpty(),
            "Fabric player attachments must persist completed quests without repeat rewards");

        PlayerSkillsData runecraftingData = new PlayerSkillsData();
        MineScapeGameplay.RunecraftingResult missingEssence =
            MineScapeGameplay.craftRunecrafting(player.getInventory(), runecraftingData, "air");
        helper.assertTrue(
            missingEssence.failure() == MineScapeGameplay.RunecraftingFailure.MISSING_ESSENCE
                && runecraftingData.getXp(Skill.RUNECRAFT) == 0,
            "The altar must not award XP when the player has no rune essence");
        player.getInventory().add(new ItemStack(MineScapeGameplay.item("rune_essence")));
        MineScapeGameplay.RunecraftingResult airRune =
            MineScapeGameplay.craftRunecrafting(player.getInventory(), runecraftingData, "air");
        helper.assertTrue(
            airRune.succeeded()
                && MineScapeGameplay.countItem(player.getInventory(), MineScapeGameplay.item("rune_essence")) == 0
                && MineScapeGameplay.countItem(player.getInventory(), MineScapeGameplay.item("air_rune")) == 1
                && runecraftingData.getXp(Skill.RUNECRAFT) == airRune.recipe().xpReward(),
            "A valid altar craft must consume essence, create an air rune, and award XP");

        helper.assertTrue(
            MineScapeGameplay.block("farming_patch").defaultBlockState().getValue(FarmingPatchBlock.AGE) == 0
                && MineScapeGameplay.item("guam_seed") != net.minecraft.world.item.Items.AIR
                && MineScapeGameplay.item("guam_leaf") != net.minecraft.world.item.Items.AIR,
            "The farming patch, seed, and harvest output must be registered");
        helper.assertTrue(
            MineScapeGameplay.block("agility_rope") instanceof AgilityObstacleBlock
                && MineScapeGameplay.block("agility_balance") instanceof AgilityObstacleBlock
                && MineScapeGameplay.block("agility_wall") instanceof AgilityObstacleBlock,
            "All three ordered Agility course obstacles must be registered");

        MeleeCombatState combatState = MineScapePlayerAttachment.getMeleeCombatState(player);
        helper.assertTrue(
            combatState.tryStartAttack(100, MeleeCombatRules.ATTACK_COOLDOWN_TICKS)
                && !combatState.tryStartAttack(111, MeleeCombatRules.ATTACK_COOLDOWN_TICKS),
            "Fabric player attachments must enforce melee cooldowns");
        helper.assertTrue(
            ClientActionRules.isValid("prayer", "thick_skin")
                && ClientActionRules.isValid("buy", "air_rune")
                && !ClientActionRules.isValid("unknown", "anything"),
            "Fabric must apply the shared client-action allowlist");
        helper.succeed();
    }
}
