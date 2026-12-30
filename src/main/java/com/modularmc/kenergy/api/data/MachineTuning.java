package com.modularmc.kenergy.api.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * 数据包对单台机器（按方块 id 或方块标签）的局部数值调优与启停开关。
 * <p>
 * 全体乘数放在 {@code te4-config.toml} 的 {@code machine.*}；单个机器的平衡调整放数据包
 * {@code data/<namespace>/data_maps/block/machine_tuning.json}，两者相乘生效。
 * 字段均省略时默认启用且数值为 1.0，即不改变任何数值。
 *
 * @param enabled              是否启用该机器；{@code false} 时停止运行、阻断交互并隐藏展示入口
 * @param capacityMultiplier   基础能量容量及派生充放速率的局部倍率
 * @param energyMultiplier     耗能端 FE/t 的局部倍率
 * @param generationMultiplier 引擎发电功率与燃料总产能的局部倍率
 */
public record MachineTuning(
                            boolean enabled,
                            double capacityMultiplier,
                            double energyMultiplier,
                            double generationMultiplier) {

    public static final MachineTuning DEFAULT = new MachineTuning(true, 1.0, 1.0, 1.0);

    public static final Codec<MachineTuning> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("enabled", true).forGetter(MachineTuning::enabled),
            Codec.DOUBLE.optionalFieldOf("capacity_multiplier", 1.0).forGetter(MachineTuning::capacityMultiplier),
            Codec.DOUBLE.optionalFieldOf("energy_multiplier", 1.0).forGetter(MachineTuning::energyMultiplier),
            Codec.DOUBLE.optionalFieldOf("generation_multiplier", 1.0)
                    .forGetter(MachineTuning::generationMultiplier))
            .apply(instance, MachineTuning::new));

    public MachineTuning {
        capacityMultiplier = requirePositive("capacity_multiplier", capacityMultiplier);
        energyMultiplier = requirePositive("energy_multiplier", energyMultiplier);
        generationMultiplier = requirePositive("generation_multiplier", generationMultiplier);
    }

    private static double requirePositive(String field, double value) {
        if (!Double.isFinite(value) || value <= 0.0) {
            throw new IllegalArgumentException(field + " must be a finite positive number, got " + value);
        }
        return value;
    }
}
