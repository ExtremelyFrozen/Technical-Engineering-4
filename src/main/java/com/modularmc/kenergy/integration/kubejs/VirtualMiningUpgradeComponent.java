package com.modularmc.kenergy.integration.kubejs;

import com.modularmc.kenergy.KER;
import com.modularmc.kenergy.api.recipe.VirtualMiningRecipeSerializer;

import net.minecraft.world.item.crafting.Ingredient;

import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import dev.latvian.mods.kubejs.recipe.RecipeScriptContext;
import dev.latvian.mods.kubejs.recipe.component.IngredientComponent;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponent;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponentType;
import dev.latvian.mods.kubejs.recipe.component.UniqueIdBuilder;
import dev.latvian.mods.kubejs.recipe.filter.RecipeMatchContext;
import dev.latvian.mods.kubejs.recipe.match.ReplacementMatchInfo;
import dev.latvian.mods.kubejs.util.JsonUtils;
import dev.latvian.mods.kubejs.util.OpsContainer;
import dev.latvian.mods.rhino.type.TypeInfo;

/**
 * 虚空采掘的 {@code upgrade} 字段：同时接受字符串物品 id、{@code #tag} 字符串、
 * 原版 Ingredient 对象/数组以及 KubeJS 脚本传入的 Ingredient 对象。
 * <p>
 * 直接复用 {@link VirtualMiningRecipeSerializer#FLEXIBLE_INGREDIENT}，
 * 使 KubeJS schema 与数据包配方 JSON 使用同一套解析规则。
 */
public record VirtualMiningUpgradeComponent(RecipeComponentType<?> typeOverride)
        implements RecipeComponent<Ingredient> {

    public static final RecipeComponentType<Ingredient> TYPE = RecipeComponentType.unit(KER.id("virtual_mining_upgrade"), VirtualMiningUpgradeComponent::new);

    public static final VirtualMiningUpgradeComponent INSTANCE = new VirtualMiningUpgradeComponent(TYPE);

    @Override
    public RecipeComponentType<?> type() {
        return typeOverride;
    }

    @Override
    public Codec<Ingredient> codec() {
        return VirtualMiningRecipeSerializer.FLEXIBLE_INGREDIENT;
    }

    @Override
    public TypeInfo typeInfo() {
        return TypeInfo.of(Ingredient.class);
    }

    @Override
    public Ingredient wrap(RecipeScriptContext cx, Object from) {
        if (from instanceof Ingredient ingredient) {
            return ingredient;
        }
        JsonElement json = JsonUtils.of(cx.cx(), from);
        return codec().parse(JsonOps.INSTANCE, json)
                .getOrThrow(message -> new IllegalArgumentException(
                        "virtual_mining upgrade 无法解析：" + from + " —— " + message));
    }

    @Override
    public boolean hasPriority(RecipeMatchContext ctx, Object other) {
        return IngredientComponent.INGREDIENT.instance().hasPriority(ctx, other);
    }

    @Override
    public boolean matches(RecipeMatchContext ctx, Ingredient value, ReplacementMatchInfo match) {
        return IngredientComponent.INGREDIENT.instance().matches(ctx, value, match);
    }

    @Override
    public boolean isEmpty(Ingredient value) {
        return IngredientComponent.INGREDIENT.instance().isEmpty(value);
    }

    @Override
    public void buildUniqueId(UniqueIdBuilder builder, Ingredient value) {
        IngredientComponent.INGREDIENT.instance().buildUniqueId(builder, value);
    }

    @Override
    public String toString(OpsContainer ops, Ingredient value) {
        return IngredientComponent.INGREDIENT.instance().toString(ops, value);
    }
}
