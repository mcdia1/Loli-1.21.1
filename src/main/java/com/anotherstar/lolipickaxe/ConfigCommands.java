package com.anotherstar.lolipickaxe;

import com.mojang.brigadier.arguments.*;
import net.minecraft.commands.*;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import static net.minecraft.commands.Commands.*;

final class ConfigCommands {
    static void register(RegisterCommandsEvent event) {
        var root = literal("loli").requires(source -> source.hasPermission(2));
        root.then(literal("listValue").executes(ctx -> {
            Settings.SPEC.getValues().entrySet().forEach(entry ->
                show(ctx.getSource(), (ModConfigSpec.ConfigValue<?>)entry.getValue()));
            return 1;
        }));
        Settings.SPEC.getValues().entrySet().forEach(entry -> {
            String name = entry.getKey();
            var setting = (ModConfigSpec.ConfigValue<?>) entry.getValue();
            var command = literal(name).executes(ctx -> show(ctx.getSource(), setting));
            if (setting instanceof ModConfigSpec.BooleanValue flag) {
                command.then(argument("value", BoolArgumentType.bool()).executes(ctx ->
                    set(ctx.getSource(), flag, BoolArgumentType.getBool(ctx, "value"))));
            } else if (setting instanceof ModConfigSpec.DoubleValue chance) {
                command.then(argument("value", DoubleArgumentType.doubleArg(0, 1)).executes(ctx ->
                    set(ctx.getSource(), chance, DoubleArgumentType.getDouble(ctx, "value"))));
            } else if (setting instanceof ModConfigSpec.IntValue count) {
                ModConfigSpec.Range<Integer> range = count.getSpec().getRange();
                command.then(argument("value", IntegerArgumentType.integer(range.getMin(), range.getMax())).executes(ctx ->
                    set(ctx.getSource(), count, IntegerArgumentType.getInteger(ctx, "value"))));
            }
            root.then(command);
        });
        event.getDispatcher().register(root);
    }

    private static int show(CommandSourceStack source, ModConfigSpec.ConfigValue<?> setting) {
        source.sendSuccess(() -> Component.literal(String.join(".", setting.getPath()) + " = " + setting.get()), false);
        return 1;
    }

    private static <T> int set(CommandSourceStack source, ModConfigSpec.ConfigValue<T> setting, T value) {
        setting.set(value);
        Settings.SPEC.save();
        return show(source, setting);
    }
}
