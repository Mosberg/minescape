package dev.mosberg.minescape.minescape.neoforge.platform;

import dev.mosberg.minescape.minescape.platform.services.IPlatformHelper;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
import dev.mosberg.minescape.minescape.neoforge.MineScapeConfig;

public final class NeoForgePlatformHelper implements IPlatformHelper {
    @Override
    public String getPlatformName() {
        return "NeoForge";
    }

    @Override
    public boolean isModLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        return !FMLEnvironment.isProduction();
    }

    @Override
    public int getLampLightLevel() {
        return MineScapeConfig.LAMP_LIGHT_LEVEL.get();
    }
}
