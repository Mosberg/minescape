package dev.mosberg.minescape.minescape.neoforge.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.mosberg.minescape.minescape.Constants;
import dev.mosberg.minescape.minescape.neoforge.network.MineScapeNetworking;
import dev.mosberg.minescape.minescape.rpg.PlayerSkillsData;
import dev.mosberg.minescape.minescape.rpg.PrayerType;
import dev.mosberg.minescape.minescape.rpg.XpTable;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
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

import java.util.Locale;

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
public final class MineScapeNeoForgeClientEvents {
    private static KeyMapping openSkillsKey;
    private static KeyMapping openAssetBrowserKey;
    private static KeyMapping toggleHudKey;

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
        toggleHudKey = new KeyMapping(
            "key.minescape.toggle_hud",
            InputConstants.KEY_H,
            KeyMapping.Category.GAMEPLAY);
        event.register(toggleHudKey);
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
        while (toggleHudKey != null && toggleHudKey.consumeClick()) {
            boolean visible = MineScapeNeoForgeClientState.toggleHud();
            if (client.player != null) {
                client.gui.hud.setOverlayMessage(
                    Component.translatable(visible
                        ? "message.minescape.hud_enabled"
                        : "message.minescape.hud_disabled"),
                    true
                );
            }
        }
    }

    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        MineScapeNeoForgeClientState.reset();
    }

    private static void renderHud(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || !MineScapeNeoForgeClientState.isHudVisible()) {
            return;
        }

        PlayerSkillsData data = MineScapeNeoForgeClientState.skills();
        int x = 8;
        int y = 8;
        int screenWidth = client.getWindow().getGuiScaledWidth();
        int screenHeight = client.getWindow().getGuiScaledHeight();
        int panelWidth = Math.min(196, screenWidth - 16);
        if (panelWidth < 112) {
            return;
        }
        int panelHeight = data.hasSlayerTask() ? 88 : 76;
        MineScapeUiStyle.drawPanel(graphics, x, y, panelWidth, panelHeight);
        int textWidth = panelWidth - 14;
        MineScapeUiAssets.draw(graphics, "gui/hitpoints", x + 7, y + 6, 10);
        MineScapeUiStyle.drawText(
            graphics,
            client.font,
            "MINESCAPE",
            x + 21,
            y + 6,
            MineScapeUiStyle.ACCENT
        );
        if (panelWidth >= 170) {
            String hudHint = "H: HUD";
            MineScapeUiStyle.drawText(
                graphics,
                client.font,
                hudHint,
                x + panelWidth - 7 - client.font.width(hudHint),
                y + 6,
                MineScapeUiStyle.COUNT
            );
        }
        PrayerType prayer = data.getActivePrayer();
        MineScapeUiStyle.drawText(
            graphics,
            client.font,
            MineScapeUiStyle.fitText(
                client.font,
                "Combat " + data.getCombatLevel() + "   Total " + data.getTotalLevel(),
                textWidth),
            x + 7,
            y + 19,
            MineScapeUiStyle.LABEL
        );
        MineScapeUiStyle.drawText(
            graphics,
            client.font,
            MineScapeUiStyle.fitText(
                client.font, "GP  " + String.format(Locale.ROOT, "%,d", data.getCoins()), textWidth),
            x + 7,
            y + 32,
            MineScapeUiStyle.VALUE
        );
        MineScapeUiAssets.draw(graphics, "gui/prayer", x + 7, y + 44, 10);
        MineScapeUiStyle.drawText(
            graphics,
            client.font,
            MineScapeUiStyle.fitText(
                client.font,
                "Prayer " + data.getPrayerPoints() + "/" + data.getMaxPrayerPoints()
                    + (prayer == PrayerType.NONE ? "" : "  " + prayer.displayName()),
                textWidth - 13),
            x + 21,
            y + 45,
            prayer == PrayerType.NONE ? MineScapeUiStyle.COUNT : MineScapeUiStyle.SUCCESS
        );
        float prayerProgress = data.getMaxPrayerPoints() == 0 ? 0.0f
            : (float) data.getPrayerPoints() / data.getMaxPrayerPoints();
        MineScapeUiStyle.drawProgressBar(
            graphics, x + 7, y + 59, panelWidth - 14, 3, prayerProgress,
            prayer == PrayerType.NONE ? MineScapeUiStyle.PROGRESS_TRACK : MineScapeUiStyle.ACCENT
        );
        if (data.hasSlayerTask()) {
            String task = "Slayer  " + data.getSlayerTaskId().replace('_', ' ')
                + "  (" + data.getSlayerTaskRemaining() + ")";
            MineScapeUiStyle.drawText(
                graphics,
                client.font,
                MineScapeUiStyle.fitText(client.font, task, textWidth),
                x + 7,
                y + 67,
                MineScapeUiStyle.LABEL
            );
        }

        var drops = MineScapeNeoForgeClientState.activeXpDrops();
        int toastWidth = Math.min(172, screenWidth - 16);
        int toastX = screenWidth - 8 - toastWidth;
        int toastTop = toastX <= x + panelWidth + 8 ? y + panelHeight + 6 : y;
        int maxDrops = Math.min(4, Math.max(0, (screenHeight - toastTop - 8) / 35));
        int visibleDrops = Math.min(drops.size(), maxDrops);
        for (int i = 0; i < visibleDrops; i++) {
            MineScapeNeoForgeClientState.XpDrop drop = drops.get(i);
            int dropY = toastTop + 35 * i;
            MineScapeUiStyle.drawPanel(graphics, toastX, dropY, toastWidth, 32);
            graphics.fill(toastX + 4, dropY + 5, toastX + 6, dropY + 27, drop.skill().color());
            MineScapeUiAssets.draw(
                graphics, "gui/" + drop.skill().id().replace('_', '-'), toastX + 10, dropY + 7, 14);
            String text = "+" + String.format(Locale.ROOT, "%,d", drop.xpGained()) + " XP";
            MineScapeUiStyle.drawText(
                graphics,
                client.font,
                MineScapeUiStyle.fitText(client.font, text, toastWidth - 34),
                toastX + 29,
                dropY + 6,
                drop.leveledUp() ? MineScapeUiStyle.SUCCESS : MineScapeUiStyle.VALUE
            );
            String detail = drop.skill().displayName() + (drop.leveledUp() ? "  LEVEL " + drop.newLevel() : "");
            MineScapeUiStyle.drawText(
                graphics,
                client.font,
                MineScapeUiStyle.fitText(client.font, detail, toastWidth - 34),
                toastX + 29,
                dropY + 17,
                MineScapeUiStyle.COUNT
            );
            MineScapeUiStyle.drawProgressBar(
                graphics,
                toastX + 8,
                dropY + 27,
                toastWidth - 16,
                2,
                XpTable.progressToNextLevel(data.getXp(drop.skill())),
                drop.leveledUp() ? MineScapeUiStyle.SUCCESS : MineScapeUiStyle.ACCENT
            );
        }
    }
}
