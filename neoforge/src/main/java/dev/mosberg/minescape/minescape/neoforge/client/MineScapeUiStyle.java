package dev.mosberg.minescape.minescape.neoforge.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class MineScapeUiStyle {
    public static final int LABEL = 0xFFFF981F;
    public static final int VALUE = 0xFFFFFF00;
    public static final int COUNT = 0xFFFFFFFF;
    public static final int SUCCESS = 0xFF00FF00;
    public static final int EMPTY = 0xFFFF0000;
    public static final int PANEL = 0xCC1B1610;
    public static final int PANEL_INNER = 0xCC2C2318;
    public static final int PROGRESS_TRACK = 0xFF3A3228;

    private MineScapeUiStyle() {}

    public static int panelWidth(int screenWidth) {
        return Math.max(0, Math.min(370, screenWidth - 16));
    }

    public static int panelLeft(int screenWidth) {
        return (screenWidth - panelWidth(screenWidth)) / 2;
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
