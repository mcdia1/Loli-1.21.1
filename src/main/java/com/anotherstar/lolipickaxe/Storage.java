package com.anotherstar.lolipickaxe;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

/** Keep contents off the item sync stream. Pages are shared by all views of the same tool. */
final class Storage extends SavedData {
    private static final Factory<Storage> FACTORY = new Factory<>(Storage::new, Storage::load, null);
    private final Map<String, Page> pages = new HashMap<>();

    private static Storage load(CompoundTag root, HolderLookup.Provider lookup) {
        Storage store = new Storage();
        for (String key : root.getAllKeys()) {
            Page page = store.newPage();
            int[] extra = root.getCompound(key).getIntArray("Extra");
            if (extra.length == SIZE) System.arraycopy(extra, 0, page.extra, 0, SIZE);
            ContainerHelper.loadAllItems(root.getCompound(key), page.getItems(), lookup);
            store.pages.put(key, page);
        }
        return store;
    }

    @Override public CompoundTag save(CompoundTag root, HolderLookup.Provider lookup) {
        pages.forEach((key, page) -> {
            if (page.isEmpty()) return;
            var data = ContainerHelper.saveAllItems(new CompoundTag(), page.getItems(), lookup);
            data.putIntArray("Extra", page.extra);
            root.put(key, data);
        });
        return root;
    }

    private static Storage get(ServerPlayer player) {
        return player.server.overworld().getDataStorage().computeIfAbsent(FACTORY, "lolipickaxe_storage");
    }
    private static String key(ItemStack tool) {
        if (!Pickaxe.data(tool).hasUUID("bag"))
            Pickaxe.edit(tool, t -> t.putUUID("bag", UUID.randomUUID()));
        return Pickaxe.data(tool).getUUID("bag") + "_";
    }

    static final int SIZE = 81;

    private Page newPage() {
        var page = new Page();
        page.addListener(container -> setDirty());
        return page;
    }

    // Only send and serialize vanilla-sized stacks. Surplus counts travel separately.
    private static final class Page extends SimpleContainer {
        final int[] extra = new int[SIZE];
        Page() { super(SIZE); }

        ItemStack insert(ItemStack stack, boolean compress) {
            if (!compress || !Settings.COMPRESS.get() || !stack.isStackable()) return addItem(stack);
            ItemStack remaining = stack.copy();
            for (int i = 0; i < SIZE; i++) {
                var existing = getItem(i);
                if (!ItemStack.isSameItemSameComponents(existing, stack)) continue;
                int amount = PortRules.accepted(remaining.getCount(), existing.getCount(), extra[i], Settings.STACK_SIZE.get());
                if (amount <= 0) continue;
                int shown = Math.min(existing.getMaxStackSize() - existing.getCount(), amount);
                existing.grow(shown);
                extra[i] += amount - shown;
                remaining.shrink(amount);
                setChanged();
                if (remaining.isEmpty()) return ItemStack.EMPTY;
            }
            return addItem(remaining);
        }
    }

    static ItemStack collect(ServerPlayer player, ItemStack tool, ItemStack drop) {
        int count = Pickaxe.pages(tool);
        if (count == 0 || !Pickaxe.enabled(tool, "auto") || drop.getItem() instanceof Pickaxe) return drop;
        Storage store = get(player);
        String base = key(tool);
        var filter = store.pages.get(base + -1);
        if (filter != null) for (var sample : filter.getItems()) if (sample.is(drop.getItem())) return drop;
        for (int i = 0; i < count && !drop.isEmpty(); i++) {
            var page = store.pages.computeIfAbsent(base + i, ignored -> store.newPage());
            drop = page.insert(drop, tool.is(LoliPickaxe.FULL.get()));
        }
        return drop;
    }

    static void open(ServerPlayer player, ItemStack tool, int index) {
        int count = Pickaxe.pages(tool);
        if (count <= 0) {
            player.displayClientMessage(LoliPickaxe.text("missing"), true);
            return;
        }
        Storage store = get(player);
        int page = index == -1 ? -1 : Math.floorMod(index, count);
        Page contents = store.pages.computeIfAbsent(key(tool) + page, ignored -> store.newPage());
        var title = LoliPickaxe.text(page < 0 ? "filter" : "storage");
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new View(id, inv, contents, page, tool), title));
    }

    static final class View extends AbstractContainerMenu {
        final ItemStack tool;
        final Page contents;
        int page;

        View(int id, Inventory inv) {
            this(id, inv, new Page(), 0, inv.player.getMainHandItem());
        }
        View(int id, Inventory inv, Page contents, int page, ItemStack tool) {
            super(LoliPickaxe.STORAGE.get(), id);
            this.contents = contents;
            this.page = page;
            this.tool = tool;
            addDataSlot(new DataSlot() {
                public int get() { return View.this.page; }
                public void set(int value) { View.this.page = value; }
            });
            for (int i = 0; i < SIZE; i++) {
                int index = i;
                addSlot(new Slot(contents, i, 8 + 18*(i%9), 8 + 18*(i/9)) {
                    @Override public boolean mayPlace(ItemStack stack) {
                        return !(stack.getItem() instanceof Pickaxe) && (contents.extra[index] == 0
                            || ItemStack.isSameItemSameComponents(getItem(), stack));
                    }
                });
                for (int shift : new int[]{0, 16}) addDataSlot(new DataSlot() {
                    public int get() { return (contents.extra[index] >>> shift) & 65535; }
                    public void set(int value) {
                        contents.extra[index] = PortRules.replaceHalf(contents.extra[index], value, shift);
                    }
                });
            }
            for (int i = 0; i < 27; i++) addSlot(new Slot(inv, i+9, 8+18*(i%9), 174+18*(i/9)));
            for (int i = 0; i < 9; i++) addSlot(new Slot(inv, i, 8+18*i, 232));
        }

        int extra(int index) { return contents.extra[index]; }

        @Override public boolean stillValid(Player player) {
            return player.getMainHandItem() == tool && tool.getItem() instanceof Pickaxe;
        }

        @Override public ItemStack quickMoveStack(Player player, int index) {
            Slot slot = getSlot(index);
            var stack = slot.getItem();
            if (stack.isEmpty() || stack.getItem() instanceof Pickaxe) return ItemStack.EMPTY;
            var before = stack.copy();
            if (index < SIZE) {
                if (!moveItemStackTo(stack, SIZE, slots.size(), true)) return ItemStack.EMPTY;
                if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
                else slot.setChanged();
            } else {
                var left = contents.insert(stack, page >= 0 && tool.is(LoliPickaxe.FULL.get()));
                if (left.getCount() == stack.getCount()) return ItemStack.EMPTY;
                slot.setByPlayer(left);
            }
            return before;
        }

        @Override public void clicked(int slot, int button, ClickType type, Player player) {
            if (slot >= 0 && slot < slots.size() && getSlot(slot).getItem() == tool) return;
            if (type == ClickType.SWAP && (button == player.getInventory().selected ||
                    slot >= 0 && slot < SIZE && extra(slot) > 0)) return;
            // A double click can take items from several slots. Refill each from its own reserve.
            var samples = new HashMap<Integer, ItemStack>();
            for (int i = 0; i < SIZE; i++) if (extra(i) > 0)
                samples.put(i, contents.getItem(i).copyWithCount(1));
            super.clicked(slot, button, type, player);
            samples.forEach((index, sample) -> {
                var visible = contents.getItem(index);
                int add = PortRules.refill(visible.getCount(), extra(index), sample.getMaxStackSize());
                if (add <= 0 || sample.isEmpty()) return;
                contents.extra[index] -= add;
                contents.setItem(index, sample.copyWithCount(visible.getCount()+add));
            });
        }
    }
}
