package com.modularmc.kenergy.common.item.upgrades;

import com.modularmc.kenergy.api.blockentity.IUpgradableMachine;

public class LevelupPotion extends UpgradeItem {

    public LevelupPotion() {
        super(0);
        asSpecialization();
    }

    public LevelupPotion(Properties properties) {
        super(0, properties);
        asSpecialization();
    }

    @Override
    public boolean canApply(IUpgradableMachine machine) {
        return machine.isType("BEACON");
    }

    @Override
    public boolean effect(IUpgradableMachine machine) {
        return true;
    }
}
