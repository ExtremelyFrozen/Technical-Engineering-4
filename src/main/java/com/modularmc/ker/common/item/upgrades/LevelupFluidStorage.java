package com.modularmc.ker.common.item.upgrades;

/**
 * 增益组件·储液扩充三档：只抬流体容量（×2 / ×4 / ×8），运行参数一律不动。
 *
 * <p>
 * 与储能扩充同规则：可叠加，倍率按卡面数值直接相加（两张 ×8 = ×16），再乘全局倍率 k。
 * 没有流体罐的机器装上它不会有任何收益，因此在放入时由设备侧直接拒绝。
 */
public class LevelupFluidStorage extends UpgradeItem {

    public LevelupFluidStorage() {
        this(1);
    }

    public LevelupFluidStorage(int level) {
        super(0);
        int i = UpgradeConstants.index(level, UpgradeConstants.FLUID_CAPACITY_MULTIPLY.length);
        asModifier(UpgradeEffect.ofFluidCapacity(UpgradeConstants.FLUID_CAPACITY_MULTIPLY[i])).variant(level);
    }

    public LevelupFluidStorage(Properties properties, int level) {
        super(0, properties);
        int i = UpgradeConstants.index(level, UpgradeConstants.FLUID_CAPACITY_MULTIPLY.length);
        asModifier(UpgradeEffect.ofFluidCapacity(UpgradeConstants.FLUID_CAPACITY_MULTIPLY[i])).variant(level);
    }
}
