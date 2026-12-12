package com.anotherstar.lolipickaxe;

import java.util.*;
import net.minecraft.client.*;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.*;
import net.neoforged.neoforge.network.PacketDistributor;
import static com.anotherstar.lolipickaxe.LoliPickaxe.*;
import static org.lwjgl.glfw.GLFW.*;

@Mod(value = ID, dist = Dist.CLIENT)
public final class Client {
    private static final Map<String, KeyMapping> KEYS = new LinkedHashMap<>();
    public Client(IEventBus bus) {
        bus.addListener((RegisterKeyMappingsEvent e) -> {
            bind("settings", GLFW_KEY_N);
            bind("enchant", GLFW_KEY_M);
            bind("potion", GLFW_KEY_P);
            bind("teleport", GLFW_KEY_K);
            bind("storage", GLFW_KEY_B);
            bind("filter", GLFW_KEY_U);
            KEYS.values().forEach(e::register);
        });
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerEntityRenderer(LOLI.get(), LoliModel.Renderer::new));
        bus.addListener((RegisterMenuScreensEvent e) -> e.register(STORAGE.get(), StorageScreen::new));
        NeoForge.EVENT_BUS.register(Client.class);
        NeoForge.EVENT_BUS.register(ClientExtras.class);
        NeoForge.EVENT_BUS.addListener(CardScreen::frame);
    }

    private static void bind(String name, int code) {
        KEYS.put(name, new KeyMapping("key.lolipickaxe." + name, code, "key.categories.lolipickaxe"));
    }

    static void send(String action, String value, int number, BlockPos pos) {
        PacketDistributor.sendToServer(new Actions(action, value, number, pos));
    }
    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        OnlineCardScreen.clear();
    }

    @SubscribeEvent
    public static void keys(ClientTickEvent.Post e) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) return;
        var held = mc.player.getMainHandItem();
        KEYS.forEach((action, key) -> {
            while (key.consumeClick()) {
                if (!(held.getItem() instanceof Pickaxe pick)) continue;
                if (action.equals("storage") || action.equals("filter")) send(action, "", 0, BlockPos.ZERO);
                else if (pick.full || action.equals("settings")) mc.setScreen(new ToolScreen(action, BlockPos.ZERO));
            }
        });
    }
    @SubscribeEvent
    public static void attack(LeftClickEmpty e) {
        if (e.getItemStack().is(FULL.get())) send("attack", "", 0, BlockPos.ZERO);
    }
    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void workbench(RightClickBlock e) {
        if (e.getLevel().isClientSide && e.getLevel().getBlockState(e.getPos()).is(BENCH.get()) && !e.getEntity().isShiftKeyDown())
            Minecraft.getInstance().setScreen(new ToolScreen("bench", e.getPos()));
    }
    @SubscribeEvent
    public static void clear(EntityInteract e) {
        if (e.getLevel().isClientSide && e.getItemStack().is(CLEAN.get()) && e.getTarget() instanceof net.minecraft.world.entity.Mob mob)
            mob.discard();
    }
    @SubscribeEvent
    public static void cards(RightClickItem e) {
        if (!e.getLevel().isClientSide || e.getHand() != InteractionHand.MAIN_HAND) return;
        var stack = e.getItemStack();
        var mc = Minecraft.getInstance();
        if (stack.is(CARD.get()) || stack.is(ALBUM.get())) mc.setScreen(new CardScreen(stack));
        else if (stack.is(ONLINE.get())) mc.setScreen(new ToolScreen("link", BlockPos.ZERO));
    }
}
