package com.modularmc.kenergy.integration.kubejs;

import com.modularmc.kenergy.KER;
import com.modularmc.kenergy.api.recipe.FormsCombinedIngredient;
import com.modularmc.kenergy.api.recipe.VirtualMiningRecipe;

import net.minecraft.resources.ResourceLocation;

import dev.latvian.mods.kubejs.recipe.RecipeKey;
import dev.latvian.mods.kubejs.recipe.component.IngredientComponent;
import dev.latvian.mods.kubejs.recipe.component.ListRecipeComponent;
import dev.latvian.mods.kubejs.recipe.component.NumberComponent;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponent;
import dev.latvian.mods.kubejs.recipe.component.StringComponent;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchema;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchemaRegistry;
import dev.latvian.mods.kubejs.util.IntBounds;

import java.util.List;

/**
 * 七个数据包配方的 KubeJS schema。
 * <p>
 * 五台配方机器的 JSON 结构同构（{@code inputs} / {@code outputs} / {@code time}），
 * 每台机器的输入/输出上下限逐一声明：pulverizer 1..1→1..4、compressor 2..2→1..1、
 * psionicant 2..2→1..1、induction_furnace 1..3→1..1、refiner 1..2→1..2。
 * schema 通过列表 {@link IntBounds} 提前校验条目数，避免超出槽位的配方等到运行时才出问题。
 * 第六个是生产端的 {@code engine_fuel}，第七个是虚空采掘 {@code virtual_mining}，
 * 结构各自另算，见 {@link #engineFuelSchema()} 与 {@link #virtualMiningSchema()}。
 */
public final class KERRecipeSchemas {

    private static final RecipeComponent<FormsCombinedIngredient> INGREDIENT = FormsIngredientComponent.TYPE.instance();
    private static final ListRecipeComponent<FormsCombinedIngredient> INPUTS = INGREDIENT.asList();
    private static final ListRecipeComponent<FormsCombinedIngredient> OUTPUTS = INGREDIENT.asList();
    private static final ListRecipeComponent<VirtualMiningRecipe.ItemOutput> VIRTUAL_MINING_ITEM_OUTPUTS = VirtualMiningItemOutputComponent.INSTANCE.asList()
            .withBounds(IntBounds.of(0, VirtualMiningRecipe.MAX_ITEM_OUTPUTS));
    private static final ListRecipeComponent<VirtualMiningRecipe.FluidOutput> VIRTUAL_MINING_FLUID_OUTPUTS = VirtualMiningFluidOutputComponent.INSTANCE.asList()
            .withBounds(IntBounds.of(0, VirtualMiningRecipe.MAX_FLUID_OUTPUTS));

    /** 供 {@link VirtualMiningRecipeValidator} 读取跨字段约束，与 schema 注册使用同一组 key。 */
    public static final RecipeKey<List<VirtualMiningRecipe.ItemOutput>> VIRTUAL_MINING_ITEM_OUTPUTS_KEY = VIRTUAL_MINING_ITEM_OUTPUTS.otherKey("outputs").optional(List.of());
    public static final RecipeKey<List<VirtualMiningRecipe.FluidOutput>> VIRTUAL_MINING_FLUID_OUTPUTS_KEY = VIRTUAL_MINING_FLUID_OUTPUTS.otherKey("fluids").optional(List.of());

    private static final java.util.Map<ResourceLocation, RecipeSchema> EXTRA_SCHEMAS = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * 附属模组注册自定义配方类型的 KubeJS schema（在 KubeJS 初始化前调用）。
     * 重复注册同一 id 会抛错，避免静默覆盖。
     */
    public static void registerSchema(ResourceLocation id, RecipeSchema schema) {
        if (id == null || schema == null) throw new IllegalArgumentException("schema id and schema must not be null");
        if (EXTRA_SCHEMAS.putIfAbsent(id, schema) != null) {
            throw new IllegalArgumentException("Duplicate KubeJS recipe schema registration: " + id);
        }
    }

    public static java.util.Map<ResourceLocation, RecipeSchema> extraSchemas() {
        return java.util.Map.copyOf(EXTRA_SCHEMAS);
    }

    public static void register(RecipeSchemaRegistry event) {
        EXTRA_SCHEMAS.forEach(event::register);
        event.register(KER.id("pulverizer"), machineSchema(1, 1, 1, 4));
        event.register(KER.id("compressor"), machineSchema(2, 2, 1, 1));
        event.register(KER.id("psionicant"), machineSchema(2, 2, 1, 1));
        event.register(KER.id("induction_furnace"), machineSchema(1, 3, 1, 1));
        event.register(KER.id("refiner"), machineSchema(1, 2, 1, 2));
        event.register(KER.id("engine_fuel"), engineFuelSchema());
        event.register(KER.id("virtual_mining"), virtualMiningSchema());
    }

    /**
     * 五台配方机器共用结构，每台机器显式声明输入/输出列表的上下限（均来自现有默认配方与槽位数）：
     * 输入、输出各至少 1 条，避免只声明最大值导致下限被隐式固定。
     */
    private static RecipeSchema machineSchema(int minInputs, int maxInputs, int minOutputs, int maxOutputs) {
        return new RecipeSchema(
                INPUTS.withBounds(IntBounds.of(minInputs, maxInputs)).inputKey("inputs"),
                OUTPUTS.withBounds(IntBounds.of(minOutputs, maxOutputs)).outputKey("outputs"),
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
                IngredientComponent.INGREDIENT.instance().otherKey("ingredient"),
                NumberComponent.INT.otherKey("duration"),
                StringComponent.STRING.instance().asList().otherKey("engines").optional(List.<String>of()),
                NumberComponent.DOUBLE.otherKey("rate_multiplier").optional(1.0D));
    }

    /**
     * 虚空采掘：{@code upgrade} + 可选 {@code outputs} / {@code fluids} / {@code priority}。
     * <p>
     * 列表上限由 schema 的列表 bounds 在解析时拦截：最多 9 条物品产出、2 条流体产出；
     * 跨字段约束（至少一条产出、所有条目概率之和不超过 1）由
     * {@link VirtualMiningRecipeValidator} 在加载期校验并抛出带配方 id 的明确错误。
     * 单条产出的字段范围（物品数量 1..99、流体数量 &gt; 0、概率在 (0, 1]）由
     * {@link VirtualMiningRecipe} 的记录构造器在解析时校验。
     * 多个配方同时匹配同一张升级卡时先比较 {@code priority}（默认 0，越大越优），
     * 再按“精确物品触发优先于标签触发”排序；仍相同则按配方 id 字典序决胜，
     * 并在实际发生同优先级、同精确度冲突时记录一次日志警告。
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
     *   ],
     *   priority: 10
     * })
     * }</pre>
     *
     * <p>
     * 键顺序：必填 {@code upgrade} 必须在各可选键之前，原因同
     * {@link #engineFuelSchema()}。
     */
    private static RecipeSchema virtualMiningSchema() {
        return new RecipeSchema(
                IngredientComponent.INGREDIENT.instance().otherKey("upgrade"),
                VIRTUAL_MINING_ITEM_OUTPUTS_KEY,
                VIRTUAL_MINING_FLUID_OUTPUTS_KEY,
                NumberComponent.INT.otherKey("priority").optional(0))
                .postProcessor(VirtualMiningRecipeValidator.INSTANCE);
    }

    private KERRecipeSchemas() {}
}
