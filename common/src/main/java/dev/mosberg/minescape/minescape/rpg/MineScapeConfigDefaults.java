package dev.mosberg.minescape.minescape.rpg;

public final class MineScapeConfigDefaults {
    public static final int LAMP_LIGHT_LEVEL_DEFAULT = 12;
    public static final int LAMP_LIGHT_LEVEL_MIN = 0;
    public static final int LAMP_LIGHT_LEVEL_MAX = 15;

    public static int clampLampLightLevel(int value) {
        return Math.max(LAMP_LIGHT_LEVEL_MIN, Math.min(LAMP_LIGHT_LEVEL_MAX, value));
    }

    public static int parseLampLightLevel(String value) {
        try {
            return clampLampLightLevel(Integer.parseInt(value));
        } catch (NumberFormatException exception) {
            return LAMP_LIGHT_LEVEL_DEFAULT;
        }
    }

    private MineScapeConfigDefaults() {
    }
}
