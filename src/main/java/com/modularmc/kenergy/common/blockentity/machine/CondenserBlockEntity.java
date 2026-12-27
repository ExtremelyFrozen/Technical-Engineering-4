package com.modularmc.kenergy.common.blockentity.machine;

import com.modularmc.kenergy.api.blockentity.ProcessingMachineBlockEntity;
import com.modularmc.kenergy.api.option.IngredientType;
import com.modularmc.kenergy.api.option.MachineType;
import com.modularmc.kenergy.common.data.KERFluids;
import com.modularmc.kenergy.common.gui.KERMachineBlockUIFactory;
import com.modularmc.kenergy.utils.TagHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;

import java.util.ArrayList;
import java.util.List;

public class CondenserBlockEntity extends ProcessingMachineBlockEntity {

    /**
     * 凝聚路线说明（语言键 {@code info.matter_condenser.N}，从 0 起遇到缺键即止）。
     * <p>
     * 这台机器没有配方类型——催化剂与能量直接换流体，JEI / EMI 里找不到任何配方入口，
     * 所以「想法」页与两家的信息页共用这一组文案，让查奇异物质 / 液态奇异物质 / 机器本身
     * 都能看到完整链路。改文案只改 {@code KERLangHandler}。
     */
    public static List<Component> infoPages() {
        List<Component> lines = new ArrayList<>();
        for (int i = 0;; i++) {
            String key = "kenergyengineering.info.matter_condenser." + i;
            Component line = Component.translatable(key);
            if (line.getString().equals(key)) {
                return lines;
            }
            lines.add(line);
        }
    }

    /**
     * 成功处理 tick 计数器：每累计 20 个成功处理 tick 消耗 1 个催化剂。
     * 初值为 0，使新放入的催化剂完整支撑一个 20 tick 周期。
     */
    private int catalystTickCounter = 0;

    public CondenserBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        setCapacity(kFE(20));
        setEfficiency(30);
        tanks.add(new com.modularmc.kenergy.api.capability.MachineFluidTank(1000));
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
        return isValidCatalyst(stack);
    }

    /** 催化剂物品判定：物质结晶器槽位校验与 JEI 催化剂页共用同一标签。 */
    public static boolean isValidCatalyst(ItemStack stack) {
        return !stack.isEmpty() && TagHelper.containsItem(stack.getItem(), TagHelper.keyItem("kenergyengineering:catalyst"));
    }

    @Override
    protected boolean keepsProgressWhenStartFails() {
        // 催化剂耗尽时暂停，不清零进度与批次锁；补入催化剂后从原进度继续。
        return true;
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
            // 输入槽 (79,32)：中心 x=88 与宽进度条竖中线 (48+40) 对齐；
            // y=32 中心 41 符合主区中线，与流体槽 (143,17) 中心 42 协调
            root.addChild(KERMachineBlockUIFactory.machineSlotModular(this, 0, 79, 32));
        }, root -> {
            root.addChild(KERMachineBlockUIFactory.energyGaugeModular(this, 8, 18, true));
            root.addChild(KERMachineBlockUIFactory.progressGaugeWide(this, 48, 57, true));
            root.addChild(KERMachineBlockUIFactory.fluidGaugeModular(this, 143, 17, 18, 50, 0));
        });
    }

    @Override
    public int baseTickTime() {
        return 1000;
    }

    @Override
    public boolean conditionStart() {
        // Compute and lock B_actual (四维：输入/流体/输出罐/能量)
        int B_theory = getTheoreticalBatchSize();

        // B_byInput: catalyst must be present for any processing
        boolean hasCatalyst = !itemHandler.getStackInSlot(0).isEmpty();

        // 催化剂耗尽时暂停：保留进度与批次锁，便于补入后从原进度继续；
        // 仅在尚未开始处理时清理空锁。
        if (!hasCatalyst) {
            if (progress <= 0) {
                clearLockedBatch();
            }
            return false;
        }

        // Only compute and lock B when no lock exists yet
        if (!hasLockedBatch()) {
            // 总量 = 配方耗时 × 耗时倍率；速度另按 N 推进（耗时 = 总量 ÷ N）
            maxProgress = scaledDuration(baseTickTime());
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
        // 纯容量谓词：只检查输出罐能否容纳 B×5mB。
        // 无 progress 读写、无催化剂消耗、无副作用——输出满时保留 progress（停机语义）。
        int B = getLockedBatchSize();
        FluidStack produced = new FluidStack((net.minecraft.world.level.material.Fluid) KERFluids.LIQUID_BIZARRERIE.getSource(), 5 * B);
        if (tanks.isEmpty() || tanks.get(0).fill(produced, IFluidHandler.FluidAction.SIMULATE) < produced.getAmount()) {
            return true;
        }
        return false;
    }

    @Override
    protected void onProcessTick() {
        // 催化剂消耗：每 20 个成功处理 tick 消耗 1 个。
        // 仅在实际处理（能量已扣、进度已推进）的 tick 消耗；停机/受阻 tick 不消耗。
        // 单催化剂/周期，不随 B 倍增。
        if (++catalystTickCounter >= 20) {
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
            FluidStack produced = new FluidStack((net.minecraft.world.level.material.Fluid) KERFluids.LIQUID_BIZARRERIE.getSource(), 5 * B);
            int filled = tanks.get(0).fill(produced, IFluidHandler.FluidAction.SIMULATE);
            if (filled >= produced.getAmount()) {
                tanks.get(0).fill(produced, IFluidHandler.FluidAction.EXECUTE);
            }
        }
        clearLockedBatch();
    }
}
