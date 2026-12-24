package com.chunkscanner;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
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
            0x00FFD9, // Cyan
            0xFF8800, // Orange
            0x22FF44, // Grün
            0xFFDD00, // Gelb
            0xFF3344, // Rot
            0x4488FF, // Blau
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
                .thenComparing(BlockSelectScreen::getId));
        filteredBlocks = new ArrayList<>(allBlocks);
    }

    private static String getId(Block block) {
        Identifier id = BuiltInRegistries.BLOCK.getKey(block);
        return id.toString();
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;

        // Chunk-Radius (0 bis 20)
        addRenderableWidget(Button.builder(
                        Component.literal("Radius: " + config.chunkRadius),
                        btn -> {
                            config.chunkRadius = (config.chunkRadius + 1) % 201;
                            btn.setMessage(Component.literal("Radius: " + config.chunkRadius));
                        })
                .bounds(centerX - 155, 22, 85, 20)
                .build());

        // Schalter für Fäden / Tracer-Linien
        addRenderableWidget(Button.builder(
                        Component.literal("Linien: " + (config.tracers ? "AN" : "AUS")),
                        btn -> {
                            config.tracers = !config.tracers;
                            btn.setMessage(Component.literal("Linien: " + (config.tracers ? "AN" : "AUS")));
                        })
                .bounds(centerX - 66, 22, 85, 20)
                .build());

        // Suchleiste
        searchBox = new EditBox(this.font, centerX + 23, 22, 132, 20, Component.literal("Suchen..."));
        searchBox.setHint(Component.literal("Suchen..."));
        searchBox.setResponder(this::updateFilter);
        addRenderableWidget(searchBox);

        // Fertig-Button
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
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) {
            return true;
        }

        double mouseX = event.x();
        double mouseY = event.y();
        int centerX = this.width / 2;
        int listTop = 50;
        int rows = visibleRows();

        for (int i = 0; i < rows && (scrollOffset + i) < filteredBlocks.size(); i++) {
            int rowY = listTop + i * ROW_HEIGHT;
            if (mouseY >= rowY && mouseY <= rowY + ROW_HEIGHT - 2) {
                Block block = filteredBlocks.get(scrollOffset + i);
                String id = getId(block);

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
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        int centerX = this.width / 2;
        graphics.centeredText(this.font, this.title, centerX, 8, 0xFFFFFFFF);

        int listTop = 50;
        int rows = visibleRows();

        for (int i = 0; i < rows && (scrollOffset + i) < filteredBlocks.size(); i++) {
            Block block = filteredBlocks.get(scrollOffset + i);
            String id = getId(block);
            boolean enabled = config.blockColors.containsKey(id);
            int rowY = listTop + i * ROW_HEIGHT;

            int bgColor = enabled ? 0x661E3A2F : 0x55222222;
            graphics.fill(centerX - 155, rowY, centerX + 155, rowY + ROW_HEIGHT - 2, bgColor);

            ItemStack stack = new ItemStack(block.asItem());
            if (!stack.isEmpty() && stack.getItem() != Items.AIR) {
                graphics.item(stack, centerX - 150, rowY + 3);
            }

            graphics.text(this.font, block.getName(), centerX - 128, rowY + 3, 0xFFFFFFFF);
            graphics.text(this.font, id, centerX - 128, rowY + 13, 0xFFAAAAAA);

            if (enabled) {
                int color = 0xFF000000 | config.blockColors.get(id);
                graphics.fill(centerX + 77, rowY + 4, centerX + 98, rowY + 18, color);
                graphics.text(this.font, "AN", centerX + 115, rowY + 7, 0xFF55FF55);
            } else {
                graphics.text(this.font, "AUS", centerX + 112, rowY + 7, 0xFFFF5555);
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
