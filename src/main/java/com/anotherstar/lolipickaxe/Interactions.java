package com.anotherstar.lolipickaxe;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.neoforged.bus.api.*;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.*;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.common.NeoForge;
import static com.anotherstar.lolipickaxe.LoliPickaxe.*;

public final class Interactions {
    private static final List<String> PATTERN = pattern();
    private static List<String> pattern() {
        try (var input = new BufferedReader(new InputStreamReader(
                Objects.requireNonNull(Interactions.class.getResourceAsStream("/altar.txt")), StandardCharsets.UTF_8))) {
            return input.lines().toList();
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    @SubscribeEvent
    public static void disperse(EntityInteract e) {
        if (e.getItemStack().is(DISPEL.get()) && e.getTarget() instanceof LoliMob mob) {
            if (!e.getLevel().isClientSide) mob.discard();
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void interact(RightClickBlock event) {
        var level = event.getLevel();
        var pos = event.getPos();
        var state = level.getBlockState(pos);
        var player = event.getEntity();
        var item = event.getItemStack();
        boolean preview = player.isCreative() && player.isShiftKeyDown() && item.isEmpty();
        if (state.is(ALTAR.get()) && (item.getItem() instanceof Pickaxe || preview)) {
            if (player instanceof ServerPlayer p && !altar(p, pos, preview))
                p.displayClientMessage(text("bad_altar"), true);
        } else if (state.is(BENCH.get()) && !player.isShiftKeyDown()) {
            // The client prompts for the code. Only the server opens the crafting menu.
        } else if (FIREWORKS.stream().anyMatch(b -> state.is(b.get())) && item.is(Items.FLINT_AND_STEEL)) {
            if (player instanceof ServerPlayer p && p.mayBuild() && level.mayInteract(p, pos)
                && p.gameMode.destroyBlock(pos)) {
                var particle = state.is(FIREWORKS.get(0).get()) ? ParticleTypes.SOUL_FIRE_FLAME :
                    state.is(FIREWORKS.get(1).get()) ? ParticleTypes.FLAME : ParticleTypes.PORTAL;
                p.serverLevel().sendParticles(particle, pos.getX()+.5, pos.getY()+1, pos.getZ()+.5, 120, .7, .7, .7, .12);
                level.playSound(null, pos, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.BLOCKS, 1, 1);
            }
        } else return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    static void bench(ServerPlayer player, BlockPos pos, String code) {
        var level = player.serverLevel();
        if (!player.canInteractWithBlock(pos, 0) || !level.getBlockState(pos).is(BENCH.get())
            || !level.mayInteract(player, pos) || !Settings.BENCH_CODE.get().equals(code)) return;
        var access = ContainerLevelAccess.create(level, pos);
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new CraftingMenu(id, inventory, access) {
            @Override public boolean stillValid(Player user) {
                return stillValid(access, user, BENCH.get());
            }
        }, BENCH.get().getName()));
    }

    private static boolean altar(ServerPlayer player, BlockPos center, boolean build) {
        if (!player.mayBuild()) return false;
        var level = player.serverLevel();
        var positions = new ArrayList<BlockPos>();
        for (int x = -31; x <= 31; x++) for (int z = -31; z <= 31; z++) {
            BlockPos pos = center.offset(x, 0, z);
            if (!level.isLoaded(pos)) return false;
            var state = level.getBlockState(pos);
            if (PATTERN.get(x + 31).charAt(z + 31) == '#') {
                if (!state.is(ALTAR.get()) && !(build && state.isAir())) return false;
                if (!level.mayInteract(player, pos)) return false;
                positions.add(pos);
            } else if (!state.isAir()) return false;
        }
        if (build) {
            if (!player.hasPermissions(2)) return false;
            positions.forEach(pos -> level.setBlockAndUpdate(pos, ALTAR.get().defaultBlockState()));
            return true;
        }
        for (var pos : positions) {
            var check = new BlockEvent.BreakEvent(level, pos, level.getBlockState(pos), player);
            if (NeoForge.EVENT_BUS.post(check).isCanceled()) return false;
        }
        var mob = LOLI.get().create(level);
        if (mob == null) return false;
        mob.moveTo(center.getX()+.5, center.getY(), center.getZ()+.5, 0, 0);
        if (!level.addFreshEntity(mob)) return false;
        positions.forEach(pos -> level.removeBlock(pos, false));
        return true;
    }
}
