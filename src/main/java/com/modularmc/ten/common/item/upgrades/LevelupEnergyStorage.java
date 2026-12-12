package com.modularmc.ten.common.item.upgrades;

/**
 * 增益组件·储能扩充三档：只抬能量容量（×2 / ×4 / ×8），运行参数一律不动。
 *
 * <p>
 * 三档同属一个类，因此整机按 {@code validUpgrade} 只收一张——容量倍率取装上的那张，
 * 不允许 II 档叠 III 档。容量最终还会乘上全局倍率 k，见 {@code CmMachineBlockEntity} 的容量结算。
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
