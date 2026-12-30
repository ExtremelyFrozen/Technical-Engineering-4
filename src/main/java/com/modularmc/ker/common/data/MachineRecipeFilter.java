package com.modularmc.ker.common.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.modularmc.ker.KER;
import com.modularmc.ker.api.data.MachineAvailability;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.event.ModifyRecipeJsonsEvent;
import net.neoforged.neoforge.resource.VanillaServerListeners;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 数据包配方加载期的机器物品配方过滤：产出为已禁用机器的配方直接不进入
 * {@code RecipeManager}，从服务端、配方书与 XEI 的通用合成页一并消失。
 * <p>
 * 禁用来源包括全局 {@code machine.enable*} 与 {@code machine_tuning} 的 {@code enabled=false}。
 */
public final class MachineRecipeFilter {

    private MachineRecipeFilter() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(MachineRecipeFilter::onRegisterReloadListeners);
        NeoForge.EVENT_BUS.addListener(MachineRecipeFilter::onModifyRecipeJsons);
    }

    private static void onRegisterReloadListeners(AddServerReloadListenersEvent event) {
        Identifier key = KER.id("machine_tuning_recipe_gate");
        event.addListener(key, MachineTuningRecipeGate.INSTANCE);
        event.addDependency(key, VanillaServerListeners.RECIPES);
    }

    private static void onModifyRecipeJsons(ModifyRecipeJsonsEvent event) {
        List<Identifier> toRemove = new ArrayList<>();
        for (Map.Entry<Identifier, JsonElement> entry : event.getRecipeJsons().entrySet()) {
            String resultItemId = resultItemId(entry.getValue());
            if (resultItemId == null) continue;
            Identifier id = Identifier.tryParse(resultItemId);
            if (id == null) continue;
            var holder = BuiltInRegistries.ITEM.get(id);
            if (holder.isEmpty()) continue;
            Item item = holder.get().value();
            if (item instanceof BlockItem blockItem) {
                // 配置开关实时读取；数据包 enabled 由前置监听器从本次重载的 JSON 读取，
                // 避免使用上一次 DataMap apply 留下的旧状态。
                if (!MachineAvailability.isConfigEnabled(blockItem.getBlock())
                        || MachineTuningRecipeGate.isDisabled(
                                BuiltInRegistries.BLOCK.getKey(blockItem.getBlock()))) {
                    toRemove.add(entry.getKey());
                }
            }
        }
        if (toRemove.isEmpty()) return;
        for (Identifier id : toRemove) {
            event.getRecipeJsons().remove(id);
        }
        KER.LOGGER.info("Filtered {} recipe(s) producing disabled machines", toRemove.size());
    }

    /** 兼容 result 为字符串、{@code {"id": ...}} 或旧格式 {@code {"item": ...}} 的写法。 */
    private static String resultItemId(JsonElement json) {
        if (json == null || !json.isJsonObject()) return null;
        JsonObject object = json.getAsJsonObject();
        JsonElement result = object.get("result");
        if (result == null) return null;
        if (result.isJsonPrimitive() && result.getAsJsonPrimitive().isString()) {
            return result.getAsString();
        }
        if (!result.isJsonObject()) return null;
        JsonObject resultObject = result.getAsJsonObject();
        for (String key : new String[]{"id", "item"}) {
            JsonElement value = resultObject.get(key);
            if (value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()) {
                return value.getAsString();
            }
        }
        return null;
    }
}