package com.modularmc.kenergy.integration.jei;

import net.minecraft.world.item.ItemStack;

import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.integration.xei.jei.LDLibJEIPlugin;

import mezz.jei.api.constants.VanillaTypes;

import java.util.function.Consumer;

/**
 * JEI 侧的拖入绑定。只在 JEI 存在、由 {@code KERJeiPlugin} 注册时被加载，
 * 因此这里的 JEI 类型不会漏进总是加载的 GUI 代码。
 *
 * <p>
 * LDLib2 的 ghost handler 在拖拽经过元素时向元素派发 {@code ghostIngredient} 事件；
 * 这里只接 {@link VanillaTypes#ITEM_STACK}，谓词挡掉空栈，命中后把物品副本交给调用方。
 */
public final class JeiGhostItemBinder {

    private JeiGhostItemBinder() {}

    public static void bind(UIElement element, Consumer<ItemStack> drop) {
        LDLibJEIPlugin.ghostIngredient(element, VanillaTypes.ITEM_STACK,
                typed -> {
                    ItemStack stack = typed.getIngredient();
                    return stack != null && !stack.isEmpty();
                },
                stack -> drop.accept(stack.copy()));
    }
}
