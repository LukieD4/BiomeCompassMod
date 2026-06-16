package com.lukiedoggo.biomecompass.client;

import com.lukiedoggo.biomecompass.data.BiomeCompassData;
import com.lukiedoggo.biomecompass.menu.BiomeCompassMenu;
import com.lukiedoggo.biomecompass.network.ModNetworking;
import com.lukiedoggo.biomecompass.network.SelectBiomePacket;
import com.lukiedoggo.biomecompass.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class BiomeCompassScreen extends AbstractContainerScreen<BiomeCompassMenu> {

    private static final int GUI_WIDTH   = 400;
    private static final int GUI_HEIGHT  = 220;
    private static final int PADDING     = 8;
    private static final int DIVIDER_X   = 260;
    private static final int ITEM_HEIGHT = 12;

    // List state — all in absolute screen coords
    private final List<ResourceLocation> biomes = new ArrayList<>();
    private ResourceLocation selectedBiome;
    private int minRange;
    private int maxRange;
    private int scrollOffset = 0; // index of first visible entry

    // Computed in init()
    private int listX, listY, listW, listH;
    private int visibleRows;

    public BiomeCompassScreen(BiomeCompassMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth  = GUI_WIDTH;
        this.imageHeight = GUI_HEIGHT;
    }

    // -------------------------------------------------------------------------
    // Lifecycle
    // -------------------------------------------------------------------------

    @Override
    protected void init() {
        super.init();

        // All list bounds in absolute screen coords
        listX = this.leftPos + PADDING + 1;
        listY = this.topPos  + PADDING + 13;
        listW = DIVIDER_X - PADDING * 2 - 3;
        listH = GUI_HEIGHT - PADDING * 2 - 15;
        visibleRows = listH / ITEM_HEIGHT;

        // Populate biome list once
        if (biomes.isEmpty() && this.minecraft.level != null) {
            this.minecraft.level.registryAccess()
                    .registryOrThrow(Registries.BIOME)
                    .keySet()
                    .stream()
                    .sorted(Comparator.comparing(ResourceLocation::toString))
                    .forEach(biomes::add);
        }

        loadStackState();

        // Scroll to selected biome
        if (this.selectedBiome != null) {
            int idx = biomes.indexOf(this.selectedBiome);
            if (idx >= 0) {
                scrollOffset = Math.max(0, idx - visibleRows / 2);
            }
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        loadStackState();
        super.render(g, mx, my, pt);
        renderBiomeList(g, mx, my);
        renderScrollBar(g);
    }

    // -------------------------------------------------------------------------
    // Background
    // -------------------------------------------------------------------------

    @Override
    public void renderBackground(GuiGraphics g) {
        g.fill(0, 0, this.width, this.height, 0xC0101010);
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = this.leftPos;
        int y = this.topPos;

        // Outer panel
        g.fill(x, y, x + GUI_WIDTH, y + GUI_HEIGHT, 0xFF1A1A1A);
        // Bevel
        g.fill(x,               y,               x + GUI_WIDTH - 1, y + 1,               0xFF444444);
        g.fill(x,               y,               x + 1,             y + GUI_HEIGHT - 1,  0xFF444444);
        g.fill(x + 1,           y + GUI_HEIGHT - 1, x + GUI_WIDTH,  y + GUI_HEIGHT,      0xFF0A0A0A);
        g.fill(x + GUI_WIDTH - 1, y + 1,         x + GUI_WIDTH,     y + GUI_HEIGHT,      0xFF0A0A0A);

        // Left pane
        g.fill(x + PADDING,        y + PADDING,
                x + DIVIDER_X - 2, y + GUI_HEIGHT - PADDING,
                0xFF232323);

        // Divider
        g.fill(x + DIVIDER_X - 1, y + PADDING,
                x + DIVIDER_X,     y + GUI_HEIGHT - PADDING,
                0xFF444444);

        // Right pane
        g.fill(x + DIVIDER_X + 2, y + PADDING,
                x + GUI_WIDTH - PADDING, y + GUI_HEIGHT - PADDING,
                0xFF232323);

        // Header separator on left pane
        g.fill(x + PADDING, y + 20,
                x + DIVIDER_X - 2, y + 21,
                0xFF444444);
    }

    // -------------------------------------------------------------------------
    // Labels (relative to leftPos, topPos)
    // -------------------------------------------------------------------------

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(this.font, "Biome List", PADDING + 2, PADDING + 2, 0xFFFFAA00, false);

        int rx = DIVIDER_X + PADDING;
        int ry = PADDING + 2;

        g.drawString(this.font, "Selected:", rx, ry, 0xFFAAAAAA, false);
        ry += 10;

        Component biomeLine = this.selectedBiome == null
                ? Component.literal("None").withStyle(net.minecraft.ChatFormatting.RED)
                : biomeName(this.selectedBiome);
        g.drawString(this.font, biomeLine, rx, ry, 0xFFFFFFFF, false);
        ry += 18;

        ry += 4;
        g.fill(rx, ry, GUI_WIDTH - PADDING, ry + 1, 0xFF444444);
        ry += 6;

        g.drawString(this.font, "Search Range:", rx, ry, 0xFFAAAAAA, false);
        ry += 10;
        g.drawString(this.font, this.minRange + " - " + this.maxRange + " blocks",
                rx, ry, 0xFFFFFF55, false);
        ry += 18;

        ry += 4;
        g.fill(rx, ry, GUI_WIDTH - PADDING, ry + 1, 0xFF444444);
        ry += 6;

        g.drawString(this.font, "Controls:", rx, ry, 0xFFAAAAAA, false);
        ry += 10;
        g.drawString(this.font, "LMB \u2014 Range -200",      rx, ry, 0xFF888888, false); ry += 9;
        g.drawString(this.font, "RMB \u2014 Range +200",      rx, ry, 0xFF888888, false); ry += 9;
        g.drawString(this.font, "Shift+LMB \u2014 Lock",      rx, ry, 0xFF888888, false); ry += 9;
        g.drawString(this.font, "Shift+RMB \u2014 This menu", rx, ry, 0xFF888888, false);
    }

    // -------------------------------------------------------------------------
    // Biome list rendering (absolute coords, called after super.render)
    // -------------------------------------------------------------------------

    private void renderBiomeList(GuiGraphics g, int mx, int my) {
        // Clip rendering to list bounds
        g.enableScissor(listX, listY, listX + listW, listY + listH);

        for (int i = 0; i < visibleRows; i++) {
            int idx = scrollOffset + i;
            if (idx >= biomes.size()) break;

            ResourceLocation id = biomes.get(idx);
            int entryY = listY + i * ITEM_HEIGHT;
            boolean selected = id.equals(selectedBiome);
            boolean hovered  = mx >= listX && mx < listX + listW
                    && my >= entryY && my < entryY + ITEM_HEIGHT;

            if (selected) {
                g.fill(listX, entryY, listX + listW, entryY + ITEM_HEIGHT, 0x44FFAA00);
            } else if (hovered) {
                g.fill(listX, entryY, listX + listW, entryY + ITEM_HEIGHT, 0x22FFFFFF);
            }

            int colour = selected ? 0xFFFFAA00 : hovered ? 0xFFDDDDDD : 0xFF999999;
            g.drawString(this.font, biomeName(id), listX + 2, entryY + 2, colour, false);
        }

        g.disableScissor();
    }

    private void renderScrollBar(GuiGraphics g) {
        if (biomes.size() <= visibleRows) return;

        int scrollBarX     = listX + listW + 1;
        int scrollBarW     = 3;
        int trackTop       = listY;
        int trackHeight    = listH;

        // Background track
        g.fill(scrollBarX, trackTop, scrollBarX + scrollBarW, trackTop + trackHeight, 0xFF111111);

        // Thumb
        float ratio      = (float) visibleRows / biomes.size();
        int thumbHeight  = Math.max(10, (int)(trackHeight * ratio));
        float scrollFrac = (float) scrollOffset / (biomes.size() - visibleRows);
        int thumbTop     = trackTop + (int)((trackHeight - thumbHeight) * scrollFrac);

        g.fill(scrollBarX, thumbTop, scrollBarX + scrollBarW, thumbTop + thumbHeight, 0xFF888888);
    }

    // -------------------------------------------------------------------------
    // Input
    // -------------------------------------------------------------------------
    private ResourceLocation pendingSelection = null; // set on click, cleared when server confirms

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && mx >= listX && mx < listX + listW
                && my >= listY && my < listY + listH) {
            int idx = scrollOffset + (int)((my - listY) / ITEM_HEIGHT);
            if (idx >= 0 && idx < biomes.size()) {
                pendingSelection = biomes.get(idx);
                selectedBiome = pendingSelection; // immediate visual update
                ModNetworking.sendToServer(new SelectBiomePacket(pendingSelection));
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (mx >= listX && mx < listX + listW
                && my >= listY && my < listY + listH) {
            scrollOffset = Math.max(0, Math.min(
                    scrollOffset - (int) delta,
                    Math.max(0, biomes.size() - visibleRows)
            ));
            return true;
        }
        return super.mouseScrolled(mx, my, delta);
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private void loadStackState() {
        ItemStack stack = getCompassStack();
        if (stack.isEmpty()) {
            this.selectedBiome = null;
            this.minRange = BiomeCompassData.DEFAULT_MIN;
            this.maxRange = BiomeCompassData.DEFAULT_MAX;
            return;
        }

        ResourceLocation serverBiome = BiomeCompassData.getSelectedBiome(stack).orElse(null);

        // If we have a pending selection, keep showing it locally until the
        // server confirms it — prevents loadStackState clobbering the click
        if (pendingSelection != null) {
            if (pendingSelection.equals(serverBiome)) {
                pendingSelection = null; // server confirmed, clear pending
            }
            this.selectedBiome = pendingSelection != null ? pendingSelection : serverBiome;
        } else {
            this.selectedBiome = serverBiome;
        }

        this.minRange = BiomeCompassData.getMinRange(stack);
        this.maxRange = BiomeCompassData.getMaxRange(stack);
    }

    private ItemStack getCompassStack() {
        if (this.minecraft == null || this.minecraft.player == null) return ItemStack.EMPTY;
        ItemStack main = this.minecraft.player.getMainHandItem();
        if (main.is(ModItems.BIOME_COMPASS.get())) return main;
        ItemStack off = this.minecraft.player.getOffhandItem();
        if (off.is(ModItems.BIOME_COMPASS.get())) return off;
        return ItemStack.EMPTY;
    }

    private static Component biomeName(ResourceLocation id) {
        String key = "biome." + id.getNamespace() + "." + id.getPath();
        Component t = Component.translatable(key);
        return t.getString().equals(key) ? Component.literal(id.toString()) : t;
    }
}