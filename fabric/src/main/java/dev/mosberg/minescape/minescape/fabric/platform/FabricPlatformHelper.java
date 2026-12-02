package dev.mosberg.minescape.minescape.fabric.platform;

import dev.mosberg.minescape.minescape.platform.services.IPlatformHelper;
import net.fabricmc.loader.api.FabricLoader;

public final class FabricPlatformHelper implements IPlatformHelper {
    @Override
    public String getPlatformName() {
        return "Fabric";
    }

    @Override
    public boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        return FabricLoader.getInstance().isDevelopmentEnvironment();
    }

    @Override
    public int getLampLightLevel() {
        return MineScapeFabricConfig.LAMP_LIGHT_LEVEL;
    }
}
