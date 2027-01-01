package com.modularmc.kenergy.integration.kubejs;

import com.modularmc.kenergy.common.item.upgrades.UpgradeConstants;
import com.modularmc.kenergy.common.item.upgrades.UpgradeEffect;

/**
 * 绑定到 KubeJS 全局对象 {@code KERUpgrades} 的参数函数集合：
 * 既可以把升级通道组装为 {@link UpgradeEffect} 传给自定义升级构建器，
 * 也可以查询内置升级三档卡的现有参数（档位 1 起，越界自动钳到首/末档）。
 */
public final class KERUpgradeScriptApi {

    /** 六通道一起传入；只在运行期脚本调用，参数由脚本或构建器校验。 */
    public UpgradeEffect of(double power, int speed, double duration, int batch,
                            double energyCapacity, double fluidCapacity) {
        return new UpgradeEffect(power, speed, duration, batch, energyCapacity, fluidCapacity);
    }

    /**
     * 声明一条命名通道；通道必须已在 Java 侧注册，省略命名空间时补 kenergyengineering。
     */
    public UpgradeEffect channel(String channelId, double value) {
        return UpgradeEffect.ofChannel(com.modularmc.kenergy.api.upgrade.UpgradeChannels.parseId(channelId), value);
    }

    /** 整合组件·全局倍率 k：速度 ×k、功率 ×k、并行 ×k。 */
    public UpgradeEffect global(double k) {
        return UpgradeEffect.global(k);
    }

    /** 超频回路：每 tick 推进速度 +N（自然数）。 */
    public UpgradeEffect speed(int add) {
        return UpgradeEffect.ofSpeed(add);
    }

    /** 工序精简：配方耗时倍率（如 0.8 = -20%）。 */
    public UpgradeEffect duration(double multiplier) {
        return UpgradeEffect.ofDuration(multiplier);
    }

    /** 节能回路：运行功率倍率（如 0.8 = -20%）。 */
    public UpgradeEffect efficiency(double multiplier) {
        return UpgradeEffect.ofEfficiency(multiplier);
    }

    /** 并行处理核心：并行运行数 +N。 */
    public UpgradeEffect batch(int add) {
        return UpgradeEffect.ofBatch(add);
    }

    /** 储能扩充：能量容量倍率。 */
    public UpgradeEffect energyCapacity(double multiplier) {
        return UpgradeEffect.ofEnergyCapacity(multiplier);
    }

    /** 储液扩充：流体容量倍率。 */
    public UpgradeEffect fluidCapacity(double multiplier) {
        return UpgradeEffect.ofFluidCapacity(multiplier);
    }

    /** 组合多条效果通道（逐通道按注册的合并规则结算）。 */
    public UpgradeEffect combine(UpgradeEffect first, UpgradeEffect second) {
        return UpgradeEffect.combine(first, second);
    }

    // ── 内置升级参数查询（档位 1..3） ─────────────────────────────────

    public double tierMultiply(int level) {
        return pick(UpgradeConstants.TIER_MULTIPLY, level, 1.0);
    }

    public int speedAdd(int level) {
        return pick(UpgradeConstants.SPEED_ADD, level, 0);
    }

    public double durationMultiply(int level) {
        return pick(UpgradeConstants.DURATION_MULTIPLY, level, 1.0);
    }

    public double efficiencyPower(int level) {
        return pick(UpgradeConstants.EFFICIENCY_POWER, level, 1.0);
    }

    public int parallelBatch(int level) {
        return pick(UpgradeConstants.PARALLEL_BATCH, level, 0);
    }

    public double energyCapacityMultiply(int level) {
        return pick(UpgradeConstants.ENERGY_CAPACITY_MULTIPLY, level, 1.0);
    }

    public double fluidCapacityMultiply(int level) {
        return pick(UpgradeConstants.FLUID_CAPACITY_MULTIPLY, level, 1.0);
    }

    public double synPower() {
        return UpgradeConstants.SYN_POWER;
    }

    public int synPhotosynFe() {
        return UpgradeConstants.SYN_PHOTOSYN_FE;
    }

    public int rangeCapMultiplier() {
        return UpgradeConstants.RG_CAP_MULTIPLIER;
    }

    public int potionAmplifier() {
        return UpgradeConstants.POTION_AMPLIFIER;
    }

    public double byproductPressChance() {
        return UpgradeConstants.BYPRODUCT_PRESS_CHANCE;
    }

    public int byproductPressCount() {
        return UpgradeConstants.BYPRODUCT_PRESS_COUNT;
    }

    public double byproductFilterChance() {
        return UpgradeConstants.BYPRODUCT_FILTER_CHANCE;
    }

    private static double pick(double[] values, int level, double fallback) {
        if (values.length == 0) return fallback;
        return values[UpgradeConstants.index(level, values.length)];
    }

    private static int pick(int[] values, int level, int fallback) {
        if (values.length == 0) return fallback;
        return values[UpgradeConstants.index(level, values.length)];
    }
}
