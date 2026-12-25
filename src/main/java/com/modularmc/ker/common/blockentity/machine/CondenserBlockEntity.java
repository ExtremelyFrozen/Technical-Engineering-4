package com.modularmc.ker.common.blockentity.machine;

import com.modularmc.ker.api.blockentity.ProcessingMachineBlockEntity;
import com.modularmc.ker.api.option.IngredientType;
import com.modularmc.ker.api.option.MachineType;
import com.modularmc.ker.common.data.KERFluids;
import com.modularmc.ker.common.gui.KERMachineBlockUIFactory;
import com.modularmc.ker.utils.TagHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;

public class CondenserBlockEntity extends ProcessingMachineBlockEntity {

    /**
     * Counter tracking successful processing ticks for periodic catalyst
     * consumption. Every 20 processing ticks, one catalyst is consumed.
     * Initialized to 20 so the first processing tick immediately consumes
     * (matching the old {@code getAliveTime() % 20 == 0} behavior where
     * tick 0 triggered consumption).
     */
    private int catalystTickCounter = 20;

    /** 供 JEI/EMI 信息页使用的文案列表：按序读取 info.matter_condenser.N，遇到未定义键即停。 */
    public static java.util.List<net.minecraft.network.chat.Component> infoPages() {
        java.util.List<net.minecraft.network.chat.Component> lines = new java.util.ArrayList<>();
        for (int i = 0;; i++) {
            String key = "kenergyengineering.info.matter_condenser." + i;
            net.minecraft.network.chat.Component line = net.minecraft.network.chat.Component.translatable(key);
            if (line.getString().equals(key)) {
                return lines;
            }
            lines.add(line);
        }
    }

    public CondenserBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {        super(type, pos, state);
        setCapacity(kFE(20));
        setEfficiency(30);
        tanks.add(new com.modularmc.ker.api.capability.MachineFluidTank(1000));
    }

    @Override
    public int machineType() {
        return MachineType.MATTER_CONDENSER;
    }

    @Override
    public int inventorySize() {
        return 1;
    }

    @Override
    public IngredientType slotType(int slot) {
        return IngredientType.INPUT;
    }

    @Override
    public boolean valid(int slot, ItemStack stack) {
        return TagHelper.containsItem(stack.getItem(), TagHelper.keyItem("kenergyengineering:catalyst"));
    }

    @Override
    public IngredientType tankType(int tank) {
        return IngredientType.OUTPUT;
    }

    @Override
    public boolean valid(int slot, FluidStack stack) {
        return true;
    }

    @Override
    public ModularUI createUI(BlockUIMenuType.BlockUIHolder holder) {
        return buildMachineUI(holder, KERMachineBlockUIFactory.backgroundFor(machineType()), root -> {
            // 输入槽 (79,32)：中心 x=88 与宽进度条竖中线 (48+40) 对齐（翻新时 79→39 左移导致偏离，恢复）；
            // y=32 中心 41 符合主区中线，与流体槽 (143,17) 中心 42 协调
            root.addChild(KERMachineBlockUIFactory.machineSlotModular(this, 0, 79, 32));
        }, root -> {
            root.addChild(KERMachineBlockUIFactory.energyGaugeModular(this, 8, 18, true));
            root.addChild(KERMachineBlockUIFactory.progressGaugeWide(this, 48, 57, true));
            root.addChild(KERMachineBlockUIFactory.fluidGaugeModular(this, 143, 17, 18, 50, 0));
        });
    }

    /**
     * 单次加工基准时长 1000 tick（50 秒）。
     * 生成速率规格：最低 0.001 mB/s。单次产出 5mB×B，B=1 时
     * 5mB / 50s = 0.1 mB/s ≥ 0.001 mB/s，规格恒满足（见契约测试
     * {@code S2_CondenserGenerationRate}）。
     */
    @Override
    public int baseTickTime() {
        return 1000;
    }

    @Override
    public boolean conditionStart() {
        // ── P1-T3b: Compute and lock B_actual ──
        int B_theory = 1 + batch;

        // B_byInput: catalyst must be present for any processing
        boolean hasCatalyst = !itemHandler.getStackInSlot(0).isEmpty();

        // If catalyst is gone and we had a lock, clear it.
        // NOTE: 催化剂耗尽即暂停（清锁返回 false）为接受现状，不改暂停语义：
        // 最低生成速率规格 0.001 mB/s 远低于实际 0.1 mB/s，
        // 暂停导致的平均速率下降不构成速率违约（用户以最低速率规格确认）。
        if (!hasCatalyst) {
            clearLockedBatch();
            return false;
        }

        // Only compute and lock B when no lock exists yet
        if (!hasLockedBatch()) {
            // Lock maxProgress with durationMultiplier captured at operation start
            maxProgress = Math.max(1, (int) Math.ceil(baseTickTime() * durationMultiplier));
            lockMaxProgressForNewOperation(maxProgress);

            int B_byInput = hasCatalyst ? B_theory : 0;

            // B_byTank: floor(availTankCapacity / 5mB)
            int B_byTank = 0;
            if (!tanks.isEmpty()) {
                int availTank = tanks.get(0).getCapacity() - tanks.get(0).getFluidAmount();
                B_byTank = availTank / 5;
            }

            // B_byEnergy: how many ticks can current energy sustain?
            int baseFe = Math.max(1, getActualEfficiency());
            int B_byEnergy = energyStorage != null ? energyStorage.getEnergyStored() / baseFe : 0;

            // Lock B_actual — validateAndLockB clears lock on failure
            if (!validateAndLockB(B_theory, B_byInput, Integer.MAX_VALUE, B_byTank, B_byEnergy)) {
                return false;
            }
        }

        return true;
    }

    @Override
    public boolean cooking() {
        // Pure capacity predicate: only check if output tank has space for B×5mB.
        // No progress read/write, no catalyst consumption, no side effects.
        // Progress is preserved when output is full (P1 target semantics).
        int B = getLockedBatchSize();
        FluidStack produced = new FluidStack(KERFluids.LIQUID_BIZARRERIE_SOURCE.get(), 5 * B);
        if (tanks.isEmpty() || tanks.get(0).fill(produced, IFluidHandler.FluidAction.SIMULATE) < produced.getAmount()) {
            return true; // tank full → block processing
        }
        return false;
    }

    @Override
    protected void onProcessTick() {
        // Catalyst consumption: 1 unit every 20 successful processing ticks.
        // Only consumed when this tick actually processes (energy consumed,
        // progress advanced). Not consumed on stalled/blocked ticks.
        // Single catalyst per cycle (not multiplied by B), matching old semantics.
        catalystTickCounter++;
        if (catalystTickCounter >= 20) {
            catalystTickCounter = 0;
            ItemStack catalyst = itemHandler.getStackInSlot(0);
            if (!catalyst.isEmpty()) {
                catalyst.shrink(1);
            }
        }
    }

    @Override
    public void onCookFinish() {
        if (!tanks.isEmpty()) {
            int B = getLockedBatchSize();
            FluidStack produced = new FluidStack(KERFluids.LIQUID_BIZARRERIE_SOURCE.get(), 5 * B);
            int filled = tanks.get(0).fill(produced, IFluidHandler.FluidAction.SIMULATE);
            if (filled >= produced.getAmount()) {
                tanks.get(0).fill(produced, IFluidHandler.FluidAction.EXECUTE);
            }
        }
        clearLockedBatch();
    }
}
