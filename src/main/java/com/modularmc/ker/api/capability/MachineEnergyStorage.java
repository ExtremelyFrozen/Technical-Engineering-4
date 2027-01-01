package com.modularmc.ker.api.capability;

import com.modularmc.ker.api.capability.compat.EnergyStorage;

public class MachineEnergyStorage extends EnergyStorage {

    private Runnable changeListener = () -> {};

    public MachineEnergyStorage(int capacity) {
        super(capacity, Integer.MAX_VALUE, Integer.MAX_VALUE);
    }

    public MachineEnergyStorage(int capacity, int maxReceive, int maxExtract) {
        // 1.21.1 语义：机器/频道能量收发速率恒不限，只受容量与对端上限约束
        super(capacity, Integer.MAX_VALUE, Integer.MAX_VALUE);
    }

    public void setChangeListener(Runnable changeListener) {
        this.changeListener = changeListener != null ? changeListener : () -> {};
    }

    public void setEnergy(int energy) {
        this.energy = energy;
        changeListener.run();
    }

    public void setMaxReceive(int max) {
        this.maxReceive = max;
    }

    public int getMaxReceive() {
        return maxReceive;
    }

    public void setMaxExtract(int max) {
        this.maxExtract = max;
    }

    public int getMaxExtract() {
        return maxExtract;
    }

    /**
     * Sets the capacity of this energy storage.
     * If the current stored energy exceeds the new capacity, it is truncated.
     */
    public void setCapacity(int capacity) {
        this.capacity = Math.max(0, capacity);
        if (this.energy > this.capacity) {
            this.energy = this.capacity;
        }
        changeListener.run();
    }

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
        // 速率不限流：忽略 maxReceive 限速镜像字段，只受空余容量与调用方请求量约束
        if (maxReceive <= 0 || capacity <= 0) {
            return 0;
        }
        int received = Math.min(capacity - energy, maxReceive);
        if (received <= 0) {
            return 0;
        }
        if (!simulate) {
            this.energy += received;
            changeListener.run();
        }
        return received;
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {
        // 速率不限流：忽略 maxExtract 限速镜像字段，只受当前存量与调用方请求量约束
        if (maxExtract <= 0 || energy <= 0) {
            return 0;
        }
        int extracted = Math.min(energy, maxExtract);
        if (extracted <= 0) {
            return 0;
        }
        if (!simulate) {
            this.energy -= extracted;
            changeListener.run();
        }
        return extracted;
    }
}
