package com.peter.slate.slayer.bossesp;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.peter.slate.core.bootstrap.SlateClient;
import com.peter.slate.slayer.common.SlayerHighlightStyle;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class BossEspConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static BossEspConfig instance;
    public boolean enabled;
    public boolean onlyYourBoss = true;
    public int colorRgb = 0x55FF55;
    public double lineWidth = 4;
    public double boxPadding = 0.18;
    public double range = 64;
    public String style = "Outline";
    public double fillOpacity = 25;
    public int toggleKeyCode = -1;

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("slate-slayer-boss-esp.json"); }

    public static BossEspConfig get() {
        if (instance == null) {
            if (Files.isRegularFile(file())) {
                try (var reader = Files.newBufferedReader(file())) { instance = GSON.fromJson(reader, BossEspConfig.class); }
                catch (Exception error) { SlateClient.LOGGER.error("Could not load Slayer Boss ESP settings", error); }
            }
            if (instance == null) instance = new BossEspConfig();
            instance.normalize();
        }
        return instance;
    }

    void normalize() {
        colorRgb &= 0xFFFFFF;
        lineWidth = Double.isFinite(lineWidth) ? Math.clamp(lineWidth, 1, 10) : 4;
        boxPadding = Double.isFinite(boxPadding) ? Math.clamp(boxPadding, 0.04, 0.5) : 0.18;
        range = Double.isFinite(range) ? Math.clamp(range, 16, 128) : 64;
        fillOpacity = Double.isFinite(fillOpacity) ? Math.clamp(fillOpacity, 0, 100) : 25;
        style = SlayerHighlightStyle.from(style).label;
    }

    public void save() {
        normalize();
        Path temporary = null;
        try {
            Files.createDirectories(file().getParent());
            temporary = Files.createTempFile(file().getParent(), "slate-slayer-boss-esp-", ".tmp");
            try (var writer = Files.newBufferedWriter(temporary)) { GSON.toJson(this, writer); }
            Files.move(temporary, file(), StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception error) { SlateClient.LOGGER.error("Could not save Slayer Boss ESP settings", error); }
        finally {
            if (temporary != null) {
                try { Files.deleteIfExists(temporary); }
                catch (Exception error) { SlateClient.LOGGER.warn("Could not remove temporary boss ESP settings", error); }
            }
        }
    }
}
