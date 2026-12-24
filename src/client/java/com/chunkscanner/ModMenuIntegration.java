package com.chunkscanner;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> {
            ScannerConfig config = ScannerConfig.get();
            ConfigBuilder builder = ConfigBuilder.create()
                    .setParentScreen(parent)
                    .setTitle(Component.literal("Chunk Scanner Einstellungen"));

            ConfigCategory general = builder.getOrCreateCategory(Component.literal("Allgemein"));
            ConfigEntryBuilder entryBuilder = builder.entryBuilder();

            general.addEntry(entryBuilder.startIntSlider(
                            Component.literal("Chunk-Reichweite (Radius)"),
                            config.chunkRadius,
                            0,
                            8
                    )
                    .setDefaultValue(0)
                    .setTooltip(Component.literal("0 = aktueller Chunk, 1 = 3x3 Chunks, usw."))
                    .setSaveConsumer(newValue -> config.chunkRadius = newValue)
                    .build());

            general.addEntry(entryBuilder.startStrList(
                            Component.literal("Gesuchte Blöcke (Block-IDs)"),
                            config.targetBlocks
                    )
                    .setDefaultValue(new ArrayList<>(List.of(
                            "minecraft:diamond_ore",
                            "minecraft:deepslate_diamond_ore",
                            "minecraft:ancient_debris"
                    )))
                    .setTooltip(Component.literal("z.B. minecraft:diamond_ore oder minecraft:chest"))
                    .setSaveConsumer(newList -> config.targetBlocks = new ArrayList<>(newList))
                    .build());

            builder.setSavingRunnable(config::save);
            return builder.build();
        };
    }
}
