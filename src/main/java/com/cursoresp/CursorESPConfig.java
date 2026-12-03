package com.cursoresp;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Persistent settings, stored in .minecraft/config/cursoresp.json */
public final class CursorESPConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("cursoresp.json");
    private static CursorESPConfig instance = new CursorESPConfig();

    public boolean enabled = true;
    public String color = "#FFFFFF";   // any #RRGGBB
    public float thickness = 2.0f;     // 1..8
    public float size = 1.0f;          // 0.5..2.5
    public float animationSpeed = 1.0f; // 0..5

    public static CursorESPConfig get() { return instance; }

    public int rgb() {
        try {
            String c = color.startsWith("#") ? color.substring(1) : color;
            return Integer.parseInt(c, 16) & 0xFFFFFF;
        } catch (Exception e) {
            return 0xFFFFFF;
        }
    }

    public void setRgb(int rgb) {
        color = String.format("#%06X", rgb & 0xFFFFFF);
    }

    public static void load() {
        try {
            if (Files.exists(PATH)) {
                CursorESPConfig c = GSON.fromJson(Files.readString(PATH), CursorESPConfig.class);
                if (c != null) instance = c;
            }
        } catch (Exception e) {
            CursorESPClient.LOGGER.warn("Could not read config, using defaults", e);
        }
        save();
    }

    public static void save() {
        try {
            Files.writeString(PATH, GSON.toJson(instance));
        } catch (IOException e) {
            CursorESPClient.LOGGER.warn("Could not save config", e);
        }
    }
}
