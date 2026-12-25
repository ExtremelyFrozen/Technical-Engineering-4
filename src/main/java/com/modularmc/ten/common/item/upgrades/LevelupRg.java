package com.modularmc.ten.common.item.upgrades;

/**
 * 增益组件·范围（26.1.2 过渡版）：
 * <ul>
 * <li>已接入范围调节面板的机型（supportsRangeAdjust 为真）：每张把面板可设上限 ×2，不改实际范围。</li>
 * <li>尚未迁移面板的旧机型：保持旧语义，按初始半径的 50% 追加一次半径。</li>
 * </ul>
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
        return machine.supportsRangeAdjust() || machine.getCurrentRadius() > 0;
    }

    @Override
    public boolean effect(IUpgradableMachine machine) {
        if (machine.supportsRangeAdjust()) {
            machine.applyAdjustRangeCapMultiplier(UpgradeConstants.RG_CAP_MULTIPLIER);
            return true;
        }
        int addRadius = (int) (machine.getInitialRadius() * UpgradeConstants.RG_RANGE_FRACTION);
        machine.setCurrentRadius(machine.getCurrentRadius() + addRadius);
        return true;
    }
}