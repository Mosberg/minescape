package dev.mosberg.minescape.minescape.neoforge.client;

import dev.mosberg.minescape.minescape.Constants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public final class MineScapeUiAssets {
    private MineScapeUiAssets() {}

    public static boolean draw(
        GuiGraphicsExtractor graphics,
        String assetPath,
        int x,
        int y,
        int size
    ) {
        Identifier texture = Identifier.fromNamespaceAndPath(
            Constants.MOD_ID,
            "textures/" + assetPath + ".png"
        );
        if (Minecraft.getInstance().getResourceManager().getResource(texture).isEmpty()) {
            return false;
        }

        graphics.blit(texture, x, y, size, size, 0.0F, 0.0F, 1.0F, 1.0F);
        return true;
    }
}
