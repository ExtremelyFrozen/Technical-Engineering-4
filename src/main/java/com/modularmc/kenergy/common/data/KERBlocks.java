package com.modularmc.kenergy.common.data;

import com.modularmc.kenergy.common.block.machine.BaseMachineBlock;
import com.modularmc.kenergy.common.block.machine.CableBased;
import com.modularmc.kenergy.common.block.machine.ChannelBlock;
import com.modularmc.kenergy.common.block.machine.DirectionalMachineBlock;
import com.modularmc.kenergy.common.block.machine.HorizontalMachineBlock;
import com.modularmc.kenergy.common.item.CableBlockItem;

import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;

import com.tterrag.registrate.util.entry.BlockEntry;

import static com.modularmc.kenergy.common.registry.Registration.REGISTRATE;

public class KERBlocks {

    public static final java.util.LinkedHashMap<String, String> ZH_NAMES = new java.util.LinkedHashMap<>();
    public static final java.util.LinkedHashMap<String, String> EN_NAMES = new java.util.LinkedHashMap<>();

    static {
        REGISTRATE.creativeModeTab(() -> KERCreativeModeTabs.MAIN_TAB);
    }

    // === Ores ===
    public static final BlockEntry<Block> TIN_ORE = ore("tin_ore", "Tin Ore", "锡矿石", 3, MapColor.STONE);
    public static final BlockEntry<Block> NICKEL_ORE = ore("nickel_ore", "Nickel Ore", "镍矿石", 4, MapColor.STONE);
    public static final BlockEntry<Block> DEEP_TIN_ORE = ore("deep_tin_ore", "Deep Tin Ore", "深层锡矿石", 4, MapColor.DEEPSLATE);
    public static final BlockEntry<Block> DEEP_NICKEL_ORE = ore("deep_nickel_ore", "Deep Nickel Ore", "深层镍矿石", 5, MapColor.DEEPSLATE);

    // === Storage Blocks ===
    public static final BlockEntry<Block> TIN_BLOCK = storage("tin_block", "Block of Tin", "锡块", 4);
    public static final BlockEntry<Block> NICKEL_BLOCK = storage("nickel_block", "Block of Nickel", "镍块", 5);
    public static final BlockEntry<Block> POWERED_TIN_BLOCK = storage("powered_tin_block", "Block of Powered Tin", "充能锡块", 5.5f);
    public static final BlockEntry<Block> CHLORIUM_BLOCK = storage("chlorium_block", "Block of Chlorium", "叶绿块", 5);
    public static final BlockEntry<Block> RAW_TIN_BLOCK = rawStorage("raw_tin_block", "Raw Tin Block", "粗锡块", 3);
    public static final BlockEntry<Block> RAW_NICKEL_BLOCK = rawStorage("raw_nickel_block", "Raw Nickel Block", "粗镍块", 4);

    // === Machines ===
    static {
        REGISTRATE.creativeModeTab(() -> KERCreativeModeTabs.MAIN_TAB);
    }
    public static final BlockEntry<HorizontalMachineBlock> MACHINE_SMELTER = machine("machine_smelter", "Smelter", "熔炼机");
    public static final BlockEntry<HorizontalMachineBlock> MACHINE_PULVERIZER = machine("machine_pulverizer", "Pulverizer", "粉碎机");
    public static final BlockEntry<HorizontalMachineBlock> MACHINE_COMPRESSOR = machine("machine_compressor", "Compressor", "压缩机");
    public static final BlockEntry<HorizontalMachineBlock> MACHINE_REFINER = machine("machine_refiner", "Refiner", "精炼机");
    public static final BlockEntry<HorizontalMachineBlock> MACHINE_INDUCTION_FURNACE = machine("machine_induction_furnace", "Induction Furnace", "感应炉");
    public static final BlockEntry<HorizontalMachineBlock> MACHINE_PSIONICANT = machine("machine_psionicant", "Psionicant", "灵能处理器");
    public static final BlockEntry<HorizontalMachineBlock> MACHINE_BEACON = machine("machine_beacon_simulator", "Beacon Simulator", "信标模拟机");
    public static final BlockEntry<HorizontalMachineBlock> MACHINE_MOB_RIPPER = machine("machine_mob_ripper", "Mob Ripper", "生物啃噬者");
    public static final BlockEntry<HorizontalMachineBlock> MACHINE_QUARRY = machine("machine_quarry", "Quarry", "采矿场");
    public static final BlockEntry<HorizontalMachineBlock> MACHINE_ENCHFLU = machine("machine_enchantment_flusher", "Enchantment Flusher", "祛魔机");
    public static final BlockEntry<HorizontalMachineBlock> MACHINE_CONDENSER = machine("machine_matter_condenser", "Matter Condenser", "物质结晶器");
    public static final BlockEntry<HorizontalMachineBlock> MACHINE_FARM = machine("machine_farm_manager", "Farm Manager", "农场管理机");
    public static final BlockEntry<HorizontalMachineBlock> MACHINE_BLOCK_BREAKER = machine("machine_block_breaker", "Block Breaker", "方块破坏器");
    public static final BlockEntry<HorizontalMachineBlock> MACHINE_BLOCK_FORMER = machine("machine_block_former", "Block Former", "方块成型器");
    public static final BlockEntry<HorizontalMachineBlock> MACHINE_COOLER = machine("machine_cooler", "Cooler", "冷却器");

    // === Engines ===
    public static final BlockEntry<HorizontalMachineBlock> ENGINE_EXTRACTION = engine("engine_extraction", "Extraction Engine", "萃取引擎");
    public static final BlockEntry<HorizontalMachineBlock> ENGINE_METAL = engine("engine_metal", "Metal Engine", "金属引擎");
    public static final BlockEntry<HorizontalMachineBlock> ENGINE_BIOMASS = engine("engine_biomass", "Biomass Engine", "生物质引擎");
    public static final BlockEntry<HorizontalMachineBlock> ENGINE_SOLAR = engine("engine_solar", "Solar Engine", "光合引擎");

    // === Cables ===
    public static final BlockEntry<CableBased> CABLE = cable("cable", "Glass Energy Cable", "玻璃能量线缆", 1_000, 200);
    public static final BlockEntry<CableBased> CABLE_QUARTZ = cable("cable_quartz", "Quartz Energy Cable", "石英能量线缆", 20_000, 1_000);
    public static final BlockEntry<CableBased> CABLE_AZURE = cable("cable_azure", "Azure Energy Cable", "蔚蓝能量线缆", 50_000, 4_000);
    public static final BlockEntry<CableBased> CABLE_STAR = cable("cable_star", "Starlight Cable", "星辉能量线缆", Integer.MAX_VALUE, 200_000);

    // === Pipes ===
    public static final BlockEntry<CableBased> PIPE = cable("pipe", "Item Pipe", "物品管道");
    public static final BlockEntry<CableBased> PIPE_WHITE = cable("pipe_white", "Conditional Item Pipe", "限定物品管道");
    public static final BlockEntry<CableBased> PIPE_BLACK = cable("pipe_black", "Exceptional Item Pipe", "排除物品管道");

    // === Cell ===
    public static final BlockEntry<HorizontalMachineBlock> CELL = cell("energy_cell", "Energy Cell", "能量单元");
    public static final BlockEntry<HorizontalMachineBlock> CREATIVE_CELL = cell("creative_energy_cell", "Creative Energy Cell", "创造能量单元");

    // === Channels ===
    // 频道是共享存储的接入点：主动输入由 AbstractChannelBlockEntity 实现（拉进 sharedStorage），
    // 主动输出在 supportsFaceDirection 里统一拒绝；这里不打 no_active_face_* 标签——
    // 基础模组不使用这些标签，全部留给整合包整体收回某类资源的主动面。
    public static final BlockEntry<ChannelBlock> CHANNEL_ENERGY = REGISTRATE
            .block("channel_energy", ChannelBlock::new)
            .lang("Energy Channel")
            .properties(DirectionalMachineBlock::applyChannelProperties)
            .tag(KERTags.MACHINES, BlockTags.MINEABLE_WITH_PICKAXE)
            .blockstate((ctx, prov) -> KERModels.channelBlockstate(prov, ctx.getEntry(), "channel_energy"))
            .item().model((ctx, prov) -> prov.blockItem(ctx::getEntry)).build().register();
    public static final BlockEntry<ChannelBlock> CHANNEL_ITEM = REGISTRATE
            .block("channel_item", ChannelBlock::new)
            .lang("Item Channel")
            .properties(DirectionalMachineBlock::applyChannelProperties)
            .tag(KERTags.MACHINES, BlockTags.MINEABLE_WITH_PICKAXE)
            .blockstate((ctx, prov) -> KERModels.channelBlockstate(prov, ctx.getEntry(), "channel_item"))
            .item().model((ctx, prov) -> prov.blockItem(ctx::getEntry)).build().register();
    public static final BlockEntry<ChannelBlock> CHANNEL_FLUID = REGISTRATE
            .block("channel_fluid", ChannelBlock::new)
            .lang("Fluid Channel")
            .properties(DirectionalMachineBlock::applyChannelProperties)
            .tag(KERTags.MACHINES, BlockTags.MINEABLE_WITH_PICKAXE)
            .blockstate((ctx, prov) -> KERModels.channelBlockstate(prov, ctx.getEntry(), "channel_fluid"))
            .item().model((ctx, prov) -> prov.blockItem(ctx::getEntry)).build().register();

    static {
        ZH_NAMES.put("channel_energy", "能量频道");
        EN_NAMES.put("channel_energy", "Energy Channel");
        ZH_NAMES.put("channel_item", "物品频道");
        EN_NAMES.put("channel_item", "Item Channel");
        ZH_NAMES.put("channel_fluid", "流体频道");
        EN_NAMES.put("channel_fluid", "Fluid Channel");
    }

    // === Helpers ===

    private static BlockEntry<Block> ore(String n, String englishName, String cn, double h, MapColor c) {
        ZH_NAMES.put(n, cn);
        EN_NAMES.put(n, englishName);
        return REGISTRATE.block(n, Block::new)
                .lang(englishName)
                .initialProperties(() -> c == MapColor.DEEPSLATE ? Blocks.DEEPSLATE : Blocks.STONE)
                .properties(p -> p.mapColor(c).strength((float) h).requiresCorrectToolForDrops()
                        .sound(c == MapColor.DEEPSLATE ? SoundType.DEEPSLATE : SoundType.STONE))
                .tag(BlockTags.NEEDS_IRON_TOOL, BlockTags.MINEABLE_WITH_PICKAXE)
                .blockstate((ctx, prov) -> prov.simpleBlock(ctx.getEntry(), KERModels.cubeAll(prov, n)))
                // 普通挖掘掉对应粗料（带时运加成）；精准采集仍掉矿石方块本身。
                // 引用 KERItems 放在 lambda 里：DataGen 执行时注册早已完成，不扰动注册顺序。
                .loot((tables, block) -> tables.add(block,
                        tables.createOreDrop(block, n.contains("tin") ? KERItems.RAW_TIN.get() : KERItems.RAW_NICKEL.get())))
                .simpleItem().register();
    }

    private static BlockEntry<Block> storage(String n, String englishName, String cn, float h) {
        ZH_NAMES.put(n, cn);
        EN_NAMES.put(n, englishName);
        return REGISTRATE.block(n, Block::new)
                .lang(englishName)
                .initialProperties(() -> Blocks.IRON_BLOCK)
                .properties(p -> p.mapColor(MapColor.METAL).strength(h).requiresCorrectToolForDrops().sound(SoundType.METAL))
                .tag(BlockTags.NEEDS_IRON_TOOL, BlockTags.MINEABLE_WITH_PICKAXE)
                .blockstate((ctx, prov) -> prov.simpleBlock(ctx.getEntry(), KERModels.cubeAll(prov, n)))
                .simpleItem().register();
    }

    private static BlockEntry<Block> rawStorage(String n, String englishName, String cn, float h) {
        ZH_NAMES.put(n, cn);
        EN_NAMES.put(n, englishName);
        return REGISTRATE.block(n, Block::new)
                .lang(englishName)
                .initialProperties(() -> Blocks.IRON_BLOCK)
                .properties(p -> p.mapColor(MapColor.STONE).strength(h).requiresCorrectToolForDrops().sound(SoundType.STONE))
                .tag(BlockTags.NEEDS_IRON_TOOL, BlockTags.MINEABLE_WITH_PICKAXE)
                .blockstate((ctx, prov) -> prov.simpleBlock(ctx.getEntry(), KERModels.cubeAll(prov, n)))
                .simpleItem().register();
    }

    private static BlockEntry<HorizontalMachineBlock> machine(String n, String englishName, String cn) {
        ZH_NAMES.put(n, cn);
        EN_NAMES.put(n, englishName);
        return REGISTRATE.block(n, HorizontalMachineBlock::new)
                .lang(englishName)
                .properties(BaseMachineBlock::applyMachineProperties)
                .tag(KERTags.MACHINES, BlockTags.MINEABLE_WITH_PICKAXE)
                .blockstate((ctx, prov) -> {
                    var normal = KERModels.machine(prov, n);
                    var active = KERModels.machineActive(prov, n);
                    var builder = prov.getVariantBuilder(ctx.getEntry());
                    for (var dir : Direction.Plane.HORIZONTAL) {
                        int y = switch (dir) {
                            case NORTH -> 0;
                            case EAST -> 90;
                            case SOUTH -> 180;
                            case WEST -> 270;
                            default -> 0;
                        };
                        builder.partialState()
                                .with(HorizontalMachineBlock.FACING, dir)
                                .with(HorizontalMachineBlock.ACTIVE, false)
                                .modelForState().modelFile(normal).rotationY(y).addModel()
                                .partialState()
                                .with(HorizontalMachineBlock.FACING, dir)
                                .with(HorizontalMachineBlock.ACTIVE, true)
                                .modelForState().modelFile(active).rotationY(y).addModel();
                    }
                })
                .item().model((ctx, prov) -> prov.blockItem(ctx::getEntry)).build().register();
    }

    private static BlockEntry<HorizontalMachineBlock> engine(String n, String englishName, String cn) {
        ZH_NAMES.put(n, cn);
        EN_NAMES.put(n, englishName);
        return REGISTRATE.block(n, HorizontalMachineBlock::new)
                .lang(englishName)
                .properties(BaseMachineBlock::applyMachineProperties)
                .tag(KERTags.MACHINES, BlockTags.MINEABLE_WITH_PICKAXE)
                .blockstate((ctx, prov) -> {
                    var normal = KERModels.engine(prov, n);
                    var active = KERModels.engineActive(prov, n);
                    var builder = prov.getVariantBuilder(ctx.getEntry());
                    for (var dir : Direction.Plane.HORIZONTAL) {
                        int y = switch (dir) {
                            case NORTH -> 0;
                            case EAST -> 90;
                            case SOUTH -> 180;
                            case WEST -> 270;
                            default -> 0;
                        };
                        builder.partialState()
                                .with(HorizontalMachineBlock.FACING, dir)
                                .with(HorizontalMachineBlock.ACTIVE, false)
                                .modelForState().modelFile(normal).rotationY(y).addModel()
                                .partialState()
                                .with(HorizontalMachineBlock.FACING, dir)
                                .with(HorizontalMachineBlock.ACTIVE, true)
                                .modelForState().modelFile(active).rotationY(y).addModel();
                    }
                })
                .item().model((ctx, prov) -> prov.blockItem(ctx::getEntry)).build().register();
    }

    /** 线缆：登记能量规格，物品提示与方块实体共用同一份数值。 */
    private static BlockEntry<CableBased> cable(String n, String englishName, String cn, int capacity, int transfer) {
        BlockEntry<CableBased> entry = cable(n, englishName, cn);
        String tierPath = switch (n) {
            case "cable_quartz" -> "quartz";
            case "cable_azure" -> "azure";
            case "cable_star" -> "star";
            default -> "glass";
        };
        com.modularmc.kenergy.api.transmission.TransmissionTiers.bindKey(
                entry.getKey(), com.modularmc.kenergy.KER.id(tierPath));
        return entry;
    }

    /** 管道：复用线缆方块基类，但不登记能量规格，物品提示里不会出现能量行。 */
    private static BlockEntry<CableBased> cable(String n, String englishName, String cn) {
        ZH_NAMES.put(n, cn);
        EN_NAMES.put(n, englishName);
        return REGISTRATE.block(n, CableBased::new)
                .lang(englishName)
                .properties(CableBased::applyCableProperties)
                .blockstate((ctx, prov) -> KERModels.cableDynamic(prov, ctx.getEntry(), n))
                .tag(KERTags.MACHINES, BlockTags.MINEABLE_WITH_PICKAXE)
                .item(CableBlockItem::new).model((ctx, prov) -> prov.blockItem(ctx::getEntry)).build().register();
    }

    private static BlockEntry<HorizontalMachineBlock> cell(String n, String englishName, String cn) {
        ZH_NAMES.put(n, cn);
        EN_NAMES.put(n, englishName);
        return REGISTRATE.block(n, HorizontalMachineBlock::new)
                .lang(englishName)
                .properties(BaseMachineBlock::applyMachineProperties)
                .tag(KERTags.MACHINES, BlockTags.MINEABLE_WITH_PICKAXE)
                .properties(p -> p.noOcclusion())
                .blockstate((ctx, prov) -> KERModels.cellBlockstate(prov, ctx.getEntry(), n))
                .item().model((ctx, prov) -> prov.blockItem(ctx::getEntry)).build().register();
    }

    public static void init() {}
}
