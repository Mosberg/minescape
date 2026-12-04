package dev.mosberg.minescape.minescape.neoforge.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.mosberg.minescape.minescape.Constants;
import dev.mosberg.minescape.minescape.neoforge.network.MineScapeNetworking;
import dev.mosberg.minescape.minescape.rpg.PlayerSkillsData;
import dev.mosberg.minescape.minescape.rpg.PrayerType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
public final class MineScapeNeoForgeClientEvents {
    private static KeyMapping openSkillsKey;
    private static KeyMapping openAssetBrowserKey;

    private MineScapeNeoForgeClientEvents() {}

    @SubscribeEvent
    public static void registerClientPayloadHandlers(RegisterClientPayloadHandlersEvent event) {
        event.register(MineScapeNetworking.SyncSkillsPayload.TYPE,
            (payload, context) -> MineScapeNeoForgeClientState.updateSkills(payload.serialized()));
        event.register(MineScapeNetworking.XpDropPayload.TYPE,
            (payload, context) -> MineScapeNeoForgeClientState.addXpDrop(
                payload.skillId(), payload.xpGained(), payload.oldLevel(), payload.newLevel()));
        event.register(MineScapeNetworking.OpenFletchingTablePayload.TYPE,
            (payload, context) -> Minecraft.getInstance().setScreenAndShow(new MineScapeNeoForgeFletchingScreen()));
    }

    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        openSkillsKey = new KeyMapping(
            "key.minescape.skills",
            InputConstants.KEY_K,
            KeyMapping.Category.GAMEPLAY);
        event.register(openSkillsKey);
        openAssetBrowserKey = new KeyMapping(
            "key.minescape.assets",
            InputConstants.KEY_O,
            KeyMapping.Category.GAMEPLAY);
        event.register(openAssetBrowserKey);
    }

    @SubscribeEvent
    public static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(
            Identifier.fromNamespaceAndPath(Constants.MOD_ID, "minescape_hud"),
            MineScapeNeoForgeClientEvents::renderHud);
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            NeoForge.EVENT_BUS.addListener(MineScapeNeoForgeClientEvents::onClientTick);
            NeoForge.EVENT_BUS.addListener(MineScapeNeoForgeClientEvents::onLoggingOut);
        });
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft client = Minecraft.getInstance();
        while (openSkillsKey != null && openSkillsKey.consumeClick()) {
            if (client.player != null) {
                client.setScreenAndShow(new MineScapeNeoForgeSkillsScreen());
            }
        }
        while (openAssetBrowserKey != null && openAssetBrowserKey.consumeClick()) {
            if (client.player != null) {
                client.setScreenAndShow(new MineScapeAssetBrowserScreen());
            }
        }
    }

    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        MineScapeNeoForgeClientState.reset();
    }

    private static void renderHud(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) {
            return;
        }

        PlayerSkillsData data = MineScapeNeoForgeClientState.skills();
        int x = 8;
        int y = 8;
        int screenWidth = client.getWindow().getGuiScaledWidth();
        int screenHeight = client.getWindow().getGuiScaledHeight();
        int panelWidth = Math.max(0, Math.min(154, screenWidth - 16));
        int textWidth = Math.max(0, panelWidth - 12);
        graphics.fill(x, y, x + panelWidth, y + 48, MineScapeUiStyle.PANEL);
        MineScapeUiStyle.drawText(
            graphics,
            client.font,
            MineScapeUiStyle.fitText(
                client.font, "MineScape  Cmb " + data.getCombatLevel() + "  Tot " + data.getTotalLevel(), textWidth),
            x + 6,
            y + 5,
            MineScapeUiStyle.LABEL
        );
        MineScapeUiStyle.drawText(
            graphics,
            client.font,
            MineScapeUiStyle.fitText(
                client.font,
                "GP: " + data.getCoins() + "   Pray: "
                    + data.getPrayerPoints() + "/" + data.getMaxPrayerPoints(),
                textWidth),
            x + 6,
            y + 17,
            MineScapeUiStyle.VALUE
        );
        PrayerType prayer = data.getActivePrayer();
        String prayerLine = prayer == PrayerType.NONE
            ? "[K] Skills & Magic"
            : "Prayer: " + prayer.displayName();
        MineScapeUiStyle.drawText(
            graphics,
            client.font,
            MineScapeUiStyle.fitText(client.font, prayerLine, textWidth),
            x + 6,
            y + 29,
            prayer == PrayerType.NONE ? MineScapeUiStyle.COUNT : MineScapeUiStyle.LABEL
        );

        int dropY = y + 54;
        var drops = MineScapeNeoForgeClientState.activeXpDrops();
        int maxDrops = Math.max(0, (screenHeight - dropY - 4) / 11);
        for (MineScapeNeoForgeClientState.XpDrop drop : drops.subList(0, Math.min(drops.size(), maxDrops))) {
            String text = "+" + drop.xpGained() + " " + drop.skill().shortName() + " XP"
                + (drop.leveledUp() ? " (LVL " + drop.newLevel() + "!)" : "");
            MineScapeUiStyle.drawText(
                graphics,
                client.font,
                MineScapeUiStyle.fitText(client.font, text, textWidth),
                x + 6,
                dropY,
                drop.leveledUp() ? MineScapeUiStyle.SUCCESS : MineScapeUiStyle.VALUE
            );
            dropY += 11;
        }
    }
}
