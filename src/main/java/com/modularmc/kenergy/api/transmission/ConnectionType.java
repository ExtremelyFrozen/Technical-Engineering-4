package com.modularmc.kenergy.api.transmission;

import net.minecraft.util.StringRepresentable;

/**
 * 连接模式（容器视角）：NONE 禁用断开；NORMAL 无方向限制/默认连接；PUSH 输入（仅管道→容器投递）；
 * PULL 输出（仅容器→管道抽取）。
 * 扳手在设备边按 PUSH→PULL→NONE→NORMAL 循环，在管道间边只切换 NONE/NORMAL。
 */
public enum ConnectionType implements StringRepresentable {

    NONE,
    NORMAL,
    PUSH,
    PULL;

    public static ConnectionType of(int ordinal) {
        return values()[ordinal % values().length];
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase();
    }

    public ConnectionType next() {
        return ConnectionType.of(ordinal() + 1);
    }

    public boolean isPullOrNormal() {
        return this == NORMAL || this == PULL;
    }

    public boolean isPushOrNormal() {
        return this == NORMAL || this == PUSH;
    }
}
