package com.modularmc.kenergy.common.blockentity.machine;

import com.modularmc.kenergy.api.blockentity.CmMachineBlockEntity;
import com.modularmc.kenergy.api.option.IngredientType;
import com.modularmc.kenergy.api.option.MachineType;
import com.modularmc.kenergy.common.gui.KERMachineBlockUIFactory;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;

public class CreativeCellBlockEntity extends CmMachineBlockEntity {

    public CreativeCellBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        setCapacity(Integer.MAX_VALUE);
    }

    @Override
    public int machineType() {
        return MachineType.CREATIVE_CELL;
    }

    @Override
    public int initialFaceModeEnergy() {
        // 同能量单元：创造单元默认「输出」并开启能量页主动输出，对外供电
        return com.modularmc.kenergy.api.option.FaceOption.BE_OUT;
    }

    @Override
    public boolean initialActiveOutput(int changeType) {
        return changeType == com.modularmc.kenergy.api.option.FaceOption.TYPE_ENERGY;
    }

    @Override
    public int inventorySize() {
        return 2;
    }

    @Override
    public IngredientType slotType(int slot) {
        // 创造单元槽位需可放入电池物品（充电），必须可进可出（BOTH）。
        return IngredientType.BOTH;
    }

    @Override
    protected boolean enforcesUniqueItemSlots() {
        // 两槽同为充电位，同款电池分放两槽是正常用法
        return false;
    }

    @Override
    public boolean valid(int slot, ItemStack stack) {
        var energy = stack.getCapability(net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.ITEM);
        if (energy == null) return false;
        return energy.canReceive() && energy.getEnergyStored() < energy.getMaxEnergyStored();
    }

    @Override
    public IngredientType tankType(int tank) {
        return IngredientType.IGNORE;
    }

    @Override
    public boolean valid(int slot, FluidStack stack) {
        return false;
    }

    @Override
    public boolean hasUpgrade() {
        return false;
    }

    @Override
    public ModularUI createUI(BlockUIMenuType.BlockUIHolder holder) {
        return buildMachineUI(holder, KERMachineBlockUIFactory.backgroundFor(machineType()), root -> {
            root.addChild(KERMachineBlockUIFactory.machineSlotPower(this, 0, 42, 32, true));
            root.addChild(KERMachineBlockUIFactory.machineSlotPower(this, 1, 115, 32, true));
        }, root -> {
            root.addChild(KERMachineBlockUIFactory.energyGaugeModular(this, 81, 18, true));
        });
    }

    @Override
    public void tick() {
        doBaseData();
        if (energyStorage == null) return;
        // Always full — extractEnergy can drain but this refills every tick
        energyStorage.setEnergy(maxStorageEnergy);
        setActive(true);

        if (!signalAllowRun() || itemHandler == null || itemHandler.getSlots() < 2) return;

        for (int slot = 0; slot < 2; slot++) {
            ItemStack stack = itemHandler.getStackInSlot(slot);
            if (stack.getCount() != 1) continue;
            var energy = stack.getCapability(net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.ITEM);
            if (energy == null || !energy.canReceive()) continue;
            int accepted = energy.receiveEnergy(Integer.MAX_VALUE, false);
            if (accepted > 0) {
                energyStorage.extractEnergy(accepted, false);
            }
        }

        // 主动能量输出已统一收口至 doBaseData → doActiveEnergyIo（防双推）
    }

    @Override
    public boolean supportsUpgradeSlots() {
        return false;
    }
}
