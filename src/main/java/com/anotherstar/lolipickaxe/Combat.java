package com.anotherstar.lolipickaxe;

import java.util.*;
import com.mojang.logging.LogUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.*;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.common.util.FakePlayer;
import static com.anotherstar.lolipickaxe.LoliPickaxe.*;

public final class Combat {
    static final List<String> ADMIN = List.of("kick", "disarm", "clear", "reincarnate", "spectate");
    private static final String SPECTATE = ID + "_spectate";
    private static final String RESET = ID + "_reset";

    private static boolean permitted(ServerPlayer source, ServerPlayer target) {
        return PortRules.mayModerate(source.hasPermissions(3), source.server.isPublished(),
            source == target, source.server.isSingleplayerOwner(target.getGameProfile()),
            target instanceof FakePlayer || target.hasPermissions(3));
    }

    static boolean disconnect(ServerPlayer source, ServerPlayer target) {
        if (!permitted(source, target)) return false;
        String reason = Settings.KICK_MESSAGE.get();
        Component message = reason.isBlank() ? text("kick_reason", source.getDisplayName()) : Component.literal(reason);
        LogUtils.getLogger().info("[LoliPickaxe] {} disconnected {}", source.getScoreboardName(), target.getScoreboardName());
        target.connection.disconnect(message);
        return true;
    }

    static boolean attackPlayer(ServerPlayer source, ServerPlayer target, boolean direct) {
        if (source == target || target instanceof FakePlayer || target.isCreative() || target.isSpectator()
                || !target.isAlive() || !target.canHarmPlayer(source) || source.isAlliedTo(target)
                || Gameplay.carried(target).is(FULL.get())) return false;
        ItemStack stack = source.getMainHandItem();
        if (!stack.is(FULL.get())) return false;
        if (direct && Pickaxe.enabled(stack, "kick") && permitted(source, target)) {
            // An operator may disconnect without inflicting damage or changing the inventory.
            return disconnect(source, target);
        }
        if (!Pickaxe.enabled(stack, "pvp")) return false;
        return target.hurt(source.damageSources().playerAttack(source), Float.MAX_VALUE);
    }

    // Use the server's death event so normal PvP protections and totems still apply.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void death(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer target)
                || !(event.getSource().getDirectEntity() instanceof ServerPlayer source)
                || !permitted(source, target) || !target.canHarmPlayer(source) || source.isAlliedTo(target)) return;
        var tool = source.getMainHandItem();
        if (!tool.is(FULL.get()) || !Pickaxe.enabled(tool, "pvp")) return;
        boolean clear = Pickaxe.enabled(tool, "clear");
        boolean drop = Pickaxe.enabled(tool, "disarm");
        boolean reset = Pickaxe.enabled(tool, "reincarnate");
        boolean spectate = Pickaxe.enabled(tool, "spectate");
        if (!clear && !drop && !reset && !spectate) return;
        LogUtils.getLogger().info("[LoliPickaxe] {} defeated {} (clear={}, drop={}, reset={}, spectate={})",
            source.getScoreboardName(), target.getScoreboardName(), clear, drop, reset, spectate);
        if (clear) {
            target.getInventory().clearContent();
            target.getEnderChestInventory().clearContent();
        } else if (drop) target.getInventory().dropAll();
        if (reset || spectate) {
            var persistent = target.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
            persistent.putBoolean(RESET, reset);
            persistent.putBoolean(SPECTATE, spectate);
            target.getPersistentData().put(Player.PERSISTED_NBT_TAG, persistent);
            if (reset) target.setRespawnPosition(Level.OVERWORLD, null, 0, false, false);
        }
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer target)) return;
        var persistent = target.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (persistent.getBoolean(RESET)) {
            persistent.remove(RESET);
            target.setExperienceLevels(0);
            target.setExperiencePoints(0);
            target.totalExperience = 0;
        }
        if (persistent.getBoolean(SPECTATE)) {
            persistent.remove(SPECTATE);
            target.setGameMode(GameType.SPECTATOR);
        }
    }
}
