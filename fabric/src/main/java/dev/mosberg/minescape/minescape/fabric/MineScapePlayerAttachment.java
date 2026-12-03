package dev.mosberg.minescape.minescape.fabric;

import com.mojang.serialization.Codec;
import dev.mosberg.minescape.minescape.Constants;
import dev.mosberg.minescape.minescape.fabric.network.MineScapeNetworking;
import dev.mosberg.minescape.minescape.rpg.MeleeCombatState;
import dev.mosberg.minescape.minescape.rpg.PlayerSkillsData;
import dev.mosberg.minescape.minescape.rpg.Skill;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.NonNull;

import java.util.Objects;

/** Persistent per-player RuneScape profile attachment on Fabric. */
public final class MineScapePlayerAttachment {
    public static final @NonNull AttachmentType<String> SKILLS_DATA =
        Objects.requireNonNull(AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(Constants.MOD_ID, "skills_data"),
            builder -> builder
                .persistent(Objects.requireNonNull(Codec.STRING))
                .initializer(() -> new PlayerSkillsData().serialize())
                .copyOnDeath()));
    public static final @NonNull AttachmentType<MeleeCombatState> MELEE_COMBAT_STATE =
        Objects.requireNonNull(AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(Constants.MOD_ID, "melee_combat_state"),
            builder -> builder.initializer(MeleeCombatState::new)));

    private MineScapePlayerAttachment() {}

    public static PlayerSkillsData get(ServerPlayer player) {
        String raw = player.getAttachedOrCreate(SKILLS_DATA);
        return PlayerSkillsData.deserialize(raw);
    }

    public static MeleeCombatState getMeleeCombatState(Player player) {
        return player.getAttachedOrCreate(MELEE_COMBAT_STATE);
    }

    public static void save(ServerPlayer player, PlayerSkillsData data) {
        player.setAttached(SKILLS_DATA, Objects.requireNonNull(data.serialize()));
        MineScapeNetworking.sendSkills(player, data);
    }

    public static PlayerSkillsData.LevelUpResult awardXp(ServerPlayer player, Skill skill, int amount) {
        PlayerSkillsData data = get(player);
        PlayerSkillsData.LevelUpResult result = data.addXp(skill, amount);
        return saveAndShowXp(player, data, skill, result);
    }

    public static PlayerSkillsData.LevelUpResult saveAndShowXp(
        ServerPlayer player,
        PlayerSkillsData data,
        Skill skill,
        PlayerSkillsData.LevelUpResult result
    ) {
        save(player, data);
        if (result.xpGained() > 0) {
            MineScapeNetworking.sendXpDrop(player, skill, result.xpGained(), result.oldLevel(), result.newLevel());
        }
        if (result.leveledUp()) {
            player.sendSystemMessage(Component.literal(
                "Congratulations, you just advanced a " + skill.displayName()
                    + " level! Your " + skill.displayName() + " level is now " + result.newLevel() + ".")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            player.level().playSound(
                null,
                player.blockPosition(),
                SoundEvents.PLAYER_LEVELUP,
                SoundSource.PLAYERS,
                0.8f,
                1.1f);
        }
        return result;
    }
}
