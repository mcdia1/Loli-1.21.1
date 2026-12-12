package com.anotherstar.lolipickaxe;

import java.net.URI;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import static com.anotherstar.lolipickaxe.LoliPickaxe.*;

record Actions(String action, String value, int number, BlockPos pos) implements CustomPacketPayload {
    static final Type<Actions> TYPE = new Type<>(id("action"));
    static final StreamCodec<FriendlyByteBuf, Actions> CODEC = StreamCodec.composite(
        ByteBufCodecs.stringUtf8(32), Actions::action, ByteBufCodecs.stringUtf8(512), Actions::value,
        ByteBufCodecs.VAR_INT, Actions::number, BlockPos.STREAM_CODEC, Actions::pos, Actions::new);
    static final List<String> OPTIONS = List.of("auto", "force", "thorns", "passive", "aura", "facing", "reach", "battery",
        "area", "entities", "remove", "pvp", "invisible", "show_invisible", "liquids");

    @Override public Type<Actions> type() { return TYPE; }

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("2").playToServer(TYPE, CODEC, (message, context) -> {
            if (context.player() instanceof ServerPlayer p && p.isAlive() && !p.isSpectator()) message.handle(p);
        });
    }

    static boolean validLink(String url) {
        try {
            URI uri = URI.create(url);
            return url.length() <= 512 && "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null && uri.getUserInfo() == null;
        } catch (IllegalArgumentException e) { return false; }
    }

    private void handle(ServerPlayer player) {
        var tool = player.getMainHandItem();
        if (action.equals("bench")) {
            Interactions.bench(player, pos, value);
            return;
        }
        if (tool.is(ONLINE.get()) && action.equals("link") && validLink(value))
            Pickaxe.edit(tool, t -> t.putString("url", value));
        if (!(tool.getItem() instanceof Pickaxe pick)) return;
        if (action.equals("storage") || action.equals("filter")) {
            Storage.open(player, tool, action.equals("filter") ? -1 : 0);
            return;
        }
        if (action.equals("page") && player.containerMenu instanceof Storage.View view
            && view.page >= 0 && view.stillValid(player) && view.getCarried().isEmpty()) {
            int pages = Pickaxe.pages(tool);
            if (pages > 0) Storage.open(player, tool, PortRules.nextPage(view.page, number, pages));
            return;
        }
        if (action.equals("settings") && (OPTIONS.contains(value) || Combat.ADMIN.contains(value) && player.hasPermissions(3))
            && (pick.full || value.equals("auto"))) {
            if (value.equals("reach")) Pickaxe.edit(tool, t -> t.putInt(value, Math.clamp(number, 0, Settings.MAX_REACH.get())));
            else {
                Pickaxe.edit(tool, t -> t.putBoolean(value, number == 1));
            }
            return;
        }
        if (!pick.full) return;
        switch (action) {
            case "attack" -> {
                if (Pickaxe.enabled(tool, "facing") && !player.getCooldowns().isOnCooldown(tool.getItem())) {
                    Gameplay.attack(player, Settings.FACING.get(), true);
                    player.getCooldowns().addCooldown(tool.getItem(), 4);
                }
            }
            case "teleport" -> teleport(player, tool);
            case "enchant", "potion" -> {
                var key = ResourceLocation.tryParse(value);
                int max = action.equals("enchant") ? Settings.ENCHANT_LIMIT.get() : Settings.EFFECT_LIMIT.get();
                if (key == null || number < 0 || number > max) return;
                if (action.equals("enchant")) {
                    player.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolder(key)
                        .ifPresent(holder -> EnchantmentHelper.updateEnchantments(tool, mutable -> mutable.set(holder, number)));
                } else if (BuiltInRegistries.MOB_EFFECT.containsKey(key)) {
                    Pickaxe.edit(tool, tag -> {
                        var effects = tag.getCompound("effects");
                        if (number == 0) effects.remove(key.toString());
                        else effects.putInt(key.toString(), number);
                        tag.put("effects", effects);
                    });
                }
            }
        }
    }

    private void teleport(ServerPlayer player, ItemStack tool) {
        var location = ResourceLocation.tryParse(value);
        if (location == null || player.getCooldowns().isOnCooldown(tool.getItem())) return;
        var target = player.server.getLevel(ResourceKey.create(Registries.DIMENSION, location));
        var dest = number == 1 ? player.blockPosition().offset(pos) : pos;
        int limit = Settings.DISTANCE.get();
        boolean blocked = Arrays.stream(Settings.BLOCKED.get().split(",")).map(String::strip)
            .anyMatch(name -> name.equals(location.toString()));
        if (blocked || target == null || target != player.level() && !Settings.CROSS.get() || limit == 0
            || !dest.closerThan(player.blockPosition(), limit + .01) || !target.isInWorldBounds(dest)
            || !target.getWorldBorder().isWithinBounds(dest)) {
            player.displayClientMessage(text("deny"), true);
            return;
        }
        Vec3 point = Vec3.atBottomCenterOf(dest);
        if (!target.noCollision(player.getBoundingBox().move(point.subtract(player.position())))) {
            player.displayClientMessage(text("deny"), true);
            return;
        }
        player.getCooldowns().addCooldown(tool.getItem(), 20);
        player.teleportTo(target, point.x, point.y, point.z, player.getYRot(), player.getXRot());
        player.fallDistance = 0;
    }
}
