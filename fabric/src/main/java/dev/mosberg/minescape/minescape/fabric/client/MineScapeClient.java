package dev.mosberg.minescape.minescape.fabric.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.mosberg.minescape.minescape.Constants;
import dev.mosberg.minescape.minescape.fabric.client.FletchingScreen;
import dev.mosberg.minescape.minescape.fabric.network.MineScapeNetworking;
import dev.mosberg.minescape.minescape.rpg.PlayerSkillsData;
import dev.mosberg.minescape.minescape.rpg.PrayerType;
import dev.mosberg.minescape.minescape.rpg.XpTable;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Locale;

public final class MineScapeClient implements ClientModInitializer {
    private static KeyMapping openSkillsKey;
    private static KeyMapping openAssetBrowserKey;
    private static KeyMapping toggleHudKey;

    @Override
    public void onInitializeClient() {
        openSkillsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            "key.minescape.skills",
            InputConstants.KEY_K,
            KeyMapping.Category.GAMEPLAY));
        openAssetBrowserKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            "key.minescape.assets",
            InputConstants.KEY_O,
            KeyMapping.Category.GAMEPLAY));
        toggleHudKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            "key.minescape.toggle_hud",
            InputConstants.KEY_H,
            KeyMapping.Category.GAMEPLAY));

        ClientPlayNetworking.registerGlobalReceiver(MineScapeNetworking.SyncSkillsPayload.TYPE, (payload, context) ->
            context.client().execute(() -> MineScapeClientState.updateSkills(payload.serialized())));

        ClientPlayNetworking.registerGlobalReceiver(MineScapeNetworking.XpDropPayload.TYPE, (payload, context) ->
            context.client().execute(() ->
                MineScapeClientState.addXpDrop(payload.skillId(), payload.xpGained(), payload.oldLevel(), payload.newLevel())));

        ClientPlayNetworking.registerGlobalReceiver(MineScapeNetworking.OpenFletchingTablePayload.TYPE, (payload, context) ->
            context.client().execute(() ->
                context.client().setScreenAndShow(new FletchingScreen())));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openSkillsKey.consumeClick()) {
                if (client.player != null) {
                    client.setScreenAndShow(new MineScapeSkillsScreen());
                }
            }
            while (openAssetBrowserKey.consumeClick()) {
                if (client.player != null) {
                    client.setScreenAndShow(new MineScapeAssetBrowserScreen());
                }
            }
            while (toggleHudKey.consumeClick()) {
                boolean visible = MineScapeClientState.toggleHud();
                if (client.player != null) {
                    client.gui.hud.setOverlayMessage(
                        Component.translatable(visible
                            ? "message.minescape.hud_enabled"
                            : "message.minescape.hud_disabled"),
                        true
                    );
                }
            }
        });

        HudElementRegistry.addLast(
            Identifier.fromNamespaceAndPath(Constants.MOD_ID, "minescape_hud"),
            (graphics, deltaTracker) -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.player == null || !MineScapeClientState.isHudVisible()) {
                    return;
                }
                PlayerSkillsData data = MineScapeClientState.skills();
                int x = 8;
                int y = 8;
                int screenWidth = mc.getWindow().getGuiScaledWidth();
                int screenHeight = mc.getWindow().getGuiScaledHeight();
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
                    mc.font,
                    "MINESCAPE",
                    x + 21,
                    y + 6,
                    MineScapeUiStyle.ACCENT
                );
                if (panelWidth >= 170) {
                    String hudHint = "H: HUD";
                    MineScapeUiStyle.drawText(
                        graphics,
                        mc.font,
                        hudHint,
                        x + panelWidth - 7 - mc.font.width(hudHint),
                        y + 6,
                        MineScapeUiStyle.COUNT
                    );
                }
                PrayerType prayer = data.getActivePrayer();
                MineScapeUiStyle.drawText(
                    graphics,
                    mc.font,
                    MineScapeUiStyle.fitText(
                        mc.font, "Combat " + data.getCombatLevel() + "   Total " + data.getTotalLevel(), textWidth),
                    x + 7,
                    y + 19,
                    MineScapeUiStyle.LABEL
                );
                MineScapeUiStyle.drawText(
                    graphics,
                    mc.font,
                    MineScapeUiStyle.fitText(
                        mc.font, "GP  " + String.format(Locale.ROOT, "%,d", data.getCoins()), textWidth),
                    x + 7,
                    y + 32,
                    MineScapeUiStyle.VALUE
                );
                MineScapeUiAssets.draw(graphics, "gui/prayer", x + 7, y + 44, 10);
                MineScapeUiStyle.drawText(
                    graphics,
                    mc.font,
                    MineScapeUiStyle.fitText(
                        mc.font,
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
                        mc.font,
                        MineScapeUiStyle.fitText(mc.font, task, textWidth),
                        x + 7,
                        y + 67,
                        MineScapeUiStyle.LABEL
                    );
                }

                List<MineScapeClientState.XpDrop> drops = MineScapeClientState.activeXpDrops();
                int toastWidth = Math.min(172, screenWidth - 16);
                int toastX = screenWidth - 8 - toastWidth;
                int toastTop = toastX <= x + panelWidth + 8 ? y + panelHeight + 6 : y;
                int maxDrops = Math.min(4, Math.max(0, (screenHeight - toastTop - 8) / 35));
                int visibleDrops = Math.min(drops.size(), maxDrops);
                for (int i = 0; i < visibleDrops; i++) {
                    MineScapeClientState.XpDrop drop = drops.get(i);
                    int dropY = toastTop + 35 * i;
                    MineScapeUiStyle.drawPanel(graphics, toastX, dropY, toastWidth, 32);
                    graphics.fill(toastX + 4, dropY + 5, toastX + 6, dropY + 27, drop.skill.color());
                    MineScapeUiAssets.draw(
                        graphics, "gui/" + drop.skill.id().replace('_', '-'), toastX + 10, dropY + 7, 14);
                    String text = "+" + String.format(Locale.ROOT, "%,d", drop.xpGained) + " XP";
                    MineScapeUiStyle.drawText(
                        graphics,
                        mc.font,
                        MineScapeUiStyle.fitText(mc.font, text, toastWidth - 34),
                        toastX + 29,
                        dropY + 6,
                        drop.leveledUp ? MineScapeUiStyle.SUCCESS : MineScapeUiStyle.VALUE
                    );
                    String detail = drop.skill.displayName() + (drop.leveledUp ? "  LEVEL " + drop.newLevel : "");
                    MineScapeUiStyle.drawText(
                        graphics,
                        mc.font,
                        MineScapeUiStyle.fitText(mc.font, detail, toastWidth - 34),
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
                        XpTable.progressToNextLevel(data.getXp(drop.skill)),
                        drop.leveledUp ? MineScapeUiStyle.SUCCESS : MineScapeUiStyle.ACCENT
                    );
                }
            });
    }
}
