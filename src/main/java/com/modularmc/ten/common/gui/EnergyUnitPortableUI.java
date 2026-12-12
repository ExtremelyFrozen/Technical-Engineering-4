package com.modularmc.ten.common.gui;

import com.modularmc.ten.TENConstants;
import com.modularmc.ten.common.item.EnergyUnitItem;
import com.modularmc.ten.common.item.EnergyUnitUpgradeHandler;
import com.modularmc.ten.component.EnergyUnitData;
import com.modularmc.ten.utils.CompactNumber;

import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

import com.lowdragmc.lowdraglib2.gui.factory.HeldItemUIMenuType;
import com.lowdragmc.lowdraglib2.gui.sync.bindings.impl.SupplierDataSource;
import com.lowdragmc.lowdraglib2.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib2.gui.texture.SpriteTexture;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.data.FillDirection;
import com.lowdragmc.lowdraglib2.gui.ui.elements.ItemSlot;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Label;
import com.lowdragmc.lowdraglib2.gui.ui.event.HoverTooltips;
import com.lowdragmc.lowdraglib2.gui.ui.event.UIEvents;
import dev.vfyjxf.taffy.style.TaffyPosition;

import java.util.List;
import java.util.function.Supplier;

/**
 * 便携式能量单元的配置界面：借用能量单元方块的面板尺寸与能量表素材，
 * <b>不含物品输入输出槽</b>，只保留能量表与 6 个升级槽（外加玩家背包，方便把卡拖进来）。
 *
 * <p>
 * 数据不缓存快照：所有读值都经 {@code liveStack} 现取手持栈，
 * 这样背包同步换掉槽里的 ItemStack 实例后界面仍然连着真数据；
 * 服务端改存量后由容器槽同步把新栈推回客户端，能量表随之下一次刷新。
 */
public final class EnergyUnitPortableUI {

    private static final int WIDTH = 176;
    private static final int HEIGHT = 166;
    private static final int GAUGE_X = 81;
    private static final int GAUGE_Y = 18;
    private static final int GAUGE_W = 14;
    private static final int GAUGE_H = 46;
    private static final int SLOT_SIZE = 18;
    private static final int SLOT_GAP = 2;
    private static final int SLOT_COLS = 2;
    private static final int SLOT_ORIGIN_X = 134;
    private static final int SLOT_ORIGIN_Y = 18;

    private EnergyUnitPortableUI() {}

    public static ModularUI build(HeldItemUIMenuType.HeldItemUIHolder holder) {
        Supplier<ItemStack> liveStack = () -> {
            ItemStack held = holder.player.getItemInHand(holder.hand);
            return held.getItem() instanceof EnergyUnitItem ? held : holder.itemStack;
        };
        EnergyUnitUpgradeHandler upgrades = new EnergyUnitUpgradeHandler(liveStack);

        var root = TENMachineBlockUIFactory.createRoot(TENConstants.MACHINE_GUI);
        root.addChild(new Label()
                .setText(holder.itemStack.getHoverName())
                .layout(layout -> {
                    layout.positionType(TaffyPosition.ABSOLUTE);
                    layout.left(6);
                    layout.top(4);
                    layout.width(0);
                    layout.height(10);
                }));
        root.addChild(energyGauge(liveStack));
        for (int i = 0; i < EnergyUnitData.UPGRADE_SLOTS; i++) {
            int col = i % SLOT_COLS;
            int row = i / SLOT_COLS;
            root.addChild(upgradeSlot(upgrades, i,
                    SLOT_ORIGIN_X + col * (SLOT_SIZE + SLOT_GAP),
                    SLOT_ORIGIN_Y + row * (SLOT_SIZE + SLOT_GAP)));
        }
        TENMachineBlockUIFactory.addPlayerInventory(root);
        return TENMachineBlockUIFactory.buildModularUI(root, holder.player);
    }

    private static RevealProgressBar energyGauge(Supplier<ItemStack> liveStack) {
        var filled = SpriteTexture.of(TENConstants.ENERGY_GAUGE_FILL).setSprite(0, 0, GAUGE_W, GAUGE_H);
        var gauge = absolute(new RevealProgressBar(filled), GAUGE_X, GAUGE_Y, GAUGE_W, GAUGE_H);
        gauge.barContainer(container -> container
                .style(style -> style.backgroundTexture(
                        SpriteTexture.of(TENConstants.ENERGY_GAUGE_BG).setSprite(0, 0, GAUGE_W, GAUGE_H)))
                .layout(layout -> layout.paddingAll(0)));
        gauge.barBackground.style(style -> style.backgroundTexture(IGuiTexture.EMPTY));
        gauge.label.setDisplay(false);
        gauge.progressBarStyle(style -> style.fillDirection(FillDirection.DOWN_TO_UP).interpolate(true).interpolateStep(0.1f));
        gauge.bindDataSource(SupplierDataSource.of(() -> {
            EnergyUnitData data = EnergyUnitData.of(liveStack.get());
            int capacity = data.capacity();
            return capacity <= 0 ? 0f : (float) ((double) data.getEnergy() / capacity);
        }));
        gauge.addEventListener(UIEvents.HOVER_TOOLTIPS, event -> {
            EnergyUnitData data = EnergyUnitData.of(liveStack.get());
            event.hoverTooltips = new HoverTooltips(
                    List.of(Component.literal("FE: " + CompactNumber.format(data.getEnergy()) + " / " + CompactNumber.format(data.capacity()))),
                    null, null, null);
        });
        return gauge;
    }

    private static ItemSlot upgradeSlot(EnergyUnitUpgradeHandler upgrades, int index, int x, int y) {
        Slot slot = new SlotItemHandler(upgrades, index, 0, 0);
        var itemSlot = absolute(new ItemSlot(slot), x, y, SLOT_SIZE, SLOT_SIZE);
        itemSlot.style(style -> style.backgroundTexture(
                SpriteTexture.of(TENConstants.UPGRADE_SLOT_BG).setSprite(0, 0, SLOT_SIZE, SLOT_SIZE)));
        itemSlot.slotStyle(style -> style
                .slotOverlay(IGuiTexture.EMPTY)
                .showSlotOverlayOnlyEmpty(false)
                .isPlayerSlot(false));
        return itemSlot;
    }

    private static <T extends UIElement> T absolute(T element, int x, int y, int width, int height) {
        element.layout(layout -> {
            layout.positionType(TaffyPosition.ABSOLUTE);
            layout.left(x);
            layout.top(y);
            layout.width(width);
            layout.height(height);
        });
        return element;
    }
}
