package com.modularmc.kenergy.api.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Optional;

/**
 * 单台机器的基础数值覆盖（数据包 {@code data_maps/block/machine_stats.json}）。
 * <p>
 * 所有字段都是可选覆盖：未写字段继续使用机器构造器中声明的代码默认值。
 * 与 {@link MachineTuning}（倍率/启停）分开，本记录只表达绝对值。
 * <p>
 * 覆盖匹配沿用方块 id 与方块标签均可写的口径，方块 id 精确条目优先。
 */
public record MachineStats(
                           Optional<Integer> energyCapacity,
                           Optional<Integer> energyPerTick,
                           Optional<Integer> generationPerTick,
                           Optional<Integer> energyReceive,
                           Optional<Integer> energyExtract,
                           Optional<Integer> itemReceive,
                           Optional<Integer> itemExtract,
                           Optional<Integer> fluidReceive,
                           Optional<Integer> fluidExtract,
                           Optional<Integer> fluidCapacity,
                           Optional<Integer> maxBatch,
                           Optional<Integer> rangeCap) {

    public static final int MIN_BATCH = 1;
    public static final int MAX_BATCH = 19;
    public static final int MAX_RANGE = 64;

    public static final MachineStats EMPTY = new MachineStats(
            Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());

    public static final Codec<MachineStats> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("energy_capacity").forGetter(MachineStats::energyCapacity),
            Codec.INT.optionalFieldOf("energy_per_tick").forGetter(MachineStats::energyPerTick),
            Codec.INT.optionalFieldOf("generation_per_tick").forGetter(MachineStats::generationPerTick),
            Codec.INT.optionalFieldOf("energy_receive").forGetter(MachineStats::energyReceive),
            Codec.INT.optionalFieldOf("energy_extract").forGetter(MachineStats::energyExtract),
            Codec.INT.optionalFieldOf("item_receive").forGetter(MachineStats::itemReceive),
            Codec.INT.optionalFieldOf("item_extract").forGetter(MachineStats::itemExtract),
            Codec.INT.optionalFieldOf("fluid_receive").forGetter(MachineStats::fluidReceive),
            Codec.INT.optionalFieldOf("fluid_extract").forGetter(MachineStats::fluidExtract),
            Codec.INT.optionalFieldOf("fluid_capacity").forGetter(MachineStats::fluidCapacity),
            Codec.INT.optionalFieldOf("max_batch").forGetter(MachineStats::maxBatch),
            Codec.INT.optionalFieldOf("range_cap").forGetter(MachineStats::rangeCap))
            .apply(instance, MachineStats::new));

    public MachineStats {
        energyCapacity = requirePositive("energy_capacity", energyCapacity);
        energyPerTick = requirePositive("energy_per_tick", energyPerTick);
        generationPerTick = requirePositive("generation_per_tick", generationPerTick);
        energyReceive = requirePositive("energy_receive", energyReceive);
        energyExtract = requirePositive("energy_extract", energyExtract);
        itemReceive = requirePositive("item_receive", itemReceive);
        itemExtract = requirePositive("item_extract", itemExtract);
        fluidReceive = requirePositive("fluid_receive", fluidReceive);
        fluidExtract = requirePositive("fluid_extract", fluidExtract);
        fluidCapacity = requirePositive("fluid_capacity", fluidCapacity);
        maxBatch = requireRange("max_batch", maxBatch, MIN_BATCH, MAX_BATCH);
        rangeCap = requireRange("range_cap", rangeCap, 1, MAX_RANGE);
    }

    private static Optional<Integer> requirePositive(String field, Optional<Integer> value) {
        if (value != null && value.isPresent() && value.get() <= 0) {
            throw new IllegalArgumentException(field + " must be > 0, got " + value.get());
        }
        return value == null ? Optional.empty() : value;
    }

    private static Optional<Integer> requireRange(String field, Optional<Integer> value, int min, int max) {
        if (value != null && value.isPresent()) {
            int v = value.get();
            if (v < min || v > max) {
                throw new IllegalArgumentException(field + " must be in " + min + ".." + max + ", got " + v);
            }
        }
        return value == null ? Optional.empty() : value;
    }

    public boolean isEmpty() {
        return !energyCapacity.isPresent() && !energyPerTick.isPresent() && !generationPerTick.isPresent() && !energyReceive.isPresent() && !energyExtract.isPresent() && !itemReceive.isPresent() && !itemExtract.isPresent() && !fluidReceive.isPresent() && !fluidExtract.isPresent() && !fluidCapacity.isPresent() && !maxBatch.isPresent() && !rangeCap.isPresent();
    }

    public int energyCapacityOr(int fallback) {
        return energyCapacity.orElse(fallback);
    }

    public int energyReceiveOr(int fallback) {
        return energyReceive.orElse(fallback);
    }

    public int energyExtractOr(int fallback) {
        return energyExtract.orElse(fallback);
    }

    public int itemReceiveOr(int fallback) {
        return itemReceive.orElse(fallback);
    }

    public int itemExtractOr(int fallback) {
        return itemExtract.orElse(fallback);
    }

    public int fluidReceiveOr(int fallback) {
        return fluidReceive.orElse(fallback);
    }

    public int fluidExtractOr(int fallback) {
        return fluidExtract.orElse(fallback);
    }

    public int fluidCapacityOr(int fallback) {
        return fluidCapacity.orElse(fallback);
    }

    public int maxBatchOr(int fallback) {
        return maxBatch.orElse(fallback);
    }

    public int rangeCapOr(int fallback) {
        return rangeCap.orElse(fallback);
    }
}
