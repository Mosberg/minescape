package dev.mosberg.minescape.minescape.fabric.client;

import dev.mosberg.minescape.minescape.fabric.network.MineScapeNetworking;
import dev.mosberg.minescape.minescape.rpg.MineScapeEconomy;
import dev.mosberg.minescape.minescape.rpg.PlayerSkillsData;
import dev.mosberg.minescape.minescape.rpg.PrayerType;
import dev.mosberg.minescape.minescape.rpg.Skill;
import dev.mosberg.minescape.minescape.rpg.SpellType;
import dev.mosberg.minescape.minescape.rpg.XpTable;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.NonNull;

/**
 * Classic RuneScape-inspired Skills, Prayers, Magic Spellbook, and General Store UI.
 */
public final class MineScapeSkillsScreen extends Screen {
    private enum Tab {
        SKILLS,
        PRAYER,
        MAGIC,
        SHOP
    }

    private Tab activeTab = Tab.SKILLS;

    public MineScapeSkillsScreen() {
        super(Component.literal("MineScape Journal"));
    }

    @Override
    protected void init() {
        clearWidgets();
        int centerX = this.width / 2;
        int topY = 24;

        addRenderableWidget(Button.builder(Component.literal("Skills"), b -> switchTab(Tab.SKILLS))
            .bounds(centerX - 160, topY, 76, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Prayers"), b -> switchTab(Tab.PRAYER))
            .bounds(centerX - 78, topY, 76, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Magic"), b -> switchTab(Tab.MAGIC))
            .bounds(centerX + 4, topY, 76, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Shop"), b -> switchTab(Tab.SHOP))
            .bounds(centerX + 86, topY, 76, 20).build());

        int bodyY = topY + 34;
        if (activeTab == Tab.PRAYER) {
            int row = 0;
            for (PrayerType prayer : PrayerType.values()) {
                String label = prayer.displayName() + " (Lvl " + prayer.requiredLevel() + ")";
                addRenderableWidget(Button.builder(Component.literal(label), b ->
                    ClientPlayNetworking.send(new MineScapeNetworking.ActionRequestPayload("prayer", prayer.id())))
                    .bounds(centerX - 130, bodyY + row * 24, 260, 20).build());
                row++;
            }
        } else if (activeTab == Tab.MAGIC) {
            int row = 0;
            for (SpellType spell : SpellType.values()) {
                String label = spell.displayName() + " (Lvl " + spell.requiredLevel() + ")";
                addRenderableWidget(Button.builder(Component.literal(label), b -> {
                    ClientPlayNetworking.send(new MineScapeNetworking.ActionRequestPayload("spell", spell.id()));
                    if (spell == SpellType.HOME_TELEPORT) {
                        onClose();
                    }
                }).bounds(centerX - 130, bodyY + row * 26, 260, 20).build());
                row++;
            }
        } else if (activeTab == Tab.SHOP) {
            int row = 0;
            for (MineScapeEconomy.ShopOffer offer : MineScapeEconomy.shopOffers().values()) {
                if (row >= 8) {
                    break;
                }
                int col = row % 2;
                int line = row / 2;
                String label = offer.displayName() + " (" + offer.priceGp() + " gp)";
                addRenderableWidget(Button.builder(Component.literal(label), b ->
                    ClientPlayNetworking.send(new MineScapeNetworking.ActionRequestPayload("buy", offer.itemId())))
                    .bounds(centerX - 175 + col * 180, bodyY + 18 + line * 24, 170, 20).build());
                row++;
            }
        }

        addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
            .bounds(centerX - 40, this.height - 30, 80, 20).build());
    }

    private void switchTab(Tab tab) {
        this.activeTab = tab;
        init();
    }

    @Override
    public void extractRenderState(@NonNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int centerX = this.width / 2;
        graphics.fill(centerX - 185, 16, centerX + 185, this.height - 12, 0xCC1B1610);
        graphics.fill(centerX - 183, 18, centerX + 183, this.height - 14, 0xCC2C2318);

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        PlayerSkillsData data = MineScapeClientState.skills();
        String header = "Combat: " + data.getCombatLevel()
            + "   |   Total: " + data.getTotalLevel()
            + "   |   GP: " + data.getCoins()
            + "   |   Prayer: " + data.getPrayerPoints() + "/" + data.getMaxPrayerPoints();
        graphics.centeredText(this.font, header, centerX, 50, 0xFFFFD166);

        if (activeTab == Tab.SKILLS) {
            Skill[] skills = Skill.values();
            int startY = 72;
            for (int i = 0; i < skills.length; i++) {
                Skill skill = skills[i];
                int col = i % 2;
                int row = i / 2;
                int x = centerX - 170 + col * 174;
                int y = startY + row * 34;

                graphics.fill(x, y, x + 166, y + 28, 0xCC1E1913);
                int lvl = data.getLevel(skill);
                int xp = data.getXp(skill);
                float progress = XpTable.progressToNextLevel(xp);

                graphics.text(this.font, skill.displayName(), x + 6, y + 4, skill.color());
                graphics.text(this.font, lvl + "/99", x + 130, y + 4, 0xFFFFE082);
                graphics.text(this.font, String.format("XP: %,d", xp), x + 6, y + 15, 0xFFCCCCCC);

                graphics.fill(x + 4, y + 25, x + 162, y + 27, 0xFF3A3228);
                int barW = Math.round(158 * progress);
                if (barW > 0) {
                    graphics.fill(x + 4, y + 25, x + 4 + barW, y + 27, skill.color());
                }
            }
        } else if (activeTab == Tab.SHOP) {
            graphics.centeredText(this.font, "General Store (Use /minescape shop for full list)", centerX, 64, 0xFFE6C27A);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
