package com.anotherstar.lolipickaxe;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.*;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import static com.anotherstar.lolipickaxe.LoliPickaxe.*;

public final class Mining {
    private static final Set<ServerPlayer> MINING = new HashSet<>();

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void bedrock(LeftClickBlock event) {
        if (event.getAction() != LeftClickBlock.Action.START || !(event.getEntity() instanceof ServerPlayer p)
            || !event.getItemStack().is(FULL.get()) || p.isCreative() || !p.mayBuild() || !Settings.BEDROCK.get()) return;
        var level = p.serverLevel();
        var pos = event.getPos();
        if (level.getBlockState(pos).is(Blocks.BEDROCK) && level.mayInteract(p, pos) && p.canInteractWithBlock(pos, 1)) {
            event.setCanceled(true);
            p.gameMode.destroyBlock(pos);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void breakSound(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player && !MINING.contains(player)
                && !event.getState().isAir() && player.getMainHandItem().getItem() instanceof Pickaxe)
            Pickaxe.playSuccess(player);
    }

    static void area(ServerPlayer p, ItemStack tool, BlockPos origin) {
        int r = ((Pickaxe)tool.getItem()).radius(tool);
        if (r <= 0 || !p.mayBuild() || !MINING.add(p)) return;
        var level = p.serverLevel();
        try {
            for (var cursor : BlockPos.betweenClosed(origin.offset(-r,-r,-r), origin.offset(r,r,r))) {
                if (p.getMainHandItem() != tool) break;
                if (cursor.equals(origin) || !level.isLoaded(cursor) || !level.mayInteract(p, cursor)) continue;
                BlockPos pos = cursor.immutable();
                var state = level.getBlockState(pos);
                if (state.isAir() || state.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock || !tool.isCorrectToolForDrops(state)) continue;
                if (state.getDestroySpeed(level, pos) < 0 && !(tool.is(FULL.get()) && state.is(Blocks.BEDROCK)
                    && Settings.BEDROCK.get())) continue;
                p.gameMode.destroyBlock(pos);
            }
        } finally {
            MINING.remove(p);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void drops(BlockDropsEvent e) {
        if (!(e.getBreaker() instanceof ServerPlayer p)) return;
        var tool = p.getMainHandItem();
        if (!(tool.getItem() instanceof Pickaxe pick) || !e.getTool().is(tool.getItem())) return;
        var level = e.getLevel();
        var pos = e.getPos();
        var drops = e.getDrops();
        if (pick.full && level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOBLOCKDROPS) && drops.isEmpty() && (e.getState().is(Blocks.BEDROCK) || Pickaxe.enabled(tool, "force"))
            && e.getBlockEntity() == null && e.getState().getBlock().asItem() != Items.AIR) {
            drops.add(new ItemEntity(level, pos.getX()+.5, pos.getY()+.5, pos.getZ()+.5, new ItemStack(e.getState().getBlock())));
        }
        boolean smelt = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(UpgradeRecipe.SMELT)
            .map(holder -> tool.getEnchantmentLevel(holder) > 0).orElse(false);
        var output = new ArrayList<ItemEntity>();
        float xp = 0;
        for (var entity : drops) {
            var stack = entity.getItem();
            if (smelt && !stack.isEmpty()) {
                var input = new SingleRecipeInput(stack);
                var match = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, input, level);
                if (match.isPresent()) {
                    var recipe = match.get().value();
                    var cooked = recipe.assemble(input, level.registryAccess());
                    if (!cooked.isEmpty()) {
                        xp += recipe.getExperience() * stack.getCount();
                        int total = stack.getCount() * cooked.getCount();
                        while (total > 0) {
                            int n = Math.min(total, cooked.getMaxStackSize());
                            var left = Storage.collect(p, tool, cooked.copyWithCount(n));
                            if (!left.isEmpty()) output.add(new ItemEntity(level, entity.getX(), entity.getY(), entity.getZ(), left));
                            total -= n;
                        }
                        continue;
                    }
                }
            }
            var left = Storage.collect(p, tool, stack);
            if (!left.isEmpty()) {
                entity.setItem(left);
                output.add(entity);
            }
        }
        drops.clear();
        drops.addAll(output);
        if (xp > 0) e.setDroppedExperience(e.getDroppedExperience() + (int)(xp + level.random.nextFloat()));
    }
}
