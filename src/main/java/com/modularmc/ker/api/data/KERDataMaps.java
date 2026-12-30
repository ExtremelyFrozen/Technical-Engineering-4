package com.modularmc.ker.api.data;

import com.modularmc.ker.KER;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/**
 * KER 提供的数据包调优通道。
 * <p>
 * 边界约定：全局开关与全局倍率留在 {@code KERConfig}（服务器配置文件）；单个机器、单条升级等
 * 世界平衡数值优先通过数据包 DataMap 覆盖，不写死在 Java 表里。
 */
public final class KERDataMaps {

    /** 方块 → 单机调优与启停；挂在 {@code minecraft:block} 注册表上，并同步到客户端供 XEI/创造栏判定。 */
    public static final DataMapType<Block, MachineTuning> MACHINE_TUNING = DataMapType
            .<MachineTuning, Block>builder(KER.id("machine_tuning"), Registries.BLOCK, MachineTuning.CODEC)
            .synced(MachineTuning.CODEC, false)
            .build();

    /** 物品 → 数据包升级定义 id（{@code data_maps/item/upgrade.json}），同步客户端用于 tooltip/装槽。 */
    public static final DataMapType<Item, Identifier> UPGRADE_ID = DataMapType
            .<Identifier, Item>builder(KER.id("upgrade"), Registries.ITEM, Identifier.CODEC)
            .synced(Identifier.CODEC, false)
            .build();

    /** 方块 → 机器逻辑元数据覆盖（类别、配方槽位范围、显示名、创造栏分区）。 */
    public static final DataMapType<Block, com.modularmc.ker.api.machine.MachineMetadata> MACHINE_METADATA = DataMapType
            .<com.modularmc.ker.api.machine.MachineMetadata, Block>builder(KER.id("machine_metadata"), Registries.BLOCK,
                    com.modularmc.ker.api.machine.MachineMetadata.CODEC)
            .synced(com.modularmc.ker.api.machine.MachineMetadata.CODEC, false)
            .build();

    /** 物品 → 冷却剂数值覆盖（{@code data_maps/item/coolant.json}）；仍需在 c:coolants 标签内。 */
    public static final DataMapType<Item, com.modularmc.ker.api.option.Coolant> COOLANT = DataMapType
            .<com.modularmc.ker.api.option.Coolant, Item>builder(KER.id("coolant"), Registries.ITEM,
                    com.modularmc.ker.api.option.Coolant.CODEC)
            .synced(com.modularmc.ker.api.option.Coolant.CODEC, false)
            .build();

    private KERDataMaps() {}

    public static void register(RegisterDataMapTypesEvent event) {
        event.register(MACHINE_TUNING);
        event.register(UPGRADE_ID);
        event.register(MACHINE_METADATA);
        event.register(COOLANT);
    }

    /** 读取方块状态对应的数据包调优；没有条目时返回 {@link MachineTuning#DEFAULT}。 */
    public static MachineTuning tuning(BlockState state) {
        if (state == null) {
            return MachineTuning.DEFAULT;
        }
        MachineTuning tuning = BuiltInRegistries.BLOCK.wrapAsHolder(state.getBlock()).getData(MACHINE_TUNING);
        return tuning == null ? MachineTuning.DEFAULT : tuning;
    }

    /** 读取方块对应的数据包调优；没有条目时返回 {@link MachineTuning#DEFAULT}。 */
    public static MachineTuning tuning(Block block) {
        return block == null ? MachineTuning.DEFAULT : tuning(block.defaultBlockState());
    }
}
