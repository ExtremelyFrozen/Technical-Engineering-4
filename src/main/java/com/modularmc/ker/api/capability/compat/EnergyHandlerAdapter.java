package com.modularmc.ker.api.capability.compat;

import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * 过渡兼容层：EnergyHandler → 旧版 IEnergyStorage 适配器，移植自 NeoForge 26.1.2.122 EnergyHandlerAdapter。
 */
final class EnergyHandlerAdapter implements IEnergyStorage {
    private final EnergyHandler handler;

    EnergyHandlerAdapter(EnergyHandler handler) {
        this.handler = handler;
    }

    @Override
    public int receiveEnergy(int toReceive, boolean simulate) {
        try (var tx = Transaction.openRoot()) {
            int inserted = handler.insert(toReceive, tx);
            if (!simulate) {
                tx.commit();
            }
            return inserted;
        }
    }

    @Override
    public int extractEnergy(int toExtract, boolean simulate) {
        try (var tx = Transaction.openRoot()) {
            int extracted = handler.extract(toExtract, tx);
            if (!simulate) {
                tx.commit();
            }
            return extracted;
        }
    }

    @Override
    public int getEnergyStored() {
        return handler.getAmountAsInt();
    }

    @Override
    public int getMaxEnergyStored() {
        return handler.getCapacityAsInt();
    }

    @Override
    public boolean canExtract() {
        return handler.getCapacityAsLong() > 0;
    }

    @Override
    public boolean canReceive() {
        return handler.getCapacityAsLong() > 0;
    }
}
