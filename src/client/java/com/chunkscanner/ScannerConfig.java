package com.chunkscanner;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public class ScannerConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("chunkscanner.json");

    public int chunkRadius = 0;
    public boolean tracers = true;
    public Map<String, Integer> blockColors = defaultBlocks();

    private static Map<String, Integer> defaultBlocks() {
        Map<String, Integer> map = new LinkedHashMap<>();
        map.put("minecraft:diamond_ore", 0x00FFD9);
        map.put("minecraft:deepslate_diamond_ore", 0x00FFD9);
        map.put("minecraft:ancient_debris", 0xFF8800);
        return map;
    }

    private static ScannerConfig instance;

    public static ScannerConfig get() {
        if (instance == null) {
            instance = load();
        }
        return instance;
    }

    public static ScannerConfig load() {
        try {
            if (Files.exists(CONFIG_PATH)) {
                ScannerConfig loaded = GSON.fromJson(Files.readString(CONFIG_PATH), ScannerConfig.class);
                if (loaded != null) {
                    if (loaded.blockColors == null) {
                        loaded.blockColors = defaultBlocks();
                    }
                    return loaded;
                }
            }
        } catch (Exception ignored) {
        }
        ScannerConfig cfg = new ScannerConfig();
        cfg.save();
        return cfg;
    }

    public void save() {
        try {
            Files.writeString(CONFIG_PATH, GSON.toJson(this));
        } catch (Exception ignored) {
        }
    }
}
