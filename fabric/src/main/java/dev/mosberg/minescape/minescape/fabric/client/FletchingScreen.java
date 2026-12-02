package dev.mosberg.minescape.minescape.fabric.client;

import dev.mosberg.minescape.minescape.fabric.network.MineScapeNetworking;
import dev.mosberg.minescape.minescape.rpg.PlayerSkillsData;
import dev.mosberg.minescape.minescape.rpg.Skill;
import dev.mosberg.minescape.minescape.rpg.XpTable;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.NonNull;

/**
 * RuneScape-inspired Fletching Table UI.
 */
public final class FletchingScreen extends Screen {
    private enum Tab {
        BOWS,
        ARROWS
    }

    private Tab activeTab = Tab.BOWS;

    public FletchingScreen() {
        super(Component.literal("Fletching Table"));
    }

    @Override
    protected void init() {
        clearWidgets();
        int centerX = this.width / 2;
        int topY = 24;

        // Tab buttons
        addRenderableWidget(Button.builder(Component.literal("Bows"), b -> switchTab(Tab.BOWS))
            .bounds(centerX - 160, topY, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Arrows"), b -> switchTab(Tab.ARROWS))
            .bounds(centerX + 60, topY, 100, 20).build());

        int bodyY = topY + 34;
        PlayerSkillsData data = MineScapeClientState.skills();
        int fletchingLevel = data.getLevel(Skill.FLETCHING);

        if (activeTab == Tab.BOWS) {
            // Bows list with requirements
            var bows = new Object[][]{
                {"shortbow", "logs + bow_string", 1, "Shortbow"},
                {"oak_shortbow", "oak_logs + bow_string", 5, "Oak Shortbow"},
                {"willow_shortbow", "willow_logs + bow_string", 10, "Willow Shortbow"},
                {"maple_shortbow", "maple_logs + bow_string", 20, "Maple Shortbow"},
                {"yew_shortbow", "yew_logs + bow_string", 30, "Yew Shortbow"},
                {"magic_shortbow", "magic_logs + bow_string", 50, "Magic Shortbow"},
                {"longbow", "logs + bow_string", 1, "Longbow"},
                {"oak_longbow", "oak_logs + bow_string", 10, "Oak Longbow"},
                {"willow_longbow", "willow_logs + bow_string", 15, "Willow Longbow"},
                {"maple_longbow", "maple_logs + bow_string", 25, "Maple Longbow"},
                {"yew_longbow", "yew_logs + bow_string", 35, "Yew Longbow"},
                {"magic_longbow", "magic_logs + bow_string", 55, "Magic Longbow"}
            };

            int row = 0;
            for (Object[] bow : bows) {
                String itemId = (String) bow[0];
                String materials = (String) bow[1];
                int requiredLevel = (int) bow[2];
                String displayName = (String) bow[3];

                boolean canCraft = fletchingLevel >= requiredLevel;
                String label = displayName + " (Lvl " + requiredLevel + ") - " + materials;
                if (!canCraft) {
                    label = "§c" + label;
                }

                addRenderableWidget(Button.builder(Component.literal(label), b -> {
                    if (canCraft) {
                        ClientPlayNetworking.send(new MineScapeNetworking.FletchingActionPayload("fletch_bow", itemId));
                    }
                }).bounds(centerX - 170, bodyY + row * 24, 340, 20).build());
                row++;
            }
        } else if (activeTab == Tab.ARROWS) {
            // Arrows list with requirements
            var arrows = new Object[][]{
                {"bronze_arrows", "15 arrow_shafts + 15 feathers", 1, "Bronze Arrows (x15)"},
                {"iron_arrows", "15 arrow_shafts + 15 feathers", 15, "Iron Arrows (x15)"},
                {"steel_arrows", "15 arrow_shafts + 15 feathers", 30, "Steel Arrows (x15)"},
                {"mithril_arrows", "15 arrow_shafts + 15 feathers", 45, "Mithril Arrows (x15)"},
                {"adamant_arrows", "15 arrow_shafts + 15 feathers", 60, "Adamant Arrows (x15)"},
                {"rune_arrows", "15 arrow_shafts + 15 feathers", 75, "Rune Arrows (x15)"}
            };

            int row = 0;
            for (Object[] arrow : arrows) {
                String itemId = (String) arrow[0];
                String materials = (String) arrow[1];
                int requiredLevel = (int) arrow[2];
                String displayName = (String) arrow[3];

                boolean canCraft = fletchingLevel >= requiredLevel;
                String label = displayName + " (Lvl " + requiredLevel + ") - " + materials;
                if (!canCraft) {
                    label = "§c" + label;
                }

                addRenderableWidget(Button.builder(Component.literal(label), b -> {
                    if (canCraft) {
                        ClientPlayNetworking.send(new MineScapeNetworking.FletchingActionPayload("fletch_arrows", itemId));
                    }
                }).bounds(centerX - 170, bodyY + row * 24, 340, 20).build());
                row++;
            }
        }

        // Close button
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
        
        // Background
        graphics.fill(centerX - 185, 16, centerX + 185, this.height - 12, 0xCC1B1610);
        graphics.fill(centerX - 183, 18, centerX + 183, this.height - 14, 0xCC2C2318);

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        // Header with fletching level
        PlayerSkillsData data = MineScapeClientState.skills();
        int fletchingLevel = data.getLevel(Skill.FLETCHING);
        int fletchingXp = data.getXp(Skill.FLETCHING);
        float progress = XpTable.progressToNextLevel(fletchingXp);
        
        String header = "Fletching Level: " + fletchingLevel + "/99   |   XP: " + String.format("%,d", fletchingXp);
        graphics.centeredText(this.font, header, centerX, 50, 0xFFFFD166);
        
        // XP Bar
        int barX = centerX - 150;
        int barY = 62;
        graphics.fill(barX, barY, barX + 300, barY + 6, 0xFF3A3228);
        int barW = Math.round(300 * progress);
        if (barW > 0) {
            graphics.fill(barX, barY, barX + barW, barY + 6, Skill.FLETCHING.color());
        }

        // Tab indicators
        if (activeTab == Tab.BOWS) {
            graphics.fill(centerX - 160, 24, centerX - 60, 44, 0x884A4A4A);
        } else {
            graphics.fill(centerX + 60, 24, centerX + 160, 44, 0x884A4A4A);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}