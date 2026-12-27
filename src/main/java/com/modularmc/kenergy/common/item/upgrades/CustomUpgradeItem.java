package com.modularmc.kenergy.common.item.upgrades;

import com.modularmc.kenergy.api.blockentity.IUpgradableMachine;

import net.minecraft.network.chat.Component;

/**
 * KubeJS 注册的自定义升级物品：行为全部由 {@link CustomUpgradeSpec} 驱动，
 * 构造时把参数落到 {@link UpgradeItem} 的既有字段，结算直接复用原版升级链路。
 */
public class CustomUpgradeItem extends UpgradeItem {

    private final CustomUpgradeSpec spec;
    private final Component title;

    public CustomUpgradeItem(Properties properties, CustomUpgradeSpec spec, Component title) {
        super(0, properties);
        this.spec = spec;
        this.title = title;
        switch (spec.category()) {
            case TIER -> asTier(spec.family(), spec.tier(), spec.effect());
            case SPECIALIZATION -> {
                asSpecialization();
                // 独特组件走 marker/effect，若脚本仍填了数值通道则忽略，避免与整机唯一语义冲突。
            }
            case MODIFIER -> asModifier(spec.effect());
        }
        if (spec.maxPerMachine() > 0) {
            limitedTo(spec.maxPerMachine());
        }
    }

    public CustomUpgradeSpec spec() {
        return spec;
    }

    @Override
    public Object stackingKey() {
        // 每个注册物品各自占一个身份键，多张同物品按 maxPerMachine 限制。
        return this;
    }

    @Override
    public Component customTitle() {
        return title;
    }

    @Override
    public boolean canApply(IUpgradableMachine machine) {
        if (!spec.onlyMachines().isEmpty() && spec.onlyMachines().stream().noneMatch(machine::isType)) {
            return false;
        }
        return spec.excludeMachines().stream().noneMatch(machine::isType);
    }

    @Override
    public boolean effect(IUpgradableMachine machine) {
        if (spec.photosyn()) {
            machine.applyPhotosyn();
        }
        if (spec.unlimitedEnergyTransfer()) {
            machine.setUnlimitedEnergyTransfer(true);
        }
        if (spec.recipeMode() >= 0) {
            machine.setRecipeMode(spec.recipeMode());
        }
        if (spec.rangeCapMultiplier() > 0 && machine.supportsRangeAdjust()) {
            machine.applyAdjustRangeCapMultiplier(spec.rangeCapMultiplier());
        }
        return true;
    }
}
