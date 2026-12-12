package com.anotherstar.lolipickaxe;

import java.util.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import static com.anotherstar.lolipickaxe.LoliPickaxe.*;

final class ToolScreen extends Screen {
    private final String action;
    private final BlockPos pos;
    private final Map<String, Integer> levels = new HashMap<>();
    private int page;
    private boolean relative;
    private boolean invalid;

    ToolScreen(String action, BlockPos pos) {
        super(switch (action) {
            case "link" -> Component.literal("HTTPS");
            case "bench" -> text("password");
            default -> text(action);
        });
        this.action = action;
        this.pos = pos;
    }

    private Button button(Component label, int x, int y, int size, Button.OnPress click) {
        return addRenderableWidget(Button.builder(label, click).bounds(x, y, size, 20).build());
    }
    private EditBox field(int x, int y, int size, String value) {
        var box = new EditBox(font, x, y, size, 20, title);
        box.setMaxLength(512);
        box.setValue(value);
        return addRenderableWidget(box);
    }

    @Override protected void init() {
        var stack = minecraft.player.getMainHandItem();
        int x = width/2-110, y = height/2-78;
        switch (action) {
            case "settings" -> settings(stack, x, y);
            case "enchant", "potion" -> selector(stack, x, y);
            case "teleport" -> {
                var dim = field(x, y+12, 220, minecraft.level.dimension().location().toString());
                var coords = new EditBox[3];
                var base = minecraft.player.blockPosition();
                int[] xyz = {base.getX(), base.getY(), base.getZ()};
                for (int i = 0; i < 3; i++) coords[i] = field(x+74*i, y+42, 72, String.valueOf(relative ? 0 : xyz[i]));
                button(text(relative ? "relative" : "absolute"), x, y+72, 220, b -> {
                    relative = !relative;
                    b.setMessage(text(relative ? "relative" : "absolute"));
                    for (int i = 0; i < 3; i++) coords[i].setValue(String.valueOf(relative ? 0 : xyz[i]));
                });
                button(CommonComponents.GUI_DONE, x, y+102, 220, b -> {
                    try {
                        if (ResourceLocation.tryParse(dim.getValue()) == null) { invalid = true; return; }
                        int[] target = Arrays.stream(coords).mapToInt(box -> Integer.parseInt(box.getValue())).toArray();
                        var destination = new BlockPos(target[0], target[1], target[2]);
                        if (!destination.equals(BlockPos.of(destination.asLong()))) { invalid = true; return; }
                        Client.send(action, dim.getValue(), relative ? 1 : 0, destination);
                        onClose();
                    } catch (NumberFormatException ex) { invalid = true; }
                });
            }
            case "bench", "link" -> {
                boolean link = action.equals("link");
                var entry = field(x, y+36, 220, link ? Pickaxe.data(stack).getString("url") : "");
                setInitialFocus(entry);
                button(CommonComponents.GUI_DONE, x, y+64, 220, b -> {
                    if (link && !Actions.validLink(entry.getValue())) { invalid = true; return; }
                    Client.send(action, entry.getValue(), 0, pos);
                    onClose();
                });
                if (link) button(text("preview"), x, y+90, 108, b -> {
                    var url = entry.getValue();
                    if (!Actions.validLink(url)) { invalid = true; return; }
                    String host = java.net.URI.create(url).getHost();
                    minecraft.setScreen(new ConfirmScreen(confirmed -> {
                        if (confirmed) minecraft.setScreen(new OnlineCardScreen(url));
                        else minecraft.setScreen(this);
                    }, text("preview"), text("preview_confirm", host)));
                });
                if (link) button(Component.translatable("chat.link.open"), x+112, y+90, 108, b -> {
                    if (Actions.validLink(entry.getValue())) ConfirmLinkScreen.confirmLinkNow(this, entry.getValue(), false);
                    else invalid = true;
                });
            }
        }
        button(CommonComponents.GUI_BACK, x, height/2+82, 220, b -> onClose());
    }

    private void settings(ItemStack stack, int x, int y) {
        var keys = new ArrayList<String>();
        if (stack.is(FULL.get())) {
            keys.addAll(Actions.OPTIONS);
            if (minecraft.player.hasPermissions(3)) keys.addAll(Combat.ADMIN);
        } else keys.add("auto");
        int pages = (keys.size()+5)/6;
        page = Math.floorMod(page, pages);
        for (int i = page*6; i < Math.min(keys.size(), page*6+6); i++) {
            String key = keys.get(i);
            boolean reach = key.equals("reach");
            int current = levels.computeIfAbsent(key, k -> reach ? Pickaxe.data(stack).getInt(k)
                : Pickaxe.enabled(stack, k) ? 1 : 0);
            int row = y + (i%6)*22;
            var button = button(option(key, current), x, row, 220, b -> {
                int max = Settings.MAX_REACH.get();
                int next = reach ? (levels.get(key) >= max ? 0 : Math.min(max, levels.get(key)+5)) : 1-levels.get(key);
                if (Combat.ADMIN.contains(key) && next == 1) {
                    minecraft.setScreen(new ConfirmScreen(yes -> {
                        if (yes) apply(key, next);
                        minecraft.setScreen(this);
                    }, text(key), text(key + "_help")));
                } else {
                    apply(key, next);
                    b.setMessage(option(key, next));
                }
            });
            if (Combat.ADMIN.contains(key)) button.setTooltip(Tooltip.create(text(key + "_help")));
        }
        if (pages > 1) navigation(x, y, pages);
    }

    private void navigation(int x, int y, int pages) {
        button(Component.literal("‹"), x, y+134, 60, b -> { page = Math.floorMod(page-1, pages); rebuildWidgets(); });
        button(Component.literal((page+1) + " / " + pages), x+62, y+134, 96, b -> {}).active = false;
        button(Component.literal("›"), x+160, y+134, 60, b -> { page = (page+1)%pages; rebuildWidgets(); });
    }

    private void apply(String key, int next) {
        levels.put(key, next);
        Client.send(action, key, next, pos);
    }

    private Component option(String key, int state) {
        Component value = key.equals("reach") ? Component.literal("+" + state) :
            state == 1 ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF;
        return text(key).copy().append("  ").append(value);
    }

    private void selector(ItemStack stack, int x, int y) {
        var choices = new TreeMap<String, Component>();
        if (action.equals("enchant")) {
            var reg = minecraft.level.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
            reg.holders().forEach(h -> {
                var key = h.key().location().toString();
                choices.put(key, h.value().description());
                levels.putIfAbsent(key, stack.getEnchantmentLevel(h));
            });
        } else {
            var effects = Pickaxe.data(stack).getCompound("effects");
            BuiltInRegistries.MOB_EFFECT.holders().filter(h -> !h.value().isInstantenous()).forEach(h -> {
                var key = h.key().location().toString();
                choices.put(key, h.value().getDisplayName());
                levels.putIfAbsent(key, effects.getInt(key));
            });
        }
        int pages = Math.max(1, (choices.size()+5)/6);
        var keys = new ArrayList<>(choices.keySet());
        for (int i = page*6; i < Math.min(keys.size(), page*6+6); i++) {
            String key = keys.get(i);
            var name = choices.get(key);
            int row = y + (i%6)*22;
            var value = button(label(name, key), x+26, row, 168, b -> change(key, name, b, 0));
            for (int sign : new int[]{-1,1}) {
                button(Component.literal(sign < 0 ? "−" : "+"), x+(sign < 0 ? 0 : 196), row, 24,
                    b -> change(key, name, value, levels.get(key) + sign * (hasShiftDown() ? 8 : 1)));
            }
        }
        navigation(x, y, pages);
    }

    private Component label(Component name, String key) {
        return name.copy().append("  " + levels.get(key));
    }
    private void change(String key, Component name, Button button, int amount) {
        int next = Math.clamp(amount, 0, action.equals("enchant") ? Settings.ENCHANT_LIMIT.get() : Settings.EFFECT_LIMIT.get());
        levels.put(key, next);
        button.setMessage(label(name, key));
        Client.send(action, key, next, pos);
    }
    @Override public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        g.drawCenteredString(font, title, width/2, height/2-98, 0xffffff);
        if (invalid) g.drawCenteredString(font, "⚠", width/2, height/2+56, 0xff6655);
    }
}
