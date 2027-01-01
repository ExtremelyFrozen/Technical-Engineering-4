package com.modularmc.kenergy.api.machine;

import com.modularmc.kenergy.api.blockentity.CmMachineBlockEntity;

import net.minecraft.resources.ResourceLocation;

import java.util.Map;

/**
 * 附属机器可实现的升级生命周期钩子（最小闭环三钩子）。
 * <p>
 * {@link CmMachineBlockEntity} 本身实现本接口并提供默认为空的实现，因此内置机器与
 * 继承 CmMachineBlockEntity 的附属机器直接覆写即可；不需要实现其他接口。
 */
public interface MachineUpgradeHooks {

    /**
     * 当前生效的升级通道集合发生变化时调用；{@code channels} 已按各通道注册的合并规则结算，
     * 只包含偏离 identity 的通道。
     */
    default void onUpgradesChanged(CmMachineBlockEntity machine, Map<ResourceLocation, Double> channels) {}

    /** 服务端每 tick 调用一次（机器被配置/数据包禁用时不调用）。 */
    default void onMachineTick(CmMachineBlockEntity machine) {}

    /** 配方成功结算并提交产出后调用；失败/回滚不触发。 */
    default void onRecipeCompleted(CmMachineBlockEntity machine, ResourceLocation recipeId, int batch) {}

    /** 机器自定义状态读写入口（int/double/boolean/String 四种标量，持久化到存档）。 */
    default MachineStateStore customState(CmMachineBlockEntity machine) {
        return machine.customState();
    }
}
