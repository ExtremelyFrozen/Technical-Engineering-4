package com.modularmc.ker.common.blockentity;

import com.modularmc.ker.api.recipe.EngineFuelRecipe;
import com.modularmc.ker.common.blockentity.MatchFuel.FuelProfile;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 引擎燃料的唯一查询入口：从数据包配方 {@code kenergyengineering:engine_fuel} 里
 * 找出「这台引擎 + 这个物品」对应的一份燃料参数。
 *
 * <p>
 * 匹配优先级：精确物品优先于标签（按 ingredient 解析出的物品数升序），同优先级取先注册者。
 * 数据包未覆盖的物品仅萃取引擎回退到原版燃烧时间（{@code FuelValues.burnDuration}），
 * 用于兼容其他模组添加的燃烧时间；金属与生物质引擎不参与这条兜底。
 *
 * <p>
 * 26.1.2 的 {@code RecipeManager} 只暴露 {@code getRecipes()} 全集，且客户端不再持有
 * {@code RecipeManager}（{@code level.recipeAccess()} 在客户端只是 {@code ClientRecipeContainer}）。
 * 这里按 {@link RecipeManager} 实例缓存一次筛选 + 排序结果（重载数据包会换新实例而自动失效），
 * 并另给展示层一个「传入配方列表」的重载，由客户端同步缓存填入。
 */
public final class EngineFuels {

    /** 引擎 id：与数据包 {@code engine_fuel} 配方的 {@code engines} 字段对应。 */
    public static final String EXTRACTOR = "extractor";
    public static final String METALIZER = "metalizer";
    public static final String BIOMASS = "biomass";
    public static final String SOLAR = "solar";

    /** 兜底口径的能量密度：20 FE / 燃烧 tick。 */
    private static final int FALLBACK_DENSITY = 20;

    /** 缓存按 RecipeManager 实例失效：重载数据包会换一个新实例。 */
    private static final Map<RecipeManager, List<EngineFuelRecipe>> CACHE = new WeakHashMap<>();

    private EngineFuels() {}

    /**
     * @param level      当前世界（可为 null；非服务端/无 RecipeManager 时不做燃烧时间兜底）
     * @param engineId   引擎 id，见各引擎的 {@code fuelEngineId()}
     * @param engineRate 引擎额定 FE/t
     * @param stack      燃料物品（不修改）
     * @return 燃料参数；不是本引擎的燃料时返回 {@link FuelProfile#EMPTY}
     */
    public static FuelProfile profile(Level level, String engineId, int engineRate, ItemStack stack) {
        RecipeManager manager = managerOf(level);
        return profile(recipes(manager), level, engineId, engineRate, stack);
    }

    /**
     * 展示层（JEI 等）重载：直接使用调用方给出的配方列表（如客户端同步缓存）。
     */
    public static FuelProfile profile(List<EngineFuelRecipe> recipeList, Level level, String engineId, int engineRate, ItemStack stack) {
        if (stack == null || stack.isEmpty()) return FuelProfile.EMPTY;
        for (EngineFuelRecipe recipe : recipeList) {
            if (!recipe.appliesTo(engineId)) continue;
            if (!recipe.test(stack)) continue;
            int rate = rateOf(engineRate, recipe.rateMultiplier());
            return new FuelProfile(rate, recipe.duration(), recipe.rateMultiplier());
        }
        // 兜底只给萃取引擎：允许任何具有原版燃烧时间的物品。
        // 金属引擎与生物质引擎的燃料是白名单（锭 / 植物标签），不能被兜底放进来。
        return EXTRACTOR.equals(engineId) ? vanillaBurnFallback(level, engineRate, stack) : FuelProfile.EMPTY;
    }

    /** 引擎额定 × 配方修正倍率 = 该配方在这台引擎上的实际 FE/t。 */
    public static int rateOf(int engineRate, double rateMultiplier) {
        return Math.max(1, (int) Math.round(engineRate * rateMultiplier));
    }

    /**
     * 该物品是否被任何一份「引擎燃料」配方收录（不看引擎）。
     * 供 JEI/EMI 之类的展示层判断，不参与运行时结算。
     */
    public static boolean definedByData(RecipeManager manager, ItemStack stack) {
        return definedByData(recipes(manager), stack);
    }

    /** 展示层重载：直接使用调用方给出的配方列表。 */
    public static boolean definedByData(List<EngineFuelRecipe> recipeList, ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        for (EngineFuelRecipe recipe : recipeList) {
            if (recipe.test(stack)) return true;
        }
        return false;
    }

    /** 把一组 engine_fuel 配方整理成查询顺序：精确物品排在标签前面。 */
    public static List<EngineFuelRecipe> sortForLookup(List<EngineFuelRecipe> recipes) {
        List<EngineFuelRecipe> list = new ArrayList<>(recipes);
        list.sort(Comparator.comparingLong(r -> r.ingredient().items().count()));
        return List.copyOf(list);
    }

    private static RecipeManager managerOf(Level level) {
        return level != null && level.recipeAccess() instanceof RecipeManager manager ? manager : null;
    }

    private static List<EngineFuelRecipe> recipes(RecipeManager manager) {
        if (manager == null) return List.of();
        // 单人游戏里服务端与客户端各有世界对象，服务端侧会来查：
        // 按实例分别缓存，避免两边互相把对方的缓存挤掉、每 tick 重建一次索引。
        return CACHE.computeIfAbsent(manager, m -> {
            List<EngineFuelRecipe> list = new ArrayList<>();
            for (RecipeHolder<?> holder : m.getRecipes()) {
                if (holder.value() instanceof EngineFuelRecipe recipe) {
                    list.add(recipe);
                }
            }
            // 精确物品（解析出 1 个物品）排在标签前面，避免同名标签盖掉专门的条目
            list.sort(Comparator.comparingLong(r -> r.ingredient().items().count()));
            return List.copyOf(list);
        });
    }

    /** 兼容兜底：其他模组添加的原版燃烧时间按 20 FE / 燃烧 tick 折算。 */
    private static FuelProfile vanillaBurnFallback(Level level, int engineRate, ItemStack stack) {
        if (level == null) return FuelProfile.EMPTY;
        var cookingFuel = stack.get(net.minecraft.core.component.DataComponents.COOKING_FUEL);
        if (cookingFuel == null) return FuelProfile.EMPTY;
        int ticks = cookingFuel.burnTime() instanceof net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt.Constant constant
                ? constant.value() : 0;
        if (ticks <= 0) return FuelProfile.EMPTY;
        return FuelProfile.of(FALLBACK_DENSITY * ticks, engineRate, 1.0);
    }
}