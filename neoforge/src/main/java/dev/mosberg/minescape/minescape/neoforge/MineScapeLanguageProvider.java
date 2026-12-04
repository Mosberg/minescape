package dev.mosberg.minescape.minescape.neoforge;

import dev.mosberg.minescape.minescape.Constants;
import dev.mosberg.minescape.minescape.content.ModContent;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;

public final class MineScapeLanguageProvider extends LanguageProvider {
    public MineScapeLanguageProvider(PackOutput output) {
        super(output, Constants.MOD_ID, "en_us");
    }

    @Override
    protected void addTranslations() {
        add("itemGroup.minescape", "MineScape");
        add("key.minescape.skills", "Open MineScape Journal");
        add("key.minescape.assets", "Open MineScape Sprite Library");
        for (String id : ModContent.ALL_ITEM_IDS) {
            add("item.minescape." + id, toTitleCase(id));
        }
        for (String id : ModContent.ALL_BLOCK_IDS) {
            add("block.minescape." + id, toTitleCase(id));
        }
    }

    private static String toTitleCase(String snakeCase) {
        String[] parts = snakeCase.split("_");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0)
                sb.append(' ');
            String p = parts[i];
            if (!p.isEmpty()) {
                sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1));
            }
        }
        return sb.toString();
    }
}
