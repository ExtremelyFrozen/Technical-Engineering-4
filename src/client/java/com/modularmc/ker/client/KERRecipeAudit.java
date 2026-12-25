// -*- coding: utf-8 -*-
package com.modularmc.ker.client;

import com.modularmc.ker.KER;
import com.modularmc.ker.api.recipe.FormsCombinedRecipe;
import com.modularmc.ker.api.recipe.RecipeSignature;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 运行期重复性扫描：客户端收到整包配方表后，按机器类型分组统计输入签名，
 * 同一签名被两条以上配方占用就打 ERROR。
 * <p>
 * 生成期的 {@link RecipeSignature#claim} 只看得到我们自己写出的 JSON；数据包可以覆盖、
 * 追加配方，邻居的开关也会让一部分配方消失，所以真正生效的那份歧义要在加载后确认。
 * 26.1.2 的客户端配方同步入口是 {@link RecipesReceivedEvent}，其 {@link RecipeMap}
 * 为整包配方表，因此扫描挂在客户端；单机与联机都会在日志里出现同样的行。
 * <p>
 * <b>过滤必须按实例类型做，不能按 {@code KERRecipeTypes.TYPES} 强转</b>：那个注册表里不全是机器配方
 * （{@code engine_fuel} 是生产端的燃料表，没有「输入签名」）。
 */
public final class KERRecipeAudit {

    private KERRecipeAudit() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(KERRecipeAudit::onRecipesReceived);
    }

    private static void onRecipesReceived(RecipesReceivedEvent event) {
        // 本监听器只做诊断，自身出错不该影响客户端连接：兜住并记 ERROR
        try {
            audit(event);
        } catch (Exception e) {
            KER.LOGGER.error("配方歧义扫描失败（不影响游戏）", e);
        }
    }

    private static void audit(RecipesReceivedEvent event) {
        RecipeMap recipeMap = event.getRecipeMap();
        if (recipeMap == null) return;

        Map<RecipeType<?>, Map<String, List<Identifier>>> byType = new LinkedHashMap<>();
        for (RecipeHolder<?> loaded : recipeMap.values()) {
            if (!(loaded.value() instanceof FormsCombinedRecipe recipe)) continue;
            byType.computeIfAbsent(recipe.getType(), k -> new LinkedHashMap<>())
                    .computeIfAbsent(RecipeSignature.ofInputs(recipe.input()), k -> new ArrayList<>())
                    .add(loaded.id().identifier());
        }

        for (var typeEntry : byType.entrySet()) {
            Identifier typeId = BuiltInRegistries.RECIPE_TYPE.getKey(typeEntry.getKey());
            for (var entry : typeEntry.getValue().entrySet()) {
                if (entry.getValue().size() < 2) continue;
                // findRecipe 取第一条命中，后面的同签名配方永不生效
                KER.LOGGER.error("机器配方歧义 [{}]：输入 {} 被 {} 条配方同时占用，只有第一条生效：{}",
                        typeId,
                        entry.getKey(), entry.getValue().size(), entry.getValue());
            }
        }
    }
}