package com.anotherstar.lolipickaxe;

import java.util.*;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;

enum Addon {
    COAL(10), IRON(10), GOLD(7), REDSTONE(4), LAPIS(6), DIAMOND(6), EMERALD(5),
    OBSIDIAN(10), GLOW(3), QUARTZ(3), NETHER_STAR(5), AUTO_FURNACE(1), FLY(1), ENTITY_SOUL(7);

    final int max;
    final String key;
    private final List<Supplier<Material>> tiers = new ArrayList<>();

    Addon(int max) {
        this.max = max;
        key = name().toLowerCase(Locale.ROOT);
    }

    static void register() {
        for (Addon addon : values()) {
            for (int i = 1; i <= addon.max; i++) {
                int tier = i;
                String id = "loli_" + addon.key + "_addon" + (i == 1 ? "" : "_" + i);
                addon.tiers.add(LoliPickaxe.ITEMS.register(id, () -> new Material(addon, tier)));
            }
        }
    }

    Item item(int tier) { return tiers.get(tier - 1).get(); }
    int level(ItemStack stack) { return Math.clamp(Pickaxe.data(stack).getInt(key), 0, max); }

    static final class Material extends Item {
        final Addon addon;
        final int tier;
        Material(Addon addon, int tier) {
            super(new Properties());
            this.addon = addon;
            this.tier = tier;
        }
        @Override public void appendHoverText(ItemStack stack, TooltipContext c, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.literal(tier + " / " + addon.max));
            if (addon != ENTITY_SOUL) lines.add(LoliPickaxe.text("upgrade"));
        }
    }
}
