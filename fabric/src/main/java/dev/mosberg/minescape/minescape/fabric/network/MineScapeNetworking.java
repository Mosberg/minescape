package dev.mosberg.minescape.minescape.fabric.network;

import dev.mosberg.minescape.minescape.Constants;
import dev.mosberg.minescape.minescape.fabric.MineScapeGameplay;
import dev.mosberg.minescape.minescape.rpg.PlayerSkillsData;
import dev.mosberg.minescape.minescape.rpg.Skill;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.NonNull;

import java.util.Objects;

public final class MineScapeNetworking {
    public record SyncSkillsPayload(String serialized) implements CustomPacketPayload {
        public static final @NonNull Type<SyncSkillsPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "sync_skills"));
        public static final @NonNull StreamCodec<RegistryFriendlyByteBuf, SyncSkillsPayload> CODEC =
            Objects.requireNonNull(StreamCodec.composite(
                ByteBufCodecs.stringUtf8(4096),
                SyncSkillsPayload::serialized,
                SyncSkillsPayload::new));

        @Override
        public @NonNull Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record XpDropPayload(String skillId, int xpGained, int oldLevel, int newLevel) implements CustomPacketPayload {
        public static final @NonNull Type<XpDropPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "xp_drop"));
        public static final @NonNull StreamCodec<RegistryFriendlyByteBuf, XpDropPayload> CODEC =
            Objects.requireNonNull(StreamCodec.composite(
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
        public static final @NonNull Type<ActionRequestPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "action_request"));
        public static final @NonNull StreamCodec<RegistryFriendlyByteBuf, ActionRequestPayload> CODEC =
            Objects.requireNonNull(StreamCodec.composite(
                ByteBufCodecs.stringUtf8(32), ActionRequestPayload::action,
                ByteBufCodecs.stringUtf8(128), ActionRequestPayload::argument,
                ActionRequestPayload::new));

        @Override
        public @NonNull Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record FletchingActionPayload(String action, String itemId) implements CustomPacketPayload {
        public static final @NonNull Type<FletchingActionPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "fletching_action"));
        public static final @NonNull StreamCodec<RegistryFriendlyByteBuf, FletchingActionPayload> CODEC =
            Objects.requireNonNull(StreamCodec.composite(
                ByteBufCodecs.stringUtf8(32), FletchingActionPayload::action,
                ByteBufCodecs.stringUtf8(64), FletchingActionPayload::itemId,
                FletchingActionPayload::new));

        @Override
        public @NonNull Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record OpenFletchingTablePayload() implements CustomPacketPayload {
        public static final @NonNull Type<OpenFletchingTablePayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "open_fletching_table"));
        public static final @NonNull StreamCodec<RegistryFriendlyByteBuf, OpenFletchingTablePayload> CODEC =
            Objects.requireNonNull(StreamCodec.unit(new OpenFletchingTablePayload()));

        @Override
        public @NonNull Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void registerServer() {
        PayloadTypeRegistry.clientboundPlay().register(SyncSkillsPayload.TYPE, SyncSkillsPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(XpDropPayload.TYPE, XpDropPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(OpenFletchingTablePayload.TYPE, OpenFletchingTablePayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ActionRequestPayload.TYPE, ActionRequestPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(FletchingActionPayload.TYPE, FletchingActionPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(ActionRequestPayload.TYPE, (payload, context) ->
            context.server().execute(() ->
                MineScapeGameplay.handleClientAction(context.player(), payload.action(), payload.argument())));

        ServerPlayNetworking.registerGlobalReceiver(FletchingActionPayload.TYPE, (payload, context) ->
            context.server().execute(() ->
                MineScapeGameplay.handleClientAction(context.player(), payload.action(), payload.itemId())));
    }

    public static void sendOpenFletchingTable(ServerPlayer player) {
        if (ServerPlayNetworking.canSend(player, OpenFletchingTablePayload.TYPE)) {
            ServerPlayNetworking.send(player, new OpenFletchingTablePayload());
        }
    }

    public static void sendSkills(ServerPlayer player, PlayerSkillsData data) {
        if (ServerPlayNetworking.canSend(player, SyncSkillsPayload.TYPE)) {
            ServerPlayNetworking.send(player, new SyncSkillsPayload(data.serialize()));
        }
    }

    public static void sendXpDrop(ServerPlayer player, Skill skill, int xpGained, int oldLevel, int newLevel) {
        if (ServerPlayNetworking.canSend(player, XpDropPayload.TYPE)) {
            ServerPlayNetworking.send(player, new XpDropPayload(skill.id(), xpGained, oldLevel, newLevel));
        }
    }

    private MineScapeNetworking() {}
}
