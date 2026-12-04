package dev.mosberg.minescape.minescape.neoforge.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.mosberg.minescape.minescape.Constants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import org.jspecify.annotations.NonNull;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public final class MineScapeAssetBrowserScreen extends Screen {
    private static final Identifier CATALOG =
        Identifier.fromNamespaceAndPath(Constants.MOD_ID, "sprite_catalog.json");
    private static final String ALL_CATEGORIES = "All categories";
    private static final int GRID_TOP = 48;
    private static final int CELL_HEIGHT = 58;

    private final List<SpriteEntry> entries = new ArrayList<>();
    private List<SpriteEntry> filteredEntries = List.of();
    private List<String> categories = List.of();
    private String selectedCategory = ALL_CATEGORIES;
    private String searchText = "";
    private String status;
    private int page;
    private boolean catalogLoaded;
    private EditBox searchBox;

    public MineScapeAssetBrowserScreen() {
        super(Component.literal("MineScape Sprite Library"));
    }

    @Override
    protected void init() {
        if (!catalogLoaded) {
            loadCatalog();
        }
        clearWidgets();

        int panelLeft = MineScapeUiStyle.panelLeft(this.width);
        int panelWidth = MineScapeUiStyle.panelWidth(this.width);
        int controlWidth = Math.max(1, panelWidth - 20);
        int searchWidth = Math.min(190, Math.max(80, controlWidth - 116));
        int categoryWidth = Math.max(1, controlWidth - searchWidth - 4);
        int controlsLeft = panelLeft + 10;

        searchBox = new EditBox(this.font, controlsLeft, 23, searchWidth, 18, Component.literal("Search sprites"));
        searchBox.setHint(Component.literal("Search by name or tag"));
        searchBox.setMaxLength(100);
        searchBox.setValue(searchText);
        searchBox.setResponder(value -> {
            searchText = value;
            page = 0;
            rebuildFilteredEntries();
        });
        addRenderableWidget(searchBox);
        setInitialFocus(searchBox);

        addRenderableWidget(Button.builder(Component.literal("Category"), button -> cycleCategory())
            .bounds(controlsLeft + searchWidth + 4, 23, categoryWidth, 18)
            .build());

        int buttonWidth = Math.max(42, Math.min(64, (panelWidth - 28) / 3));
        addRenderableWidget(Button.builder(Component.literal("Prev"), button -> {
            page = Math.max(0, page - 1);
        }).bounds(panelLeft + 8, this.height - 26, buttonWidth, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Next"), button -> {
            page = Math.min(pageCount() - 1, page + 1);
        }).bounds(panelLeft + 8 + buttonWidth + 4, this.height - 26, buttonWidth, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Close"), button -> onClose())
            .bounds(panelLeft + panelWidth - buttonWidth - 8, this.height - 26, buttonWidth, 20)
            .build());
    }

    private void loadCatalog() {
        catalogLoaded = true;
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(CATALOG);
        if (resource.isEmpty()) {
            status = "Activate the MineScape sprite pack in Options > Resource Packs.";
            return;
        }

        try (Reader reader = resource.get().openAsReader()) {
            JsonObject catalog = JsonParser.parseReader(reader).getAsJsonObject();
            JsonElement assets = catalog.get("assets");
            if (assets == null || !assets.isJsonArray()) {
                throw new IllegalStateException("The sprite catalog has no assets array.");
            }

            for (JsonElement element : assets.getAsJsonArray()) {
                JsonObject asset = element.getAsJsonObject();
                JsonArray tags = asset.getAsJsonArray("tags");
                List<String> tagNames = new ArrayList<>();
                if (tags != null) {
                    for (JsonElement tag : tags) {
                        tagNames.add(tag.getAsString());
                    }
                }
                entries.add(new SpriteEntry(
                    asset.get("name").getAsString(),
                    asset.get("category").getAsString(),
                    asset.get("categoryId").getAsString(),
                    asset.get("key").getAsString(),
                    asset.get("texturePath").getAsString(),
                    List.copyOf(tagNames)
                ));
            }

            categories = entries.stream()
                .map(SpriteEntry::category)
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
            entries.sort((left, right) -> {
                int categoryOrder = String.CASE_INSENSITIVE_ORDER.compare(left.category(), right.category());
                return categoryOrder != 0
                    ? categoryOrder
                    : String.CASE_INSENSITIVE_ORDER.compare(left.name(), right.name());
            });
            status = entries.isEmpty() ? "The active sprite pack contains no catalog entries." : null;
            rebuildFilteredEntries();
        } catch (IOException | RuntimeException exception) {
            Constants.LOG.warning("Could not load the MineScape sprite catalog: " + exception.getMessage());
            entries.clear();
            status = "Could not read the sprite catalog. Rebuild the local pack and reload resources.";
        }
    }

    private void cycleCategory() {
        if (categories.isEmpty()) {
            return;
        }
        int selectedIndex = selectedCategory.equals(ALL_CATEGORIES)
            ? -1
            : categories.indexOf(selectedCategory);
        selectedCategory = selectedIndex + 1 >= categories.size()
            ? ALL_CATEGORIES
            : categories.get(selectedIndex + 1);
        page = 0;
        rebuildFilteredEntries();
    }

    private void rebuildFilteredEntries() {
        String query = searchText.strip().toLowerCase(Locale.ROOT);
        filteredEntries = entries.stream()
            .filter(entry -> selectedCategory.equals(ALL_CATEGORIES) || entry.category().equals(selectedCategory))
            .filter(entry -> query.isEmpty()
                || entry.name().toLowerCase(Locale.ROOT).contains(query)
                || entry.category().toLowerCase(Locale.ROOT).contains(query)
                || entry.categoryId().toLowerCase(Locale.ROOT).contains(query)
                || entry.key().toLowerCase(Locale.ROOT).contains(query)
                || String.join(" ", entry.tags()).toLowerCase(Locale.ROOT).contains(query))
            .toList();
        page = Math.min(page, pageCount() - 1);
    }

    private int columns() {
        int panelWidth = MineScapeUiStyle.panelWidth(this.width);
        return Math.max(1, Math.min(5, (panelWidth - 12) / 72));
    }

    private int rows() {
        return Math.max(1, (this.height - GRID_TOP - 38) / CELL_HEIGHT);
    }

    private int pageSize() {
        return columns() * rows();
    }

    private int pageCount() {
        return Math.max(1, (filteredEntries.size() + pageSize() - 1) / pageSize());
    }

    @Override
    public void extractRenderState(
        @NonNull GuiGraphicsExtractor graphics,
        int mouseX,
        int mouseY,
        float partialTick
    ) {
        int panelLeft = MineScapeUiStyle.panelLeft(this.width);
        int panelWidth = MineScapeUiStyle.panelWidth(this.width);
        int panelTop = 2;
        int panelBottom = this.height - 2;
        graphics.fill(panelLeft, panelTop, panelLeft + panelWidth, panelBottom, MineScapeUiStyle.PANEL);
        graphics.fill(panelLeft + 2, panelTop + 2, panelLeft + panelWidth - 2, panelBottom - 2,
            MineScapeUiStyle.PANEL_INNER);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        MineScapeUiStyle.drawCenteredText(
            graphics, this.font, "MineScape Sprite Library", this.width / 2, 6, MineScapeUiStyle.LABEL);
        MineScapeUiStyle.drawText(
            graphics,
            this.font,
            MineScapeUiStyle.fitText(
                this.font,
                selectedCategory + "  |  " + filteredEntries.size() + " assets",
                Math.max(1, panelWidth - 20)),
            panelLeft + 10,
            43,
            MineScapeUiStyle.VALUE
        );

        if (status != null) {
            MineScapeUiStyle.drawCenteredText(
                graphics,
                this.font,
                MineScapeUiStyle.fitText(this.font, status, Math.max(1, panelWidth - 20)),
                this.width / 2,
                this.height / 2,
                MineScapeUiStyle.COUNT
            );
            return;
        }

        int cols = columns();
        int contentLeft = panelLeft + 8;
        int contentWidth = Math.max(1, panelWidth - 16);
        int cellWidth = (contentWidth - (cols - 1) * 4) / cols;
        int imageSize = Math.max(20, Math.min(36, cellWidth - 8));
        int firstIndex = page * pageSize();
        int endIndex = Math.min(filteredEntries.size(), firstIndex + pageSize());

        for (int index = firstIndex; index < endIndex; index++) {
            SpriteEntry entry = filteredEntries.get(index);
            int visibleIndex = index - firstIndex;
            int x = contentLeft + visibleIndex % cols * (cellWidth + 4);
            int y = GRID_TOP + visibleIndex / cols * CELL_HEIGHT;
            graphics.fill(x, y, x + cellWidth, y + CELL_HEIGHT - 2, 0xCC1E1913);

            Identifier texture = Identifier.fromNamespaceAndPath(
                Constants.MOD_ID,
                "textures/" + entry.texturePath() + ".png"
            );
            graphics.blit(
                texture,
                x + (cellWidth - imageSize) / 2,
                y + 2,
                imageSize,
                imageSize,
                0.0F,
                0.0F,
                1.0F,
                1.0F
            );
            MineScapeUiStyle.drawCenteredText(
                graphics,
                this.font,
                MineScapeUiStyle.fitText(this.font, entry.name(), cellWidth - 6),
                x + cellWidth / 2,
                y + imageSize + 6,
                MineScapeUiStyle.COUNT
            );
        }

        if (filteredEntries.isEmpty()) {
            MineScapeUiStyle.drawCenteredText(
                graphics, this.font, "No matching sprites.", this.width / 2, GRID_TOP + 10, MineScapeUiStyle.COUNT);
        }

        MineScapeUiStyle.drawCenteredText(
            graphics,
            this.font,
            "Page " + (page + 1) + "/" + pageCount(),
            this.width / 2,
            this.height - 42,
            MineScapeUiStyle.COUNT
        );
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private record SpriteEntry(
        String name,
        String category,
        String categoryId,
        String key,
        String texturePath,
        List<String> tags
    ) {}
}
