package com.modularmc.ten.api.transmission;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

/**
 * 传输节点宿主接口，由方块实体实现。
 * 连接外观在 26.1.2 侧仍写入 BlockState（CableBased 的六向 CONNECTION 属性），
 * 由 BE 的 {@link #refreshRenderState()} 在服务端重算并下发。
 */
public interface ITransmitterProvider {

    BlockPos getBlockPos();

    @Nullable
    Level getLevel();

    boolean isInvalid();

    /** 状态变化后驱动持久化与渲染态刷新。 */
    void notifyChanges();

    Transmitter<?, ?, ?> getTransmitter();

    /** 服务端重算连接外观（连接位或 active 变化后调用）。 */
    default void refreshRenderState() {}
}