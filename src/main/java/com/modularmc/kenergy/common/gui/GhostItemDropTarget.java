package com.modularmc.kenergy.common.gui;

import net.minecraft.world.item.ItemStack;

import com.lowdragmc.lowdraglib2.gui.ui.UIElement;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * 「从配方查看器把物品拖到元素上」的桥。
 *
 * <p>
 * 本类只依赖 LDLib2 的 {@link UIElement} 与原版 {@link ItemStack}，不引用任何 XEI 类型；
 * JEI 在 client 源集、EMI 在 main 源集的 binder 于各自插件初始化时注册，缺邻居时注册表为空，
 * {@link #bind} 是空操作，专用服务器上也不会触到客户端类。
 *
 * <p>
 * 回调节点只在客户端执行（拖拽是纯客户端交互），写入由调用方按自己的 RPC 通道交给服务端。
 */
public final class GhostItemDropTarget {

    /** 给元素挂上拖入入口；drop 在拖入完成时收到物品副本。 */
    @FunctionalInterface
    public interface Binder {

        void bind(UIElement element, Consumer<ItemStack> drop);
    }

    private static final List<Binder> BINDERS = new CopyOnWriteArrayList<>();

    private GhostItemDropTarget() {}

    /** 由 XEI 插件调用。binder 以方法引用常量传入；重复注册（JEI 重载等）按实例去重。 */
    public static void register(Binder binder) {
        if (binder == null) return;
        for (Binder registered : BINDERS) {
            if (registered.equals(binder)) return;
        }
        BINDERS.add(binder);
    }

    /** 给元素挂上所有已安装 XEI 的拖入入口。 */
    public static void bind(UIElement element, Consumer<ItemStack> drop) {
        if (element == null || drop == null || BINDERS.isEmpty()) return;
        for (Binder binder : BINDERS) {
            binder.bind(element, drop);
        }
    }
}
