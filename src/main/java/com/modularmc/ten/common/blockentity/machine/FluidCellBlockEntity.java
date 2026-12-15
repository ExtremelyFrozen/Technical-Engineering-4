package com.modularmc.ten.common.blockentity.machine;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.modularmc.ten.api.blockentity.CmMachineBlockEntity;
import com.modularmc.ten.api.capability.MachineFluidTank;
import com.modularmc.ten.api.option.FaceOption;
import com.modularmc.ten.api.option.IMachineType;
import com.modularmc.ten.api.option.IngredientType;
import com.modularmc.ten.api.option.MachineType;
import com.modularmc.ten.common.gui.TENMachineBlockUIFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class FluidCellBlockEntity extends CmMachineBlockEntity {

    public FluidCellBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        setCapacity(0);
        setEfficiency(0);
        tanks.add(new MachineFluidTank(1280000));
    }

    @Override
    public int inventorySize() {
        return 0;
    }

    @Override
    public IMachineType machineType() {
        return MachineType.FLUID_CELL;
    }

    @Override
    public int initialFaceModeEnergy() {
        return FaceOption.NONE;
    }

    @Override
    public int initialFaceModeItem() {
        return FaceOption.NONE;
    }

    @Override
    public IngredientType tankType(int tank) {
        return IngredientType.BOTH;
    }

    @Override
    protected boolean enforcesUniqueItemSlots() {
        return false;
    }

    @Override
    public boolean valid(int slot, ItemStack stack) {
        return false;
    }

    @Override
    public ModularUI createUI(BlockUIMenuType.BlockUIHolder holder) {
        return buildMachineUI(holder, TENMachineBlockUIFactory.backgroundFor(machineType()), root -> root.addChild(TENMachineBlockUIFactory.fluidGaugeModular(this, 79, 18, 18, 50, 0)), root -> {});
    }

    @Override
    public void tick() {
        doBaseData();
    }

    @Override
    public boolean supportsUpgradeSlots() {
        return false;
    }
}
