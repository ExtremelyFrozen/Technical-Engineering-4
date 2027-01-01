package com.modularmc.kenergy.common.data;

import com.modularmc.kenergy.KER;
import com.modularmc.kenergy.api.data.MachineAvailability;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 数据包配方加载期的机器物品配方过滤：产出为已禁用机器的配方直接不进入
 * {@code RecipeManager}，从服务端、配方书与 XEI 的通用合成页一并消失。
 * <p>
 * 禁用来源包括全局 {@code machine.enable*} 与 {@code machine_tuning} 的 {@code enabled=false}。
 * 1.21.1 没有 {@code ModifyRecipeJsonsEvent}，由 {@code RecipeManagerMixin} 在
 * {@code RecipeManager#apply} 头部调用 {@link #filterRecipeJsons(Map)} 完成同一过滤。
 */
public final class MachineRecipeFilter {

    private MachineRecipeFilter() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(MachineRecipeFilter::onRegisterReloadListeners);
    }

    private static void onRegisterReloadListeners(AddReloadListenerEvent event) {
        event.addListener(MachineTuningRecipeGate.INSTANCE);
    }

    /** 过滤 RecipeManager 即将解析的配方 JSON；返回移除的配方数量。 */
    public static int filterRecipeJsons(Map<ResourceLocation, JsonElement> recipeJsons) {
        List<ResourceLocation> toRemove = new ArrayList<>();
        for (Map.Entry<ResourceLocation, JsonElement> entry : recipeJsons.entrySet()) {
            String resultItemId = resultItemId(entry.getValue());
            if (resultItemId == null) continue;
            ResourceLocation id = ResourceLocation.tryParse(resultItemId);
            if (id == null) continue;
            Item item = BuiltInRegistries.ITEM.get(id);
            if (item == null) continue;
            if (item instanceof BlockItem blockItem) {
                if (!MachineAvailability.isConfigEnabled(blockItem.getBlock()) || MachineTuningRecipeGate.isDisabled(
                        BuiltInRegistries.BLOCK.getKey(blockItem.getBlock()))) {
                    toRemove.add(entry.getKey());
                }
            }
        }
        if (toRemove.isEmpty()) return 0;
        for (ResourceLocation id : toRemove) {
            recipeJsons.remove(id);
        }
        KER.LOGGER.info("Filtered {} recipe(s) producing disabled machines", toRemove.size());
        return toRemove.size();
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
        for (String key : new String[] { "id", "item" }) {
            JsonElement value = resultObject.get(key);
            if (value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()) {
                return value.getAsString();
            }
        }
        return null;
    }
}
