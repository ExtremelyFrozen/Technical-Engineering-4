package com.modularmc.kenergy.common.item.upgrades;

import com.modularmc.kenergy.api.blockentity.IUpgradableMachine;

public class LevelupSmoke extends UpgradeItem {

    public LevelupSmoke() {
        super(0);
        asSpecialization();
    }

    public LevelupSmoke(Properties properties) {
        super(0, properties);
        asSpecialization();
    }

    @Override
    public boolean canApply(IUpgradableMachine machine) {
        return machine.isType("FURNACE");
    }

    @Override
    public boolean effect(IUpgradableMachine machine) {
        machine.setRecipeMode(IUpgradableMachine.RECIPE_MODE_SMOKING);
        return true;
    }
}
