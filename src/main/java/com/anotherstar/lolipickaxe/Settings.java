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
    private static final ModConfigSpec.Builder LOCAL = new ModConfigSpec.Builder();
    static final ModConfigSpec.ConfigValue<String> BENCH_CODE = LOCAL.define("workbenchCode", "");
    static final ModConfigSpec LOCAL_SPEC = LOCAL.build();
    static final ModConfigSpec SPEC = BUILDER.build();
}
