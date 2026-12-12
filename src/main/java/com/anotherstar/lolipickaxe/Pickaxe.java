package com.anotherstar.lolipickaxe;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.*;
import static com.anotherstar.lolipickaxe.LoliPickaxe.*;
import static com.anotherstar.lolipickaxe.Addon.*;

final class Pickaxe extends Item {
    private static final Map<ServerPlayer, Integer> LAST_SOUND = new WeakHashMap<>();
    final boolean full;
    Pickaxe(boolean full) {
        super(new Properties().stacksTo(1).fireResistant());
        this.full = full;
    }

    // Only the user hears the clip. Multiple targets in one tick share a single playback.
    static void playSuccess(ServerPlayer player) {
        int tick = player.tickCount;
        Integer last = LAST_SOUND.put(player, tick);
        if (last != null && last == tick) return;
        var sound = SUCCESS.get();
        if (last != null && tick - last <= 5 * 20 + 1) {
            // Restart the five-second clip instead of layering it during continuous mining.
            player.connection.send(new ClientboundStopSoundPacket(sound.getLocation(), SoundSource.BLOCKS));
        }
        player.playNotifySound(sound, SoundSource.BLOCKS, 1F, 1F);
    }

    static CompoundTag data(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }
    static void edit(ItemStack stack, Consumer<CompoundTag> change) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, change);
    }
    static boolean enabled(ItemStack stack, String key) {
        var tag = data(stack);
        return tag.contains(key) ? tag.getBoolean(key) : switch (key) {
            case "auto", "thorns", "facing", "battery", "show_invisible", "area" -> true;
            default -> false;
        };
    }
    static int pages(ItemStack stack) {
        if (stack.is(FULL.get())) return Settings.SPEC.isLoaded() ? Settings.PAGES.get() : Settings.PAGES.getDefault();
        int tier = NETHER_STAR.level(stack);
        return tier == 0 ? 0 : 1 << tier;
    }
    int limit(ItemStack stack) {
        int radius = Settings.SPEC.isLoaded() ? Settings.RADIUS.get() : Settings.RADIUS.getDefault();
        return full ? radius : Math.min(EMERALD.level(stack), radius);
    }
    int radius(ItemStack stack) {
        var tag = data(stack);
        return Math.clamp(full && !tag.contains("range") ? 1 : tag.getInt("range"), 0, limit(stack));
    }
    Component range(ItemStack stack) {
        int size = radius(stack) * 2 + 1;
        return text("range", size, size, size);
    }

    @Override public float getDestroySpeed(ItemStack stack, BlockState state) {
        int tier = IRON.level(stack);
        return full ? 1_000_000F : tier == 0 ? 1 : 2 << tier;
    }
    @Override public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        if (full) return true;
        return switch (DIAMOND.level(stack)) {
            case 0 -> !state.requiresCorrectToolForDrops();
            case 1 -> !state.is(BlockTags.INCORRECT_FOR_STONE_TOOL);
            case 2 -> !state.is(BlockTags.INCORRECT_FOR_DIAMOND_TOOL);
            default -> true;
        };
    }
    @Override public boolean canPerformAction(ItemStack stack, ItemAbility ability) {
        return ability == ItemAbilities.PICKAXE_DIG || ability == ItemAbilities.SHOVEL_DIG
            || ability == ItemAbilities.AXE_DIG || ability == ItemAbilities.HOE_DIG || ability == ItemAbilities.SWORD_DIG;
    }
    @Override public void inventoryTick(ItemStack stack, Level level, Entity owner, int slot, boolean selected) {
        if (!full || !(owner instanceof ServerPlayer player)) return;
        var tag = data(stack);
        if (!tag.getBoolean("initialized")) UpgradeRecipe.applyEnchantments(stack, level.registryAccess());
        if (!tag.hasUUID("owner")) edit(stack, t -> {
            t.putUUID("owner", player.getUUID());
            t.putString("ownerName", player.getGameProfile().getName());
        });
    }

    @Override public int getEntityLifespan(ItemStack stack, Level level) {
        return full ? Integer.MAX_VALUE : super.getEntityLifespan(stack, level);
    }

    @Override public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        if (!full || entity.level().isClientSide) return false;
        entity.setInvulnerable(true);
        if (entity.tickCount % 10 == 0) {
            var tag = data(stack);
            if (tag.hasUUID("owner")) {
                Player owner = entity.level().getPlayerByUUID(tag.getUUID("owner"));
                if (owner != null && !owner.isSpectator() && owner.isAlive() && Settings.OWNER_RANGE.get() > 0 && entity.distanceToSqr(owner) <= Math.pow(Settings.OWNER_RANGE.get(), 2))
                    entity.playerTouch(owner);
            }
        }
        return entity.isRemoved();
    }
    @Override public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        if (miner instanceof ServerPlayer player) Mining.area(player, stack, pos);
        return true;
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        ItemStack tool = user.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || user.isShiftKeyDown() && full && !enabled(tool, "area") || user.isShiftKeyDown() && !full && QUARTZ.level(tool) == 0)
            return InteractionResultHolder.pass(tool);
        if (user instanceof ServerPlayer player) {
            if (player.isShiftKeyDown()) {
                int reach = full ? Settings.AOE.get() : 3 + 5 * (QUARTZ.level(tool) - 1);
                player.displayClientMessage(text("count", Gameplay.attack(player, reach, false)), true);
                player.getCooldowns().addCooldown(this, 8);
            } else {
                int next = PortRules.nextRadius(radius(tool), limit(tool));
                edit(tool, tag -> tag.putInt("range", next));
                player.displayClientMessage(range(tool), true);
            }
            playSuccess(player);
        }
        return InteractionResultHolder.sidedSuccess(tool, level.isClientSide);
    }
    @Override public boolean onLeftClickEntity(ItemStack stack, Player player, Entity target) {
        if (!full) return false;
        if (target instanceof Player) {
            if (player instanceof ServerPlayer source && target instanceof ServerPlayer other)
                Combat.attackPlayer(source, other, true);
            return true;
        }
        if (!(target instanceof LivingEntity || target instanceof EnderDragonPart)) return false;
        if (player instanceof ServerPlayer server) {
            if (target instanceof Mob mob) Gameplay.strike(server, mob);
            else VoidStrike.hit(server, target);
        }
        return true;
    }
    @Override public boolean onDroppedByPlayer(ItemStack stack, Player player) {
        if (!full || player.isCreative() || Settings.DROP_TICKS.get() == 0) return true;
        var tag = data(stack);
        long now = player.level().getGameTime();
        long delta = now - tag.getLong("lastDrop");
        boolean allowed = tag.contains("lastDrop") && delta >= 0 && delta <= Settings.DROP_TICKS.get();
        edit(stack, t -> {
            if (allowed) t.remove("lastDrop");
            else t.putLong("lastDrop", now);
        });
        return allowed;
    }
    @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        if (full && data(stack).contains("ownerName")) lines.add(text("owner", data(stack).getString("ownerName")));
        if (full) lines.add(text("void_damage"));
        lines.add(range(stack));
        lines.add(text("hint"));
        if (!full) for (Addon a : values()) {
            int tier = a.level(stack);
            if (tier > 0) lines.add(a.item(tier).getDescription());
        }
        if (pages(stack) > 0) lines.add(text("storage").copy().append(" × " + pages(stack)));
    }
}
