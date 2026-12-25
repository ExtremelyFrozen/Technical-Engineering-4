package com.modularmc.ker.integration.jei;

import com.modularmc.ker.common.gui.MachineProgressShortcut;

import net.minecraft.world.item.ItemStack;

import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.integration.xei.jei.LDLibJEIPlugin;

import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.runtime.IJeiRuntime;

import java.util.List;
import java.util.function.Supplier;

/**
 * JEI 侧的用途入口绑定。只在 JEI 存在、由 {@code KERJeiPlugin} 注册时被加载，
 * 因此这里的 JEI 类型不会漏进总是加载的 GUI 工厂。
 *
 * <p>LDLib2 的 GUI handler 会把 {@code clickableIngredient} 事件派发给鼠标下的元素；
 * 我们把机器方块物品交给 JEI 的 factory，JEI 自己的「显示用途」键就会以该物品
 * （已注册为机器配方类别的 catalyst）打开用途页。键位由 JEI 配置决定，不在这里写死。
 *
 * <p>点击直达同一页面：直接用「用途」语义的双焦点（INPUT + CATALYST）把机器方块物品
 * 交给 {@code IRecipesGui}，跳过的只是按键这一步。
 */
public final class JeiProgressShortcutBinder {

    private JeiProgressShortcutBinder() {}

    public static void bind(UIElement element, Supplier<ItemStack> machineStack) {
        LDLibJEIPlugin.clickableIngredient(element, () -> {
            ItemStack stack = machineStack.get();
            return stack.isEmpty() ? null
                    : LDLibJEIPlugin.createTypedIngredient(VanillaTypes.ITEM_STACK, stack).orElse(null);
        });
    }

    /**
     * 点击进度条：打开与 JEI「显示用途」键同一页。
     *
     * <p>角色要对齐 JEI 自己的用途查询：INPUT 收下把这些物品当原料的配方，CATALYST 收下
     * 把这些物品当工作站（本机器方块就是类别 catalyst）的配方。只给 OUTPUT 会落到
     * 「怎么合成这个物品」那一页，也就是 R 键的方向。
     */
    public static boolean openUses(Supplier<ItemStack> machineStack) {
        IJeiRuntime runtime = LDLibJEIPlugin.jeiRuntime;
        if (runtime == null) return false;
        ItemStack stack = machineStack.get();
        if (stack.isEmpty()) return false;
        return LDLibJEIPlugin.createTypedIngredient(VanillaTypes.ITEM_STACK, stack)
                .map(typed -> {
                    var focusFactory = runtime.getJeiHelpers().getFocusFactory();
                    List<mezz.jei.api.recipe.IFocus<?>> focuses = List.of(
                            focusFactory.createFocus(RecipeIngredientRole.INPUT, typed),
                            focusFactory.createFocus(RecipeIngredientRole.CRAFTING_STATION, typed));
                    runtime.getRecipesGui().show(focuses);
                    return true;
                })
                .orElse(false);
    }
}
