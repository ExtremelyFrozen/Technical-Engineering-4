package com.modularmc.ten.api.capability;

/**
 * 允许事务回滚绕过面配置/信号门控直接读写能量的标记接口。
 * <p>
 * 由 {@link com.modularmc.ten.api.blockentity.CmMachineBlockEntity} 的能量
 * {@code IEnergyStorage} 包装实现（KER 机器）。事务 abort 时
 * {@link CapabilityAdapters.EnergyResourceAdapter} 优先通过本接口精确恢复快照值，
 * 避免面配置/信号门控挡住回滚导致能量残留与日志刷屏。
 * <p>
 * <b>仅限 KER 内部事务回滚使用</b>：实现本接口等于暴露绕过门控的能量写入通道，
 * 不得对第三方模组公开或在外部路径调用 {@link #setEnergyDirect}。
 */
public interface EnergyDirectRestorable {

    /** 读取真实能量（绕过 signal/面模式门控）。 */
    int getEnergyDirect();

    /** 直接置回能量值（绕过 maxReceive/maxExtract 速率与门控）。 */
    void setEnergyDirect(int energy);
}
