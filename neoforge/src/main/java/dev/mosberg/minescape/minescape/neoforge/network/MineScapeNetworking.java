package dev.mosberg.minescape.minescape.neoforge.network;

import java.util.Objects;

import org.jspecify.annotations.NonNull;

import dev.mosberg.minescape.minescape.Constants;
import dev.mosberg.minescape.minescape.neoforge.MineScapeNeoForgeGameplay;
import dev.mosberg.minescape.minescape.rpg.PlayerSkillsData;
import dev.mosberg.minescape.minescape.rpg.Skill;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class MineScapeNetworking {
    public record SyncSkillsPayload(String serialized) implements CustomPacketPayload {
        public static final @NonNull Type<SyncSkillsPayload> TYPE = new Type<>(
                Identifier.fromNamespaceAndPath(Constants.MOD_ID, "sync_skills"));
        public static final @NonNull StreamCodec<RegistryFriendlyByteBuf, SyncSkillsPayload> CODEC = Objects
                .requireNonNull(StreamCodec.composite(
                        ByteBufCodecs.stringUtf8(4096),
                        SyncSkillsPayload::serialized,
                        SyncSkillsPayload::new));

        @Override
        public @NonNull Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record XpDropPayload(String skillId, int xpGained, int oldLevel, int newLevel)
            implements CustomPacketPayload {
        public static final @NonNull Type<XpDropPayload> TYPE = new Type<>(
                Identifier.fromNamespaceAndPath(Constants.MOD_ID, "xp_drop"));
        public static final @NonNull StreamCodec<RegistryFriendlyByteBuf, XpDropPayload> CODEC = Objects
                .requireNonNull(StreamCodec.composite(
                        ByteBufCodecs.stringUtf8(32), XpDropPayload::skillId,
                        ByteBufCodecs.VAR_INT, XpDropPayload::xpGained,
                        ByteBufCodecs.VAR_INT, XpDropPayload::oldLevel,
                        ByteBufCodecs.VAR_INT, XpDropPayload::newLevel,
                        XpDropPayload::new));

        @Override
        public @NonNull Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record ActionRequestPayload(String action, String argument) implements CustomPacketPayload {
        public static final @NonNull Type<ActionRequestPayload> TYPE = new Type<>(
                Identifier.fromNamespaceAndPath(Constants.MOD_ID, "action_request"));
        public static final @NonNull StreamCodec<RegistryFriendlyByteBuf, ActionRequestPayload> CODEC = Objects
                .requireNonNull(StreamCodec.composite(
                        ByteBufCodecs.stringUtf8(32), ActionRequestPayload::action,
                        ByteBufCodecs.stringUtf8(128), ActionRequestPayload::argument,
                        ActionRequestPayload::new));

        @Override
        public @NonNull Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record OpenFletchingTablePayload() implements CustomPacketPayload {
        public static final @NonNull Type<OpenFletchingTablePayload> TYPE = new Type<>(
                Identifier.fromNamespaceAndPath(Constants.MOD_ID, "open_fletching_table"));
        public static final @NonNull StreamCodec<RegistryFriendlyByteBuf, OpenFletchingTablePayload> CODEC =
                Objects.requireNonNull(StreamCodec.unit(new OpenFletchingTablePayload()));

        @Override
        public @NonNull Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar(Constants.MOD_ID);
        registrar.playToClient(SyncSkillsPayload.TYPE, SyncSkillsPayload.CODEC);
        registrar.playToClient(XpDropPayload.TYPE, XpDropPayload.CODEC);
        registrar.playToClient(OpenFletchingTablePayload.TYPE, OpenFletchingTablePayload.CODEC);
        registrar.playToServer(ActionRequestPayload.TYPE, ActionRequestPayload.CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer serverPlayer) {
                        MineScapeNeoForgeGameplay.handleClientAction(serverPlayer, payload.action(),
                                payload.argument());
                    }
                }));
    }

    public static void sendOpenFletchingTable(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new OpenFletchingTablePayload());
    }

    public static void sendSkills(ServerPlayer player, PlayerSkillsData data) {
        PacketDistributor.sendToPlayer(player, new SyncSkillsPayload(data.serialize()));
    }

    public static void sendXpDrop(ServerPlayer player, Skill skill, int xpGained, int oldLevel, int newLevel) {
        PacketDistributor.sendToPlayer(player, new XpDropPayload(skill.id(), xpGained, oldLevel, newLevel));
    }

    private MineScapeNetworking() {
    }
}
