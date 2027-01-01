package com.modularmc.ker.common.gui;

import com.modularmc.ker.KERConstants;
import com.modularmc.ker.common.item.EnergyUnitItem;
import com.modularmc.ker.common.item.EnergyUnitUpgradeHandler;
import com.modularmc.ker.component.EnergyUnitData;
import com.modularmc.ker.utils.CompactNumber;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import com.modularmc.ker.api.capability.compat.SlotItemHandler;

import com.lowdragmc.lowdraglib2.gui.factory.HeldItemUIMenuType;
import com.lowdragmc.lowdraglib2.gui.sync.bindings.impl.SupplierDataSource;
import com.lowdragmc.lowdraglib2.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib2.gui.texture.SpriteTexture;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.data.FillDirection;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Label;
import com.lowdragmc.lowdraglib2.gui.ui.event.HoverTooltips;
import com.lowdragmc.lowdraglib2.gui.ui.event.UIEvents;
import dev.vfyjxf.taffy.style.TaffyPosition;

import java.util.function.Supplier;

/**
 * 便携式能量单元的配置界面：底图借用机器界面的 {@link KERConstants#MACHINE_GUI}，能量表用
 * modular 素材族（{@link KERConstants#ENERGY_GAUGE_BG}/{@link KERConstants#ENERGY_GAUGE_FILL}，
 * 14×46），<b>不含物品输入输出槽</b>；升级槽走右侧 tab 按钮，点开才滑出 2×3 六槽面板
 * （外加玩家背包，方便把卡拖进来）。
 *
 * <p>
 * 数据不缓存快照：所有读值都经 {@code liveStack} 现取手持栈，这样背包同步换掉槽里的
 * ItemStack 实例后界面仍然连着真数据；服务端改存量后由容器槽同步把新栈推回客户端，
 * 能量表随之下一次刷新。
 */
public final class EnergyUnitPortableUI {

    private static final int GAUGE_X = 81;
    private static final int GAUGE_Y = 18;
    private static final int GAUGE_W = 14;
    private static final int GAUGE_H = 46;

    private EnergyUnitPortableUI() {}

    public static ModularUI build(HeldItemUIMenuType.HeldItemUIHolder holder) {
        Supplier<ItemStack> liveStack = () -> {
            ItemStack held = holder.player.getItemInHand(holder.hand);
            return held.getItem() instanceof EnergyUnitItem ? held : holder.itemStack;
        };
        EnergyUnitUpgradeHandler upgrades = new EnergyUnitUpgradeHandler(liveStack);

        var root = KERMachineBlockUIFactory.createRoot(KERConstants.MACHINE_GUI);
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
        // 升级槽走右侧 tab：与机器同构的按钮 + 滑出面板；本界面靠容器槽同步，无服务端上报
        var uiState = new KERMachineBlockUIFactory.UIState(holder.player.getUUID() + "@portable_energy_unit");
        KERMachineBlockUIFactory.addUpgradeSlotsTab(root, uiState, EnergyUnitData.UPGRADE_SLOTS,
                index -> new SlotItemHandler(upgrades, index, 0, 0), null, null);
        KERMachineBlockUIFactory.addPlayerInventory(root);
        return KERMachineBlockUIFactory.buildModularUI(root, holder.player);
    }

    private static RevealProgressBar energyGauge(Supplier<ItemStack> liveStack) {
        var filled = SpriteTexture.of(KERConstants.ENERGY_GAUGE_FILL).setSprite(0, 0, GAUGE_W, GAUGE_H);
        var gauge = absolute(new RevealProgressBar(filled), GAUGE_X, GAUGE_Y, GAUGE_W, GAUGE_H);
        gauge.barContainer(container -> container
                .style(style -> style.backgroundTexture(
                        SpriteTexture.of(KERConstants.ENERGY_GAUGE_BG).setSprite(0, 0, GAUGE_W, GAUGE_H)))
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
            event.hoverTooltips = HoverTooltips.create(Component.literal(
                    "FE: " + CompactNumber.format(data.getEnergy()) + " / " + CompactNumber.format(data.capacity())));
        });
        return gauge;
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