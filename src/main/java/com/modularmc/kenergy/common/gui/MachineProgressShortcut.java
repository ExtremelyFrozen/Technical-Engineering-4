package com.modularmc.kenergy.common.gui;

import com.modularmc.kenergy.api.blockentity.CmMachineBlockEntity;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.event.UIEvents;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

/**
 * 机器进度条与 JEI/EMI 配方查看入口之间的桥。
 *
 * <p>
 * 本类只依赖 LDLib2 的 {@link UIElement} 与原版 {@link ItemStack}，不引用任何 XEI 类型；
 * 各集成在插件初始化时注册自己的 {@link Binder} 与 {@link ClickOpener}（JEI 在 client 源集、
 * EMI 在 main 源集），缺邻居时整个包仍可正常加载，专用服务器上绑定表为空。
 *
 * <p>
 * 绑给进度条的 ingredient 是机器方块自身的物品：JEI 的 recipe catalyst 与 EMI 的
 * workstation 都已把该物品登记为对应配方类别的入口，因此按各自的「显示用途」键、或直接点击
 * 进度条，都会打开这台机器的配方用途页，不需要自己读键位或硬编码类别跳转。
 *
 * <p>
 * 点击只装一个监听器：按注册顺序问各 {@link ClickOpener}，第一个打开成功即接管本次点击，
 * 同时装有 JEI 与 EMI 时也只有一方弹页。
 */
public final class MachineProgressShortcut {

    /** 悬停时把 XEI 的「显示用途」查询挂到元素上。 */
    @FunctionalInterface
    public interface Binder {

        void bind(UIElement element, Supplier<ItemStack> machineStack);
    }

    /** 直接打开该机器的「用途」页；返回 false 表示当前打不开（运行时未就绪、空栈等）。 */
    @FunctionalInterface
    public interface ClickOpener {

        boolean openUses(Supplier<ItemStack> machineStack);
    }

    private record Registration(Binder binder, ClickOpener clickOpener) {}

    private static final List<Registration> REGISTRATIONS = new CopyOnWriteArrayList<>();

    private MachineProgressShortcut() {}

    /** 由 XEI 插件调用；重复注册（JEI 重载等）用去重避免同一元素挂多份监听器。 */
    public static void register(Binder binder, ClickOpener clickOpener) {
        if (binder == null) return;
        for (Registration registration : REGISTRATIONS) {
            if (registration.binder().equals(binder)) return;
        }
        REGISTRATIONS.add(new Registration(binder, clickOpener));
    }

    /** 给进度条元素挂上所有已安装 XEI 的用途查询入口，以及点击直达用途页的处理。 */
    public static void bind(UIElement element, CmMachineBlockEntity machine) {
        if (element == null || machine == null || REGISTRATIONS.isEmpty()) return;
        Supplier<ItemStack> stack = () -> machineStack(machine);
        for (Registration registration : REGISTRATIONS) {
            registration.binder().bind(element, stack);
        }
        element.addEventListener(UIEvents.CLICK, event -> {
            for (Registration registration : REGISTRATIONS) {
                ClickOpener opener = registration.clickOpener();
                if (opener != null && opener.openUses(stack)) {
                    event.stopPropagation();
                    return;
                }
            }
        });
    }

    /** 机器方块自身对应的物品；没有方块物品的机器返回空栈。 */
    public static ItemStack machineStack(CmMachineBlockEntity machine) {
        var item = machine.getBlockState().getBlock().asItem();
        return item == null || item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }
}
