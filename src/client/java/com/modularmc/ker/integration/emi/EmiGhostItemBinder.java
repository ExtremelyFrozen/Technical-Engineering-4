package com.modularmc.ker.integration.emi;

import com.lowdragmc.lowdraglib2.gui.holder.ModularUIContainerScreen;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;

import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;

import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;

/**
 * EMI 侧的拖入绑定（26.1.2 LDLib2 已移除内置 EMI 互操作，这里改为直接向 EMI
 * 注册通用 drag-drop handler）。
 *
 * <p>
 * 拖入时按落点找鼠标下的元素并向上找登记表，取其中第一个非空物品栈交给调用方。
 * 非物品形态（流体等）取不到物品栈时直接忽略。
 */
public final class EmiGhostItemBinder {

    private static final Map<UIElement, Consumer<ItemStack>> DROPS = new WeakHashMap<>();

    private EmiGhostItemBinder() {}

    public static void bind(UIElement element, Consumer<ItemStack> drop) {
        if (element == null || drop == null) return;
        synchronized (DROPS) {
            DROPS.put(element, drop);
        }
    }

    /** 由 KEREmiPlugin 在 register 时调用。 */
    public static void registerHandler(EmiRegistry registry) {
        registry.addGenericDragDropHandler((screen, ingredient, mouseX, mouseY) -> {
            if (!(screen instanceof ModularUIContainerScreen modularScreen)) return false;
            if (ingredient == null || ingredient.isEmpty()) return false;
            Consumer<ItemStack> drop = findDropHandler(modularScreen, mouseX, mouseY);
            if (drop == null) return false;
            ItemStack stack = firstItemStack(ingredient);
            if (stack.isEmpty()) return false;
            drop.accept(stack.copy());
            return true;
        });
    }

    private static Consumer<ItemStack> findDropHandler(ModularUIContainerScreen screen, int mouseX, int mouseY) {
        UIElement element = EmiProgressShortcutBinder.elementAt(screen, mouseX, mouseY);
        synchronized (DROPS) {
            for (; element != null; element = element.getParent()) {
                Consumer<ItemStack> drop = DROPS.get(element);
                if (drop != null) return drop;
            }
        }
        return null;
    }

    private static ItemStack firstItemStack(EmiIngredient ingredient) {
        for (EmiStack emiStack : ingredient.getEmiStacks()) {
            ItemStack stack = emiStack.getItemStack();
            if (stack != null && !stack.isEmpty()) return stack;
        }
        return ItemStack.EMPTY;
    }
}