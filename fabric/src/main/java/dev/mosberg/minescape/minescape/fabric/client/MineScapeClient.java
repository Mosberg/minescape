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

    @Override
    public void onInitializeClient() {
        openSkillsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            "key.minescape.skills",
            InputConstants.KEY_K,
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
                graphics.fill(x, y, x + 154, y + 48, 0x9918130D);
                graphics.text(mc.font, "MineScape  Cmb " + data.getCombatLevel() + "  Tot " + data.getTotalLevel(),
                    x + 6, y + 5, 0xFFFFD166);
                graphics.text(mc.font, "GP: " + data.getCoins() + "   Pray: "
                    + data.getPrayerPoints() + "/" + data.getMaxPrayerPoints(), x + 6, y + 17, 0xFFE6E6FA);
                PrayerType prayer = data.getActivePrayer();
                String prayerLine = prayer == PrayerType.NONE ? "[K] Skills & Magic" : "Prayer: " + prayer.displayName();
                graphics.text(mc.font, prayerLine, x + 6, y + 29,
                    prayer == PrayerType.NONE ? 0xFFAFAFAF : 0xFF66E0FF);

                List<MineScapeClientState.XpDrop> drops = MineScapeClientState.activeXpDrops();
                int dropY = y + 54;
                for (MineScapeClientState.XpDrop drop : drops) {
                    String text = "+" + drop.xpGained + " " + drop.skill.shortName() + " XP"
                        + (drop.leveledUp ? " (LVL " + drop.newLevel + "!)" : "");
                    graphics.text(mc.font, text, x + 6, dropY, drop.leveledUp ? 0xFFFFD700 : drop.skill.color());
                    dropY += 11;
                }
            });
    }
}
