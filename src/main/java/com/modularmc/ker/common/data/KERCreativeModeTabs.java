package com.modularmc.ker.common.data;

import com.modularmc.ker.KER;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.LinkedHashMap;

import static com.modularmc.ker.common.registry.Registration.CREATIVE_TABS;

public class KERCreativeModeTabs {

    public static final LinkedHashMap<String, String> ZH_NAMES = new LinkedHashMap<>();
    public static final LinkedHashMap<String, String> EN_NAMES = new LinkedHashMap<>();

    // ── Tab entries ────────────────────────────────────────────────
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> BLOCK_TAB = CREATIVE_TABS.register("block", () -> CreativeModeTab.builder()
            .icon(() -> new ItemStack(KERBlocks.TIN_BLOCK.get()))
            .title(Component.translatable("itemGroup." + KER.MOD_ID + ".block"))
            .displayItems((params, output) -> {
                // Ores
                output.accept(KERBlocks.TIN_ORE.get());
                output.accept(KERBlocks.NICKEL_ORE.get());
                output.accept(KERBlocks.DEEP_TIN_ORE.get());
                output.accept(KERBlocks.DEEP_NICKEL_ORE.get());
                // Storage blocks
                output.accept(KERBlocks.TIN_BLOCK.get());
                output.accept(KERBlocks.NICKEL_BLOCK.get());
                output.accept(KERBlocks.POWERED_TIN_BLOCK.get());
                output.accept(KERBlocks.CHLORIUM_BLOCK.get());
                output.accept(KERBlocks.RAW_TIN_BLOCK.get());
                output.accept(KERBlocks.RAW_NICKEL_BLOCK.get());
            })
            .build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MACHINE_TAB = CREATIVE_TABS.register("machine", () -> CreativeModeTab.builder()
            .icon(() -> new ItemStack(KERBlocks.MACHINE_SMELTER.get()))
            .title(Component.translatable("itemGroup." + KER.MOD_ID + ".machine"))
            .displayItems((params, output) -> {
                // Machines
                output.accept(KERBlocks.MACHINE_SMELTER.get());
                output.accept(KERBlocks.MACHINE_PULVERIZER.get());
                output.accept(KERBlocks.MACHINE_COMPRESSOR.get());
                output.accept(KERBlocks.MACHINE_REFINER.get());
                output.accept(KERBlocks.MACHINE_INDUCTION_FURNACE.get());
                output.accept(KERBlocks.MACHINE_PSIONICANT.get());
                output.accept(KERBlocks.MACHINE_BEACON.get());
                output.accept(KERBlocks.MACHINE_MOB_RIPPER.get());
                output.accept(KERBlocks.MACHINE_QUARRY.get());
                output.accept(KERBlocks.MACHINE_ENCHFLU.get());
                output.accept(KERBlocks.MACHINE_CONDENSER.get());
                output.accept(KERBlocks.MACHINE_FARM.get());
                output.accept(KERBlocks.MACHINE_BLOCK_BREAKER.get());
                output.accept(KERBlocks.MACHINE_BLOCK_FORMER.get());
                output.accept(KERBlocks.MACHINE_COOLER.get());
                // Engines
                output.accept(KERBlocks.ENGINE_EXTRACTION.get());
                output.accept(KERBlocks.ENGINE_METAL.get());
                output.accept(KERBlocks.ENGINE_BIOMASS.get());
                output.accept(KERBlocks.ENGINE_SOLAR.get());
                // Cables
                output.accept(KERBlocks.CABLE.get());
                output.accept(KERBlocks.CABLE_QUARTZ.get());
                output.accept(KERBlocks.CABLE_AZURE.get());
                output.accept(KERBlocks.CABLE_STAR.get());
                // Pipes
                output.accept(KERBlocks.PIPE.get());
                output.accept(KERBlocks.PIPE_WHITE.get());
                output.accept(KERBlocks.PIPE_BLACK.get());
                // Cells
                output.accept(KERBlocks.CELL.get());
                output.accept(KERBlocks.CREATIVE_CELL.get());
                // Channels
                output.accept(KERBlocks.CHANNEL_ENERGY.get());
                output.accept(KERBlocks.CHANNEL_ITEM.get());
                output.accept(KERBlocks.CHANNEL_FLUID.get());
            })
            .build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ITEM_TAB = CREATIVE_TABS.register("item", () -> CreativeModeTab.builder()
            .icon(() -> new ItemStack(KERItems.REDSTONE_AI_ADVANCED.get()))
            .title(Component.translatable("itemGroup." + KER.MOD_ID + ".item"))
            .displayItems((params, output) -> {
                // Material variants (dusts/ingots/nuggets/plates/gears/rods/wires)
                for (var holder : KERItems.getMaterialVariantHolders()) {
                    output.accept(holder.get());
                }
                // Raw materials
                output.accept(KERItems.RAW_TIN.get());
                output.accept(KERItems.RAW_NICKEL.get());
                // Crafting components
                output.accept(KERItems.REDSTONE_CONDUCTOR.get());
                output.accept(KERItems.REDSTONE_CONVERTER.get());
                output.accept(KERItems.REDSTONE_STORER.get());
                output.accept(KERItems.INDIGO.get());
                output.accept(KERItems.AZURE_GLASS.get());
                output.accept(KERItems.BIZARRERIE.get());
                output.accept(KERItems.REDSTONE_AI.get());
                output.accept(KERItems.REDSTONE_AI_ADVANCED.get());
                output.accept(KERItems.HYDRAULIC_WIDGET.get());
                output.accept(KERItems.DETECTOR.get());
                output.accept(KERItems.ROYAL_JELLY.get());
                output.accept(KERItems.SPICY_JELLY.get());
                // Fluid buckets
                output.accept(KERFluids.LIQUID_ROYAL_JELLY_BUCKET.get());
                output.accept(KERFluids.LIQUID_SPICY_JELLY_BUCKET.get());
                output.accept(KERFluids.LIQUID_HONEY_BUCKET.get());
                output.accept(KERFluids.LIQUID_XP_BUCKET.get());
                output.accept(KERFluids.LIQUID_BIZARRERIE_BUCKET.get());
            })
            .build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TOOL_TAB = CREATIVE_TABS.register("tool", () -> CreativeModeTab.builder()
            .icon(() -> new ItemStack(KERItems.MOULD_GEAR.get()))
            .title(Component.translatable("itemGroup." + KER.MOD_ID + ".tool"))
            .displayItems((params, output) -> {
                // Moulds
                output.accept(KERItems.MOULD_BLANK.get());
                output.accept(KERItems.MOULD_GEAR.get());
                output.accept(KERItems.MOULD_PLATE.get());
                output.accept(KERItems.MOULD_ROD.get());
                output.accept(KERItems.MOULD_STRING.get());
                output.accept(KERItems.MOULD_COMPRESSED_SMALL.get());
                output.accept(KERItems.MOULD_COMPRESSED_LARGE.get());
                output.accept(KERItems.MOULD_SPLIT.get());
                output.accept(KERItems.MOULD_COIN.get());
                output.accept(KERItems.MOULD_DENSE_PLATE.get());
                // Tools
                output.accept(KERItems.SPANNER.get());
                output.accept(KERItems.ENERGY_CAPACITY.get());
                output.accept(KERItems.CHANNEL_CONNECTOR.get());
                // Upgrades
                output.accept(KERItems.AUGMENTED_LEVELUP.get());
                output.accept(KERItems.POWERED_LEVELUP.get());
                output.accept(KERItems.RELIC_LEVELUP.get());
                output.accept(KERItems.PHOTOSYN_LEVELUP.get());
                output.accept(KERItems.RANGE_LEVELUP.get());
                output.accept(KERItems.SMOKE_LEVELUP.get());
                output.accept(KERItems.BLAST_LEVELUP.get());
                output.accept(KERItems.POTION_LEVELUP.get());
                output.accept(KERItems.STREAM_LEVELUP.get());
                output.accept(KERItems.KNOWLEDGE_LEVELUP.get());
                output.accept(KERItems.ICE_LEVELUP.get());
                output.accept(KERItems.MAGMA_LEVELUP.get());
                output.accept(KERItems.MINERAL_LEVELUP.get());
                output.accept(KERItems.PRESS_LEVELUP.get());
                output.accept(KERItems.FILTER_LEVELUP.get());
                output.accept(KERItems.ODDGROWTH_LEVELUP.get());
                output.accept(KERItems.RESPROUT_LEVELUP.get());
                output.accept(KERItems.EFFICIENCY_LEVELUP.get());
                output.accept(KERItems.EFFICIENCY_LEVELUP_2.get());
                output.accept(KERItems.EFFICIENCY_LEVELUP_3.get());
                output.accept(KERItems.PARALLEL_LEVELUP.get());
                output.accept(KERItems.PARALLEL_LEVELUP_2.get());
                output.accept(KERItems.PARALLEL_LEVELUP_3.get());
                output.accept(KERItems.DURATION_LEVELUP.get());
                output.accept(KERItems.DURATION_LEVELUP_2.get());
                output.accept(KERItems.DURATION_LEVELUP_3.get());
                output.accept(KERItems.SPEED_LEVELUP.get());
                output.accept(KERItems.SPEED_LEVELUP_2.get());
                output.accept(KERItems.SPEED_LEVELUP_3.get());
                output.accept(KERItems.ENERGY_EXPAND_LEVELUP.get());
                output.accept(KERItems.ENERGY_EXPAND_LEVELUP_2.get());
                output.accept(KERItems.ENERGY_EXPAND_LEVELUP_3.get());
                output.accept(KERItems.FLUID_EXPAND_LEVELUP.get());
                output.accept(KERItems.FLUID_EXPAND_LEVELUP_2.get());
                output.accept(KERItems.FLUID_EXPAND_LEVELUP_3.get());
            })
            .build());

    // ── Title translations ────────────────────────────────────────
    static {
        ZH_NAMES.put("itemGroup." + KER.MOD_ID + ".block", "科能工程:再技术化 | 方块");
        ZH_NAMES.put("itemGroup." + KER.MOD_ID + ".machine", "科能工程:再技术化 | 机器");
        ZH_NAMES.put("itemGroup." + KER.MOD_ID + ".item", "科能工程:再技术化 | 物品");
        ZH_NAMES.put("itemGroup." + KER.MOD_ID + ".tool", "科能工程:再技术化 | 工具");
        EN_NAMES.put("itemGroup." + KER.MOD_ID + ".block", "Kenergy Engineering: Retechnicalized - Blocks");
        EN_NAMES.put("itemGroup." + KER.MOD_ID + ".machine", "Kenergy Engineering: Retechnicalized - Machines");
        EN_NAMES.put("itemGroup." + KER.MOD_ID + ".item", "Kenergy Engineering: Retechnicalized - Items");
        EN_NAMES.put("itemGroup." + KER.MOD_ID + ".tool", "Kenergy Engineering: Retechnicalized - Tools");
    }

    public static void init() {}
}
