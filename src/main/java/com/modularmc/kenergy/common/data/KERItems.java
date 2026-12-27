package com.modularmc.kenergy.common.data;

import com.modularmc.kenergy.common.item.ChannelConnectorItem;
import com.modularmc.kenergy.common.item.EnergyUnitItem;
import com.modularmc.kenergy.common.item.SpannerItem;
import com.modularmc.kenergy.common.item.upgrades.*;

import net.minecraft.world.item.Item;

import com.tterrag.registrate.util.entry.ItemEntry;
import com.tterrag.registrate.util.nullness.NonNullFunction;

import static com.modularmc.kenergy.common.registry.Registration.REGISTRATE;

public class KERItems {

    public static final java.util.LinkedHashMap<String, String> ZH_NAMES = new java.util.LinkedHashMap<>();
    public static final java.util.LinkedHashMap<String, String> EN_NAMES = new java.util.LinkedHashMap<>();
    /** 批量注册的材料变体，供创造标签页按形态分组。 */
    public static final java.util.List<ItemEntry<? extends Item>> MATERIAL_VARIANTS = new java.util.ArrayList<>();

    static {
        REGISTRATE.creativeModeTab(() -> KERCreativeModeTabs.MAIN_TAB);
    }

    // === Bulk material variant registration ===
    static {
        // --- Dusts ---
        registerVariants("dust", "Dust", "粉",
                Mat.IRON, Mat.GOLD, Mat.COPPER, Mat.TIN, Mat.NICKEL, Mat.POWERED_TIN, Mat.CHLORIUM,
                Mat.NETHERITE, Mat.DIAMOND, Mat.EMERALD, Mat.LAPIS, Mat.QUARTZ, Mat.AMETHYST,
                Mat.MUSHRIUM, Mat.STARLIGHT);

        // --- Ingots ---
        registerVariants("ingot", "Ingot", "锭",
                Mat.TIN, Mat.NICKEL, Mat.POWERED_TIN, Mat.CHLORIUM,
                Mat.MUSHRIUM);

        // --- Nuggets ---
        registerVariants("nugget", "Nugget", "粒",
                Mat.TIN, Mat.NICKEL, Mat.POWERED_TIN, Mat.CHLORIUM,
                Mat.COPPER,
                Mat.NETHERITE, Mat.DIAMOND, Mat.EMERALD, Mat.LAPIS, Mat.QUARTZ,
                Mat.MUSHRIUM);

        // --- Plates ---
        registerVariants("plate", "Plate", "板",
                Mat.IRON, Mat.GOLD, Mat.COPPER, Mat.TIN, Mat.NICKEL, Mat.POWERED_TIN, Mat.CHLORIUM,
                Mat.NETHERITE, Mat.DIAMOND, Mat.EMERALD, Mat.LAPIS, Mat.QUARTZ, Mat.AMETHYST, Mat.REDSTONE,
                Mat.MUSHRIUM);

        // --- Gears ---
        registerVariants("gear", "Gear", "齿轮",
                Mat.IRON, Mat.GOLD, Mat.COPPER, Mat.TIN, Mat.NICKEL, Mat.POWERED_TIN, Mat.CHLORIUM,
                Mat.NETHERITE, Mat.DIAMOND, Mat.EMERALD, Mat.LAPIS, Mat.QUARTZ, Mat.AMETHYST, Mat.REDSTONE,
                Mat.MUSHRIUM);

        // --- Rods ---
        registerVariants("rod", "Rod", "杆",
                Mat.IRON, Mat.GOLD, Mat.COPPER, Mat.TIN, Mat.NICKEL, Mat.POWERED_TIN, Mat.CHLORIUM,
                Mat.NETHERITE, Mat.MUSHRIUM);

        // --- Wires ---
        registerVariants("wire", "Wire", "线",
                Mat.IRON, Mat.GOLD, Mat.COPPER, Mat.TIN, Mat.NICKEL, Mat.POWERED_TIN, Mat.CHLORIUM,
                Mat.NETHERITE, Mat.MUSHRIUM);
    }

    // Raw Materials
    public static final ItemEntry<Item> RAW_TIN = texturedItem("raw_tin", "Raw Tin", "粗锡", "item/material/raw/raw_tin");
    public static final ItemEntry<Item> RAW_NICKEL = texturedItem("raw_nickel", "Raw Nickel", "粗镍", "item/material/raw/raw_nickel");

    // Crafting Components
    public static final ItemEntry<Item> REDSTONE_CONDUCTOR = texturedItem("redstone_conductor", "Redstone Conductor", "红石传导元件", "item/crafting/redstone_conductor");
    public static final ItemEntry<Item> REDSTONE_CONVERTER = texturedItem("redstone_converter", "Redstone Converter", "红石转化元件", "item/crafting/redstone_converter");
    public static final ItemEntry<Item> REDSTONE_STORER = texturedItem("redstone_storer", "Redstone Storer", "红石转存元件", "item/crafting/redstone_storer");
    public static final ItemEntry<Item> INDIGO = texturedItem("indigo", "Indigo", "靛青", "item/crafting/indigo");
    public static final ItemEntry<Item> AZURE_GLASS = texturedItem("azure_glass", "Azure Glass", "琉璃", "item/crafting/azure_glass");
    public static final ItemEntry<Item> BIZARRERIE = texturedItem("bizarrerie", "Bizarrerie", "奇异物质", "item/crafting/bizarrerie");
    public static final ItemEntry<Item> REDSTONE_AI = texturedItem("redstone_ai", "Redstone AI", "红石智能芯片", "item/crafting/redstone_ai");
    public static final ItemEntry<Item> REDSTONE_AI_ADVANCED = texturedItem("redstone_ai_advanced", "Advanced Redstone AI", "自律红石智能芯片", "item/crafting/redstone_ai_advanced");
    public static final ItemEntry<Item> HYDRAULIC_WIDGET = texturedItem("hydraulic_widget", "Hydraulic Widget", "液压组件", "item/crafting/hydraulic_widget");
    public static final ItemEntry<Item> DETECTOR = texturedItem("detector", "Detector", "反射探测仪", "item/crafting/detector");

    public static final ItemEntry<Item> ROYAL_JELLY = texturedItem("royal_jelly", "Royal Jelly", "蜂王浆", "item/royal_jelly");
    public static final ItemEntry<Item> SPICY_JELLY = texturedItem("spicy_jelly", "Spicy Jelly", "香辣蜂王浆", "item/spicy_jelly");

    // === Moulds ===
    static {
        REGISTRATE.creativeModeTab(() -> KERCreativeModeTabs.MAIN_TAB);
    }

    private static ItemEntry<Item> mould(String name, String englishName, String cn, String texturePath) {
        ZH_NAMES.put(name, cn);
        EN_NAMES.put(name, englishName);
        return REGISTRATE.item(name, Item::new)
                .lang(englishName)
                .model((ctx, prov) -> prov.generated(ctx::getEntry, prov.modLoc(texturePath)))
                .register();
    }

    public static final ItemEntry<Item> MOULD_BLANK = mould("mould_blank", "Blank Mould", "空白模具", "item/mold/blank");
    public static final ItemEntry<Item> MOULD_GEAR = mould("mould_gear", "Gear Mould", "齿轮模具", "item/mold/model_gear");
    public static final ItemEntry<Item> MOULD_PLATE = mould("mould_plate", "Plate Mould", "板模具", "item/mold/model_plate");
    public static final ItemEntry<Item> MOULD_ROD = mould("mould_rod", "Rod Mould", "杆模具", "item/mold/model_rod");
    public static final ItemEntry<Item> MOULD_STRING = mould("mould_string", "String Mould", "线模具", "item/mold/model_string");
    public static final ItemEntry<Item> MOULD_COMPRESSED_SMALL = mould("mould_compressed_small", "Compressed-small Mould", "2x2压缩模具", "item/mold/compressed_small");
    public static final ItemEntry<Item> MOULD_COMPRESSED_LARGE = mould("mould_compressed_large", "Compressed-large Mould", "3x3压缩模具", "item/mold/compressed_large");
    public static final ItemEntry<Item> MOULD_SPLIT = mould("mould_split", "Split Mould", "解压缩模具", "item/mold/split");
    public static final ItemEntry<Item> MOULD_COIN = mould("mould_coin", "Coin Mould", "币模具", "item/mold/coin");
    public static final ItemEntry<Item> MOULD_DENSE_PLATE = mould("mould_dense_plate", "Dense Plate Mould", "致密板模具", "item/mold/dense_plate");

    // === Tools ===
    private static <T extends Item> ItemEntry<T> tool(String name, String englishName, String cn,
                                                      NonNullFunction<Item.Properties, T> factory, String texturePath) {
        ZH_NAMES.put(name, cn);
        EN_NAMES.put(name, englishName);
        return REGISTRATE.item(name, factory)
                .lang(englishName)
                .model((ctx, prov) -> prov.generated(ctx::getEntry, prov.modLoc(texturePath)))
                .register();
    }

    public static final ItemEntry<SpannerItem> SPANNER = tool("spanner", "Spanner", "扳手", SpannerItem::new, "item/spanner");
    public static final ItemEntry<EnergyUnitItem> ENERGY_CAPACITY = tool("energy_capacity", "Portable Energy Unit", "便携式能量单元", EnergyUnitItem::new, "item/energy_capacity");
    public static final ItemEntry<ChannelConnectorItem> CHANNEL_CONNECTOR = tool("channel_connector", "Channel Connector", "频道连接器", ChannelConnectorItem::new, "item/channel_connector");
    // Upgrades
    public static final ItemEntry<? extends UpgradeItem> AUGMENTED_LEVELUP = upgrade("augmented_levelup", "Upgrade: Augmented Kit", "升级：增强组件", p -> new LevelupAug());
    public static final ItemEntry<? extends UpgradeItem> POWERED_LEVELUP = upgrade("powered_levelup", "Upgrade: Powered Kit", "升级：充能组件", p -> new LevelupPower());
    public static final ItemEntry<? extends UpgradeItem> RELIC_LEVELUP = upgrade("relic_levelup", "Upgrade: Shulker Kit", "升级：潜影组件", p -> new LevelupShulker());
    public static final ItemEntry<? extends UpgradeItem> PHOTOSYN_LEVELUP = upgrade("photosyn_levelup", "Upgrade: Photosynthetic Power", "升级：光合供能抑制", p -> new LevelupSyn());
    public static final ItemEntry<? extends UpgradeItem> RANGE_LEVELUP = upgrade("range_levelup", "Upgrade: Range Expansion", "升级：作用范围扩展", p -> new LevelupRg());
    public static final ItemEntry<? extends UpgradeItem> SMOKE_LEVELUP = upgrade("smoke_levelup", "Upgrade: Smoking Professor", "升级：食物专业烟熏", p -> new LevelupSmoke());
    public static final ItemEntry<? extends UpgradeItem> BLAST_LEVELUP = upgrade("blast_levelup", "Upgrade: Blasting Professor", "升级：矿物专业冶炼", p -> new LevelupBlast());
    public static final ItemEntry<? extends UpgradeItem> POTION_LEVELUP = upgrade("potion_levelup", "Upgrade: Potion Effect Extraction", "升级：药水效能榨取", p -> new LevelupPotion());
    public static final ItemEntry<? extends UpgradeItem> STREAM_LEVELUP = upgrade("stream_levelup", "Upgrade: Starlight Energy Deliverance", "升级：星辉能量传输", p -> new LevelupStream());
    public static final ItemEntry<? extends UpgradeItem> KNOWLEDGE_LEVELUP = upgrade("knowledge_levelup", "Upgrade: Knowledge Expansion", "升级：知识储备扩充", p -> new LevelupKnow());
    public static final ItemEntry<? extends UpgradeItem> ICE_LEVELUP = upgrade("ice_levelup", "Upgrade: Frozen Soil Drilling", "升级：地下冻土开采", p -> new LevelupIce());
    public static final ItemEntry<? extends UpgradeItem> MAGMA_LEVELUP = upgrade("magma_levelup", "Upgrade: Mantle Drilling", "升级：地幔深层钻井", p -> new LevelupMagma());
    public static final ItemEntry<? extends UpgradeItem> MINERAL_LEVELUP = upgrade("mineral_levelup", "Upgrade: Mineral Detection", "升级：矿物探测仪器", p -> new LevelupMineral());
    public static final ItemEntry<? extends UpgradeItem> PRESS_LEVELUP = upgrade("press_levelup", "Upgrade: Byproduct Press", "升级：副产物压榨", p -> new LevelupPress());
    public static final ItemEntry<? extends UpgradeItem> FILTER_LEVELUP = upgrade("filter_levelup", "Upgrade: Byproduct Filter", "升级：副产物筛选", p -> new LevelupFilter());
    public static final ItemEntry<? extends UpgradeItem> ODDGROWTH_LEVELUP = upgrade("oddgrowth_levelup", "Upgrade: Odd Growth", "升级：奇异催生", p -> new LevelupOddGrowth());
    public static final ItemEntry<? extends UpgradeItem> RESPROUT_LEVELUP = upgrade("resprout_levelup", "Upgrade: Sprout Reseed", "升级：幼芽复种", p -> new LevelupReseed());
    public static final ItemEntry<? extends UpgradeItem> EFFICIENCY_LEVELUP = upgrade("efficiency_levelup", "Upgrade: Flux Efficiency Circuit I", "升级：节能回路 I", p -> new LevelupEfficiency(1));
    public static final ItemEntry<? extends UpgradeItem> EFFICIENCY_LEVELUP_2 = upgrade("efficiency_levelup_2", "Upgrade: Flux Efficiency Circuit II", "升级：节能回路 II", p -> new LevelupEfficiency(2));
    public static final ItemEntry<? extends UpgradeItem> EFFICIENCY_LEVELUP_3 = upgrade("efficiency_levelup_3", "Upgrade: Flux Efficiency Circuit III", "升级：节能回路 III", p -> new LevelupEfficiency(3));
    public static final ItemEntry<? extends UpgradeItem> PARALLEL_LEVELUP = upgrade("parallel_levelup", "Upgrade: Parallel Processing Core I", "升级：并行处理核心 I", p -> new LevelupParallel(1));
    public static final ItemEntry<? extends UpgradeItem> PARALLEL_LEVELUP_2 = upgrade("parallel_levelup_2", "Upgrade: Parallel Processing Core II", "升级：并行处理核心 II", p -> new LevelupParallel(2));
    public static final ItemEntry<? extends UpgradeItem> PARALLEL_LEVELUP_3 = upgrade("parallel_levelup_3", "Upgrade: Parallel Processing Core III", "升级：并行处理核心 III", p -> new LevelupParallel(3));
    public static final ItemEntry<? extends UpgradeItem> DURATION_LEVELUP = upgrade("duration_levelup", "Upgrade: Streamlined Process I", "升级：工序精简 I", p -> new LevelupDuration(1));
    public static final ItemEntry<? extends UpgradeItem> DURATION_LEVELUP_2 = upgrade("duration_levelup_2", "Upgrade: Streamlined Process II", "升级：工序精简 II", p -> new LevelupDuration(2));
    public static final ItemEntry<? extends UpgradeItem> DURATION_LEVELUP_3 = upgrade("duration_levelup_3", "Upgrade: Streamlined Process III", "升级：工序精简 III", p -> new LevelupDuration(3));
    public static final ItemEntry<? extends UpgradeItem> SPEED_LEVELUP = upgrade("speed_levelup", "Upgrade: Overclock Circuit I", "升级：超频回路 I", p -> new LevelupSpeed(1));
    public static final ItemEntry<? extends UpgradeItem> SPEED_LEVELUP_2 = upgrade("speed_levelup_2", "Upgrade: Overclock Circuit II", "升级：超频回路 II", p -> new LevelupSpeed(2));
    public static final ItemEntry<? extends UpgradeItem> SPEED_LEVELUP_3 = upgrade("speed_levelup_3", "Upgrade: Overclock Circuit III", "升级：超频回路 III", p -> new LevelupSpeed(3));
    public static final ItemEntry<? extends UpgradeItem> ENERGY_EXPAND_LEVELUP = upgrade("energy_expand_levelup", "Upgrade: Energy Storage Expansion I", "升级：储能扩充 I", p -> new com.modularmc.kenergy.common.item.upgrades.LevelupEnergyStorage(1));
    public static final ItemEntry<? extends UpgradeItem> ENERGY_EXPAND_LEVELUP_2 = upgrade("energy_expand_levelup_2", "Upgrade: Energy Storage Expansion II", "升级：储能扩充 II", p -> new com.modularmc.kenergy.common.item.upgrades.LevelupEnergyStorage(2));
    public static final ItemEntry<? extends UpgradeItem> ENERGY_EXPAND_LEVELUP_3 = upgrade("energy_expand_levelup_3", "Upgrade: Energy Storage Expansion III", "升级：储能扩充 III", p -> new com.modularmc.kenergy.common.item.upgrades.LevelupEnergyStorage(3));
    public static final ItemEntry<? extends UpgradeItem> FLUID_EXPAND_LEVELUP = upgrade("fluid_expand_levelup", "Upgrade: Fluid Storage Expansion I", "升级：储液扩充 I", p -> new com.modularmc.kenergy.common.item.upgrades.LevelupFluidStorage(1));
    public static final ItemEntry<? extends UpgradeItem> FLUID_EXPAND_LEVELUP_2 = upgrade("fluid_expand_levelup_2", "Upgrade: Fluid Storage Expansion II", "升级：储液扩充 II", p -> new com.modularmc.kenergy.common.item.upgrades.LevelupFluidStorage(2));
    public static final ItemEntry<? extends UpgradeItem> FLUID_EXPAND_LEVELUP_3 = upgrade("fluid_expand_levelup_3", "Upgrade: Fluid Storage Expansion III", "升级：储液扩充 III", p -> new com.modularmc.kenergy.common.item.upgrades.LevelupFluidStorage(3));

    private static ItemEntry<Item> item(String name, String englishName, String cn) {
        ZH_NAMES.put(name, cn);
        EN_NAMES.put(name, englishName);
        return REGISTRATE.item(name, Item::new)
                .lang(englishName)
                .register();
    }

    private static ItemEntry<Item> texturedItem(String name, String englishName, String cn, String texturePath) {
        ZH_NAMES.put(name, cn);
        EN_NAMES.put(name, englishName);
        return REGISTRATE.item(name, Item::new)
                .lang(englishName)
                .model((ctx, prov) -> prov.generated(ctx::getEntry, prov.modLoc(texturePath)))
                .register();
    }

    private static <T extends UpgradeItem> ItemEntry<T> upgrade(String name, String englishName, String cn, NonNullFunction<Item.Properties, T> factory) {
        ZH_NAMES.put(name, cn);
        EN_NAMES.put(name, englishName);
        return REGISTRATE.item(name, factory)
                .lang(englishName)
                .model((ctx, prov) -> prov.generated(ctx::getEntry, prov.modLoc("item/upgrade/" + name)))
                .register();
    }

    @SafeVarargs
    private static void registerVariants(String category, String categoryEn, String categoryCn,
                                         NonNullFunction<Item.Properties, ? extends Item> factory,
                                         Mat... materials) {
        for (Mat mat : materials) {
            String name = mat.id + "_" + category;
            mat.markRegistered(category);
            String englishName = mat.englishName(categoryEn);
            String chineseName = mat.cn + categoryCn;
            String texturePath = "item/material/" + category + "/" + name;

            ZH_NAMES.put(name, chineseName);
            EN_NAMES.put(name, englishName);
            MATERIAL_VARIANTS.add(REGISTRATE.item(name, factory)
                    .lang(englishName)
                    .model((ctx, prov) -> prov.generated(ctx::getEntry, prov.modLoc(texturePath)))
                    .register());
        }
    }

    private static void registerVariants(String category, String categoryEn, String categoryCn,
                                         Mat... materials) {
        registerVariants(category, categoryEn, categoryCn, Item::new, materials);
    }

    public static void init() {}
}
