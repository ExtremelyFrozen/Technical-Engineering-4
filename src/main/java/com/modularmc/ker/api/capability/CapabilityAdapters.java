package com.modularmc.ker.api.capability;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import com.modularmc.ker.api.capability.compat.IEnergyStorage;
import com.modularmc.ker.api.capability.compat.IFluidHandler;
import com.modularmc.ker.api.capability.compat.IItemHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import com.mojang.logging.LogUtils;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * Adapters bridging NeoForge 26.1.2 Resource/Transaction capability API
 * to the legacy IEnergyStorage/IItemHandler/IFluidHandler interfaces.
 *
 * <p>
 * These adapters let BE code keep using the old interfaces internally
 * while the capability boundary speaks the new API.
 */
public final class CapabilityAdapters {

    private static final Logger LOGGER = LogUtils.getLogger();

    private CapabilityAdapters() {}

    // ──────────────── Energy (IEnergyStorage ↔ EnergyHandler) ────────────────

    /**
     * Wraps an {@link IEnergyStorage} as an {@link EnergyHandler} for capability registration.
     * Uses {@link EnergyResourceAdapter} (Journal 事务模型) so simulate probes
     * ({@code IEnergyStorage.of()}) do not leak real energy (fixes simulate 失真)。
     */
    public static EnergyHandler asEnergyHandler(IEnergyStorage storage) {
        if (storage == null) return null;
        return new EnergyResourceAdapter(storage);
    }

    /**
     * 能量 Journal 适配器：insert/extract 先 simulate 计算可量，>0 时记录事务快照（修改前能量值）
     * 再真实操作；事务 abort 时 revertToSnapshot 用差值恢复（IEnergyStorage 无直接 set）。
     */
    static final class EnergyResourceAdapter extends SnapshotJournal<Integer> implements EnergyHandler {

        private final IEnergyStorage storage;

        EnergyResourceAdapter(IEnergyStorage storage) {
            this.storage = storage;
        }

        @Override
        public long getAmountAsLong() {
            return storage.getEnergyStored();
        }

        @Override
        public long getCapacityAsLong() {
            return storage.getMaxEnergyStored();
        }

        @Override
        public int insert(int amount, TransactionContext transaction) {
            int canInsert = storage.receiveEnergy(amount, true);
            if (canInsert > 0) {
                this.updateSnapshots(transaction);
                storage.receiveEnergy(canInsert, false);
            }
            return canInsert;
        }

        @Override
        public int extract(int amount, TransactionContext transaction) {
            int canExtract = storage.extractEnergy(amount, true);
            if (canExtract > 0) {
                this.updateSnapshots(transaction);
                storage.extractEnergy(canExtract, false);
            }
            return canExtract;
        }

        @Override
        protected Integer createSnapshot() {
            // 优先直接读取真实能量（绕过 getEnergyStored 的 signal/面模式门控，避免快照失真）
            if (storage instanceof EnergyDirectRestorable direct) {
                return direct.getEnergyDirect();
            }
            return storage.getEnergyStored();
        }

        @Override
        protected void revertToSnapshot(Integer snapshot) {
            int current = storage instanceof EnergyDirectRestorable direct ? direct.getEnergyDirect() : storage.getEnergyStored();
            if (current == snapshot) {
                return;
            }
            // 优先精确恢复：底层为 MachineEnergyStorage（如 CableBlockEntity.getEnergy 返回本体）时
            // 用 setEnergy 一次性置回快照值，绕过 maxReceive/maxExtract 速率限制与信号/面模式门控。
            if (storage instanceof MachineEnergyStorage machine) {
                machine.setEnergy(snapshot);
                return;
            }
            // 机器侧面包装（EnergyDirectRestorable）：回滚绕过面配置/信号门控直接置回，
            // 避免门控挡住回滚导致能量残留与 warn 刷屏。
            if (storage instanceof EnergyDirectRestorable direct) {
                direct.setEnergyDirect(snapshot);
                return;
            }
            // 兜底：循环差值恢复（逐轮 extract/receive 直至完全恢复或单轮无进展）。
            // 解决 per-call 速率限制把单次差值截断导致的能量残留泄漏；
            // 若门控关闭致无进展（receiveEnergy/extractEnergy 返回 0），降级 debug 记录
            // （第三方/非 KER 存储且门控关闭属边界场景，避免高频刷屏）。
            if (current > snapshot) {
                int remaining = current - snapshot;
                while (remaining > 0) {
                    int recovered = storage.extractEnergy(remaining, false);
                    if (recovered <= 0) {
                        LOGGER.debug("Energy revert: unable to fully restore, {} FE cannot be extracted", remaining);
                        break;
                    }
                    remaining -= recovered;
                }
            } else {
                int remaining = snapshot - current;
                while (remaining > 0) {
                    int recovered = storage.receiveEnergy(remaining, false);
                    if (recovered <= 0) {
                        LOGGER.debug("Energy revert: unable to fully restore, {} FE cannot be injected", remaining);
                        break;
                    }
                    remaining -= recovered;
                }
            }
        }
    }

    /**
     * Looks up energy capability at a block position and wraps it back to IEnergyStorage.
     */
    @Nullable
    public static IEnergyStorage getEnergy(Level level, BlockPos pos, @Nullable Direction side) {
        EnergyHandler handler = level.getCapability(Capabilities.Energy.BLOCK, pos, side);
        return handler != null ? IEnergyStorage.of(handler) : null;
    }

    /**
     * Looks up energy capability on an item stack using the new ItemCapability API.
     */
    @Nullable
    public static IEnergyStorage getEnergy(ItemStack stack) {
        // Use ItemCapability.getCapability(ItemStack, Context) directly
        EnergyHandler handler = Capabilities.Energy.ITEM.getCapability(stack, null);
        return handler != null ? IEnergyStorage.of(handler) : null;
    }

    // ──────────────── Item (IItemHandler ↔ ResourceHandler<ItemResource>) ────────────────

    /**
     * Looks up item capability at a block position and wraps it back to IItemHandler.
     */
    @Nullable
    public static IItemHandler getItems(Level level, BlockPos pos, @Nullable Direction side) {
        ResourceHandler<ItemResource> handler = level.getCapability(Capabilities.Item.BLOCK, pos, side);
        return handler != null ? IItemHandler.of(handler) : null;
    }

    /**
     * Looks up item capability on an item stack.
     */
    @Nullable
    public static IItemHandler getItems(ItemStack stack) {
        ResourceHandler<ItemResource> handler = Capabilities.Item.ITEM.getCapability(stack, null);
        return handler != null ? IItemHandler.of(handler) : null;
    }

    // ──────────────── Fluid (IFluidHandler ↔ ResourceHandler<FluidResource>) ────────────────

    /**
     * Looks up fluid capability at a block position and wraps it back to IFluidHandler.
     */
    @Nullable
    public static IFluidHandler getFluids(Level level, BlockPos pos, @Nullable Direction side) {
        ResourceHandler<FluidResource> handler = level.getCapability(Capabilities.Fluid.BLOCK, pos, side);
        return handler != null ? IFluidHandler.of(handler) : null;
    }

    /**
     * Looks up fluid capability on an item stack.
     */
    @Nullable
    public static IFluidHandler getFluids(ItemStack stack) {
        ResourceHandler<FluidResource> handler = Capabilities.Fluid.ITEM.getCapability(stack, null);
        return handler != null ? IFluidHandler.of(handler) : null;
    }

    // Reverse adapters (IItemHandler → ResourceHandler<ItemResource>, IFluidHandler → ResourceHandler<FluidResource>)
    // are implemented in ItemHandlerResourceAdapter and FluidHandlerResourceAdapter respectively.
    // Capability registration is in CommonProxy.registerCapabilities.
}
