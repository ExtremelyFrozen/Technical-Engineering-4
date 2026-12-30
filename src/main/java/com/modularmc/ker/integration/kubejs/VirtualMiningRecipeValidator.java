package com.modularmc.ker.integration.kubejs;

import com.modularmc.ker.KER;
import com.modularmc.ker.api.recipe.VirtualMiningRecipe;

import com.mojang.serialization.MapCodec;

import dev.latvian.mods.kubejs.recipe.KubeRecipe;
import dev.latvian.mods.kubejs.recipe.component.RecipeValidationContext;
import dev.latvian.mods.kubejs.recipe.schema.postprocessing.RecipePostProcessor;
import dev.latvian.mods.kubejs.recipe.schema.postprocessing.RecipePostProcessorType;

import java.util.List;

/**
 * 虚空采掘配方的跨字段加载期校验：至少一条产出，且物品与流体产出的概率之和不超过 1。
 * <p>
 * 单条产出的范围与列表数量上限已由记录构造器和 schema bounds 校验；这里只做需要同时看
 * {@code outputs} 与 {@code fluids} 两个字段的检查，报错信息包含配方 id 与具体字段。
 */
public final class VirtualMiningRecipeValidator implements RecipePostProcessor {

    public static final VirtualMiningRecipeValidator INSTANCE = new VirtualMiningRecipeValidator();
    public static final RecipePostProcessorType<VirtualMiningRecipeValidator> TYPE =
            new RecipePostProcessorType<>(KER.id("virtual_mining_validation"), MapCodec.unit(INSTANCE));

    private static final double CHANCE_EPSILON = 1e-6;

    private VirtualMiningRecipeValidator() {}

    @Override
    public RecipePostProcessorType<?> type() {
        return TYPE;
    }

    @Override
    public void process(RecipeValidationContext ctx, KubeRecipe recipe) {
        List<VirtualMiningRecipe.ItemOutput> items =
                recipe.getValue(KERRecipeSchemas.VIRTUAL_MINING_ITEM_OUTPUTS_KEY);
        List<VirtualMiningRecipe.FluidOutput> fluids =
                recipe.getValue(KERRecipeSchemas.VIRTUAL_MINING_FLUID_OUTPUTS_KEY);
        if (items == null) items = List.of();
        if (fluids == null) fluids = List.of();

        if (items.isEmpty() && fluids.isEmpty()) {
            throw error(recipe, "至少需要提供 outputs 或 fluids 中的一条产出（at least one output is required）");
        }
        double total = 0.0;
        for (VirtualMiningRecipe.ItemOutput output : items) {
            total += output.chance();
        }
        for (VirtualMiningRecipe.FluidOutput output : fluids) {
            total += output.chance();
        }
        if (total > 1.0 + CHANCE_EPSILON) {
            throw error(recipe, String.format(
                    "outputs 与 fluids 的 chance 总和不能超过 1.0，当前为 %.6f（chance sum must be <= 1.0）", total));
        }
    }

    private static IllegalArgumentException error(KubeRecipe recipe, String message) {
        String id = recipe.id != null ? recipe.id.toString() : "<unassigned>";
        return new IllegalArgumentException("virtual_mining recipe [" + id + "]: " + message);
    }
}