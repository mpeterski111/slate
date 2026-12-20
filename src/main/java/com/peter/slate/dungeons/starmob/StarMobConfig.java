package com.peter.slate.dungeons.starmob;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.peter.slate.core.bootstrap.SlateClient;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class StarMobConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static StarMobConfig instance;

    public boolean enabled;
    public String style = "Outline";
    public int lineWidth = 3;
    public int fillOpacity = 15;
    public int range = 160;
    public int renderRevision;
    public boolean hideInvisible;
    public boolean outlineContrast = true;
    public int starRgb = 0x00FF00;
    public int tankRgb = 0xFF0000;
    public int miniRgb = 0xFFFF00;
    public int felRgb = 0x00FFFF;

    public static StarMobConfig get() {
        if (instance == null) instance = load();
        return instance;
    }

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("slate-star-mob-esp.json"); }

    void normalize() {
        if (renderRevision == 0 && "Filled".equals(style) && fillOpacity >= 80) {
            style = "Outline";
            fillOpacity = 15;
        }
        if (renderRevision < 2) hideInvisible = false;
        renderRevision = 2;
        if (!"Filled".equals(style) && !"Both".equals(style)) style = "Outline";
        lineWidth = Math.clamp(lineWidth, 1, 6);
        fillOpacity = Math.clamp(fillOpacity, 0, 40);
        range = Math.clamp(range, 16, 256);
    }

    private static StarMobConfig load() {
        if (Files.isRegularFile(file())) {
            try (var reader = Files.newBufferedReader(file())) {
                StarMobConfig config = GSON.fromJson(reader, StarMobConfig.class);
                if (config != null) {
                    config.normalize();
                    return config;
                }
            } catch (IOException | JsonParseException exception) {
                SlateClient.LOGGER.error("Couldn't load Star Mob ESP settings", exception);
            }
        }
        var config = new StarMobConfig();
        config.normalize();
        return config;
    }

    public int color(StarMobNames.Kind kind) {
        return switch (kind) {
            case STAR -> starRgb;
            case TANK -> tankRgb;
            case MINI -> miniRgb;
            case FEL -> felRgb;
        };
    }

    public void save() {
        normalize();
        try {
            Files.createDirectories(file().getParent());
            try (var writer = Files.newBufferedWriter(file())) { GSON.toJson(this, writer); }
        } catch (IOException exception) {
            SlateClient.LOGGER.error("Couldn't save Star Mob ESP settings", exception);
        }
    }
}
