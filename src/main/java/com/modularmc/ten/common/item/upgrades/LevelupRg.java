package com.modularmc.ten.common.item.upgrades;

/**
 * 增益组件·范围（26.1.2 适配版）：每张把工作半径按初始半径的 50% 追加一次。
 * <p>
 * 1.21.1 的范围调节面板尚未迁到 26.1.2，因此这里沿用半径语义：
 * 装卡门禁看 {@code getCurrentRadius() > 0}，副作用通过 {@code setCurrentRadius} 生效。
 * 面板移植后改回 {@code supportsRangeAdjust()} + {@code applyAdjustRangeCapMultiplier}。
 */
public class LevelupRg extends UpgradeItem {

    public LevelupRg() {
        super(0);
        asModifier(UpgradeEffect.NONE);
    }

    public LevelupRg(Properties properties) {
        super(0, properties);
        asModifier(UpgradeEffect.NONE);
    }

    @Override
    public boolean canApply(IUpgradableMachine machine) {
        // 半径 > 0 的机器才吃范围（与 26.1.2 旧实现一致）
        return machine.getCurrentRadius() > 0;
    }

    @Override
    public boolean effect(IUpgradableMachine machine) {
        // Only called when canApply already returned true, so radius > 0 is guaranteed
        int addRadius = (int) (machine.getInitialRadius() * UpgradeConstants.RG_RANGE_FRACTION);
        machine.setCurrentRadius(machine.getCurrentRadius() + addRadius);
        return true;
    }
}