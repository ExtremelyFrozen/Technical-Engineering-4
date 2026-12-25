package com.modularmc.ten.common.item.upgrades;

/**
 * 增益组件·储能扩充三档：只抬能量容量（×2 / ×4 / ×8），运行参数一律不动。
 *
 * <p>
 * 可叠加，倍率按卡面数值直接相加：两张 ×8 就是 ×16，五张 ×40，六槽全满 ×48
 * （不是「每张只加 7」的增量口径）。容量最终还会乘全局倍率 k，
 * 见 {@code CmMachineBlockEntity} 的容量结算与 {@code EnergyUnitData#capacity()}。
 */
public class LevelupEnergyStorage extends UpgradeItem {

    public LevelupEnergyStorage() {
        this(1);
    }

    public LevelupEnergyStorage(int level) {
        super(0);
        int i = UpgradeConstants.index(level, UpgradeConstants.ENERGY_CAPACITY_MULTIPLY.length);
        asModifier(UpgradeEffect.ofEnergyCapacity(UpgradeConstants.ENERGY_CAPACITY_MULTIPLY[i])).variant(level);
    }

    public LevelupEnergyStorage(Properties properties, int level) {
        super(0, properties);
        int i = UpgradeConstants.index(level, UpgradeConstants.ENERGY_CAPACITY_MULTIPLY.length);
        asModifier(UpgradeEffect.ofEnergyCapacity(UpgradeConstants.ENERGY_CAPACITY_MULTIPLY[i])).variant(level);
    }
}
