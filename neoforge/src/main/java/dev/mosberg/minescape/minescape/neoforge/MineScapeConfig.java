package dev.mosberg.minescape.minescape.neoforge;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class MineScapeConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue LAMP_LIGHT_LEVEL;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("content");
        LAMP_LIGHT_LEVEL = builder
                .comment("Light level emitted by the crystal lamp (0-15).")
                .defineInRange("lampLightLevel", 12, 0, 15);
        builder.pop();
        SPEC = builder.build();
    }

    private MineScapeConfig() {
    }
}
