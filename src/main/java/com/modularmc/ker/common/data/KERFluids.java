package com.modularmc.ker.common.data;

import com.modularmc.ker.KER;
import com.modularmc.ker.common.fluid.KERFlowingFluid;
import com.modularmc.ker.common.item.KERBucketItem;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.LinkedHashMap;

import static com.modularmc.ker.common.registry.Registration.BLOCKS;
import static com.modularmc.ker.common.registry.Registration.FLUIDS;
import static com.modularmc.ker.common.registry.Registration.ITEMS;

/**
 * 26.4.1 迁移：NeoForge 移除了 FluidType，Minecraft 26.4.1 将源/流动合并为单个 Fluid。
 * 每个流体只注册一个 {@link KERFlowingFluid}；{@code *_SOURCE} / {@code *_FLOWING} 名称为兼容别名。
 */
public class KERFluids {

    public static final LinkedHashMap<String, String> ZH_NAMES = new LinkedHashMap<>();
    public static final LinkedHashMap<String, String> ZH_FLUID_KEYS = new LinkedHashMap<>();
    public static final LinkedHashMap<String, String> EN_NAMES = new LinkedHashMap<>();
    public static final LinkedHashMap<String, String> EN_FLUID_KEYS = new LinkedHashMap<>();

    // ══════════════════════════════════════════════════════════════════
    // Liquid Royal Jelly
    // ══════════════════════════════════════════════════════════════════
    public static final DeferredHolder<Fluid, KERFlowingFluid> LIQUID_ROYAL_JELLY = FLUIDS.register("liquid_royal_jelly", KERFluids::createRoyalJelly);
    public static final DeferredHolder<Fluid, KERFlowingFluid> LIQUID_ROYAL_JELLY_SOURCE = LIQUID_ROYAL_JELLY;
    public static final DeferredHolder<Fluid, KERFlowingFluid> LIQUID_ROYAL_JELLY_FLOWING = LIQUID_ROYAL_JELLY;
    public static final DeferredHolder<Block, LiquidBlock> LIQUID_ROYAL_JELLY_BLOCK = BLOCKS.register("liquid_royal_jelly",
            () -> new LiquidBlock(LIQUID_ROYAL_JELLY.get(), liquidBlockProps("liquid_royal_jelly", 100.0f, 4)));
    public static final DeferredHolder<Item, BucketItem> LIQUID_ROYAL_JELLY_BUCKET = ITEMS.register("liquid_royal_jelly_bucket",
            () -> new KERBucketItem(LIQUID_ROYAL_JELLY.get(), bucketItemProps("liquid_royal_jelly_bucket")));
    static {
        ZH_NAMES.put("liquid_royal_jelly", "蜂王浆");
        ZH_FLUID_KEYS.put("fluid." + KER.MOD_ID + ".liquid_royal_jelly", "蜂王浆");
        EN_NAMES.put("liquid_royal_jelly", "Liquid Royal Jelly");
        EN_FLUID_KEYS.put("fluid." + KER.MOD_ID + ".liquid_royal_jelly", "Liquid Royal Jelly");
    }

    // ══════════════════════════════════════════════════════════════════
    // Liquid Spicy Jelly
    // ══════════════════════════════════════════════════════════════════
    public static final DeferredHolder<Fluid, KERFlowingFluid> LIQUID_SPICY_JELLY = FLUIDS.register("liquid_spicy_jelly", KERFluids::createSpicyJelly);
    public static final DeferredHolder<Fluid, KERFlowingFluid> LIQUID_SPICY_JELLY_SOURCE = LIQUID_SPICY_JELLY;
    public static final DeferredHolder<Fluid, KERFlowingFluid> LIQUID_SPICY_JELLY_FLOWING = LIQUID_SPICY_JELLY;
    public static final DeferredHolder<Block, LiquidBlock> LIQUID_SPICY_JELLY_BLOCK = BLOCKS.register("liquid_spicy_jelly",
            () -> new LiquidBlock(LIQUID_SPICY_JELLY.get(), liquidBlockProps("liquid_spicy_jelly", 100.0f, 4)));
    public static final DeferredHolder<Item, BucketItem> LIQUID_SPICY_JELLY_BUCKET = ITEMS.register("liquid_spicy_jelly_bucket",
            () -> new KERBucketItem(LIQUID_SPICY_JELLY.get(), bucketItemProps("liquid_spicy_jelly_bucket")));
    static {
        ZH_NAMES.put("liquid_spicy_jelly", "香辣蜂王浆");
        ZH_FLUID_KEYS.put("fluid." + KER.MOD_ID + ".liquid_spicy_jelly", "香辣蜂王浆");
        EN_NAMES.put("liquid_spicy_jelly", "Liquid Spicy Jelly");
        EN_FLUID_KEYS.put("fluid." + KER.MOD_ID + ".liquid_spicy_jelly", "Liquid Spicy Jelly");
    }

    // ══════════════════════════════════════════════════════════════════
    // Liquid Honey
    // ══════════════════════════════════════════════════════════════════
    public static final DeferredHolder<Fluid, KERFlowingFluid> LIQUID_HONEY = FLUIDS.register("liquid_honey", KERFluids::createHoney);
    public static final DeferredHolder<Fluid, KERFlowingFluid> LIQUID_HONEY_SOURCE = LIQUID_HONEY;
    public static final DeferredHolder<Fluid, KERFlowingFluid> LIQUID_HONEY_FLOWING = LIQUID_HONEY;
    public static final DeferredHolder<Block, LiquidBlock> LIQUID_HONEY_BLOCK = BLOCKS.register("liquid_honey",
            () -> new LiquidBlock(LIQUID_HONEY.get(), liquidBlockProps("liquid_honey", 100.0f, 2)));
    public static final DeferredHolder<Item, BucketItem> LIQUID_HONEY_BUCKET = ITEMS.register("liquid_honey_bucket",
            () -> new KERBucketItem(LIQUID_HONEY.get(), bucketItemProps("liquid_honey_bucket")));
    static {
        ZH_NAMES.put("liquid_honey", "蜂蜜");
        ZH_FLUID_KEYS.put("fluid." + KER.MOD_ID + ".liquid_honey", "蜂蜜");
        EN_NAMES.put("liquid_honey", "Liquid Honey");
        EN_FLUID_KEYS.put("fluid." + KER.MOD_ID + ".liquid_honey", "Liquid Honey");
    }

    // ══════════════════════════════════════════════════════════════════
    // Liquid XP
    // ══════════════════════════════════════════════════════════════════
    public static final DeferredHolder<Fluid, KERFlowingFluid> LIQUID_XP = FLUIDS.register("liquid_xp", KERFluids::createXp);
    public static final DeferredHolder<Fluid, KERFlowingFluid> LIQUID_XP_SOURCE = LIQUID_XP;
    public static final DeferredHolder<Fluid, KERFlowingFluid> LIQUID_XP_FLOWING = LIQUID_XP;
    public static final DeferredHolder<Block, LiquidBlock> LIQUID_XP_BLOCK = BLOCKS.register("liquid_xp",
            () -> new LiquidBlock(LIQUID_XP.get(), liquidBlockProps("liquid_xp", 1000.0f, 10)));
    public static final DeferredHolder<Item, BucketItem> LIQUID_XP_BUCKET = ITEMS.register("liquid_xp_bucket",
            () -> new KERBucketItem(LIQUID_XP.get(), bucketItemProps("liquid_xp_bucket")));
    static {
        ZH_NAMES.put("liquid_xp", "液态经验");
        ZH_FLUID_KEYS.put("fluid." + KER.MOD_ID + ".liquid_xp", "液态经验");
        EN_NAMES.put("liquid_xp", "Liquid XP");
        EN_FLUID_KEYS.put("fluid." + KER.MOD_ID + ".liquid_xp", "Liquid XP");
    }

    // ══════════════════════════════════════════════════════════════════
    // Liquid Bizarrerie
    // ══════════════════════════════════════════════════════════════════
    public static final DeferredHolder<Fluid, KERFlowingFluid> LIQUID_BIZARRERIE = FLUIDS.register("liquid_bizarrerie", KERFluids::createBizarrerie);
    public static final DeferredHolder<Fluid, KERFlowingFluid> LIQUID_BIZARRERIE_SOURCE = LIQUID_BIZARRERIE;
    public static final DeferredHolder<Fluid, KERFlowingFluid> LIQUID_BIZARRERIE_FLOWING = LIQUID_BIZARRERIE;
    public static final DeferredHolder<Block, LiquidBlock> LIQUID_BIZARRERIE_BLOCK = BLOCKS.register("liquid_bizarrerie",
            () -> new LiquidBlock(LIQUID_BIZARRERIE.get(), liquidBlockProps("liquid_bizarrerie", 5000.0f, 15)));
    public static final DeferredHolder<Item, BucketItem> LIQUID_BIZARRERIE_BUCKET = ITEMS.register("liquid_bizarrerie_bucket",
            () -> new KERBucketItem(LIQUID_BIZARRERIE.get(), bucketItemProps("liquid_bizarrerie_bucket")));
    static {
        ZH_NAMES.put("liquid_bizarrerie", "奇异物质");
        ZH_FLUID_KEYS.put("fluid." + KER.MOD_ID + ".liquid_bizarrerie", "奇异物质");
        EN_NAMES.put("liquid_bizarrerie", "Liquid Bizarrerie");
        EN_FLUID_KEYS.put("fluid." + KER.MOD_ID + ".liquid_bizarrerie", "Liquid Bizarrerie");
    }

    // ══════════════════════════════════════════════════════════════════
    // Compatibility helpers
    // ══════════════════════════════════════════════════════════════════

    public static Fluid LIQUID_XP_FLOWING_FLUID() {
        return LIQUID_XP.get();
    }

    public static Fluid LIQUID_BIZARRERIE_FLOWING_FLUID() {
        return LIQUID_BIZARRERIE.get();
    }

    // ══════════════════════════════════════════════════════════════════
    // Shared properties builders
    // ══════════════════════════════════════════════════════════════════

    private static Fluid.Properties fluidProps(String name, int lightLevel, float temperature, float explosionResistance) {
        return Fluid.Properties.of()
                .descriptionId("fluid." + KER.MOD_ID + "." + name)
                .lightEmission(lightLevel)
                .explosionResistance(explosionResistance)
                .bucketItem(ResourceKey.create(Registries.ITEM,
                        Identifier.fromNamespaceAndPath(KER.MOD_ID, name + "_bucket")))
                .soundEvent(SoundEvents.BOTTLE_FILL)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BOTTLE_EMPTY);
    }

    private static BlockBehaviour.Properties liquidBlockProps(String name, float explosionResistance, int lightLevel) {
        var key = ResourceKey.create(Registries.BLOCK,
                Identifier.fromNamespaceAndPath(KER.MOD_ID, name));
        return BlockBehaviour.Properties.of()
                .setId(key)
                .replaceable()
                .noCollision()
                .liquid()
                .strength(explosionResistance)
                .lightLevel(s -> lightLevel)
                .pushReaction(PushReaction.POPPED)
                .noLootTable();
    }

    private static Item.Properties bucketItemProps(String name) {
        var key = ResourceKey.create(Registries.ITEM,
                Identifier.fromNamespaceAndPath(KER.MOD_ID, name));
        return new Item.Properties()
                .setId(key)
                .stacksTo(1);
    }

    private static KERFlowingFluid createRoyalJelly() {
        return new KERFlowingFluid(fluidProps("liquid_royal_jelly", 4, 300.0f, 100.0f), () -> LIQUID_ROYAL_JELLY_BLOCK.get(), 4, 2, 10);
    }

    private static KERFlowingFluid createSpicyJelly() {
        return new KERFlowingFluid(fluidProps("liquid_spicy_jelly", 4, 300.0f, 100.0f), () -> LIQUID_SPICY_JELLY_BLOCK.get(), 4, 2, 10);
    }

    private static KERFlowingFluid createHoney() {
        return new KERFlowingFluid(fluidProps("liquid_honey", 2, 350.0f, 100.0f), () -> LIQUID_HONEY_BLOCK.get(), 2, 1, 10);
    }

    private static KERFlowingFluid createXp() {
        return new KERFlowingFluid(fluidProps("liquid_xp", 10, 100.0f, 1000.0f), () -> LIQUID_XP_BLOCK.get(), 6, 1, 10);
    }

    private static KERFlowingFluid createBizarrerie() {
        return new KERFlowingFluid(fluidProps("liquid_bizarrerie", 15, -500.0f, 5000.0f), () -> LIQUID_BIZARRERIE_BLOCK.get(), 4, 2, 10);
    }

    public static void init() {}
}
