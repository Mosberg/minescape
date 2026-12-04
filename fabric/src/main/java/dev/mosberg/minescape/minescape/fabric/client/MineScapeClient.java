package dev.mosberg.minescape.minescape.fabric.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.mosberg.minescape.minescape.Constants;
import dev.mosberg.minescape.minescape.fabric.client.FletchingScreen;
import dev.mosberg.minescape.minescape.fabric.network.MineScapeNetworking;
import dev.mosberg.minescape.minescape.rpg.PlayerSkillsData;
import dev.mosberg.minescape.minescape.rpg.PrayerType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import java.util.List;

public final class MineScapeClient implements ClientModInitializer {
    private static KeyMapping openSkillsKey;
    private static KeyMapping openAssetBrowserKey;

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
        });

        HudElementRegistry.addLast(
            Identifier.fromNamespaceAndPath(Constants.MOD_ID, "minescape_hud"),
            (graphics, deltaTracker) -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.player == null) {
                    return;
                }
                PlayerSkillsData data = MineScapeClientState.skills();
                int x = 8;
                int y = 8;
                int screenWidth = mc.getWindow().getGuiScaledWidth();
                int screenHeight = mc.getWindow().getGuiScaledHeight();
                int panelWidth = Math.max(0, Math.min(154, screenWidth - 16));
                int textWidth = Math.max(0, panelWidth - 12);
                graphics.fill(x, y, x + panelWidth, y + 48, MineScapeUiStyle.PANEL);
                MineScapeUiStyle.drawText(
                    graphics,
                    mc.font,
                    MineScapeUiStyle.fitText(
                        mc.font, "MineScape  Cmb " + data.getCombatLevel() + "  Tot " + data.getTotalLevel(), textWidth),
                    x + 6,
                    y + 5,
                    MineScapeUiStyle.LABEL
                );
                MineScapeUiStyle.drawText(
                    graphics,
                    mc.font,
                    MineScapeUiStyle.fitText(
                        mc.font,
                        "GP: " + data.getCoins() + "   Pray: "
                            + data.getPrayerPoints() + "/" + data.getMaxPrayerPoints(),
                        textWidth),
                    x + 6,
                    y + 17,
                    MineScapeUiStyle.VALUE
                );
                PrayerType prayer = data.getActivePrayer();
                String prayerLine = prayer == PrayerType.NONE ? "[K] Skills & Magic" : "Prayer: " + prayer.displayName();
                MineScapeUiStyle.drawText(
                    graphics,
                    mc.font,
                    MineScapeUiStyle.fitText(mc.font, prayerLine, textWidth),
                    x + 6,
                    y + 29,
                    prayer == PrayerType.NONE ? MineScapeUiStyle.COUNT : MineScapeUiStyle.LABEL
                );

                List<MineScapeClientState.XpDrop> drops = MineScapeClientState.activeXpDrops();
                int dropY = y + 54;
                int maxDrops = Math.max(0, (screenHeight - dropY - 4) / 11);
                for (MineScapeClientState.XpDrop drop : drops.subList(0, Math.min(drops.size(), maxDrops))) {
                    String text = "+" + drop.xpGained + " " + drop.skill.shortName() + " XP"
                        + (drop.leveledUp ? " (LVL " + drop.newLevel + "!)" : "");
                    MineScapeUiStyle.drawText(
                        graphics,
                        mc.font,
                        MineScapeUiStyle.fitText(mc.font, text, textWidth),
                        x + 6,
                        dropY,
                        drop.leveledUp ? MineScapeUiStyle.SUCCESS : MineScapeUiStyle.VALUE
                    );
                    dropY += 11;
                }
            });
    }
}
