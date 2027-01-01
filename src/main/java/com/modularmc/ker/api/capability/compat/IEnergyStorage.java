package com.modularmc.ker.api.capability.compat;

import java.util.Objects;

import net.neoforged.neoforge.transfer.energy.EnergyHandler;

/**
 * 过渡兼容层：移植自 NeoForge 26.1.2.122 {@code net.neoforged.neoforge.energy.IEnergyStorage}（LGPL-2.1-only, Forge Development LLC and contributors）。
 * <p>
 * NeoForge 26.4.1 已移除旧版能力接口，对外能力边界统一走 Transfer API（{@link EnergyHandler}）；
 * 项目内部尚在使用的旧接口调用暂由本包承接，后续再逐步迁移到原生 Transfer API。
 */
public interface IEnergyStorage {
    /**
     * 将 {@link EnergyHandler} 包装为旧版 {@link IEnergyStorage}（每次 receive/extract 开启独立根事务）。
     */
    static IEnergyStorage of(EnergyHandler handler) {
        Objects.requireNonNull(handler, "handler");
        return new EnergyHandlerAdapter(handler);
    }

    int receiveEnergy(int toReceive, boolean simulate);

    int extractEnergy(int toExtract, boolean simulate);

    int getEnergyStored();

    int getMaxEnergyStored();

    boolean canExtract();

    boolean canReceive();
}
