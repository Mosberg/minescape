package dev.mosberg.minescape.minescape.neoforge.client;

import dev.mosberg.minescape.minescape.neoforge.network.MineScapeNetworking;
import dev.mosberg.minescape.minescape.rpg.FletchingRecipes;
import dev.mosberg.minescape.minescape.rpg.PlayerSkillsData;
import dev.mosberg.minescape.minescape.rpg.Skill;
import dev.mosberg.minescape.minescape.rpg.XpTable;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.NonNull;

public final class MineScapeNeoForgeFletchingScreen extends Screen {
    private enum Tab {
        BOWS,
        ARROWS
    }

    private Tab activeTab = Tab.BOWS;
    private int scrollOffset;

    public MineScapeNeoForgeFletchingScreen() {
        super(Component.literal("Fletching Table"));
    }

    @Override
    protected void init() {
        clearWidgets();
        int centerX = this.width / 2;
        int panelWidth = MineScapeUiStyle.panelWidth(this.width);
        boolean compactLayout = this.height < 180;
        int tabWidth = Math.max(36, (panelWidth - 20) / 2);
        int tabLeft = centerX - tabWidth - 2;
        int tabTop = compactLayout ? 4 : 18;
        int tabHeight = compactLayout ? 16 : 20;

        addRenderableWidget(Button.builder(Component.literal("Bows"), button -> switchTab(Tab.BOWS))
            .bounds(tabLeft, tabTop, tabWidth, tabHeight).build());
        addRenderableWidget(Button.builder(Component.literal("Arrows"), button -> switchTab(Tab.ARROWS))
            .bounds(centerX + 2, tabTop, tabWidth, tabHeight).build());

        int bodyY = compactLayout ? 38 : panelWidth < 300 ? 88 : 74;
        int bodyBottom = this.height - (compactLayout ? 36 : 48);
        int visibleRows = Math.max(1, (Math.max(20, bodyBottom - bodyY) - 20) / 24 + 1);
        var recipes = activeTab == Tab.BOWS ? FletchingRecipes.bows() : FletchingRecipes.arrows();
        scrollOffset = Math.min(scrollOffset, Math.max(0, recipes.size() - visibleRows));
        int end = Math.min(recipes.size(), scrollOffset + visibleRows);
        int buttonWidth = Math.max(1, Math.min(340, panelWidth - 24));
        int buttonLeft = centerX - buttonWidth / 2;
        int fletchingLevel = MineScapeNeoForgeClientState.skills().getLevel(Skill.FLETCHING);

        String action = activeTab == Tab.BOWS ? "fletch_bow" : "fletch_arrows";
        for (int i = scrollOffset; i < end; i++) {
            FletchingRecipes.Recipe recipe = recipes.get(i);
            addRecipeButton(buttonLeft, buttonWidth, bodyY + (i - scrollOffset) * 24,
                recipe, fletchingLevel, action, panelWidth < 360);
        }

        addRenderableWidget(Button.builder(Component.literal("Close"), button -> onClose())
            .bounds(centerX - 40, this.height - (compactLayout ? 24 : 30), 80, 20).build());
    }

    private void addRecipeButton(
        int buttonLeft,
        int buttonWidth,
        int buttonY,
        FletchingRecipes.Recipe recipe,
        int fletchingLevel,
        String action,
        boolean compact
    ) {
        boolean canCraft = fletchingLevel >= recipe.requiredLevel();
        String label = recipe.displayName() + " (Lvl " + recipe.requiredLevel() + ")"
            + (compact ? "" : " - " + recipe.requirementSummary());
        int iconOffset = Math.min(20, Math.max(0, buttonWidth - 1));
        addRenderableWidget(Button.builder(optionLabel(label, canCraft), button -> {
            if (canCraft) {
                ClientPacketDistributor.sendToServer(
                    new MineScapeNetworking.ActionRequestPayload(action, recipe.outputId()));
            }
        }).bounds(buttonLeft + iconOffset, buttonY, Math.max(1, buttonWidth - iconOffset), 20).build());
    }

    private static Component optionLabel(String label, boolean canCraft) {
        int color = canCraft ? MineScapeUiStyle.LABEL : MineScapeUiStyle.EMPTY;
        return Component.literal(label).withStyle(style -> style.withColor(TextColor.fromRgb(color & 0xFFFFFF)));
    }

    private void switchTab(Tab tab) {
        activeTab = tab;
        scrollOffset = 0;
        init();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double deltaX, double deltaY) {
        int nextOffset = Math.max(0, Math.min(maxScrollOffset(), scrollOffset + (deltaY < 0 ? 1 : -1)));
        if (nextOffset != scrollOffset) {
            scrollOffset = nextOffset;
            init();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, deltaX, deltaY);
    }

    private int maxScrollOffset() {
        int panelWidth = MineScapeUiStyle.panelWidth(this.width);
        boolean compactLayout = this.height < 180;
        int bodyY = compactLayout ? 38 : panelWidth < 300 ? 88 : 74;
        int bodyBottom = this.height - (compactLayout ? 36 : 48);
        int visibleRows = Math.max(1, (Math.max(20, bodyBottom - bodyY) - 20) / 24 + 1);
        int recipeCount = activeTab == Tab.BOWS
            ? FletchingRecipes.bows().size()
            : FletchingRecipes.arrows().size();
        return Math.max(0, recipeCount - visibleRows);
    }

    @Override
    public void extractRenderState(
        @NonNull GuiGraphicsExtractor graphics,
        int mouseX,
        int mouseY,
        float partialTick
    ) {
        int centerX = this.width / 2;
        int panelWidth = MineScapeUiStyle.panelWidth(this.width);
        int panelLeft = MineScapeUiStyle.panelLeft(this.width);
        boolean compactLayout = this.height < 180;
        int panelTop = compactLayout ? 2 : 16;
        int panelBottom = this.height - (compactLayout ? 2 : 12);
        graphics.fill(panelLeft, panelTop, panelLeft + panelWidth, panelBottom, MineScapeUiStyle.PANEL);
        graphics.fill(panelLeft + 2, panelTop + 2, panelLeft + panelWidth - 2, panelBottom - 2,
            MineScapeUiStyle.PANEL_INNER);
        int tabWidth = Math.max(36, (panelWidth - 20) / 2);
        int tabTop = compactLayout ? 4 : 18;
        int tabHeight = compactLayout ? 16 : 20;

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        int bodyY = compactLayout ? 38 : panelWidth < 300 ? 88 : 74;
        int bodyBottom = this.height - (compactLayout ? 36 : 48);
        int visibleRows = Math.max(1, (Math.max(20, bodyBottom - bodyY) - 20) / 24 + 1);
        var recipes = activeTab == Tab.BOWS ? FletchingRecipes.bows() : FletchingRecipes.arrows();
        int end = Math.min(recipes.size(), scrollOffset + visibleRows);
        int buttonWidth = Math.max(1, Math.min(340, panelWidth - 24));
        int buttonLeft = centerX - buttonWidth / 2;
        for (int i = scrollOffset; i < end; i++) {
            MineScapeUiAssets.draw(
                graphics, "item/" + recipes.get(i).outputId(),
                buttonLeft + 2, bodyY + (i - scrollOffset) * 24 + 2, 16);
        }

        PlayerSkillsData data = MineScapeNeoForgeClientState.skills();
        int fletchingLevel = data.getLevel(Skill.FLETCHING);
        int fletchingXp = data.getXp(Skill.FLETCHING);
        float progress = XpTable.progressToNextLevel(fletchingXp);
        boolean compactWidth = panelWidth < 300;
        int headerY = compactLayout ? 22 : compactWidth ? 43 : 47;
        String header = compactLayout
            ? "Fletching " + fletchingLevel + "/99 XP " + String.format("%,d", fletchingXp)
            : compactWidth ? "Fletching " + fletchingLevel + "/99"
            : "Fletching " + fletchingLevel + "/99  |  XP " + String.format("%,d", fletchingXp);
        MineScapeUiStyle.drawCenteredText(graphics, this.font, header, centerX, headerY, MineScapeUiStyle.LABEL);
        if (compactWidth && !compactLayout) {
            MineScapeUiStyle.drawCenteredText(
                graphics, this.font, "XP " + String.format("%,d", fletchingXp), centerX, 55, MineScapeUiStyle.VALUE);
        }
        if (!compactLayout) {
            int progressWidth = Math.max(1, Math.min(300, panelWidth - 40));
            int barX = centerX - progressWidth / 2;
            int barY = compactWidth ? 70 : 61;
            graphics.fill(barX, barY, barX + progressWidth, barY + 6, MineScapeUiStyle.PROGRESS_TRACK);
            int barWidth = Math.round(progressWidth * progress);
            if (barWidth > 0) {
                graphics.fill(barX, barY, barX + barWidth, barY + 6, MineScapeUiStyle.SUCCESS);
            }
        }

        if (maxScrollOffset() > 0) {
            MineScapeUiStyle.drawCenteredText(
                graphics, this.font, "Scroll to see more", centerX,
                bodyBottom + (compactLayout ? 1 : 3), MineScapeUiStyle.COUNT);
        }

        int tabLeft = activeTab == Tab.BOWS ? centerX - tabWidth - 2 : centerX + 2;
        graphics.fill(tabLeft, tabTop, tabLeft + tabWidth, tabTop + 1, MineScapeUiStyle.LABEL);
        graphics.fill(tabLeft, tabTop + tabHeight - 1, tabLeft + tabWidth, tabTop + tabHeight, MineScapeUiStyle.LABEL);
        graphics.fill(tabLeft, tabTop, tabLeft + 1, tabTop + tabHeight, MineScapeUiStyle.LABEL);
        graphics.fill(tabLeft + tabWidth - 1, tabTop, tabLeft + tabWidth, tabTop + tabHeight, MineScapeUiStyle.LABEL);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
