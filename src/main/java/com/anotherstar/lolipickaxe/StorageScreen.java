package com.anotherstar.lolipickaxe;

import java.util.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import static org.lwjgl.glfw.GLFW.*;

final class StorageScreen extends AbstractContainerScreen<Storage.View> {
    StorageScreen(Storage.View menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 240;
        imageHeight = 256;
    }

    @Override protected void init() {
        super.init();
        for (int dir : new int[]{-1, 1}) {
            addRenderableWidget(Button.builder(Component.literal(dir < 0 ? "‹" : "›"), b -> turn(dir))
                .bounds(leftPos+193+dir*20, topPos+22, 20, 20).build()).visible = menu.page >= 0;
        }
    }
    private void turn(int dir) {
        if (menu.page >= 0 && menu.getCarried().isEmpty()) Client.send("page", "", dir, BlockPos.ZERO);
    }
    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW_KEY_PAGE_UP || key == GLFW_KEY_PAGE_DOWN) {
            turn(key == GLFW_KEY_PAGE_UP ? -1 : 1);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }
    @Override public void render(GuiGraphics g, int x, int y, float partial) {
        super.render(g, x, y, partial);
        renderTooltip(g, x, y);
    }
    @Override protected void renderLabels(GuiGraphics g, int x, int y) {
        g.drawString(font, font.plainSubstrByWidth(title.getString(), 60), 173, 8, 0x404040, false);
        if (menu.page >= 0) g.drawCenteredString(font, Integer.toString(menu.page+1), 203, 28, 0xffffff);
        for (int i = 0; i < Storage.SIZE; i++) if (menu.extra(i) > 0)
            g.drawString(font, "+", menu.getSlot(i).x, menu.getSlot(i).y, 0x80ffff);
    }
    @Override protected List<Component> getTooltipFromContainerItem(ItemStack stack) {
        var lines = new ArrayList<>(super.getTooltipFromContainerItem(stack));
        if (hoveredSlot != null && hoveredSlot.index < Storage.SIZE && menu.extra(hoveredSlot.index) > 0)
            lines.add(Component.literal("Σ " + (stack.getCount() + menu.extra(hoveredSlot.index))));
        return lines;
    }
    @Override protected void renderBg(GuiGraphics g, float partial, int x, int y) {
        g.blit(LoliPickaxe.id("textures/gui/container/loli_pickaxe_container.png"), leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }
}
