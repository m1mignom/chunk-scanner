package com.chunkscanner;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class BlockSelectScreen extends Screen {
    private static final int[] PRESET_COLORS = {
            0x00FFD9, // Cyan (Diamant)
            0xFF8800, // Orange (Netherite)
            0x22FF44, // Grün (Smaragd)
            0xFFDD00, // Gelb (Gold)
            0xFF3344, // Rot (Redstone)
            0x4488FF, // Blau (Lapis)
            0xFFFFFF  // Weiß
    };

    private final Screen parent;
    private final ScannerConfig config;
    private final List<Block> allBlocks = new ArrayList<>();
    private List<Block> filteredBlocks = new ArrayList<>();

    private EditBox searchBox;
    private int scrollOffset = 0;
    private static final int ROW_HEIGHT = 24;

    public BlockSelectScreen(Screen parent) {
        super(Component.literal("Chunk Scanner – Blöcke & Reichweite"));
        this.parent = parent;
        this.config = ScannerConfig.get();

        for (Block block : BuiltInRegistries.BLOCK) {
            if (block != Blocks.AIR && block != Blocks.CAVE_AIR && block != Blocks.VOID_AIR) {
                allBlocks.add(block);
            }
        }
        allBlocks.sort(Comparator.comparing((Block b) -> !config.blockColors.containsKey(getId(b)))
                .thenComparing(b -> getId(b)));
        filteredBlocks = new ArrayList<>(allBlocks);
    }

    private static String getId(Block block) {
        Identifier id = BuiltInRegistries.BLOCK.getKey(block);
        return id.toString();
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;

        // Chunk-Reichweite Button oben links
        addRenderableWidget(Button.builder(
                        Component.literal("Chunk-Radius: " + config.chunkRadius + " (" + ((config.chunkRadius * 2 + 1) + "x" + (config.chunkRadius * 2 + 1)) + ")"),
                        btn -> {
                            config.chunkRadius = (config.chunkRadius + 1) % 9;
                            btn.setMessage(Component.literal("Chunk-Radius: " + config.chunkRadius + " (" + ((config.chunkRadius * 2 + 1) + "x" + (config.chunkRadius * 2 + 1)) + ")"));
                        })
                .bounds(centerX - 155, 22, 150, 20)
                .build());

        // Suchleiste oben rechts
        searchBox = new EditBox(this.font, centerX + 5, 22, 150, 20, Component.literal("Block suchen..."));
        searchBox.setHint(Component.literal("Block suchen..."));
        searchBox.setResponder(this::updateFilter);
        addRenderableWidget(searchBox);

        // Fertig-Button unten
        addRenderableWidget(Button.builder(Component.literal("Speichern & Fertig"), btn -> onClose())
                .bounds(centerX - 100, this.height - 28, 200, 20)
                .build());
    }

    private void updateFilter(String query) {
        String q = query.toLowerCase(Locale.ROOT).trim();
        filteredBlocks = new ArrayList<>();
        for (Block b : allBlocks) {
            String id = getId(b).toLowerCase(Locale.ROOT);
            String name = b.getName().getString().toLowerCase(Locale.ROOT);
            if (q.isEmpty() || id.contains(q) || name.contains(q)) {
                filteredBlocks.add(b);
            }
        }
        scrollOffset = 0;
    }

    private int visibleRows() {
        return Math.max(1, (this.height - 90) / ROW_HEIGHT);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int maxScroll = Math.max(0, filteredBlocks.size() - visibleRows());
        if (scrollY < 0) {
            scrollOffset = Math.min(maxScroll, scrollOffset + 1);
        } else if (scrollY > 0) {
            scrollOffset = Math.max(0, scrollOffset - 1);
        }
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }

        int centerX = this.width / 2;
        int listTop = 50;
        int rows = visibleRows();

        for (int i = 0; i < rows && (scrollOffset + i) < filteredBlocks.size(); i++) {
            int rowY = listTop + i * ROW_HEIGHT;
            if (mouseY >= rowY && mouseY <= rowY + ROW_HEIGHT - 2) {
                Block block = filteredBlocks.get(scrollOffset + i);
                String id = getId(block);

                // Klick auf Farb-Kästchen rechts (ändert die Farbe)
                if (mouseX >= centerX + 75 && mouseX <= centerX + 100 && config.blockColors.containsKey(id)) {
                    int current = config.blockColors.get(id);
                    int next = PRESET_COLORS[0];
                    for (int c = 0; c < PRESET_COLORS.length; c++) {
                        if (PRESET_COLORS[c] == current) {
                            next = PRESET_COLORS[(c + 1) % PRESET_COLORS.length];
                            break;
                        }
                    }
                    config.blockColors.put(id, next);
                    return true;
                }

                // Klick auf Zeile / AN-AUS Button
                if (mouseX >= centerX - 155 && mouseX <= centerX + 155) {
                    if (config.blockColors.containsKey(id)) {
                        config.blockColors.remove(id);
                    } else {
                        config.blockColors.put(id, PRESET_COLORS[0]);
                    }
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int centerX = this.width / 2;
        graphics.drawCenteredString(this.font, this.title, centerX, 8, 0xFFFFFF);

        int listTop = 50;
        int rows = visibleRows();

        for (int i = 0; i < rows && (scrollOffset + i) < filteredBlocks.size(); i++) {
            Block block = filteredBlocks.get(scrollOffset + i);
            String id = getId(block);
            boolean enabled = config.blockColors.containsKey(id);
            int rowY = listTop + i * ROW_HEIGHT;

            int bgColor = enabled ? 0x661E3A2F : 0x55222222;
            graphics.fill(centerX - 155, rowY, centerX + 155, rowY + ROW_HEIGHT - 2, bgColor);

            // 3D Block-Icon links zeichnen
            ItemStack stack = new ItemStack(block.asItem());
            if (!stack.isEmpty() && stack.getItem() != Items.AIR) {
                graphics.renderItem(stack, centerX - 150, rowY + 3);
            }

            // Blockname + ID
            graphics.drawString(this.font, block.getName(), centerX - 128, rowY + 3, 0xFFFFFF);
            graphics.drawString(this.font, id, centerX - 128, rowY + 13, 0xAAAAAA);

            // Farbvorschau + AN/AUS Status rechts
            if (enabled) {
                int color = 0xFF000000 | config.blockColors.get(id);
                graphics.fill(centerX + 77, rowY + 4, centerX + 98, rowY + 18, color);
                graphics.drawString(this.font, "AN", centerX + 115, rowY + 7, 0x55FF55);
            } else {
                graphics.drawString(this.font, "AUS", centerX + 112, rowY + 7, 0xFF5555);
            }
        }
    }

    @Override
    public void onClose() {
        config.save();
        if (this.minecraft != null) {
            this.minecraft.setScreen(parent);
        }
    }
}
