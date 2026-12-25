package com.modularmc.ker.common.gui;

import net.minecraft.world.item.ItemStack;

import com.lowdragmc.lowdraglib2.gui.ui.UIElement;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * 「从配方查看器把物品拖到元素上」的桥。
 * <p>
 * 本类只依赖 LDLib2 的 {@link UIElement} 与原版 {@link ItemStack}，不引用任何 XEI 类型；
 * JEI 与 EMI 的 binder 在各自插件初始化时注册，缺邻居时注册表为空，{@link #bind} 是空操作。
 */
public final class GhostItemDropTarget {

    @FunctionalInterface
    public interface Binder {

        void bind(UIElement element, Consumer<ItemStack> drop);
    }

    private static final List<Binder> BINDERS = new CopyOnWriteArrayList<>();

    private GhostItemDropTarget() {}

    public static void register(Binder binder) {
        if (binder == null) return;
        for (Binder registered : BINDERS) {
            if (registered.equals(binder)) return;
        }
        BINDERS.add(binder);
    }

    public static void bind(UIElement element, Consumer<ItemStack> drop) {
        if (element == null || drop == null || BINDERS.isEmpty()) return;
        for (Binder binder : BINDERS) {
            binder.bind(element, drop);
        }
    }
}