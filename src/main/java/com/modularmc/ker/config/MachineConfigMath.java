package com.modularmc.ker.config;

/**
 * machine.* 配置项到机器数值的纯计算映射。
 * <p>
 * 把计算独立出来，避免把倍率语义散落在方块实体里，也便于不加载 NeoForge 配置系统做单测。
 *
 * <ul>
 * <li>{@link #DEFAULT_BASE_ENERGY_CAPACITY} 是 {@code machine.baseEnergyCapacity} 的默认值，
 * 也是原有各机器容量的参照基准：默认 10000 时所有机器保持既有数值不变。</li>
 * <li>{@code energyMultiplier} 只作用于耗能端的 FE/t（加工/效果/功能机器），
 * 不放大引擎发电功率或能量单元的传输规格，避免同一份燃料因倍率改变总产能或峰值。</li>
 * </ul>
 */
public final class MachineConfigMath {

    /** {@code machine.baseEnergyCapacity} 的默认值，缩放后应保持既有容量不变。 */
    public static final int DEFAULT_BASE_ENERGY_CAPACITY = 10000;

    private MachineConfigMath() {}

    /**
     * 按 {@code baseEnergyCapacity} 缩放机器基础容量：{@code value × configuredBase / 10000}。
     * 默认配置 10000 时原样返回。
     */
    public static int scaleCapacityFromBase(int baseCapacity, int configuredBase) {
        if (baseCapacity <= 0) return 0;
        if (configuredBase <= 0 || configuredBase == DEFAULT_BASE_ENERGY_CAPACITY) return baseCapacity;
        long scaled = Math.round(baseCapacity * (configuredBase / (double) DEFAULT_BASE_ENERGY_CAPACITY));
        return clampPositive(scaled);
    }

    /**
     * 按 {@code baseEnergyCapacity} 缩放容量派生出的传输速率（充能/放电上限）。
     */
    public static int scaleRateFromBase(int baseRate, int configuredBase) {
        return scaleCapacityFromBase(baseRate, configuredBase);
    }

    /**
     * 按 {@code energyMultiplier} 缩放耗能 FE/t。非法倍率回退为 1.0，结果至少为 1。
     */
    public static int scaleConsumption(int baseEfficiency, double multiplier) {
        if (baseEfficiency <= 0) return baseEfficiency;
        double safeMultiplier = (Double.isFinite(multiplier) && multiplier > 0.0) ? multiplier : 1.0;
        long scaled = Math.round(baseEfficiency * safeMultiplier);
        return clampPositive(scaled);
    }

    private static int clampPositive(long value) {
        return (int) Math.max(1L, Math.min(Integer.MAX_VALUE, value));
    }
}