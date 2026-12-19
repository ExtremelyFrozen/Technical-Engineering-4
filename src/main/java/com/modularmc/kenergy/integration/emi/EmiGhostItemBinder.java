package com.modularmc.kenergy.integration.emi;

import net.minecraft.world.item.ItemStack;

import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.integration.xei.emi.LDLibEMIPlugin;
import dev.emi.emi.api.stack.EmiStack;

import java.util.function.Consumer;

/**
 * EMI 侧的拖入绑定。与 EMI 集成同处 main 源集，只在 EMI 存在、
 * 由 {@code KEREmiPlugin#register} 注册时被加载。
 *
 * <p>
 * LDLib2 把 EMI 的放置事件派发给鼠标下的元素；这里挡掉空 ingredient，
 * 取其中第一个非空物品栈交给调用方。非物品形态（流体等）取不到物品栈时直接忽略。
 */
public final class EmiGhostItemBinder {

    private EmiGhostItemBinder() {}

    public static void bind(UIElement element, Consumer<ItemStack> drop) {
        LDLibEMIPlugin.dropStackHandler(element,
                ingredient -> !ingredient.isEmpty(),
                ingredient -> {
                    for (EmiStack emiStack : ingredient.getEmiStacks()) {
                        ItemStack stack = emiStack.getItemStack();
                        if (!stack.isEmpty()) {
                            drop.accept(stack.copy());
                            return;
                        }
                    }
                });
    }
}
