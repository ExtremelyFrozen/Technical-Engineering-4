package com.modularmc.ten.common.item.upgrades;


public class LevelupMagma extends UpgradeItem {

    public LevelupMagma() {
        super(0);
        asSpecialization();
    }

    public LevelupMagma(Properties properties) {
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

