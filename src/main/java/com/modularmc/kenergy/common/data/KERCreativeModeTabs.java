package com.modularmc.kenergy.common.data;

import com.modularmc.kenergy.KER;
import com.modularmc.kenergy.api.data.MachineAvailability;

import net.mcexpanded.fancytabsections.FancyTabSections;
import net.mcexpanded.fancytabsections.Section.SectionColored;
import net.mcexpanded.fancytabsections.TabSettings;
import net.mcexpanded.fancytabsections.creativetab.ConglomerateOfItems;
import net.mcexpanded.fancytabsections.creativetab.ExpandableSlot;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.ItemEntry;
import com.tterrag.registrate.util.entry.RegistryEntry;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

import static com.modularmc.kenergy.common.registry.Registration.REGISTRATE;

public class KERCreativeModeTabs {

    public static final LinkedHashMap<String, String> ZH_NAMES = new LinkedHashMap<>();

    public static RegistryEntry<CreativeModeTab, CreativeModeTab> MAIN_TAB;

    public static final ResourceLocation MAIN_TAB_ID = KER.id("main");

    /** Icon source: every block carrying the generated {@code kenergyengineering:machines} tag. */
    private static final long ICON_ROTATE_INTERVAL_MS = 2000L;

    static {
        MAIN_TAB = REGISTRATE
                .defaultCreativeTab("main",
                        builder -> builder.icon(KERCreativeModeTabs::rotatingMachineIcon)
                                .title(Component.translatable("itemGroup." + KER.MOD_ID + ".main"))
                                .displayItems((params, output) -> {}))
                .register();
    }

    private static ItemStack rotatingMachineIcon() {
        var tag = BuiltInRegistries.BLOCK.getTag(KERTags.MACHINES);
        if (tag.isEmpty()) return ItemStack.EMPTY;
        List<Block> blocks = new ArrayList<>();
        tag.get().forEach(holder -> {
            if (MachineAvailability.isEnabled(holder.value().defaultBlockState())) {
                blocks.add(holder.value());
            }
        });
        if (blocks.isEmpty()) return ItemStack.EMPTY;
        int index = (int) ((System.currentTimeMillis() / ICON_ROTATE_INTERVAL_MS) % blocks.size());
        return new ItemStack(blocks.get(index));
    }

    // ── Section IDs ────────────────────────────────────────────────
    public static final ResourceLocation BLOCKS_SECTION = KER.id("blocks");
    public static final ResourceLocation MACHINES_SECTION = KER.id("machines");
    public static final ResourceLocation ITEMS_SECTION = KER.id("items");
    public static final ResourceLocation TOOLS_SECTION = KER.id("tools");

    private static void addItem(SectionColored section, ItemEntry<? extends Item> item) {
        section.add(() -> new ItemStack(item.get()));
    }

    private static void addBlock(SectionColored section, BlockEntry<? extends Block> block) {
        section.add(() -> new ItemStack(block.get()));
    }

    /**
     * 创造标签页内容生成完成后移除被禁用的机器；挂在 LOWEST 优先级，保证在
     * FancyTabSections 填充完预设分区之后执行。
     */
    public static void onBuildTabContents(net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent event) {
        if (!MAIN_TAB_ID.equals(event.getTabKey().location())) return;
        for (var def : com.modularmc.kenergy.api.machine.KERMachines.all()) {
            if (def.builtIn() || def.blockId() == null) continue;
            Block block = BuiltInRegistries.BLOCK.get(def.blockId());
            if (block == null || block == net.minecraft.world.level.block.Blocks.AIR) continue;
            if (!MachineAvailability.isEnabled(block.defaultBlockState())) continue;
            ItemStack stack = new ItemStack(block);
            if (!stack.isEmpty()) event.accept(stack, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
        }
        List<ItemStack> disabled = new ArrayList<>();
        for (ItemStack stack : event.getParentEntries()) {
            if (!MachineAvailability.isEnabled(stack)) disabled.add(stack);
        }
        for (ItemStack stack : event.getSearchEntries()) {
            if (!MachineAvailability.isEnabled(stack)) disabled.add(stack);
        }
        for (ItemStack stack : disabled) {
            event.remove(stack, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
        }
    }

    /** Adds one collapsible group using Fancy Tab Sections' native {@link ExpandableSlot}. */
    private static void addGroup(SectionColored section, String groupKey,
                                 List<? extends ItemEntry<? extends Item>> members) {
        if (members.isEmpty()) return;
        ConglomerateOfItems group = ConglomerateOfItems.create();
        for (ItemEntry<? extends Item> member : members) {
            group.add(() -> new ItemStack(member.get()));
        }
        ItemEntry<? extends Item> icon = members.getFirst();
        ExpandableSlot slot = new ExpandableSlot(group)
                .setTitle(Component.translatable("creative_group." + KER.MOD_ID + "." + groupKey))
                .setIcon(() -> new ItemStack(icon.get()));
        section.add(slot);
    }

    private static List<ItemEntry<? extends Item>> materialGroup(String category) {
        List<ItemEntry<? extends Item>> members = new ArrayList<>();
        for (ItemEntry<? extends Item> entry : KERItems.MATERIAL_VARIANTS) {
            if (entry.getId().getPath().endsWith("_" + category)) {
                members.add(entry);
            }
        }
        return members;
    }

    /**
     * Builds the four section banners for the single creative tab. Called from
     * {@code CommonProxy.init} during mod construction, before creative tab
     * contents are evaluated.
     */
    public static void init() {
        FancyTabSections.setTabSettings(MAIN_TAB_ID, new TabSettings().setTitleColor(0xFFFFFFFF));

        // Blocks: ores + storage blocks
        SectionColored blocks = new SectionColored(BLOCKS_SECTION)
                .setTitle(Component.translatable("section." + KER.MOD_ID + ".blocks"))
                .setBannerColor(0xFF3B4A5C)
                .setBannerBorderColor(0xFF7DA7D9)
                .setTextColor(0xFFFFFFFF);
        addBlock(blocks, KERBlocks.TIN_ORE);
        addBlock(blocks, KERBlocks.NICKEL_ORE);
        addBlock(blocks, KERBlocks.DEEP_TIN_ORE);
        addBlock(blocks, KERBlocks.DEEP_NICKEL_ORE);
        addBlock(blocks, KERBlocks.TIN_BLOCK);
        addBlock(blocks, KERBlocks.NICKEL_BLOCK);
        addBlock(blocks, KERBlocks.POWERED_TIN_BLOCK);
        addBlock(blocks, KERBlocks.CHLORIUM_BLOCK);
        addBlock(blocks, KERBlocks.RAW_TIN_BLOCK);
        addBlock(blocks, KERBlocks.RAW_NICKEL_BLOCK);
        FancyTabSections.addSection(MAIN_TAB_ID, blocks);

        // Machines, engines, cables, pipes, cells, channels
        SectionColored machines = new SectionColored(MACHINES_SECTION)
                .setTitle(Component.translatable("section." + KER.MOD_ID + ".machines"))
                .setBannerColor(0xFF3A3A3A)
                .setBannerBorderColor(0xFFB87333)
                .setTextColor(0xFFFFFFFF);
        addBlock(machines, KERBlocks.MACHINE_SMELTER);
        addBlock(machines, KERBlocks.MACHINE_PULVERIZER);
        addBlock(machines, KERBlocks.MACHINE_COMPRESSOR);
        addBlock(machines, KERBlocks.MACHINE_REFINER);
        addBlock(machines, KERBlocks.MACHINE_INDUCTION_FURNACE);
        addBlock(machines, KERBlocks.MACHINE_PSIONICANT);
        addBlock(machines, KERBlocks.MACHINE_BEACON);
        addBlock(machines, KERBlocks.MACHINE_MOB_RIPPER);
        addBlock(machines, KERBlocks.MACHINE_QUARRY);
        addBlock(machines, KERBlocks.MACHINE_ENCHFLU);
        addBlock(machines, KERBlocks.MACHINE_CONDENSER);
        addBlock(machines, KERBlocks.MACHINE_FARM);
        addBlock(machines, KERBlocks.MACHINE_BLOCK_BREAKER);
        addBlock(machines, KERBlocks.MACHINE_BLOCK_FORMER);
        addBlock(machines, KERBlocks.MACHINE_COOLER);
        addBlock(machines, KERBlocks.ENGINE_EXTRACTION);
        addBlock(machines, KERBlocks.ENGINE_METAL);
        addBlock(machines, KERBlocks.ENGINE_BIOMASS);
        addBlock(machines, KERBlocks.ENGINE_SOLAR);
        addBlock(machines, KERBlocks.CABLE);
        addBlock(machines, KERBlocks.CABLE_QUARTZ);
        addBlock(machines, KERBlocks.CABLE_AZURE);
        addBlock(machines, KERBlocks.CABLE_STAR);
        addBlock(machines, KERBlocks.PIPE);
        addBlock(machines, KERBlocks.PIPE_WHITE);
        addBlock(machines, KERBlocks.PIPE_BLACK);
        addBlock(machines, KERBlocks.CELL);
        addBlock(machines, KERBlocks.CREATIVE_CELL);
        addBlock(machines, KERBlocks.CHANNEL_ENERGY);
        addBlock(machines, KERBlocks.CHANNEL_ITEM);
        addBlock(machines, KERBlocks.CHANNEL_FLUID);
        FancyTabSections.addSection(MAIN_TAB_ID, machines);

        // Items: material variants, raw materials, components, buckets
        SectionColored items = new SectionColored(ITEMS_SECTION)
                .setTitle(Component.translatable("section." + KER.MOD_ID + ".items"))
                .setBannerColor(0xFF4B3F2A)
                .setBannerBorderColor(0xFFD4AF37)
                .setTextColor(0xFFFFFFFF);
        addGroup(items, "materials_dust", materialGroup("dust"));
        addGroup(items, "materials_ingot", materialGroup("ingot"));
        addGroup(items, "materials_nugget", materialGroup("nugget"));
        addGroup(items, "materials_plate", materialGroup("plate"));
        addGroup(items, "materials_gear", materialGroup("gear"));
        addGroup(items, "materials_rod", materialGroup("rod"));
        addGroup(items, "materials_wire", materialGroup("wire"));
        addItem(items, KERItems.RAW_TIN);
        addItem(items, KERItems.RAW_NICKEL);
        addItem(items, KERItems.REDSTONE_CONDUCTOR);
        addItem(items, KERItems.REDSTONE_CONVERTER);
        addItem(items, KERItems.REDSTONE_STORER);
        addItem(items, KERItems.INDIGO);
        addItem(items, KERItems.AZURE_GLASS);
        addItem(items, KERItems.BIZARRERIE);
        addItem(items, KERItems.REDSTONE_AI);
        addItem(items, KERItems.REDSTONE_AI_ADVANCED);
        addItem(items, KERItems.HYDRAULIC_WIDGET);
        addItem(items, KERItems.DETECTOR);
        addItem(items, KERItems.ROYAL_JELLY);
        addItem(items, KERItems.SPICY_JELLY);
        ConglomerateOfItems bucketGroup = ConglomerateOfItems.create();
        for (String fluid : List.of(
                "liquid_royal_jelly",
                "liquid_spicy_jelly",
                "liquid_honey",
                "liquid_xp",
                "liquid_bizarrerie")) {
            bucketGroup.add(() -> KERFluids.bucketOf(fluid));
        }
        ExpandableSlot bucketSlot = new ExpandableSlot(bucketGroup)
                .setTitle(Component.translatable("creative_group." + KER.MOD_ID + ".fluid_buckets"))
                .setIcon(() -> KERFluids.bucketOf("liquid_royal_jelly"));
        items.add(bucketSlot);
        FancyTabSections.addSection(MAIN_TAB_ID, items);

        // Tools: moulds, tools, upgrade cards
        SectionColored tools = new SectionColored(TOOLS_SECTION)
                .setTitle(Component.translatable("section." + KER.MOD_ID + ".tools"))
                .setBannerColor(0xFF3A2A4A)
                .setBannerBorderColor(0xFFB07CFF)
                .setTextColor(0xFFFFFFFF);
        addGroup(tools, "moulds", List.of(
                KERItems.MOULD_BLANK,
                KERItems.MOULD_GEAR,
                KERItems.MOULD_PLATE,
                KERItems.MOULD_ROD,
                KERItems.MOULD_STRING,
                KERItems.MOULD_COMPRESSED_SMALL,
                KERItems.MOULD_COMPRESSED_LARGE,
                KERItems.MOULD_SPLIT,
                KERItems.MOULD_COIN,
                KERItems.MOULD_DENSE_PLATE));
        addItem(tools, KERItems.SPANNER);
        addItem(tools, KERItems.ENERGY_CAPACITY);
        addItem(tools, KERItems.CHANNEL_CONNECTOR);
        addGroup(tools, "upgrade_core", List.of(
                KERItems.AUGMENTED_LEVELUP,
                KERItems.POWERED_LEVELUP,
                KERItems.RELIC_LEVELUP));
        addGroup(tools, "upgrade_special", List.of(
                KERItems.PHOTOSYN_LEVELUP,
                KERItems.RANGE_LEVELUP,
                KERItems.SMOKE_LEVELUP,
                KERItems.BLAST_LEVELUP,
                KERItems.POTION_LEVELUP,
                KERItems.STREAM_LEVELUP,
                KERItems.KNOWLEDGE_LEVELUP,
                KERItems.ICE_LEVELUP,
                KERItems.MAGMA_LEVELUP,
                KERItems.MINERAL_LEVELUP,
                KERItems.PRESS_LEVELUP,
                KERItems.FILTER_LEVELUP,
                KERItems.ODDGROWTH_LEVELUP,
                KERItems.RESPROUT_LEVELUP));
        addGroup(tools, "upgrade_numeric", List.of(
                KERItems.EFFICIENCY_LEVELUP,
                KERItems.EFFICIENCY_LEVELUP_2,
                KERItems.EFFICIENCY_LEVELUP_3,
                KERItems.PARALLEL_LEVELUP,
                KERItems.PARALLEL_LEVELUP_2,
                KERItems.PARALLEL_LEVELUP_3,
                KERItems.DURATION_LEVELUP,
                KERItems.DURATION_LEVELUP_2,
                KERItems.DURATION_LEVELUP_3,
                KERItems.SPEED_LEVELUP,
                KERItems.SPEED_LEVELUP_2,
                KERItems.SPEED_LEVELUP_3,
                KERItems.ENERGY_EXPAND_LEVELUP,
                KERItems.ENERGY_EXPAND_LEVELUP_2,
                KERItems.ENERGY_EXPAND_LEVELUP_3,
                KERItems.FLUID_EXPAND_LEVELUP,
                KERItems.FLUID_EXPAND_LEVELUP_2,
                KERItems.FLUID_EXPAND_LEVELUP_3));
        FancyTabSections.addSection(MAIN_TAB_ID, tools);
    }

    // ── Title / section / creative group translations ─────────────
    static {
        addLang("itemGroup", "main", "Kenergy Engineering: Retechnicalized", "科能工程:再技术化");

        addLang("section", "blocks", "Ores & Storage", "矿石与存储方块");
        addLang("section", "machines", "Machines & Logistics", "机器与物流");
        addLang("section", "items", "Materials & Components", "材料与组件");
        addLang("section", "tools", "Moulds, Tools & Upgrades", "模具、工具与升级");

        addLang("creative_group", "materials_dust", "Dusts", "粉末");
        addLang("creative_group", "materials_ingot", "Ingots", "锭");
        addLang("creative_group", "materials_nugget", "Nuggets", "粒");
        addLang("creative_group", "materials_plate", "Plates", "板");
        addLang("creative_group", "materials_gear", "Gears", "齿轮");
        addLang("creative_group", "materials_rod", "Rods", "杆");
        addLang("creative_group", "materials_wire", "Wires", "线");
        addLang("creative_group", "moulds", "Moulds", "模具");
        addLang("creative_group", "upgrade_core", "Core Upgrades", "核心升级");
        addLang("creative_group", "upgrade_special", "Function Upgrades", "功能升级");
        addLang("creative_group", "upgrade_numeric", "Numeric Upgrades", "数值升级");
        addLang("creative_group", "fluid_buckets", "Fluid Buckets", "流体桶");
    }

    private static void addLang(String prefix, String path, String en, String zh) {
        REGISTRATE.addLang(prefix, KER.id(path), en);
        ZH_NAMES.put(prefix + "." + KER.MOD_ID + "." + path, zh);
    }
}
