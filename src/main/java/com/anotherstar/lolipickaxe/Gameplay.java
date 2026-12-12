package com.anotherstar.lolipickaxe;

import java.util.*;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import static com.anotherstar.lolipickaxe.LoliPickaxe.*;
import static com.anotherstar.lolipickaxe.Addon.*;

public final class Gameplay {
    private static final Set<ServerPlayer> COUNTERING = new HashSet<>();
    private static final ResourceLocation FLIGHT = id("flight");

    @SubscribeEvent
    public static void modifiers(ItemAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof Pickaxe tool)) return;
        int gold = GOLD.level(stack), speed = REDSTONE.level(stack);
        if (!tool.full && gold > 0) event.addModifier(Attributes.ATTACK_DAMAGE,
            new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, Math.min(2047, 4 + Math.pow(2, 1 << (gold - 1))),
                AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        if (tool.full || speed > 0) event.addModifier(Attributes.ATTACK_SPEED,
            new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, tool.full ? 32 : 1 << speed,
                AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        int reach = Math.clamp(Pickaxe.data(stack).getInt("reach"), 0, Settings.SPEC.isLoaded() ? Settings.MAX_REACH.get() : 20);
        if (tool.full && reach > 0) event.addModifier(Attributes.BLOCK_INTERACTION_RANGE,
            new AttributeModifier(id("reach"), reach, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
    }

    @SubscribeEvent
    public static void pickup(ItemEntityPickupEvent.Pre event) {
        var stack = event.getItemEntity().getItem();
        if (!stack.is(FULL.get())) return;
        var tag = Pickaxe.data(stack);
        if (tag.hasUUID("owner") && !tag.getUUID("owner").equals(event.getPlayer().getUUID()))
            event.setCanPickup(TriState.FALSE);
    }

    static ItemStack carried(Player player) {
        var inv = player.getInventory();
        ItemStack small = ItemStack.EMPTY;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            var stack = inv.getItem(i);
            if (stack.is(FULL.get())) return stack;
            if (small.isEmpty() && stack.is(SMALL.get())) small = stack;
        }
        return small;
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var stack = carried(player);
        boolean full = stack.is(FULL.get());
        boolean allow = full || FLY.level(stack) > 0;
        var flight = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if (flight != null && flight.hasModifier(FLIGHT) != allow) {
            if (allow) flight.addTransientModifier(new AttributeModifier(FLIGHT, 1, AttributeModifier.Operation.ADD_VALUE));
            else {
                flight.removeModifier(FLIGHT);
                if (!player.mayFly()) {
                    player.getAbilities().flying = false;
                    player.onUpdateAbilities();
                }
            }
        }
        if (stack.isEmpty() || player.isSpectator()) return;
        if (full && player.tickCount % 10 == 0 && player.getMainHandItem() == stack && Pickaxe.enabled(stack, "aura"))
            attack(player, Settings.AURA.get(), false);
        if (full && player.tickCount % 10 == 0 && Pickaxe.enabled(stack, "battery")) {
            var inventory = player.getInventory();
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                var item = inventory.getItem(i);
                if (item.isEmpty() || item.getItem() instanceof Pickaxe) continue;
                var energy = item.getCapability(Capabilities.EnergyStorage.ITEM);
                if (energy != null && energy.canReceive()) {
                    int space = energy.getMaxEnergyStored() - energy.getEnergyStored();
                    if (space > 0) energy.receiveEnergy(space, false);
                }
            }
        }
        if (player.tickCount % 40 != 0) return;
        if (full) {
            player.setHealth(player.getMaxHealth());
            var effects = Pickaxe.data(stack).getCompound("effects");
            for (var key : effects.getAllKeys()) {
                var location = ResourceLocation.tryParse(key);
                if (location != null) BuiltInRegistries.MOB_EFFECT.getHolder(location)
                    .ifPresent(holder -> effect(player, holder, Math.clamp(effects.getInt(key), 1, Settings.EFFECT_LIMIT.get())));
            }
        }
        int glow = full ? 0 : GLOW.level(stack);
        if (glow >= 1) effect(player, MobEffects.NIGHT_VISION, 1);
        if (glow >= 2) effect(player, MobEffects.WATER_BREATHING, 1);
        if (full || glow >= 3) player.getFoodData().eat(20, 1F);
    }

    private static void effect(Player player, Holder<MobEffect> effect, int level) {
        if (!effect.value().isInstantenous()) player.addEffect(new MobEffectInstance(effect, Settings.EFFECT_TICKS.get(), level-1, false, false));
    }

    @SubscribeEvent
    public static void protect(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var stack = carried(player);
        if (stack.isEmpty()) return;
        boolean full = stack.is(FULL.get());
        if (full || player.getRandom().nextInt(10) < COAL.level(stack)
            || FLY.level(stack) > 0 && event.getSource().is(DamageTypeTags.IS_FALL)) event.setCanceled(true);
        if (full && event.getSource().getEntity() instanceof ServerPlayer attacker && attacker != player
                && player.getMainHandItem() == stack && Pickaxe.enabled(stack, "thorns"))
            Combat.attackPlayer(player, attacker, false);
        if (event.getSource().getEntity() instanceof Mob mob && mob.isAlive() && COUNTERING.add(player)) {
            try {
                if (full && Pickaxe.enabled(stack, "thorns")) strike(player, mob);
                else if (!full && player.getRandom().nextInt(10) < OBSIDIAN.level(stack)) {
                    player.attack(mob);
                    player.heal((float)player.getAttributeValue(Attributes.ATTACK_DAMAGE) / 2);
                }
            } finally {
                COUNTERING.remove(player);
            }
        }
    }

    @SubscribeEvent
    public static void preventDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && carried(player).is(FULL.get())) {
            event.setCanceled(true);
            player.setHealth(player.getMaxHealth());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void voidDamage(LivingDamageEvent.Pre event) {
        if (event.getSource() instanceof VoidStrike)
            event.setNewDamage(PortRules.voidDamage(event.getOriginalDamage(), event.getNewDamage(),
                event.getEntity().getAbsorptionAmount()));
    }

    @SubscribeEvent
    public static void normalHit(LivingDamageEvent.Post event) {
        if (event.getNewDamage() > 0 && event.getSource().is(DamageTypes.PLAYER_ATTACK)
                && event.getSource().getDirectEntity() instanceof ServerPlayer player
                && player.getMainHandItem().is(SMALL.get())) Pickaxe.playSuccess(player);
    }

    static void strike(ServerPlayer player, Mob mob) {
        if (mob.isAlive() && !(mob instanceof LoliMob)) {
            mob.invulnerableTime = 0;
            boolean hit = VoidStrike.hit(player, mob);
            if (hit && mob.isAlive() && Pickaxe.enabled(player.getMainHandItem(), "remove")) mob.kill();
        }
    }
    static int attack(ServerPlayer player, int range, boolean facing) {
        var stack = player.getMainHandItem();
        boolean full = stack.is(FULL.get());
        boolean passive = full && Pickaxe.enabled(stack, "passive");
        boolean all = full && Pickaxe.enabled(stack, "entities");
        double slope = Settings.SLOPE.get();
        int hits = 0;
        for (var target : player.level().getEntities(player, player.getBoundingBox().inflate(range))) {
            if (!target.isAlive() || target instanceof LoliMob || target.isAlliedTo(player)) continue;
            if (facing) {
                var delta = target.getBoundingBox().getCenter().subtract(player.getEyePosition());
                double along = player.getLookAngle().dot(delta);
                if (along <= 0 || delta.lengthSqr() > range * range ||
                    delta.lengthSqr() - along * along > Math.pow(1 + target.getBbWidth()/2 + slope * along, 2)) continue;
            }
            if (target instanceof ServerPlayer other) {
                if (full && passive && Combat.attackPlayer(player, other, false)) hits++;
                continue;
            }
            if (target instanceof Player) continue;
            if (target instanceof Mob mob) {
                if (!passive && !(mob instanceof Enemy)) continue;
                if (full) strike(player, mob);
                else mob.hurt(player.damageSources().playerAttack(player), (float)player.getAttributeValue(Attributes.ATTACK_DAMAGE));
            } else if (all) {
                if (target.isVehicle() || target.isPassenger()) continue;
                if (!VoidStrike.hit(player, target)) continue;
            } else continue;
            hits++;
        }
        return hits;
    }

    @SubscribeEvent
    public static void drops(LivingDropsEvent event) {
        var victim = event.getEntity();
        if (!(victim instanceof Mob)) return;
        add(event, CARD.get(), Settings.CARD.get());
        add(event, ALBUM.get(), Settings.ALBUM.get());
        add(event, ENTITY_SOUL.item(1), Settings.SOUL.get());
        if (victim instanceof Creeper) add(event, RECORD.get(), Settings.RECORD.get());
    }

    private static void add(LivingDropsEvent event, Item item, double chance) {
        var victim = event.getEntity();
        if (victim.getRandom().nextDouble() >= chance) return;
        var stack = new ItemStack(item);
        if (item == CARD.get()) Pickaxe.edit(stack, tag -> tag.putInt("picture", victim.getRandom().nextInt(10)));
        event.getDrops().add(new ItemEntity(victim.level(), victim.getX(), victim.getY(), victim.getZ(), stack));
    }
}
