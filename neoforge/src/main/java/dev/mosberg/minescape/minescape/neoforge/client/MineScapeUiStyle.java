package dev.mosberg.minescape.minescape.neoforge.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class MineScapeUiStyle {
    public static final int LABEL = 0xFFE6E2D3;
    public static final int VALUE = 0xFFFFC857;
    public static final int COUNT = 0xFF9DB2B1;
    public static final int SUCCESS = 0xFF53D6A4;
    public static final int EMPTY = 0xFFFF6B6B;
    public static final int PANEL_BORDER = 0xFF9C7446;
    public static final int ACCENT = 0xFF55D8C1;
    public static final int PANEL = 0xE916222A;
    public static final int PANEL_INNER = 0xE51F2E38;
    public static final int CARD = 0xDD26343D;
    public static final int PROGRESS_TRACK = 0xFF3B4B54;

    private MineScapeUiStyle() {}

    public static int panelWidth(int screenWidth) {
        return Math.max(0, Math.min(370, screenWidth - 16));
    }

    public static int panelLeft(int screenWidth) {
        return (screenWidth - panelWidth(screenWidth)) / 2;
    }

    public static void drawPanel(GuiGraphicsExtractor graphics, int left, int top, int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        graphics.fill(left, top, left + width, top + height, PANEL_BORDER);
        if (width > 2 && height > 2) {
            graphics.fill(left + 1, top + 1, left + width - 1, top + height - 1, PANEL);
        }
        if (width > 4 && height > 4) {
            graphics.fill(left + 3, top + 3, left + width - 3, top + height - 3, PANEL_INNER);
            graphics.fill(left + 3, top + 2, left + width - 3, top + 3, ACCENT);
        }
    }

    public static void drawProgressBar(
        GuiGraphicsExtractor graphics,
        int left,
        int top,
        int width,
        int height,
        float progress,
        int color
    ) {
        if (width <= 0 || height <= 0) {
            return;
        }
        graphics.fill(left, top, left + width, top + height, PROGRESS_TRACK);
        int fillWidth = Math.round(width * Math.clamp(progress, 0.0f, 1.0f));
        if (fillWidth > 0) {
            graphics.fill(left, top, left + fillWidth, top + height, color);
        }
    }

    public static String fitText(Font font, String text, int maxWidth) {
        if (font.width(text) <= maxWidth) {
            return text;
        }

        String suffix = "...";
        if (font.width(suffix) > maxWidth) {
            return "";
        }
        int end = text.length();
        while (end > 0 && font.width(text.substring(0, end) + suffix) > maxWidth) {
            end--;
        }
        return text.substring(0, end) + suffix;
    }

    public static void drawText(
        GuiGraphicsExtractor graphics,
        Font font,
        String text,
        int x,
        int y,
        int color
    ) {
        graphics.text(font, text, x, y, color, true);
    }

    public static void drawCenteredText(
        GuiGraphicsExtractor graphics,
        Font font,
        String text,
        int centerX,
        int y,
        int color
    ) {
        drawText(graphics, font, text, centerX - font.width(text) / 2, y, color);
    }
}
