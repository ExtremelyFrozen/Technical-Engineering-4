package com.modularmc.kenergy.common.item.upgrades;

import com.modularmc.kenergy.api.upgrade.UpgradeChannels;

import net.minecraft.resources.ResourceLocation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * 升级对运行参数的声明式系数：统一存成 {@code 通道 id -> 数值} 的映射。
 *
 * <p>
 * 内置通道语义保持不变：
 * <ul>
 * <li>{@code kenergyengineering:power} — 运行功率倍率（FE/t），1.0 不变；</li>
 * <li>{@code kenergyengineering:speed} — 运行速度增量，自然数，0 不变；</li>
 * <li>{@code kenergyengineering:duration} — 配方耗时倍率，1.0 不变；</li>
 * <li>{@code kenergyengineering:batch} — 并行运行增量，自然数，0 不变；</li>
 * <li>{@code kenergyengineering:energy_capacity} / {@code fluid_capacity} — 储能/储液容量倍率，
 * 按旧口径只累加非 1.0 的有效倍率。</li>
 * </ul>
 *
 * <p>
 * 自定义通道需先通过 {@link UpgradeChannels#register} 注册，再出现在 {@link #channels()} 中。
 * 旧的六参构造器、字段 getter 与工厂方法保留并标注 {@link Deprecated}，内部转发到内置通道，
 * 保证旧附属编译兼容。
 */
public record UpgradeEffect(Map<ResourceLocation, Double> channels) {

    public static final UpgradeEffect NONE = new UpgradeEffect(Map.of());

    public UpgradeEffect {
        if (channels == null || channels.isEmpty()) {
            channels = Map.of();
        } else {
            TreeMap<ResourceLocation, Double> sorted = new TreeMap<>((a, b) -> a.toString().compareTo(b.toString()));
            for (Map.Entry<ResourceLocation, Double> entry : channels.entrySet()) {
                ResourceLocation id = Objects.requireNonNull(entry.getKey(), "channel id");
                Double raw = Objects.requireNonNull(entry.getValue(), "channel value");
                double value = raw;
                if (!Double.isFinite(value)) {
                    throw new IllegalArgumentException("Invalid upgrade channel value: " + id + "=" + raw);
                }
                UpgradeChannels.ChannelDefinition def = UpgradeChannels.require(id);
                validateBuiltin(id, def, value);
                // 容量旧口径：显式 1.0 等于不声明；identity 为 0 时 0.0 也等于不声明。
                if (isCapacityChannel(id)) {
                    if (Math.abs(value - 1.0) <= 1e-9) {
                        continue;
                    }
                } else if (UpgradeChannels.isIdentity(def, value)) {
                    continue;
                }
                sorted.put(id, value);
            }
            channels = sorted.isEmpty() ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(sorted));
        }
    }

    private static boolean isCapacityChannel(ResourceLocation id) {
        return UpgradeChannels.ENERGY_CAPACITY.equals(id) || UpgradeChannels.FLUID_CAPACITY.equals(id);
    }

    private static void validateBuiltin(ResourceLocation id, UpgradeChannels.ChannelDefinition def, double value) {
        if (UpgradeChannels.POWER.equals(id) || UpgradeChannels.DURATION.equals(id) || UpgradeChannels.ENERGY_CAPACITY.equals(id) || UpgradeChannels.FLUID_CAPACITY.equals(id)) {
            if (value <= 0.0) {
                throw new IllegalArgumentException("Invalid upgrade channel value: " + id + "=" + value + " (must be > 0)");
            }
        }
        if (UpgradeChannels.SPEED.equals(id) || UpgradeChannels.BATCH.equals(id)) {
            if (value < 0.0 || Math.abs(value - Math.rint(value)) > 1e-9) {
                throw new IllegalArgumentException("Invalid upgrade channel value: " + id + "=" + value + " (must be a non-negative integer)");
            }
        }
        if (def == null) {
            throw new IllegalArgumentException("Unknown upgrade channel: " + id);
        }
    }

    // ───── 旧 API 兼容入口（全部弃用，转发到内置命名通道） ─────

    @Deprecated
    public UpgradeEffect(double power, int speed, double duration, int batch,
                         double energyCapacity, double fluidCapacity) {
        this(legacyMap(power, speed, duration, batch, energyCapacity, fluidCapacity));
    }

    @Deprecated
    public UpgradeEffect(double power, int speed, double duration, int batch) {
        this(power, speed, duration, batch, 1.0, 1.0);
    }

    private static Map<ResourceLocation, Double> legacyMap(double power, int speed, double duration, int batch,
                                                           double energyCapacity, double fluidCapacity) {
        Map<ResourceLocation, Double> map = new LinkedHashMap<>();
        map.put(UpgradeChannels.POWER, power);
        map.put(UpgradeChannels.SPEED, (double) speed);
        map.put(UpgradeChannels.DURATION, duration);
        map.put(UpgradeChannels.BATCH, (double) batch);
        map.put(UpgradeChannels.ENERGY_CAPACITY, energyCapacity);
        map.put(UpgradeChannels.FLUID_CAPACITY, fluidCapacity);
        return map;
    }

    /** 读取通道当前值；未声明时返回通道 identity。 */
    public double channelValue(ResourceLocation id) {
        return channels.getOrDefault(id, UpgradeChannels.identity(id));
    }

    /** 某通道是否在声明中显式出现（容量通道的 1.0 会被归一成未声明）。 */
    public boolean hasChannel(ResourceLocation id) {
        return channels.containsKey(id);
    }

    @Deprecated
    public double power() {
        return channels.getOrDefault(UpgradeChannels.POWER, 1.0);
    }

    @Deprecated
    public int speed() {
        return (int) Math.round(channels.getOrDefault(UpgradeChannels.SPEED, 0.0));
    }

    @Deprecated
    public double duration() {
        return channels.getOrDefault(UpgradeChannels.DURATION, 1.0);
    }

    @Deprecated
    public int batch() {
        return (int) Math.round(channels.getOrDefault(UpgradeChannels.BATCH, 0.0));
    }

    @Deprecated
    public double energyCapacity() {
        return channels.getOrDefault(UpgradeChannels.ENERGY_CAPACITY, 1.0);
    }

    @Deprecated
    public double fluidCapacity() {
        return channels.getOrDefault(UpgradeChannels.FLUID_CAPACITY, 1.0);
    }

    public boolean isNone() {
        return channels.isEmpty();
    }

    // ───── 工厂方法 ─────

    /** 用任意通道表构造效果；所有通道必须已注册，未知通道会直接报错。 */
    public static UpgradeEffect ofChannel(ResourceLocation id, double value) {
        return new UpgradeEffect(Map.of(Objects.requireNonNull(id, "id"), value));
    }

    public static UpgradeEffect ofChannels(Map<ResourceLocation, Double> channels) {
        return new UpgradeEffect(channels);
    }

    @Deprecated
    public static UpgradeEffect ofSpeed(int add) {
        return ofChannel(UpgradeChannels.SPEED, add);
    }

    @Deprecated
    public static UpgradeEffect ofDuration(double k) {
        return ofChannel(UpgradeChannels.DURATION, k);
    }

    @Deprecated
    public static UpgradeEffect ofEfficiency(double k) {
        return ofChannel(UpgradeChannels.POWER, k);
    }

    @Deprecated
    public static UpgradeEffect ofBatch(int batch) {
        return ofChannel(UpgradeChannels.BATCH, batch);
    }

    @Deprecated
    public static UpgradeEffect global(double k) {
        return ofChannel(UpgradeChannels.POWER, k);
    }

    @Deprecated
    public static UpgradeEffect ofEnergyCapacity(double k) {
        return ofChannel(UpgradeChannels.ENERGY_CAPACITY, k);
    }

    @Deprecated
    public static UpgradeEffect ofFluidCapacity(double k) {
        return ofChannel(UpgradeChannels.FLUID_CAPACITY, k);
    }

    /** 合并两条通道表，逐通道按注册的合并规则结算。 */
    public static UpgradeEffect combine(UpgradeEffect a, UpgradeEffect b) {
        if (a == null) return b == null ? NONE : b;
        if (b == null) return a;
        Map<ResourceLocation, Double> merged = UpgradeChannels.merge(a.channels, b.channels);
        return merged.isEmpty() ? NONE : new UpgradeEffect(merged);
    }
}
