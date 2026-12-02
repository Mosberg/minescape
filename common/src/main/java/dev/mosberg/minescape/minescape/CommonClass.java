package dev.mosberg.minescape.minescape;

import dev.mosberg.minescape.minescape.platform.Services;

public final class CommonClass {
    /** Loader-independent initialization. Called once from every loader entry point. */
    public static void init() {
        Constants.LOG.info(() -> "Hello from " + Constants.MOD_NAME + " on " + Services.PLATFORM.getPlatformName()
            + (Services.PLATFORM.isDevelopmentEnvironment() ? " (development)" : ""));
    }

    private CommonClass() {}
}
