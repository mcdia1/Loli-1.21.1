package com.anotherstar.lolipickaxe;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.*;
import java.net.URI;
import java.nio.ByteBuffer;
import java.util.concurrent.CompletableFuture;
import javax.net.ssl.HttpsURLConnection;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import static com.anotherstar.lolipickaxe.LoliPickaxe.*;

/** A locally confirmed, bounded PNG preview. Cards in frames never initiate downloads. */
final class OnlineCardScreen extends Screen {
    private static final int MAX_BYTES = 8 * 1024 * 1024;
    private static final ResourceLocation TEXTURE = id("dynamic/online_card");
    private static String loadedUrl;
    private static float ratio;
    private final String url;
    private boolean failed;
    private boolean requested;

    OnlineCardScreen(String url) {
        super(text("preview"));
        this.url = url;
    }

    static boolean loaded(String url) { return url.equals(loadedUrl); }
    static float aspect() { return ratio; }
    static ResourceLocation texture() { return TEXTURE; }

    static void clear() {
        if (loadedUrl != null) Minecraft.getInstance().getTextureManager().release(TEXTURE);
        loadedUrl = null;
    }

    @Override protected void init() {
        if (requested || loaded(url)) return;
        requested = true;
        CompletableFuture.supplyAsync(() -> download(url), net.minecraft.Util.ioPool())
            .whenCompleteAsync((image, error) -> {
                if (error != null || image == null) { failed = true; return; }
                if (minecraft.screen != this) { image.close(); return; }
                clear();
                ratio = (float)image.getWidth() / image.getHeight();
                minecraft.getTextureManager().register(TEXTURE, new DynamicTexture(image));
                loadedUrl = url;
            }, minecraft);
    }

    private static NativeImage download(String url) {
        if (!Actions.validLink(url)) return null;
        try {
            var connection = (HttpsURLConnection)URI.create(url).toURL().openConnection();
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(8000);
            connection.setUseCaches(false);
            try {
                if (connection.getResponseCode() != 200 || connection.getContentLengthLong() > MAX_BYTES) return null;
                try (var input = connection.getInputStream()) {
                    byte[] bytes = input.readNBytes(MAX_BYTES + 1);
                    if (bytes.length < 33 || bytes.length > MAX_BYTES) return null;
                    var header = ByteBuffer.wrap(bytes);
                    if (header.getLong() != 0x89504e470d0a1a0aL || header.getInt() != 13
                        || header.getInt() != 0x49484452 || !PortRules.validImage(header.getInt(), header.getInt())) return null;
                    return NativeImage.read(bytes);
                }
            } finally { connection.disconnect(); }
        } catch (IOException | IllegalArgumentException e) { return null; }
    }

    @Override public void render(GuiGraphics g, int x, int y, float partial) {
        super.render(g, x, y, partial);
        if (!loaded(url)) {
            g.drawCenteredString(font, text(failed ? "preview_error" : "loading"), width/2, height/2, 0xffffff);
            return;
        }
        int h = Math.max(1, (int)Math.min(height-36, (width-24) / ratio));
        int w = Math.max(1, (int)(h * ratio));
        g.blit(TEXTURE, (width-w)/2, (height-h)/2, 0, 0, w, h, w, h);
    }
}
