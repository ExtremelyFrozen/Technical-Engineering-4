package com.modularmc.ker.integration.emi;

import com.lowdragmc.lowdraglib2.gui.holder.ModularUIContainerMenu;
import com.lowdragmc.lowdraglib2.gui.holder.ModularUIContainerScreen;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.modularmc.ker.common.gui.MachineProgressShortcut;

import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.stack.EmiStackInteraction;
import dev.emi.emi.api.widget.Bounds;

import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;

/**
 * EMI 侧的用途入口绑定（26.1.2 LDLib2 已移除内置 EMI 互操作，这里改为直接向 EMI
 * 注册通用 stack provider）。
 *
 * <p>
 * 元素挂到 {@link MachineProgressShortcut} 后，EMI 悬停查询按鼠标下的元素向上找登记表；
 * 返回机器方块物品的 stack interaction，EMI 的「显示用途」键即可打开对应配方页。
 * 点击直达走 {@code EmiApi.displayUses}。
 */
public final class EmiProgressShortcutBinder {

    private static final Map<UIElement, Supplier<ItemStack>> PROVIDERS = new WeakHashMap<>();

    private EmiProgressShortcutBinder() {}

    public static void bind(UIElement element, Supplier<ItemStack> machineStack) {
        if (element == null || machineStack == null) return;
        synchronized (PROVIDERS) {
            PROVIDERS.put(element, machineStack);
        }
    }

    /** 由 KEREmiPlugin 在 register 时调用，挂上通用 stack provider 与屏幕排除区。 */
    public static void registerHandlers(EmiRegistry registry) {
        registry.addGenericStackProvider((screen, mouseX, mouseY) -> {
            if (!(screen instanceof ModularUIContainerScreen modularScreen)) return EmiStackInteraction.EMPTY;
            Supplier<ItemStack> supplier = findSupplier(modularScreen, mouseX, mouseY);
            if (supplier == null) return EmiStackInteraction.EMPTY;
            ItemStack stack = supplier.get();
            return stack == null || stack.isEmpty()
                    ? EmiStackInteraction.EMPTY
                    : new EmiStackInteraction(EmiStack.of(stack));
        });
        registry.addGenericExclusionArea((screen, consumer) -> {
            if (screen instanceof ModularUIContainerScreen modularScreen) {
                consumer.accept(new Bounds(modularScreen.getGuiLeft(), modularScreen.getGuiTop(),
                        modularScreen.getImageWidth(), modularScreen.getImageHeight()));
            }
        });
    }

    static Supplier<ItemStack> findSupplier(ModularUIContainerScreen screen, int mouseX, int mouseY) {
        UIElement element = elementAt(screen, mouseX, mouseY);
        synchronized (PROVIDERS) {
            for (; element != null; element = element.getParent()) {
                Supplier<ItemStack> supplier = PROVIDERS.get(element);
                if (supplier != null) return supplier;
            }
        }
        return null;
    }

    static UIElement elementAt(ModularUIContainerScreen screen, int mouseX, int mouseY) {
        ModularUIContainerMenu menu = screen.getMenu();
        if (menu == null) return null;
        ModularUI modularUI = menu.getModularUI();
        if (modularUI == null) return null;
        UIElement hovered = modularUI.getLastHoveredElement();
        if (hovered != null) return hovered;
        try {
            var hit = modularUI.ui.getRootElement().hitTest(
                    mouseX - screen.getGuiLeft(), mouseY - screen.getGuiTop());
            return hit == null ? null : hit.getA();
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    /** 点击进度条：以机器方块物品打开 EMI 的用途页。 */
    public static boolean openUses(Supplier<ItemStack> machineStack) {
        ItemStack stack = machineStack.get();
        if (stack.isEmpty()) return false;
        dev.emi.emi.api.EmiApi.displayUses(EmiStack.of(stack));
        return true;
    }
}