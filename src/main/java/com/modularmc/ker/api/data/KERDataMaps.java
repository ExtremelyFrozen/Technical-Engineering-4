package com.modularmc.ker.api.data;

import com.modularmc.ker.KER;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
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

    private KERDataMaps() {}

    public static void register(RegisterDataMapTypesEvent event) {
        event.register(MACHINE_TUNING);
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
