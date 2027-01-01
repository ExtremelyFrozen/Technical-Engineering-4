package com.modularmc.ker.common.data;

import com.modularmc.ker.KER;

import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;

/**
 * 数据包配方加载期的机器物品配方过滤。
 * <p>
 * 26.4.1 迁移说明：NeoForge 26.4.1 移除了 {@code ModifyRecipeJsonsEvent}，且配方改为
 * 数据包注册表（{@code Registries.RECIPE}）加载，{@code RecipeMap} 不可变，原有的 JSON 级
 * 移除钩子暂无等价 API。此处暂时只保留机器启停状态的前置读取监听器，过滤逻辑待后续实现。
 */
public final class MachineRecipeFilter {

    private MachineRecipeFilter() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(MachineRecipeFilter::onRegisterReloadListeners);
    }

    private static void onRegisterReloadListeners(AddServerReloadListenersEvent event) {
        Identifier key = KER.id("machine_tuning_recipe_gate");
        event.addListener(key, MachineTuningRecipeGate.INSTANCE);
    }
}
