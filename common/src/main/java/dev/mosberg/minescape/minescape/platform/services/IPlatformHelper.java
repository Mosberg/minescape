package dev.mosberg.minescape.minescape.platform.services;

/** Loader abstraction. Add methods here and implement them once per loader. */
public interface IPlatformHelper {
    String getPlatformName();

    boolean isModLoaded(String modId);

    boolean isDevelopmentEnvironment();

    int getLampLightLevel();
}
