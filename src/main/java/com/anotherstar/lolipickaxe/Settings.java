package com.anotherstar.lolipickaxe;

import net.neoforged.neoforge.common.ModConfigSpec;

final class Settings {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    static final ModConfigSpec.IntValue RADIUS = BUILDER.defineInRange("maxMiningRadius", 5, 0, 10);
    static final ModConfigSpec.IntValue PAGES = BUILDER.defineInRange("storagePages", 100, 1, 200);
    static final ModConfigSpec.IntValue AOE = BUILDER.defineInRange("attackRadius", 50, 1, 100);
    static final ModConfigSpec.IntValue AURA = BUILDER.defineInRange("automaticRadius", 5, 1, 10);
    static final ModConfigSpec.IntValue DISTANCE = BUILDER.defineInRange("teleportDistance", 512, 0, 4096);
    static final ModConfigSpec.BooleanValue CROSS = BUILDER.define("crossDimension", true);
    static final ModConfigSpec.BooleanValue BEDROCK = BUILDER.define("mineBedrock", true);
    static final ModConfigSpec.BooleanValue AGGRESSIVE = BUILDER.define("altarMobAttacksPlayers", true);
    static final ModConfigSpec.DoubleValue SOUL = BUILDER.defineInRange("soulChance", .01, 0, 1);
    static final ModConfigSpec.DoubleValue CARD = BUILDER.defineInRange("cardChance", .1, 0, 1);
    static final ModConfigSpec.DoubleValue ALBUM = BUILDER.defineInRange("albumChance", .01, 0, 1);
    static final ModConfigSpec.DoubleValue RECORD = BUILDER.defineInRange("recordChance", .001, 0, 1);
    static final ModConfigSpec.IntValue FACING = BUILDER.defineInRange("facingRange", 50, 1, 200);
    static final ModConfigSpec.DoubleValue SLOPE = BUILDER.defineInRange("facingSlope", .1, 0, 1);
    static final ModConfigSpec.IntValue OWNER_RANGE = BUILDER.defineInRange("ownerRange", 50, 0, 256);
    static final ModConfigSpec.IntValue DROP_TICKS = BUILDER.defineInRange("dropProtectionTicks", 4, 0, 40);
    static final ModConfigSpec.IntValue EFFECT_TICKS = BUILDER.defineInRange("effectDuration", 410, 41, 12000);
    static final ModConfigSpec.IntValue ENCHANT_LIMIT = BUILDER.defineInRange("enchantmentLimit", 32, 1, 255);
    static final ModConfigSpec.IntValue EFFECT_LIMIT = BUILDER.defineInRange("effectLimit", 32, 1, 128);
    static final ModConfigSpec.IntValue MAX_REACH = BUILDER.defineInRange("maxExtraReach", 20, 0, 60);
    static final ModConfigSpec.IntValue ALBUM_TICKS = BUILDER.defineInRange("albumSwitchTicks", 100, 1, 12000);
    static final ModConfigSpec.IntValue FRAME_SCALE = BUILDER.defineInRange("cardScalePercent", 100, 10, 500);
    static final ModConfigSpec.IntValue MODEL = BUILDER.defineInRange("altarModel", 0, 0, 1);
    static final ModConfigSpec.BooleanValue TELEPORT = BUILDER.define("altarMobTeleport", true);
    static final ModConfigSpec.DoubleValue SPEED = BUILDER.defineInRange("altarMobSpeed", .42, .01, 1);
    static final ModConfigSpec.BooleanValue COMPRESS = BUILDER.define("largeStacks", true);
    static final ModConfigSpec.IntValue STACK_SIZE = BUILDER.defineInRange("stackLimit", PortRules.STACK_LIMIT, 64, PortRules.STACK_LIMIT);
    private static final ModConfigSpec.Builder LOCAL = new ModConfigSpec.Builder();
    static final ModConfigSpec.ConfigValue<String> BENCH_CODE = LOCAL.define("workbenchCode", "");
    static final ModConfigSpec.ConfigValue<String> KICK_MESSAGE = LOCAL.define("kickMessage", "");
    static final ModConfigSpec.ConfigValue<String> BLOCKED = LOCAL.define("teleportDimensionBlacklist", "");
    static final ModConfigSpec LOCAL_SPEC = LOCAL.build();
    static final ModConfigSpec SPEC = BUILDER.build();
}
