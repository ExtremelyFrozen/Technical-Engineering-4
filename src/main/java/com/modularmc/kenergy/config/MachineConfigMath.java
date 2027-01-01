package com.modularmc.kenergy.config;

/**
 * machine.* 配置项到机器数值的纯计算映射。
 * <p>
 * 把计算独立出来，避免把倍率语义散落在方块实体里，也便于不加载 NeoForge 配置系统做单测。
 *
 * <ul>
 * <li>{@link #DEFAULT_ENERGY_CAPACITY} 是机器未声明容量时的兜底基准容量（10000 FE）。</li>
 * <li>{@code baseEnergyCapacityMultiplier} 是全局容量倍率（默认 1.0），同时缩放基础容量与由其派生出的
 * 充能/放电上限；不再使用“10000 为基准”的相对换算。</li>
 * <li>{@code energyMultiplier} 只作用于耗能端的 FE/t（加工/效果/功能机器）。</li>
 * <li>{@code generationMultiplier} 只作用于引擎的发电功率与同一份燃料的总产能。</li>
 * <li>数据包 {@code machine_tuning} 可为单个方块再乘一个局部倍率，与全局配置相乘生效。</li>
 * </ul>
 */
public final class MachineConfigMath {

    /** 机器未声明容量时的兜底基准容量（FE）。 */
    public static final int DEFAULT_ENERGY_CAPACITY = 10000;

    /** {@code machine.baseEnergyCapacityMultiplier} 的默认值：不缩放。 */
    public static final double DEFAULT_BASE_ENERGY_CAPACITY_MULTIPLIER = 1.0;

    private MachineConfigMath() {}

    /**
     * 按容量倍率缩放机器基础容量：{@code value × multiplier}，至少为 1。
     * 非法倍率（非有限值或 &lt;= 0）回退为 1.0。
     */
    public static int scaleCapacity(int baseCapacity, double multiplier) {
        if (baseCapacity <= 0) return 0;
        long scaled = Math.round(baseCapacity * sanitizeMultiplier(multiplier));
        return clampPositive(scaled);
    }

    /**
     * 按容量倍率缩放由容量派生出的传输速率（充能/放电上限）。
     */
    public static int scaleRate(int baseRate, double multiplier) {
        return scaleCapacity(baseRate, multiplier);
    }

    /**
     * 按耗能倍率缩放耗能 FE/t。非法倍率回退为 1.0，结果至少为 1。
     */
    public static int scaleConsumption(int baseEfficiency, double multiplier) {
        if (baseEfficiency <= 0) return baseEfficiency;
        long scaled = Math.round(baseEfficiency * sanitizeMultiplier(multiplier));
        return clampPositive(scaled);
    }

    /**
     * 按产能倍率缩放引擎额定 FE/t 或燃料总能量预算。非法倍率回退为 1.0，结果至少为 1。
     */
    public static int scaleGeneration(int baseValue, double multiplier) {
        return scaleConsumption(baseValue, multiplier);
    }

    /**
     * 合并全局配置倍率与数据包局部倍率：两者都先归一到正有限值，再相乘。
     * 乘积溢出或非法时回退为 1.0。
     */
    public static double effectiveMultiplier(double globalMultiplier, double localMultiplier) {
        double product = sanitizeMultiplier(globalMultiplier) * sanitizeMultiplier(localMultiplier);
        return Double.isFinite(product) && product > 0.0 ? product : 1.0;
    }

    public static double sanitizeMultiplier(double multiplier) {
        return Double.isFinite(multiplier) && multiplier > 0.0 ? multiplier : 1.0;
    }

    private static int clampPositive(long value) {
        return (int) Math.max(1L, Math.min(Integer.MAX_VALUE, value));
    }
}
