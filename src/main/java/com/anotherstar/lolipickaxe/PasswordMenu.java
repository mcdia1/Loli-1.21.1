package com.anotherstar.lolipickaxe;

import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;

/** Vanilla menu protocol with password-dependent output calculated only on the server. */
final class PasswordMenu extends CraftingMenu {
    private final ServerPlayer user;
    private final ContainerLevelAccess access;
    private final String password;
    private final CraftingContainer grid;
    private final ResultContainer result;
    private boolean custom;
    private boolean placing;

    PasswordMenu(int id, ServerPlayer user, ContainerLevelAccess access, String password) {
        super(id, user.getInventory(), access);
        this.user = user;
        this.access = access;
        this.password = password;
        grid = (CraftingContainer)getSlot(1).container;
        result = (ResultContainer)getSlot(0).container;
        var output = new ResultSlot(user, grid, result, 0, 124, 35) {
            @Override public void onTake(Player player, ItemStack taken) {
                if (!custom) {
                    super.onTake(player, taken);
                    return;
                }
                checkTakeAchievements(taken);
                consumeIngredients();
            }
        };
        output.index = 0;
        slots.set(0, output);
    }

    @Override public boolean stillValid(Player player) {
        return stillValid(access, player, LoliPickaxe.BENCH.get());
    }

    @Override public void beginPlacingRecipe() { placing = true; }

    @Override public void finishPlacingRecipe(RecipeHolder<CraftingRecipe> recipe) {
        placing = false;
        slotsChanged(grid);
    }

    @Override public void slotsChanged(Container changed) {
        if (placing) return;
        var input = CraftingInput.of(3, 3, grid.getItems().stream().map(ItemStack::copy).toList());
        var output = PasswordRecipes.result(input, user, password);
        custom = !output.isEmpty();
        if (!custom) {
            super.slotsChanged(changed);
            return;
        }
        result.setRecipeUsed(null);
        result.setItem(0, output);
        setRemoteSlot(0, output);
        user.connection.send(new ClientboundContainerSetSlotPacket(containerId, incrementStateId(), 0, output));
    }

    private void consumeIngredients() {
        placing = true;
        try {
            for (int i = 0; i < grid.getContainerSize(); i++) {
                var ingredient = grid.removeItem(i, 1);
                if (ingredient.isEmpty() || !ingredient.hasCraftingRemainingItem()) continue;
                var remainder = ingredient.getCraftingRemainingItem();
                if (grid.getItem(i).isEmpty()) grid.setItem(i, remainder);
                else if (!user.getInventory().add(remainder)) user.drop(remainder, false);
            }
        } finally {
            placing = false;
            slotsChanged(grid);
        }
    }
}
