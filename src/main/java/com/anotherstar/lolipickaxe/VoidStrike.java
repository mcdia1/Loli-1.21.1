package com.anotherstar.lolipickaxe;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Use the vanilla void type, keeping the attacking player for loot and kill credit. */
final class VoidStrike extends DamageSource {
    private VoidStrike(ServerPlayer player) {
        super(player.damageSources().fellOutOfWorld().typeHolder(), player);
    }

    // Vanilla has an outOfWorld.player translation but no outOfWorld.item for named tools.
    @Override public Component getLocalizedDeathMessage(LivingEntity target) {
        return Component.translatable("death.attack.outOfWorld.player", target.getDisplayName(), getEntity().getDisplayName());
    }

    static boolean hit(ServerPlayer player, Entity target) {
        if (!target.isAlive() || target instanceof LoliMob) return false;
        // NeoForge subtracts before/after armor damage, even for the void. Infinity here
        // would produce NaN. Gameplay applies infinity after that calculation.
        boolean hit = target.hurt(new VoidStrike(player), Float.MAX_VALUE);
        if (hit) Pickaxe.playSuccess(player);
        return hit;
    }
}
