package com.modularmc.ker.utils;

import com.modularmc.ker.api.blockentity.CmMachineBlockEntity;
import com.modularmc.ker.api.capability.CapabilityAdapters;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import com.modularmc.ker.api.capability.compat.IEnergyStorage;

/**
 * 采石场 / 方块破坏器的工具供能辅助。
 *
 * <p>普通耐久工具继续每次破块调用 {@link ItemNBTHelper#damage(ItemStack, Level, int)}。</p>
 *
 * <p>FE 工具（{@code Capabilities.Energy.ITEM}）与 AE2 工具（{@code IAEItemPowerStorage}）不再扣自身
 * 耐久，也不会被统一按固定 FE/块计费：改为由机器消耗自身 {@code energyStorage} 的 FE 为工具槽内工具
 * 充能。FE 工具按 1 FE = 1 FE 注入其物品能量容器；AE 工具按 1 AE = 2 FE 折算，经 AE2 的
 * {@code injectAEPower} 注入（受工具自身容量、接受方向与充电速率约束）。工具没电且机器也供不起
 * 充能时，本次不得破块。</p>
 */
public final class MachineToolEnergy {

    /** AE → FE 折算倍率：1 AE = 2 FE。 */
    public static final int FE_PER_AE = 2;
    /** 为机器基础作业预留的最低 FE，避免把工作储能全部吸进工具导致当前 tick 停机。 */
    private static final int WORK_RESERVE_FE = 10;
    private static final double AE_EPSILON = 1e-7D;

    private MachineToolEnergy() {}

    public enum Kind {
        NORMAL,
        FE,
        AE
    }

    public static Kind kind(ItemStack tool) {
        if (tool.isEmpty()) {
            return Kind.NORMAL;
        }
        IEnergyStorage storage = CapabilityAdapters.getEnergy(tool);
        if (storage != null && storage.getMaxEnergyStored() > 0) {
            return Kind.FE;
        }
        if (ModList.get() != null && ModList.get().isLoaded("ae2") && AeToolPower.isAePowered(tool)
                && AeToolPower.maxAe(tool) > 0.0D) {
            return Kind.AE;
        }
        return Kind.NORMAL;
    }

    /** 工具自身当前是否还有可供作业的电量；普通工具恒为 true。 */
    public static boolean hasPower(ItemStack tool) {
        return switch (kind(tool)) {
            case NORMAL -> true;
            case FE -> {
                IEnergyStorage storage = CapabilityAdapters.getEnergy(tool);
                yield storage != null && storage.getEnergyStored() > 0;
            }
            case AE -> AeToolPower.currentAe(tool) > 0.0D;
        };
    }

    /** 工具槽在机器工作时是否可用：普通工具直接可用，耗能工具需要自身有电。 */
    public static boolean canWork(ItemStack tool) {
        return !tool.isEmpty() && hasPower(tool);
    }

    /**
     * 给工具槽内的耗能工具充能（机器 tick 每 tick 调用，运行中与待机时都持续充能，
     * 直到工具达到自身容量上限或机器储能只剩本 tick 作业所需预留）。
     *
     * <p>之前的实现只在待机时充电：工具一旦拿到少量电量机器就进入运行态，随后停止充电，
     * 于是工具长期停在一百 FE 左右。这里改为每 tick 都充电，并按当前作业功率动态预留
     * {@code max(10, 实际 FE/t × lockedB)}，不会抢占本 tick 作业储能。</p>
     *
     * @param slots 工具槽索引（采石场 0..2，方块破坏器 0）
     * @return 本次实际消耗的机器 FE
     */
    public static int chargeToolSlots(CmMachineBlockEntity machine, int... slots) {
        if (machine.energyStorage == null || machine.itemHandler == null || slots == null || slots.length == 0) {
            return 0;
        }
        Level level = machine.getLevel();
        if (level == null || level.isClientSide()) {
            return 0;
        }
        int workReserve = Math.max(WORK_RESERVE_FE,
                Math.max(1, machine.getActualEfficiency()) * Math.max(1, machine.getLockedBatchSize()));
        int surplus = Math.max(0, machine.energyStorage.getEnergyStored() - workReserve);
        int budget = Math.min(chargeBudget(machine), surplus);
        if (budget <= 0) {
            return 0;
        }
        int usedTotal = 0;
        for (int slot : slots) {
            if (slot < 0 || slot >= machine.itemHandler.getSlots() || budget - usedTotal <= 0) {
                continue;
            }
            ItemStack tool = machine.itemHandler.getStackInSlot(slot);
            if (tool.isEmpty()) {
                continue;
            }
            int used = chargeTool(machine, tool, budget - usedTotal);
            if (used > 0) {
                machine.itemHandler.setStackInSlot(slot, tool);
                usedTotal += used;
            }
        }
        return usedTotal;
    }

    /**
     * 用机器自身 FE 给一枚工具充能，返回本次实际扣除的机器 FE。
     */
    public static int chargeTool(CmMachineBlockEntity machine, ItemStack tool, int maxFeBudget) {
        if (tool.isEmpty() || maxFeBudget <= 0 || machine.energyStorage == null) {
            return 0;
        }
        Kind kind = kind(tool);
        if (kind == Kind.FE) {
            return chargeFeTool(machine, tool, maxFeBudget);
        }
        if (kind == Kind.AE) {
            return chargeAeTool(machine, tool, maxFeBudget);
        }
        return 0;
    }

    private static int chargeFeTool(CmMachineBlockEntity machine, ItemStack tool, int maxFeBudget) {
        IEnergyStorage storage = CapabilityAdapters.getEnergy(tool);
        if (storage == null || !storage.canReceive() || storage.getEnergyStored() >= storage.getMaxEnergyStored()) {
            return 0;
        }
        int available = Math.min(maxFeBudget, machine.energyStorage.extractEnergy(maxFeBudget, true));
        if (available <= 0) {
            return 0;
        }
        int accepted = storage.receiveEnergy(available, true);
        if (accepted <= 0) {
            return 0;
        }
        int extracted = machine.energyStorage.extractEnergy(accepted, false);
        if (extracted <= 0) {
            return 0;
        }
        int received = storage.receiveEnergy(extracted, false);
        if (received < extracted) {
            // 极少数并发/状态漂移下返还差额，保证机器 FE 守恒
            machine.energyStorage.receiveEnergy(extracted - received, false);
        }
        return received;
    }

    private static int chargeAeTool(CmMachineBlockEntity machine, ItemStack tool, int maxFeBudget) {
        if (!AeToolPower.canReceiveAe(tool)) {
            return 0;
        }
        double room = AeToolPower.maxAe(tool) - AeToolPower.currentAe(tool);
        if (room <= AE_EPSILON) {
            return 0;
        }
        int availableFe = Math.min(maxFeBudget, machine.energyStorage.extractEnergy(maxFeBudget, true));
        if (availableFe <= 0) {
            return 0;
        }
        double requestedAe = Math.min(room, Math.min(AeToolPower.chargeRateAe(tool),
                availableFe / (double) FE_PER_AE));
        if (requestedAe <= AE_EPSILON) {
            return 0;
        }
        double simulatedAe = AeToolPower.injectAe(tool, requestedAe, true);
        if (simulatedAe <= AE_EPSILON) {
            return 0;
        }
        int feCost = Math.max(1, (int) Math.ceil(simulatedAe * FE_PER_AE - AE_EPSILON));
        if (feCost > availableFe) {
            double clampedAe = AeToolPower.injectAe(tool, availableFe / (double) FE_PER_AE, true);
            if (clampedAe <= AE_EPSILON) {
                return 0;
            }
            simulatedAe = clampedAe;
            feCost = Math.max(1, (int) Math.ceil(simulatedAe * FE_PER_AE - AE_EPSILON));
        }
        if (feCost <= 0 || feCost > availableFe) {
            return 0;
        }
        int extracted = machine.energyStorage.extractEnergy(feCost, false);
        if (extracted < feCost) {
            if (extracted > 0) {
                machine.energyStorage.receiveEnergy(extracted, false);
            }
            return 0;
        }
        double actualAe = AeToolPower.injectAe(tool, simulatedAe, false);
        if (actualAe < simulatedAe - AE_EPSILON) {
            int actualCost = Math.max(0, (int) Math.ceil(actualAe * FE_PER_AE - AE_EPSILON));
            int refund = feCost - actualCost;
            if (refund > 0) {
                machine.energyStorage.receiveEnergy(refund, false);
            }
            return actualCost;
        }
        return feCost;
    }

    private static int chargeBudget(CmMachineBlockEntity machine) {
        return machine.maxExtractEnergy > 0 ? machine.maxExtractEnergy : 100;
    }

    /**
     * 消耗一次工具作业。
     * <ul>
     *   <li>普通耐久工具：扣 1 点耐久，返回 true。</li>
     *   <li>FE/AE 工具：不扣耐久；若自身没电则先用机器自身 FE 充能，充能后仍无电返回 false，
     *       调用方不得破块。</li>
     * </ul>
     */
    public static boolean tryConsumeUse(CmMachineBlockEntity machine, ItemStack tool, Level level) {
        Kind kind = kind(tool);
        if (kind == Kind.NORMAL) {
            ItemNBTHelper.damage(tool, level, 1);
            return true;
        }
        // 耗能工具：机器自身没有 FE 时视为供能不足，停机不破块
        if (machine.energyStorage == null || machine.energyStorage.getEnergyStored() <= 0) {
            return false;
        }
        if (!hasPower(tool)) {
            chargeTool(machine, tool, chargeBudget(machine));
        }
        return hasPower(tool);
    }
}