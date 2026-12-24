package com.chunkscanner;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import org.lwjgl.glfw.GLFW;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ChunkScannerClient implements ClientModInitializer {
    private static KeyMapping scanKey;
    private static final List<BlockPos> highlightedPositions = new ArrayList<>();

    @Override
    public void onInitializeClient() {
        ScannerConfig.load();

        scanKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.chunkscanner.scan",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_X,
                KeyMapping.Category.MISC
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (scanKey.consumeClick()) {
                if (!highlightedPositions.isEmpty()) {
                    highlightedPositions.clear();
                    if (client.player != null) {
                        client.player.sendSystemMessage(Component.literal("Markierungen ausgeblendet."));
                    }
                } else {
                    scanChunks(client);
                }
            }

            if (!highlightedPositions.isEmpty() && client.level != null) {
                for (BlockPos pos : highlightedPositions) {
                    Gizmos.cuboid(new AABB(pos), GizmoStyle.stroke(0xFF00FFD9, 2.5f)).setAlwaysOnTop();
                }
            }
        });
    }

    private void scanChunks(Minecraft client) {
        if (client.player == null || client.level == null) {
            return;
        }

        ScannerConfig config = ScannerConfig.get();
        Set<String> targets = new HashSet<>(config.targetBlocks);
        int radius = config.chunkRadius;

        ChunkPos centerChunk = client.level.getChunkAt(client.player.blockPosition()).getPos();
        int minY = client.level.getMinY();
        int maxY = client.level.getMaxY();

        List<String> lines = new ArrayList<>();
        for (int cx = centerChunk.x() - radius; cx <= centerChunk.x() + radius; cx++) {
            for (int cz = centerChunk.z() - radius; cz <= centerChunk.z() + radius; cz++) {
                if (!client.level.hasChunk(cx, cz)) {
                    continue;
                }
                LevelChunk chunk = client.level.getChunk(cx, cz);
                int startX = chunk.getPos().getMinBlockX();
                int startZ = chunk.getPos().getMinBlockZ();

                for (int x = startX; x < startX + 16; x++) {
                    for (int z = startZ; z < startZ + 16; z++) {
                        for (int y = minY; y < maxY; y++) {
                            BlockPos pos = new BlockPos(x, y, z);
                            BlockState state = chunk.getBlockState(pos);
                            Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
                            if (targets.contains(id.toString())) {
                                lines.add(id + ";" + x + ";" + y + ";" + z);
                            }
                        }
                    }
                }
            }
        }

        Path tempFile = client.gameDirectory.toPath().resolve("chunkscanner_temp.txt");
        List<BlockPos> parsed = new ArrayList<>();
        try {
            Files.write(tempFile, lines, StandardCharsets.UTF_8);
            List<String> readBack = Files.readAllLines(tempFile, StandardCharsets.UTF_8);
            for (String line : readBack) {
                String[] parts = line.split(";");
                if (parts.length == 4 && targets.contains(parts[0])) {
                    parsed.add(new BlockPos(
                            Integer.parseInt(parts[1]),
                            Integer.parseInt(parts[2]),
                            Integer.parseInt(parts[3])
                    ));
                }
            }
        } catch (Exception e) {
            client.player.sendSystemMessage(Component.literal("ChunkScanner Fehler: " + e.getMessage()));
        } finally {
            try {
                Files.deleteIfExists(tempFile);
            } catch (Exception ignored) {
            }
        }

        highlightedPositions.clear();
        highlightedPositions.addAll(parsed);
        client.player.sendSystemMessage(
                Component.literal("Scan fertig (Radius " + radius + "): " + highlightedPositions.size() + " Treffer (Temp-Datei gelöscht).")
        );
    }
}
