package com.anotherstar.lolipickaxe;

import java.util.Map;
import java.util.concurrent.ConcurrentSkipListMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;

/** Server-side extension point for password crafting. Register during common setup. */
public final class PasswordRecipes {
    private PasswordRecipes() {}
    private static final Map<ResourceLocation, Recipe> RECIPES = new ConcurrentSkipListMap<>();

    @FunctionalInterface
    public interface Recipe {
        /** Return EMPTY to pass. The input is a snapshot of all nine slots. */
        ItemStack getResult(CraftingInput input, ServerPlayer player, String password);
    }

    public static void register(ResourceLocation id, Recipe recipe) {
        if (RECIPES.putIfAbsent(id, recipe) != null) throw new IllegalArgumentException("Duplicate recipe " + id);
    }

    static ItemStack result(CraftingInput input, ServerPlayer player, String password) {
        if (input.isEmpty()) return ItemStack.EMPTY;
        for (var recipe : RECIPES.values()) {
            var result = recipe.getResult(input, player, password);
            if (!result.isEmpty() && result.isItemEnabled(player.level().enabledFeatures())) return result.copy();
        }
        return ItemStack.EMPTY;
    }
}
