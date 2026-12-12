package com.anotherstar.lolipickaxe;

import java.util.*;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.item.enchantment.*;
import net.minecraft.world.level.Level;
import static com.anotherstar.lolipickaxe.LoliPickaxe.*;
import static com.anotherstar.lolipickaxe.Addon.*;

final class UpgradeRecipe extends CustomRecipe {
    static final ResourceKey<Enchantment> SMELT = ResourceKey.create(Registries.ENCHANTMENT, id("auto_furnace"));

    UpgradeRecipe(CraftingBookCategory category) { super(category); }

    @Override public RecipeSerializer<?> getSerializer() { return UPGRADE.get(); }
    @Override public boolean canCraftInDimensions(int w, int h) { return w * h >= 2; }
    @Override public boolean matches(CraftingInput input, Level level) {
        return !assemble(input, level.registryAccess()).isEmpty();
    }

    @Override public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack tool = ItemStack.EMPTY;
        var materials = new EnumMap<Addon, Integer>(Addon.class);
        for (var stack : input.items()) {
            if (stack.isEmpty()) continue;
            if (tool.isEmpty() && stack.is(SMALL.get())) tool = stack.copyWithCount(1);
            else if (!(stack.getItem() instanceof Material m) || materials.put(m.addon, m.tier) != null)
                return ItemStack.EMPTY;
        }
        if (tool.isEmpty() || materials.isEmpty()) return ItemStack.EMPTY;
        if (materials.containsKey(ENTITY_SOUL)) {
            if (materials.size() != 1 || materials.get(ENTITY_SOUL) != ENTITY_SOUL.max) return ItemStack.EMPTY;
            for (Addon a : values()) if (a != ENTITY_SOUL && a.level(tool) != a.max) return ItemStack.EMPTY;
            return ultimate(tool, registries);
        }
        for (var entry : materials.entrySet()) {
            if (!PortRules.canInstall(entry.getKey().level(tool), entry.getValue(), entry.getKey().max)) return ItemStack.EMPTY;
        }
        Pickaxe.edit(tool, tag -> materials.forEach((a, tier) -> tag.putInt(a.key, tier)));
        applyEnchantments(tool, registries);
        return tool;
    }

    static ItemStack maxed(HolderLookup.Provider registries) {
        var tool = SMALL.toStack();
        Pickaxe.edit(tool, tag -> {
            for (Addon a : values()) if (a != ENTITY_SOUL) tag.putInt(a.key, a.max);
        });
        applyEnchantments(tool, registries);
        return tool;
    }

    static ItemStack ultimate(ItemStack base, HolderLookup.Provider registries) {
        var tool = FULL.toStack();
        tool.set(DataComponents.CUSTOM_DATA, base.get(DataComponents.CUSTOM_DATA));
        tool.set(DataComponents.CUSTOM_NAME, base.get(DataComponents.CUSTOM_NAME));
        applyEnchantments(tool, registries);
        return tool;
    }

    static void applyEnchantments(ItemStack tool, HolderLookup.Provider registries) {
        var lookup = registries.lookupOrThrow(Registries.ENCHANTMENT);
        boolean full = tool.is(FULL.get());
        int lapis = LAPIS.level(tool);
        if (full || lapis > 0) {
            tool.enchant(lookup.getOrThrow(Enchantments.FORTUNE), full ? 32 : 1 << (lapis - 1));
            if (!full) tool.enchant(lookup.getOrThrow(Enchantments.LOOTING), 1 << (lapis - 1));
        }
        if (full || AUTO_FURNACE.level(tool) > 0) lookup.get(SMELT).ifPresent(e -> tool.enchant(e, 1));
        if (full) Pickaxe.edit(tool, tag -> {
            tag.putBoolean("initialized", true);
            var effects = tag.getCompound("effects");
            effects.putInt("minecraft:night_vision", 1);
            effects.putInt("minecraft:water_breathing", 1);
            tag.put("effects", effects);
        });
    }
}
