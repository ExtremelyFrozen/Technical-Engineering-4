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
            case SPECIALIZATION -> asSpecialization();
            case MODIFIER -> asModifier(spec.effect());
        }
        if (spec.category() != UpgradeCategory.SPECIALIZATION && spec.maxPerMachine() > 0) {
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
        if (!spec.onlyMachines().isEmpty() && spec.onlyMachines().stream().noneMatch(ref -> machine.isType(ref) || matchesMachineRef(machine, ref))) {
            return false;
        }
        return spec.excludeMachines().stream().noneMatch(ref -> machine.isType(ref) || matchesMachineRef(machine, ref));
    }

    private static boolean matchesMachineRef(IUpgradableMachine machine, String ref) {
        if (machine instanceof com.modularmc.kenergy.api.blockentity.CmMachineBlockEntity cm) {
            return com.modularmc.kenergy.api.machine.KERMachines.matchesRef(cm.getBlockState(), ref);
        }
        return false;
    }

    @Override
    public boolean effect(IUpgradableMachine machine) {
        // 行为统一由 UpgradeDefinitions 的 behaviors 列表驱动；这里只保留旧二进制调用兼容。
        return true;
    }
}
