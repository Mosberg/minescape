package dev.mosberg.minescape.minescape.fabric.platform;

import dev.mosberg.minescape.minescape.rpg.MineScapeConfigDefaults;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Minimal Fabric config sample; YACL may replace this when an optional UI is desired. */
public final class MineScapeFabricConfig {
    public static final int LAMP_LIGHT_LEVEL = loadLampLightLevel();

    private static int loadLampLightLevel() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("minescape.properties");
        Properties properties = new Properties();
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                properties.load(reader);
            } catch (IOException ignored) {}
        } else {
            properties.setProperty(
                    "lamp_light_level",
                    Integer.toString(MineScapeConfigDefaults.LAMP_LIGHT_LEVEL_DEFAULT));
            try {
                Files.createDirectories(file.getParent());
                try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                    properties.store(writer, "MineScape configuration");
                }
            } catch (IOException ignored) {}
        }
        return MineScapeConfigDefaults.parseLampLightLevel(
                properties.getProperty(
                        "lamp_light_level",
                        Integer.toString(MineScapeConfigDefaults.LAMP_LIGHT_LEVEL_DEFAULT)));
    }

    private MineScapeFabricConfig() {}
}
