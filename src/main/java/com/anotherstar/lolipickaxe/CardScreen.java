package com.anotherstar.lolipickaxe;

import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RenderItemInFrameEvent;
import static com.anotherstar.lolipickaxe.LoliPickaxe.*;
import static org.lwjgl.glfw.GLFW.*;

final class CardScreen extends Screen {
    private static final float[] ASPECT = {1, 1, .656F, .644F, 1157F/1637, 2890F/4092,
        1060F/1500, 1920F/1237, 1301F/2015, 1018F/1500};
    private final boolean album;
    private int index;

    CardScreen(ItemStack stack) {
        super(stack.getHoverName());
        album = stack.is(ALBUM.get());
        index = album ? 2 : Math.clamp(Pickaxe.data(stack).getInt("picture"), 0, 9);
    }
    private static ResourceLocation art(int index) { return id("lolicards/" + index + ".png"); }

    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (album && (key == GLFW_KEY_LEFT || key == GLFW_KEY_RIGHT)) {
            index = 2 + Math.floorMod(index - 2 + (key == GLFW_KEY_LEFT ? -1 : 1), 8);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }
    @Override public void render(GuiGraphics g, int x, int y, float partial) {
        super.render(g, x, y, partial);
        float ratio = ASPECT[index];
        int h = (int)Math.min(height-36, (width-24) / ratio);
        int w = (int)(h * ratio);
        g.blit(art(index), (width-w)/2, (height-h)/2, 0, 0, w, h, w, h);
        if (album) g.drawCenteredString(font, "←  " + (index-1) + " / 8  →", width/2, height-14, 0xFFFFFF);
    }

    static void frame(RenderItemInFrameEvent e) {
        var stack = e.getItemStack();
        boolean online = stack.is(ONLINE.get()) && OnlineCardScreen.loaded(Pickaxe.data(stack).getString("url"));
        if (!online && !stack.is(CARD.get()) && !stack.is(ALBUM.get())) return;
        e.setCanceled(true);
        int index = stack.is(ALBUM.get()) ? 2 + (e.getItemFrameEntity().tickCount / Settings.ALBUM_TICKS.get()) % 8 :
            Math.clamp(Pickaxe.data(stack).getInt("picture"), 0, 9);
        float aspect = online ? OnlineCardScreen.aspect() : ASPECT[index];
        var location = online ? OnlineCardScreen.texture() : art(index);
        float scale = .46F * Settings.FRAME_SCALE.get()/100F;
        float x = scale * Math.min(1, aspect), y = scale * Math.min(1, 1/aspect);
        var buffer = e.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(location));
        var pose = e.getPoseStack().last();
        vertex(buffer, pose, -x, -y, 0, 1, e.getPackedLight());
        vertex(buffer, pose, x, -y, 1, 1, e.getPackedLight());
        vertex(buffer, pose, x, y, 1, 0, e.getPackedLight());
        vertex(buffer, pose, -x, y, 0, 0, e.getPackedLight());
    }
    private static void vertex(VertexConsumer out, PoseStack.Pose pose, float x, float y, float u, float v, int light) {
        out.addVertex(pose, x, y, .01F).setColor(-1).setUv(u,v).setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light).setNormal(pose, 0, 0, 1);
    }
}
