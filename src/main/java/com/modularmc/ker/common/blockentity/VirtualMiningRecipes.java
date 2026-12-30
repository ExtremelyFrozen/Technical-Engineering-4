package com.modularmc.ker.common.blockentity;

import com.modularmc.ker.api.recipe.VirtualMiningRecipe;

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
 * 虚拟采掘配方的服务端查询入口：从数据包配方 {@code kenergyengineering:virtual_mining}
 * 中按采矿场当前安装的升级组件找到对应产出表。
 *
 * <p>缓存按 {@link RecipeManager} 实例失效，数据包重载后自动重建。
 */
public final class VirtualMiningRecipes {

    private static final Map<RecipeManager, List<VirtualMiningRecipe>> CACHE = new WeakHashMap<>();

    private VirtualMiningRecipes() {}

    public static VirtualMiningRecipe find(Level level, ItemStack upgradeStack) {
        if (level == null || upgradeStack == null || upgradeStack.isEmpty()) return null;
        for (VirtualMiningRecipe recipe : recipes(managerOf(level))) {
            if (recipe.testUpgrade(upgradeStack)) return recipe;
        }
        return null;
    }

    public static List<VirtualMiningRecipe> all(Level level) {
        return recipes(managerOf(level));
    }

    public static List<VirtualMiningRecipe> recipes(RecipeManager manager) {
        if (manager == null) return List.of();
        return CACHE.computeIfAbsent(manager, m -> {
            List<VirtualMiningRecipe> list = new ArrayList<>();
            for (RecipeHolder<?> holder : m.getRecipes()) {
                if (holder.value() instanceof VirtualMiningRecipe recipe) {
                    list.add(recipe);
                }
            }
            // 先按显式优先级降序；同优先级时精确物品触发优先于标签触发，再相同则保持数据包加载顺序。
            list.sort(Comparator
                    .<VirtualMiningRecipe>comparingInt(VirtualMiningRecipe::priority).reversed()
                    .thenComparingLong(r -> r.upgrade().items().count()));
            return List.copyOf(list);
        });
    }

    private static RecipeManager managerOf(Level level) {
        return level != null && level.recipeAccess() instanceof RecipeManager manager ? manager : null;
    }
}