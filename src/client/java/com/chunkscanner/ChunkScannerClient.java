package com.chunkscanner;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class ChunkScannerClient implements ClientModInitializer {
    private record HighlightedBlock(AABB box, Vec3 center, int argbColor) {}

    private static KeyMapping scanKey;
    private static volatile List<HighlightedBlock> highlightedBlocks = List.of();
    private static volatile boolean isScanning = false;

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
                if (!highlightedBlocks.isEmpty()) {
                    highlightedBlocks = List.of();
                    if (client.player != null) {
                        client.player.sendSystemMessage(Component.literal("Markierungen ausgeblendet."));
                    }
                } else if (!isScanning) {
                    scanChunksAsync(client);
                }
            }

                        List<HighlightedBlock> current = highlightedBlocks;
            if (!current.isEmpty() && client.player != null && client.level != null) {
                ScannerConfig config = ScannerConfig.get();
                var camera = client.gameRenderer.getMainCamera();
                Vec3 camPos = camera.position();
                Vec3 lookVec = new Vec3(camera.forwardVector());
                Vec3 crosshairStart = camPos.add(lookVec.scale(0.25));

                double maxDistSq = 3200.0 * 3200.0;
                int renderedBoxes = 0;
                int renderedLines = 0;

                for (HighlightedBlock hb : current) {
                    double distSq = hb.center().distanceToSqr(camPos);
                    if (distSq <= maxDistSq) {
                        Gizmos.cuboid(hb.box(), GizmoStyle.stroke(hb.argbColor(), 2.5f)).setAlwaysOnTop();

                        if (config.tracers && renderedLines < 25) {
                            Gizmos.line(crosshairStart, hb.center(), hb.argbColor(), 1.8f).setAlwaysOnTop();
                            renderedLines++;
                        }

                        if (++renderedBoxes >= 10000) {
                            break;
                        }
                    }
                }
            }

    private void scanChunksAsync(Minecraft client) {
        if (client.player == null || client.level == null) {
            return;
        }

        isScanning = true;
        ScannerConfig config = ScannerConfig.get();
        Map<String, Integer> targetsCopy = new HashMap<>(config.blockColors);
        int radius = config.chunkRadius;

        Map<Block, String> targetBlockMap = new HashMap<>();
        for (String idStr : targetsCopy.keySet()) {
            Identifier id = Identifier.tryParse(idStr);
            if (id != null && BuiltInRegistries.BLOCK.containsKey(id)) {
                targetBlockMap.put(BuiltInRegistries.BLOCK.getValue(id), idStr);
            }
        }

        if (targetBlockMap.isEmpty()) {
            isScanning = false;
            client.player.sendSystemMessage(Component.literal("Keine gültigen Blöcke ausgewählt!"));
            return;
        }

        Level level = client.level;
        Vec3 playerPos = client.player.position();
        ChunkPos centerChunk = level.getChunkAt(client.player.blockPosition()).getPos();
        int minY = level.getMinY();
        Path tempFile = client.gameDirectory.toPath().resolve("chunkscanner_temp.txt");

        client.player.sendSystemMessage(Component.literal("Scanne " + radius + " Chunks Radius..."));

        List<LevelChunk> chunksToScan = new ArrayList<>();
        for (int cx = centerChunk.x() - radius; cx <= centerChunk.x() + radius; cx++) {
            for (int cz = centerChunk.z() - radius; cz <= centerChunk.z() + radius; cz++) {
                if (level.hasChunk(cx, cz)) {
                    chunksToScan.add(level.getChunk(cx, cz));
                }
            }
        }

        CompletableFuture.runAsync(() -> {
            List<String> lines = new ArrayList<>();

            for (LevelChunk chunk : chunksToScan) {
                int startX = chunk.getPos().getMinBlockX();
                int startZ = chunk.getPos().getMinBlockZ();
                LevelChunkSection[] sections = chunk.getSections();

                for (int secIdx = 0; secIdx < sections.length; secIdx++) {
                    LevelChunkSection section = sections[secIdx];
                    if (section == null || section.hasOnlyAir()) {
                        continue;
                    }

                    int secBaseY = minY + (secIdx * 16);
                    for (int ly = 0; ly < 16; ly++) {
                        int worldY = secBaseY + ly;
                        for (int lz = 0; lz < 16; lz++) {
                            int worldZ = startZ + lz;
                            for (int lx = 0; lx < 16; lx++) {
                                BlockState state = section.getBlockState(lx, ly, lz);
                                String matchedId = targetBlockMap.get(state.getBlock());
                                if (matchedId != null) {
                                    int worldX = startX + lx;
                                    lines.add(matchedId + ";" + worldX + ";" + worldY + ";" + worldZ);
                                }
                            }
                        }
                    }
                }
            }

            List<HighlightedBlock> parsed = new ArrayList<>();
            try {
                Files.write(tempFile, lines, StandardCharsets.UTF_8);
                List<String> readBack = Files.readAllLines(tempFile, StandardCharsets.UTF_8);
                for (String line : readBack) {
                    String[] parts = line.split(";");
                    if (parts.length == 4 && targetsCopy.containsKey(parts[0])) {
                        int x = Integer.parseInt(parts[1]);
                        int y = Integer.parseInt(parts[2]);
                        int z = Integer.parseInt(parts[3]);
                        int argb = 0xFF000000 | targetsCopy.get(parts[0]);
                        parsed.add(new HighlightedBlock(
                                new AABB(x, y, z, x + 1, y + 1, z + 1),
                                new Vec3(x + 0.5, y + 0.5, z + 0.5),
                                argb
                        ));
                    }
                }
            } catch (Exception ignored) {
            } finally {
                try {
                    Files.deleteIfExists(tempFile);
                } catch (Exception ignored) {
                }
            }

            // Sortiert nach Entfernung, damit die Fäden immer zu den nächsten Blöcken führen
            parsed.sort(Comparator.comparingDouble(hb -> hb.center().distanceToSqr(playerPos)));

            highlightedBlocks = parsed;
            isScanning = false;

            client.execute(() -> {
                if (client.player != null) {
                    client.player.sendSystemMessage(Component.literal(
                            "Scan fertig: " + parsed.size() + " Treffer gefunden (Temp-Datei gelöscht)."
                    ));
                }
            });
        });
    }
}
