package com.modularmc.kenergy.api.upgrade;

import com.modularmc.kenergy.api.blockentity.IUpgradableMachine;

import net.minecraft.network.chat.Component;

import com.google.gson.JsonObject;

import java.util.function.Consumer;

/**
 * 升级特殊行为的注册处理器。
 * <p>
 * 所有字段都只声明这个行为「做什么」，适用机器由升级定义上的 only/exclude 与
 * {@link #canApply} 共同判定。数值通道仍由 {@link UpgradeDefinition#effect()} 统一结算，
 * 不要在行为里重复乘数值。
 */
public interface UpgradeBehaviorHandler {

    /** 在加载期校验参数；抛 {@link IllegalArgumentException} 会使数据包重载失败。 */
    default void validate(JsonObject params) {}

    /** 该行为能否装在这台机器上。 */
    default boolean canApply(IUpgradableMachine machine, JsonObject params) {
        return true;
    }

    /** 应用行为副作用；由机器在重算升级效果的 heavy 段调用。 */
    void apply(IUpgradableMachine machine, JsonObject params);

    /** 可选：向 tooltip 追加该行为的说明行。 */
    default void appendTooltip(JsonObject params, Consumer<Component> lines) {}
}
