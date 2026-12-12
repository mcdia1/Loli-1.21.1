package com.anotherstar.lolipickaxe;

import java.util.*;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.*;
import net.neoforged.neoforge.common.*;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.*;

@Mod(LoliPickaxe.ID)
public final class LoliPickaxe {
    public static final String ID = "lolipickaxe";
    static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath(ID, path); }
    static Component text(String path, Object... args) {
        return Component.translatable("key.lolipickaxe." + path, args);
    }

    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);
    static final DeferredRegister<RecipeSerializer<?>> RECIPES = DeferredRegister.create(Registries.RECIPE_SERIALIZER, ID);
    static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, ID);
    static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ID);

    static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ID);
    static final Supplier<MenuType<Storage.View>> STORAGE = MENUS.register("storage",
        () -> new MenuType<>(Storage.View::new, FeatureFlags.VANILLA_SET));
    static final Supplier<SoundEvent> SUCCESS = SOUNDS.register("lolisuccess", () -> SoundEvent.createVariableRangeEvent(id("lolisuccess")));
    static final Supplier<EntityType<LoliMob>> LOLI = ENTITIES.register("loli", () ->
        EntityType.Builder.of(LoliMob::new, MobCategory.CREATURE).sized(0.6F, 1.5F).build(ID + ":loli"));
    static final Supplier<SimpleCraftingRecipeSerializer<UpgradeRecipe>> UPGRADE =
        RECIPES.register("upgrade", () -> new SimpleCraftingRecipeSerializer<>(UpgradeRecipe::new));
    static final DeferredItem<Pickaxe> SMALL = ITEMS.register("small_loli_pickaxe", () -> new Pickaxe(false));
    static final DeferredItem<Pickaxe> FULL = ITEMS.register("loli_pickaxe", () -> new Pickaxe(true));
    static final DeferredItem<Item> DISPEL = ITEMS.registerSimpleItem("loli_dispersal", new Item.Properties().stacksTo(1));
    static final DeferredItem<Item> CLEAN = ITEMS.registerSimpleItem("bug_entity_clear", new Item.Properties().stacksTo(1));
    static final DeferredItem<Item> CARD = ITEMS.registerSimpleItem("loli_card", new Item.Properties());
    static final DeferredItem<Item> ALBUM = ITEMS.registerSimpleItem("loli_card_album", new Item.Properties().stacksTo(1));
    static final DeferredItem<Item> ONLINE = ITEMS.registerSimpleItem("loli_card_online", new Item.Properties().stacksTo(1));
    static final DeferredItem<Item> RECORD = ITEMS.registerSimpleItem("loli_record", new Item.Properties().stacksTo(1)
        .jukeboxPlayable(ResourceKey.create(Registries.JUKEBOX_SONG, id("lolirecord"))));
    static final DeferredBlock<Block> ALTAR = BLOCKS.registerSimpleBlock("loli_altar", BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK));
    static final DeferredBlock<Block> BENCH = BLOCKS.registerSimpleBlock("password_work_bench", BlockBehaviour.Properties.ofFullCopy(Blocks.CRAFTING_TABLE));
    static final List<DeferredBlock<Block>> FIREWORKS = new ArrayList<>();

    public LoliPickaxe(IEventBus bus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, Settings.LOCAL_SPEC);
        container.registerConfig(ModConfig.Type.SERVER, Settings.SPEC);
        NeoForge.EVENT_BUS.addListener(ConfigCommands::register);
        SOUNDS.register("lolirecord", () -> SoundEvent.createVariableRangeEvent(id("lolirecord")));
        ITEMS.registerSimpleBlockItem(ALTAR);
        ITEMS.registerSimpleBlockItem(BENCH);
        for (String color : List.of("blue_screen", "exit", "fail_respond")) {
            var block = BLOCKS.registerSimpleBlock("loli_" + color + "_tnt", BlockBehaviour.Properties.of().instabreak().sound(SoundType.GRASS));
            FIREWORKS.add(block);
            ITEMS.registerSimpleBlockItem(block);
        }
        Addon.register();
        TABS.register("tools", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.loli"))
            .icon(FULL::toStack).displayItems((params, out) -> {
                out.accept(SMALL);
                out.accept(UpgradeRecipe.maxed(params.holders()));
                out.accept(UpgradeRecipe.ultimate(SMALL.toStack(), params.holders()));
                ITEMS.getEntries().stream().map(Supplier::get)
                    .filter(i -> i != CARD.get() && !(i instanceof Addon.Material || i instanceof Pickaxe)).forEach(out::accept);
                for (int i = 0; i < 10; i++) {
                    int picture = i;
                    var card = CARD.toStack();
                    Pickaxe.edit(card, tag -> tag.putInt("picture", picture));
                    out.accept(card);
                }
            }).build());
        TABS.register("addons", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.loliRecipe"))
            .icon(() -> Addon.COAL.item(1).getDefaultInstance())
            .displayItems((params, out) -> {
                for (Addon a : Addon.values()) for (int i = 1; i <= a.max; i++) out.accept(a.item(i));
            }).build());
        BLOCKS.register(bus);
        ITEMS.register(bus);
        MENUS.register(bus);
        TABS.register(bus);
        SOUNDS.register(bus);
        ENTITIES.register(bus);
        RECIPES.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(LOLI.get(), Mob.createMobAttributes()
            .add(Attributes.ATTACK_DAMAGE, 1000).add(Attributes.FOLLOW_RANGE, 64).add(Attributes.MOVEMENT_SPEED, 0.42).build()));
        bus.addListener((RegisterCapabilitiesEvent e) ->
            e.registerItem(Capabilities.EnergyStorage.ITEM, (stack, context) -> BATTERY, FULL.get()));
        bus.addListener(Actions::register);
        NeoForge.EVENT_BUS.register(Gameplay.class);
        NeoForge.EVENT_BUS.register(Combat.class);
        NeoForge.EVENT_BUS.register(Mining.class);
        NeoForge.EVENT_BUS.register(Interactions.class);
    }

    private static final IEnergyStorage BATTERY = new IEnergyStorage() {
        public int receiveEnergy(int amount, boolean simulate) { return 0; }
        public int extractEnergy(int amount, boolean simulate) { return Math.max(0, amount); }
        public int getEnergyStored() { return Integer.MAX_VALUE; }
        public int getMaxEnergyStored() { return Integer.MAX_VALUE; }
        public boolean canExtract() { return true; }
        public boolean canReceive() { return false; }
    };
}
