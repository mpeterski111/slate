package com.peter.slate.slayer.shuriken;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.peter.slate.core.bootstrap.SlateClient;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class ShurikenConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static ShurikenConfig instance;
    public boolean enabled = true;
    public String text = "You shurikened your boss";
    public double scale = 1.5;
    public int colorRgb = 0x55FFFF;

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("slate-shuriken-alert.json"); }

    public static ShurikenConfig get() {
        if (instance == null) {
            boolean migrated = false;
            try {
                if (Files.isRegularFile(file())) {
                    try (var reader = Files.newBufferedReader(file())) { instance = GSON.fromJson(reader, ShurikenConfig.class); }
                } else {
                    Path old = file().resolveSibling("slate-sven.json");
                    if (Files.isRegularFile(old)) {
                        try (var reader = Files.newBufferedReader(old)) { instance = fromLegacy(GSON.fromJson(reader, JsonObject.class)); }
                        migrated = true;
                    }
                }
            } catch (Exception error) { SlateClient.LOGGER.error("Could not load Shuriken Alert settings", error); }
            if (instance == null) instance = new ShurikenConfig();
            instance.normalize();
            if (migrated) instance.save();
        }
        return instance;
    }

    static ShurikenConfig fromLegacy(JsonObject old) {
        var config = new ShurikenConfig();
        if (old == null) return config;
        if (old.has("shurikenAlert") && !old.get("shurikenAlert").isJsonNull()) config.enabled = old.get("shurikenAlert").getAsBoolean();
        if (old.has("shurikenText") && !old.get("shurikenText").isJsonNull()) config.text = old.get("shurikenText").getAsString();
        if (old.has("shurikenScale") && !old.get("shurikenScale").isJsonNull()) config.scale = old.get("shurikenScale").getAsDouble();
        if (old.has("shurikenRgb") && !old.get("shurikenRgb").isJsonNull()) config.colorRgb = old.get("shurikenRgb").getAsInt();
        config.normalize();
        return config;
    }

    private void normalize() {
        if (text == null) text = "You shurikened your boss";
        scale = Double.isFinite(scale) ? Math.clamp(scale, 0.5, 4) : 1.5;
        colorRgb &= 0xFFFFFF;
    }

    public void save() {
        normalize();
        Path temporary = null;
        try {
            Files.createDirectories(file().getParent());
            temporary = Files.createTempFile(file().getParent(), "slate-shuriken-", ".tmp");
            try (var writer = Files.newBufferedWriter(temporary)) { GSON.toJson(this, writer); }
            Files.move(temporary, file(), StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception error) { SlateClient.LOGGER.error("Could not save Shuriken Alert settings", error); }
        finally { if (temporary != null) try { Files.deleteIfExists(temporary); } catch (Exception ignored) { } }
    }
}
