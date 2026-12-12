package com.anotherstar.lolipickaxe;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.renderer.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.*;
import static com.anotherstar.lolipickaxe.LoliPickaxe.*;

public final class ClientExtras {
    // Local UI only. No server packet, reason text or timer selects a response.
    @SubscribeEvent
    public static void disconnected(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof DisconnectedScreen screen)) return;
        var mc = Minecraft.getInstance();
        var quit = Component.translatable("menu.quit");
        event.addListener(Button.builder(quit, ignored -> mc.setScreen(new ConfirmScreen(confirmed -> {
            if (confirmed) mc.stop();
            else mc.setScreen(screen);
        }, quit, text("quit_confirm")))).bounds(screen.width - 106, 6, 100, 20).build());
    }

    @SubscribeEvent
    public static void disguise(RenderPlayerEvent.Pre event) {
        var tool = event.getEntity().getMainHandItem();
        if (tool.is(FULL.get()) && Pickaxe.enabled(tool, "invisible")) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void outlines(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui) return;
        var tool = mc.player.getMainHandItem();
        if (!tool.is(FULL.get())) return;
        var camera = event.getCamera().getPosition();
        var offset = camera.scale(-1);
        var batch = mc.renderBuffers().bufferSource();
        var lines = batch.getBuffer(RenderType.lines());
        if (Pickaxe.enabled(tool, "liquids")) {
            var hit = mc.player.pick(mc.player.blockInteractionRange(), 1, true);
            if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) {
                var pos = block.getBlockPos();
                var fluid = mc.level.getFluidState(pos);
                if (!fluid.isEmpty()) {
                    var box = new AABB(pos.getX(), pos.getY(), pos.getZ(),
                        pos.getX()+1, pos.getY()+fluid.getHeight(mc.level, pos), pos.getZ()+1);
                    LevelRenderer.renderLineBox(event.getPoseStack(), lines, box.move(offset), .2F, .85F, 1, .95F);
                }
            }
        }
        if (Pickaxe.enabled(tool, "show_invisible")) {
            var area = mc.player.getBoundingBox().inflate(32);
            for (var mob : mc.level.getEntitiesOfClass(LivingEntity.class, area, LivingEntity::isInvisible)) {
                if (mob == mc.player || mob.isSpectator() || !event.getFrustum().isVisible(mob.getBoundingBox())) continue;
                LevelRenderer.renderLineBox(event.getPoseStack(), lines, mob.getBoundingBox().move(offset), 1, .55F, .72F, .85F);
            }
        }
        batch.endBatch(RenderType.lines());
    }
}
