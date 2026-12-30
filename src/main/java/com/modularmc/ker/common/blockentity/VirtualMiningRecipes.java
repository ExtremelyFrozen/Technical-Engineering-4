package com.modularmc.ker.common.blockentity;

import com.modularmc.ker.KER;
import com.modularmc.ker.api.recipe.VirtualMiningRecipe;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 虚拟采掘配方的服务端查询入口：从数据包配方 {@code kenergyengineering:virtual_mining}
 * 中按采矿场当前安装的升级组件找到对应产出表。
 *
 * <p>缓存按 {@link RecipeManager} 实例失效，数据包重载后自动重建。
 * 同优先级且同等精确度时按配方 id 字典序决胜，并在实际发生冲突时记录一次警告。
 */
public final class VirtualMiningRecipes {

    private record Entry(ResourceKey<Recipe<?>> id, VirtualMiningRecipe recipe) {}

    private static final Map<RecipeManager, List<Entry>> CACHE = new WeakHashMap<>();
    private static final Map<RecipeManager, Set<String>> WARNED = new WeakHashMap<>();

    private VirtualMiningRecipes() {}

    public static VirtualMiningRecipe find(Level level, ItemStack upgradeStack) {
        if (level == null || upgradeStack == null || upgradeStack.isEmpty()) return null;
        RecipeManager manager = managerOf(level);
        Entry winner = null;
        Entry conflict = null;
        for (Entry entry : entries(manager)) {
            if (!entry.recipe.testUpgrade(upgradeStack)) continue;
            if (winner == null) {
                winner = entry;
                continue;
            }
            if (entry.recipe.priority() == winner.recipe.priority()
                    && entry.recipe.upgrade().items().count() == winner.recipe.upgrade().items().count()) {
                conflict = entry;
                break;
            }
        }
        if (winner != null && conflict != null) {
            warnConflict(manager, winner, conflict, upgradeStack);
        }
        return winner == null ? null : winner.recipe;
    }

    public static List<VirtualMiningRecipe> all(Level level) {
        List<VirtualMiningRecipe> result = new ArrayList<>();
        for (Entry entry : entries(managerOf(level))) {
            result.add(entry.recipe);
        }
        return List.copyOf(result);
    }

    public static List<VirtualMiningRecipe> recipes(RecipeManager manager) {
        List<VirtualMiningRecipe> result = new ArrayList<>();
        for (Entry entry : entries(manager)) {
            result.add(entry.recipe);
        }
        return List.copyOf(result);
    }

    private static List<Entry> entries(RecipeManager manager) {
        if (manager == null) return List.of();
        return CACHE.computeIfAbsent(manager, m -> {
            List<Entry> list = new ArrayList<>();
            for (RecipeHolder<?> holder : m.getRecipes()) {
                if (holder.value() instanceof VirtualMiningRecipe recipe) {
                    list.add(new Entry(holder.id(), recipe));
                }
            }
            // 显式优先级降序；同优先级时精确物品触发优先于标签触发；
            // 仍相同则按配方 id 字典序决胜，保证跨数据包加载顺序确定。
            list.sort(Comparator
                    .comparingInt((Entry e) -> e.recipe.priority()).reversed()
                    .thenComparingLong(e -> e.recipe.upgrade().items().count())
                    .thenComparing(e -> e.id.identifier().toString()));
            return List.copyOf(list);
        });
    }

    private static void warnConflict(RecipeManager manager, Entry winner, Entry conflict, ItemStack upgradeStack) {
        if (manager == null) return;
        String itemId = BuiltInRegistries.ITEM.getKey(upgradeStack.getItem()).toString();
        String key = winner.id.identifier() + "|" + conflict.id.identifier() + "|" + itemId;
        if (!WARNED.computeIfAbsent(manager, m -> ConcurrentHashMap.newKeySet()).add(key)) return;
        KER.LOGGER.warn(
                "Virtual mining recipe conflict: upgrade {} matches {} and {} with equal priority {} and equal exactness; "
                        + "using {} (winner by recipe id order).",
                itemId,
                winner.id.identifier(),
                conflict.id.identifier(),
                winner.recipe.priority(),
                winner.id.identifier());
    }

    private static RecipeManager managerOf(Level level) {
        return level != null && level.recipeAccess() instanceof RecipeManager manager ? manager : null;
    }
}