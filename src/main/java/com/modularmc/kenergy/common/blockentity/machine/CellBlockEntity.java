package com.modularmc.kenergy.common.blockentity.machine;

import com.modularmc.kenergy.api.blockentity.CmMachineBlockEntity;
import com.modularmc.kenergy.api.option.IngredientType;
import com.modularmc.kenergy.common.gui.KERMachineBlockUIFactory;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;

public class CellBlockEntity extends CmMachineBlockEntity {

    public CellBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        setCapacity(kFE(1000));
        setEfficiency(100);
    }

    @Override
    public int inventorySize() {
        return 2;
    }

    @Override
    public int machineType() {
        return com.modularmc.kenergy.api.option.MachineType.CELL;
    }

    @Override
    public int initialFaceModeEnergy() {
        // 能量单元是产能方，默认「输出」并开启能量页主动输出：向相邻机器或设备放电。
        return com.modularmc.kenergy.api.option.FaceOption.BE_OUT;
    }

    @Override
    public boolean initialActiveOutput(int changeType) {
        return changeType == com.modularmc.kenergy.api.option.FaceOption.TYPE_ENERGY;
    }

    @Override
    public IngredientType slotType(int slot) {
        // 能量单元两个槽都用于充放电，必须可进可出（BOTH）；IGNORE 会同时禁止放入与取出。
        return IngredientType.BOTH;
    }

    @Override
    protected boolean enforcesUniqueItemSlots() {
        // 槽 0 放电、槽 1 充电，同款电池一满一空分放两槽是正常用法
        return false;
    }

    @Override
    public boolean valid(int slot, ItemStack stack) {
        var energy = stack.getCapability(net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.ITEM);
        if (energy == null) return false;
        if (slot == 0) {
            return energy.canExtract();
        }
        if (slot == 1) {
            return energy.canReceive() && energy.getEnergyStored() < energy.getMaxEnergyStored();
        }
        return false;
    }

    @Override
    public ModularUI createUI(BlockUIMenuType.BlockUIHolder holder) {
        return buildMachineUI(holder, KERMachineBlockUIFactory.backgroundFor(machineType()), root -> {
            root.addChild(KERMachineBlockUIFactory.machineSlotPower(this, 0, 42, 32, false));
            root.addChild(KERMachineBlockUIFactory.machineSlotPower(this, 1, 115, 32, true));
        }, root -> root.addChild(KERMachineBlockUIFactory.energyGaugeModular(this, 81, 18, true)));
    }

    @Override
    public void tick() {
        doBaseData();

        // Sync active state based on energy level for block model texture switching
        // Always runs, even when io is disabled, so the block model shows correct texture
        setActive(energyStorage != null && energyStorage.getEnergyStored() > 0);

        if (!signalAllowRun() || energyStorage == null || itemHandler == null) {
            return;
        }

        ItemStack stack0 = itemHandler.getStackInSlot(0);
        ItemStack stack1 = itemHandler.getStackInSlot(1);

        if (stack0.getCount() == 1) {
            var energy0 = stack0.getCapability(net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.ITEM);
            if (energy0 != null && energy0.canExtract()) {
                int diff = energy0.extractEnergy(maxStorageEnergy - energyStorage.getEnergyStored(), false);
                if (diff > 0) {
                    energyStorage.receiveEnergy(diff, false);
                }
            }
        }

        if (stack1.getCount() == 1) {
            var energy1 = stack1.getCapability(net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.ITEM);
            if (energy1 != null && energy1.canReceive()) {
                int diff = energy1.receiveEnergy(energyStorage.getEnergyStored(), false);
                if (diff > 0) {
                    energyStorage.extractEnergy(diff, false);
                }
            }
        }

        // 主动能量输出已统一收口至 doBaseData → doActiveEnergyIo（防双推）
    }

    @Override
    public boolean supportsUpgradeSlots() {
        // 能量单元只吃「容量」这条线：整合组件给全局倍率，储能扩充当容量倍率。
        // 并行、速度、耗时对纯储能方块没有意义，这些卡放进槽位只会白占。
        return true;
    }

    @Override
    public boolean acceptsUpgrade(com.modularmc.kenergy.common.item.upgrades.UpgradeItem item) {
        if (item.category() == com.modularmc.kenergy.common.item.upgrades.UpgradeCategory.TIER) return true;
        return item instanceof com.modularmc.kenergy.common.item.upgrades.LevelupEnergyStorage;
    }

    @Override
    public boolean acceptsUpgrade(com.modularmc.kenergy.api.upgrade.UpgradeDefinition def, ItemStack stack) {
        if (def == null) return false;
        if (def.category() == com.modularmc.kenergy.common.item.upgrades.UpgradeCategory.TIER) return true;
        return def.effect().energyCapacity() > 1.0;
    }
}
