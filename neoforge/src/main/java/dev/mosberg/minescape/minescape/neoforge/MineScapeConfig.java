package dev.mosberg.minescape.minescape.neoforge;

import dev.mosberg.minescape.minescape.rpg.MineScapeConfigDefaults;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class MineScapeConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue LAMP_LIGHT_LEVEL;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("content");
        LAMP_LIGHT_LEVEL = builder
                .comment("Light level emitted by the crystal lamp (0-15).")
                .defineInRange(
                        "lampLightLevel",
                        MineScapeConfigDefaults.LAMP_LIGHT_LEVEL_DEFAULT,
                        MineScapeConfigDefaults.LAMP_LIGHT_LEVEL_MIN,
                        MineScapeConfigDefaults.LAMP_LIGHT_LEVEL_MAX);
        builder.pop();
        SPEC = builder.build();
    }

    private MineScapeConfig() {
    }
}
