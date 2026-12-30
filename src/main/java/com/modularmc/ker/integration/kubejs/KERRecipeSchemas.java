package com.modularmc.ker.integration.kubejs;

import com.modularmc.ker.KER;
import com.modularmc.ker.api.recipe.FormsCombinedIngredient;
import com.modularmc.ker.api.recipe.VirtualMiningRecipe;

import dev.latvian.mods.kubejs.recipe.component.IngredientComponent;
import dev.latvian.mods.kubejs.recipe.component.ListRecipeComponent;
import dev.latvian.mods.kubejs.recipe.component.NumberComponent;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponent;
import dev.latvian.mods.kubejs.recipe.component.StringComponent;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchema;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchemaRegistry;

import java.util.List;

/**
 * 七个数据包配方的 KubeJS schema。
 * <p>
 * 五台配方机器的 JSON 结构完全同构（{@code inputs} / {@code outputs} / {@code time}），差别只在
 * 序列化器接受的槽位数（pulverizer 1→4、compressor 2→1、psionicant 2→1、
 * induction_furnace 3→1、refiner 2→2），槽位补齐由 {@code FormsCombinedRecipeSerializer} 负责，
 * schema 不需要重复表达。第六个是生产端的 {@code engine_fuel}，第七个是虚空采掘
 * {@code virtual_mining}，结构各自另算，见 {@link #engineFuelSchema()} 与
 * {@link #virtualMiningSchema()}。
 */
public final class KERRecipeSchemas {

    private static final RecipeComponent<FormsCombinedIngredient> INGREDIENT = FormsIngredientComponent.INSTANCE;
    private static final ListRecipeComponent<FormsCombinedIngredient> INPUTS = INGREDIENT.asList();
    private static final ListRecipeComponent<FormsCombinedIngredient> OUTPUTS = INGREDIENT.asList();
    private static final ListRecipeComponent<VirtualMiningRecipe.ItemOutput> VIRTUAL_MINING_ITEM_OUTPUTS =
            VirtualMiningItemOutputComponent.INSTANCE.asList();
    private static final ListRecipeComponent<VirtualMiningRecipe.FluidOutput> VIRTUAL_MINING_FLUID_OUTPUTS =
            VirtualMiningFluidOutputComponent.INSTANCE.asList();

    public static void register(RecipeSchemaRegistry event) {
        event.register(KER.id("pulverizer"), schema());
        event.register(KER.id("compressor"), schema());
        event.register(KER.id("psionicant"), schema());
        event.register(KER.id("induction_furnace"), schema());
        event.register(KER.id("refiner"), schema());
        event.register(KER.id("engine_fuel"), engineFuelSchema());
        event.register(KER.id("virtual_mining"), virtualMiningSchema());
    }

    private static RecipeSchema schema() {
        return new RecipeSchema(
                INPUTS.inputKey("inputs"),
                OUTPUTS.outputKey("outputs"),
                NumberComponent.INT.otherKey("time"));
    }

    /**
     * 引擎燃料：{@code ingredient} + {@code duration} + 可选 {@code engines} + 可选 {@code rate_multiplier}。
     *
     * <pre>{@code
     * event.custom({
     *   type: 'kenergyengineering:engine_fuel',
     *   ingredient: 'minecraft:coal',          // 或 '#minecraft:logs'
     *   duration: 1067,
     *   engines: ['extractor'],                 // 省略 = 所有引擎
     *   rate_multiplier: 1.0
     * })
     * }</pre>
     *
     * <p>
     * <b>键顺序不能随意调</b>：{@link RecipeSchema} 的构造函数会遍历键表，遇到第一个可选键就
     * 锁定「必填段」，之后再出现必填键会直接抛
     * {@code Required key 'xxx' must be ahead of optional keys!}，整个数据包加载失败。
     * 因此两个必填键 {@code ingredient} / {@code duration} 必须排在两个可选键之前。
     * JSON 是按键名取值的，这个顺序不影响数据包本身。
     */
    private static RecipeSchema engineFuelSchema() {
        return new RecipeSchema(
                IngredientComponent.INGREDIENT.otherKey("ingredient"),
                NumberComponent.INT.otherKey("duration"),
                StringComponent.STRING.asList().otherKey("engines").optional(List.<String>of()),
                NumberComponent.DOUBLE.otherKey("rate_multiplier").optional(1.0D));
    }

    /**
     * 虚空采掘：{@code upgrade} + 可选 {@code outputs} / {@code fluids} / {@code priority}。
     * <p>约束由配方构造期校验：最多 9 条物品产出、2 条流体产出，至少一条产出；
     * 物品数量 1..99，流体数量 &gt; 0，单条概率在 (0, 1]，所有条目概率之和不超过 1。
     * 多个配方同时匹配同一张升级卡时先比较 {@code priority}（默认 0，越大越优先），
     * 再按“精确物品触发优先于标签触发”排序。
     *
     * <pre>{@code
     * event.custom({
     *   type: 'kenergyengineering:virtual_mining',
     *   upgrade: 'kenergyengineering:ice_levelup',
     *   outputs: [
     *     { item: 'minecraft:ice', count: 1, chance: 0.75 },
     *     { item: '#c:gems/diamond', chance: 0.0625 }
     *   ],
     *   fluids: [
     *     { fluid: 'minecraft:water', amount: 1000, chance: 1.0 }
     *   ]
     * })
     * }</pre>
     *
     * <p>键顺序：必填 {@code upgrade} 必须在各可选键之前，原因同
     * {@link #engineFuelSchema()}。
     */
    private static RecipeSchema virtualMiningSchema() {
        return new RecipeSchema(
                IngredientComponent.INGREDIENT.otherKey("upgrade"),
                VIRTUAL_MINING_ITEM_OUTPUTS.otherKey("outputs").optional(List.of()),
                VIRTUAL_MINING_FLUID_OUTPUTS.otherKey("fluids").optional(List.of()),
                NumberComponent.INT.otherKey("priority").optional(0));
    }

    private KERRecipeSchemas() {}
}
