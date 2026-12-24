package com.chunkscanner;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class ScannerConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("chunkscanner.json");

    public int chunkRadius = 0;
    public List<String> targetBlocks = new ArrayList<>(List.of(
            "minecraft:diamond_ore",
            "minecraft:deepslate_diamond_ore",
            "minecraft:ancient_debris"
    ));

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
                return GSON.fromJson(Files.readString(CONFIG_PATH), ScannerConfig.class);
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
