package com.modularmc.ten.common.item.upgrades;

/**
 * 增益组件·储能扩充三档：只抬能量容量（×2 / ×4 / ×8），运行参数一律不动。
 *
 * <p>
 * 按增益组件的既有规则可叠加：每张只贡献增量，容量倍率 = {@code 1 + Σ(倍率 − 1)}，
 * 上限由升级槽数量决定（六槽可堆到 1 + 6×7 = 43 倍）。容量最终还会乘全局倍率 k，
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
}
