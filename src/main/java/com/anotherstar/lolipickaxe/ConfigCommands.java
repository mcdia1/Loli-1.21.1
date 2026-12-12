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
                command.then(argument("value", DoubleArgumentType.doubleArg(chance.getSpec().<Double>getRange().getMin(), chance.getSpec().<Double>getRange().getMax())).executes(ctx ->
                    set(ctx.getSource(), chance, DoubleArgumentType.getDouble(ctx, "value"))));
            } else if (setting instanceof ModConfigSpec.IntValue count) {
                ModConfigSpec.Range<Integer> range = count.getSpec().getRange();
                command.then(argument("value", IntegerArgumentType.integer(range.getMin(), range.getMax())).executes(ctx ->
                    set(ctx.getSource(), count, IntegerArgumentType.getInteger(ctx, "value"))));
            }
            root.then(command);
        });
        root.then(literal("listFlag").executes(ctx -> {
            for (var entry : Settings.SPEC.getValues().entrySet()) {
                ctx.getSource().sendSuccess(() -> Component.literal(entry.getKey()), false);
            }
            return 1;
        }));
        event.getDispatcher().register(root);
        event.getDispatcher().register(literal("loliattack").requires(source -> source.hasPermission(3))
            .then(literal("kick").then(argument("player", net.minecraft.commands.arguments.EntityArgument.player())
                .executes(ctx -> {
                    var source = ctx.getSource().getPlayerOrException();
                    var target = net.minecraft.commands.arguments.EntityArgument.getPlayer(ctx, "player");
                    if (!Combat.disconnect(source, target)) {
                        ctx.getSource().sendFailure(LoliPickaxe.text("kick_denied"));
                        return 0;
                    }
                    ctx.getSource().sendSuccess(() -> Component.translatable("commands.kick.success",
                        target.getDisplayName(), LoliPickaxe.text("kick")), true);
                    return 1;
                }))));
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
