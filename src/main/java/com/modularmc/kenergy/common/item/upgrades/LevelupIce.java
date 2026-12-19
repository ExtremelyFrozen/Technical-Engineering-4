package com.modularmc.kenergy.common.item.upgrades;

import com.modularmc.kenergy.api.blockentity.IUpgradableMachine;

public class LevelupIce extends UpgradeItem {

    public LevelupIce() {
        super(0);
        asSpecialization();
    }

    public LevelupIce(Properties properties) {
        super(0, properties);
        asSpecialization();
    }

    @Override
    public boolean canApply(IUpgradableMachine machine) {
        return machine.isType("QUARRY");
    }

    @Override
    public boolean effect(IUpgradableMachine machine) {
        return true;
    }
}
