package dev.mosberg.minescape.minescape.neoforge.client;

import dev.mosberg.minescape.minescape.neoforge.network.MineScapeNetworking;
import dev.mosberg.minescape.minescape.rpg.MineScapeEconomy;
import dev.mosberg.minescape.minescape.rpg.PlayerSkillsData;
import dev.mosberg.minescape.minescape.rpg.PrayerType;
import dev.mosberg.minescape.minescape.rpg.Skill;
import dev.mosberg.minescape.minescape.rpg.SpellType;
import dev.mosberg.minescape.minescape.rpg.XpTable;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.NonNull;

public final class MineScapeNeoForgeSkillsScreen extends Screen {
    private enum Tab {
        SKILLS,
        PRAYER,
        MAGIC,
        SHOP
    }

    private Tab activeTab = Tab.SKILLS;
    private int scrollOffset;

    public MineScapeNeoForgeSkillsScreen() {
        super(Component.literal("MineScape Journal"));
    }

    @Override
    protected void init() {
        clearWidgets();
        int centerX = this.width / 2;
        int panelWidth = MineScapeUiStyle.panelWidth(this.width);
        boolean compactLayout = this.height < 180;
        int columns = panelWidth >= 330 ? 4 : 2;
        int tabRows = (4 + columns - 1) / columns;
        int tabGap = 4;
        int tabWidth = Math.max(36, (panelWidth - 16 - tabGap * (columns - 1)) / columns);
        int tabLeft = centerX - (tabWidth * columns + tabGap * (columns - 1)) / 2;
        int tabTop = compactLayout ? 4 : 18;
        int tabHeight = compactLayout ? 16 : 20;
        int tabRowGap = compactLayout ? 18 : 22;
        Tab[] tabs = Tab.values();
        String[] tabLabels = {"Skills", "Prayers", "Magic", "Shop"};
        for (int i = 0; i < tabs.length; i++) {
            int index = i;
            addRenderableWidget(Button.builder(Component.literal(tabLabels[i]), button -> switchTab(tabs[index]))
                .bounds(tabLeft + i % columns * (tabWidth + tabGap),
                    tabTop + i / columns * tabRowGap, tabWidth, tabHeight)
                .build());
        }

        int headerY = tabTop + tabRows * tabRowGap + (compactLayout ? 2 : 4);
        int bodyY = headerY + (compactLayout ? 12 : 14);
        int bodyBottom = this.height - (compactLayout ? 36 : 48);
        int contentHeight = Math.max(20, bodyBottom - bodyY);
        int itemColumns = activeTab == Tab.SKILLS && panelWidth >= 330
            || activeTab == Tab.SHOP && panelWidth >= 340 ? 2 : 1;
        int rowGap = switch (activeTab) {
            case SKILLS -> 34;
            case PRAYER, SHOP -> 24;
            case MAGIC -> 26;
        };
        int rowHeight = activeTab == Tab.SKILLS ? 28 : 20;
        int itemCount = switch (activeTab) {
            case SKILLS -> Skill.values().length;
            case PRAYER -> PrayerType.values().length;
            case MAGIC -> SpellType.values().length;
            case SHOP -> MineScapeEconomy.shopOffers().size();
        };
        int rowCount = (itemCount + itemColumns - 1) / itemColumns;
        int visibleRows = Math.max(1, (contentHeight - rowHeight) / rowGap + 1);
        scrollOffset = Math.min(scrollOffset, Math.max(0, rowCount - visibleRows));
        int endRow = Math.min(rowCount, scrollOffset + visibleRows);
        int contentLeft = centerX - panelWidth / 2 + 8;
        int contentWidth = Math.max(1, panelWidth - 16);
        int iconOffset = Math.min(22, Math.max(0, contentWidth - 1));
        int cellGap = 4;
        int cellWidth = Math.max(1, (contentWidth - cellGap * (itemColumns - 1)) / itemColumns);

        if (activeTab == Tab.PRAYER) {
            PrayerType[] prayers = PrayerType.values();
            for (int i = scrollOffset; i < endRow; i++) {
                PrayerType prayer = prayers[i];
                String label = prayer.displayName() + " (Lvl " + prayer.requiredLevel() + ")";
                addRenderableWidget(Button.builder(Component.literal(label), button ->
                    ClientPacketDistributor.sendToServer(
                        new MineScapeNetworking.ActionRequestPayload("prayer", prayer.id())))
                    .bounds(contentLeft + iconOffset, bodyY + (i - scrollOffset) * rowGap,
                        Math.max(1, contentWidth - iconOffset), 20).build());
            }
        } else if (activeTab == Tab.MAGIC) {
            SpellType[] spells = SpellType.values();
            for (int i = scrollOffset; i < endRow; i++) {
                SpellType spell = spells[i];
                String label = spell.displayName() + " (Lvl " + spell.requiredLevel() + ")";
                addRenderableWidget(Button.builder(Component.literal(label), button -> {
                    ClientPacketDistributor.sendToServer(
                        new MineScapeNetworking.ActionRequestPayload("spell", spell.id()));
                    if (spell == SpellType.HOME_TELEPORT) {
                        onClose();
                    }
                }).bounds(contentLeft + iconOffset, bodyY + (i - scrollOffset) * rowGap,
                    Math.max(1, contentWidth - iconOffset), 20).build());
            }
        } else if (activeTab == Tab.SHOP) {
            int i = 0;
            for (MineScapeEconomy.ShopOffer offer : MineScapeEconomy.shopOffers().values()) {
                int row = i / itemColumns;
                if (row >= scrollOffset && row < endRow) {
                    int col = i % itemColumns;
                    String label = offer.displayName() + " (" + offer.priceGp() + " gp)";
                    int cellIconOffset = Math.min(22, Math.max(0, cellWidth - 1));
                    addRenderableWidget(Button.builder(Component.literal(label), button ->
                        ClientPacketDistributor.sendToServer(
                            new MineScapeNetworking.ActionRequestPayload("buy", offer.itemId())))
                        .bounds(contentLeft + col * (cellWidth + cellGap) + cellIconOffset,
                            bodyY + (row - scrollOffset) * rowGap,
                            Math.max(1, cellWidth - cellIconOffset), 20).build());
                }
                i++;
            }
        }

        addRenderableWidget(Button.builder(Component.literal("Close"), button -> onClose())
            .bounds(centerX - 40, this.height - (compactLayout ? 24 : 30), 80, 20).build());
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
        int itemColumns = activeTab == Tab.SKILLS && panelWidth >= 330
            || activeTab == Tab.SHOP && panelWidth >= 340 ? 2 : 1;
        int rowGap = switch (activeTab) {
            case SKILLS -> 34;
            case PRAYER, SHOP -> 24;
            case MAGIC -> 26;
        };
        int rowHeight = activeTab == Tab.SKILLS ? 28 : 20;
        int itemCount = switch (activeTab) {
            case SKILLS -> Skill.values().length;
            case PRAYER -> PrayerType.values().length;
            case MAGIC -> SpellType.values().length;
            case SHOP -> MineScapeEconomy.shopOffers().size();
        };
        int rowCount = (itemCount + itemColumns - 1) / itemColumns;
        boolean compactLayout = this.height < 180;
        int tabRows = panelWidth >= 330 ? 1 : 2;
        int tabTop = compactLayout ? 4 : 18;
        int tabRowGap = compactLayout ? 18 : 22;
        int bodyY = tabTop + tabRows * tabRowGap + (compactLayout ? 14 : 18);
        int contentHeight = Math.max(20, this.height - (compactLayout ? 36 : 48) - bodyY);
        int visibleRows = Math.max(1, (contentHeight - rowHeight) / rowGap + 1);
        return Math.max(0, rowCount - visibleRows);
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

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        PlayerSkillsData data = MineScapeNeoForgeClientState.skills();
        String header = "Cmb " + data.getCombatLevel()
            + "  Total " + data.getTotalLevel()
            + "  GP " + data.getCoins()
            + (panelWidth >= 300 ? "  P " + data.getPrayerPoints() + "/" + data.getMaxPrayerPoints() : "");
        int tabRows = panelWidth >= 330 ? 1 : 2;
        int tabTop = compactLayout ? 4 : 18;
        int tabRowGap = compactLayout ? 18 : 22;
        int headerY = tabTop + tabRows * tabRowGap + (compactLayout ? 2 : 4);
        int bodyY = headerY + (compactLayout ? 12 : 14);
        int bodyBottom = this.height - (compactLayout ? 36 : 48);
        MineScapeUiStyle.drawCenteredText(graphics, this.font, header, centerX, headerY, MineScapeUiStyle.LABEL);

        if (activeTab == Tab.SKILLS) {
            Skill[] skills = Skill.values();
            int columns = panelWidth >= 330 ? 2 : 1;
            int cellGap = 4;
            int contentWidth = panelWidth - 16;
            int cellWidth = (contentWidth - cellGap * (columns - 1)) / columns;
            int rowGap = 34;
            int visibleRows = Math.max(1, (Math.max(28, bodyBottom - bodyY) - 28) / rowGap + 1);
            int totalRows = (skills.length + columns - 1) / columns;
            int firstRow = Math.min(scrollOffset, Math.max(0, totalRows - visibleRows));
            int endRow = Math.min(totalRows, firstRow + visibleRows);
            for (int i = 0; i < skills.length; i++) {
                Skill skill = skills[i];
                int col = i % columns;
                int row = i / columns;
                if (row < firstRow || row >= endRow) {
                    continue;
                }
                int x = centerX - panelWidth / 2 + 8 + col * (cellWidth + cellGap);
                int y = bodyY + (row - firstRow) * rowGap;

                graphics.fill(x, y, x + cellWidth, y + 28, 0xCC1E1913);
                boolean hasIcon = MineScapeUiAssets.draw(
                    graphics, "sprites/skills/skill-" + skill.id(), x + 4, y + 6, 16);
                int level = data.getLevel(skill);
                int xp = data.getXp(skill);
                float progress = XpTable.progressToNextLevel(xp);
                int textLeft = hasIcon ? x + 25 : x + 6;
                int xpValueLeft = hasIcon ? x + 44 : x + 26;

                MineScapeUiStyle.drawText(
                    graphics, this.font, skill.displayName(), textLeft, y + 4, MineScapeUiStyle.LABEL);
                MineScapeUiStyle.drawText(
                    graphics, this.font, level + "/99", x + cellWidth - 34, y + 4, MineScapeUiStyle.VALUE);
                MineScapeUiStyle.drawText(graphics, this.font, "XP:", textLeft, y + 15, MineScapeUiStyle.LABEL);
                MineScapeUiStyle.drawText(
                    graphics, this.font, String.format("%,d", xp), xpValueLeft, y + 15, MineScapeUiStyle.VALUE);

                graphics.fill(x + 4, y + 25, x + cellWidth - 4, y + 27, MineScapeUiStyle.PROGRESS_TRACK);
                int barWidth = Math.round((cellWidth - 8) * progress);
                if (barWidth > 0) {
                    graphics.fill(x + 4, y + 25, x + 4 + barWidth, y + 27, MineScapeUiStyle.SUCCESS);
                }
            }
        } else if (activeTab == Tab.PRAYER) {
            PrayerType[] prayers = PrayerType.values();
            int visibleRows = Math.max(1,
                (Math.max(20, bodyBottom - bodyY) - 20) / 24 + 1);
            int endRow = Math.min(prayers.length, scrollOffset + visibleRows);
            for (int i = scrollOffset; i < endRow; i++) {
                MineScapeUiAssets.draw(
                    graphics, "sprites/prayers/prayer-" + prayers[i].id(),
                    centerX - panelWidth / 2 + 10, bodyY + (i - scrollOffset) * 24 + 2, 16);
            }
        } else if (activeTab == Tab.MAGIC) {
            SpellType[] spells = SpellType.values();
            int visibleRows = Math.max(1,
                (Math.max(20, bodyBottom - bodyY) - 20) / 26 + 1);
            int endRow = Math.min(spells.length, scrollOffset + visibleRows);
            for (int i = scrollOffset; i < endRow; i++) {
                String spriteId = spells[i] == SpellType.HIGH_ALCHEMY
                    ? "high_level_alchemy"
                    : spells[i].id();
                MineScapeUiAssets.draw(
                    graphics, "sprites/spells/spell-" + spriteId,
                    centerX - panelWidth / 2 + 10, bodyY + (i - scrollOffset) * 26 + 2, 16);
            }
        } else if (activeTab == Tab.SHOP) {
            MineScapeUiStyle.drawCenteredText(
                graphics,
                this.font,
                "General Store",
                centerX,
                bodyY - 12,
                MineScapeUiStyle.LABEL
            );
            int itemColumns = panelWidth >= 340 ? 2 : 1;
            int cellGap = 4;
            int contentWidth = Math.max(1, panelWidth - 16);
            int cellWidth = Math.max(1, (contentWidth - cellGap * (itemColumns - 1)) / itemColumns);
            int visibleRows = Math.max(1,
                (Math.max(20, bodyBottom - bodyY) - 20) / 24 + 1);
            int endRow = scrollOffset + visibleRows;
            int contentLeft = centerX - panelWidth / 2 + 8;
            int itemIndex = 0;
            for (MineScapeEconomy.ShopOffer offer : MineScapeEconomy.shopOffers().values()) {
                int row = itemIndex / itemColumns;
                if (row >= scrollOffset && row < endRow) {
                    int col = itemIndex % itemColumns;
                    MineScapeUiAssets.draw(
                        graphics, "item/" + offer.itemId(),
                        contentLeft + col * (cellWidth + cellGap) + 2,
                        bodyY + (row - scrollOffset) * 24 + 2,
                        16);
                }
                itemIndex++;
            }
        }

        if (maxScrollOffset() > 0) {
            MineScapeUiStyle.drawCenteredText(
                graphics, this.font, "Scroll to see more", centerX,
                bodyBottom + (compactLayout ? 1 : 3), MineScapeUiStyle.COUNT);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
