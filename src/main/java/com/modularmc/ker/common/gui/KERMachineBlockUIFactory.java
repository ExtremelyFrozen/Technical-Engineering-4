package com.modularmc.ker.common.gui;

import com.modularmc.ker.KER;
import com.modularmc.ker.KERConstants;
import com.modularmc.ker.api.blockentity.CmMachineBlockEntity;
import com.modularmc.ker.api.option.FaceOption;
import com.modularmc.ker.api.option.MachineType;
import com.modularmc.ker.api.option.RedstoneMode;
import com.modularmc.ker.common.blockentity.machine.CoolerBlockEntity;
import com.modularmc.ker.common.blockentity.machine.FurnaceBlockEntity;
import com.modularmc.ker.config.KERConfig;
import com.modularmc.ker.utils.ComponentHelper;
import com.modularmc.ker.utils.DisplayHelper;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.sync.bindings.impl.SupplierDataSource;
import com.lowdragmc.lowdraglib2.gui.texture.GuiTextureGroup;
import com.lowdragmc.lowdraglib2.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib2.gui.texture.SpriteTexture;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUIClientAccess;
import com.lowdragmc.lowdraglib2.gui.ui.UI;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.data.FillDirection;
import com.lowdragmc.lowdraglib2.gui.ui.data.Horizontal;
import com.lowdragmc.lowdraglib2.gui.ui.data.Vertical;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Button;
import com.lowdragmc.lowdraglib2.gui.ui.elements.FluidSlot;
import com.lowdragmc.lowdraglib2.gui.ui.elements.ItemSlot;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Label;
import com.lowdragmc.lowdraglib2.gui.ui.elements.inventory.InventorySlots;
import com.lowdragmc.lowdraglib2.gui.ui.event.HoverTooltips;
import com.lowdragmc.lowdraglib2.gui.ui.event.UIEvents;
import com.lowdragmc.lowdraglib2.gui.ui.style.StylesheetManager;
import dev.vfyjxf.taffy.style.TaffyPosition;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

public final class KERMachineBlockUIFactory {

    private static final Identifier HANDLER = KER.id("textures/gui/legacy/handler.png");

    // 小图标切换按钮：LDLib2 通用图标 + button.png 九宫格底盘（从 1.21.1 移植）
    private static final Identifier LDLIB_EYE = Identifier.fromNamespaceAndPath("ldlib2", "textures/gui/icon/eye.png");
    private static final Identifier LDLIB_EYE_OFF = Identifier.fromNamespaceAndPath("ldlib2", "textures/gui/icon/eye_off.png");
    private static final Identifier LDLIB_EDIT_ON = Identifier.fromNamespaceAndPath("ldlib2", "textures/gui/icon/edit_on.png");
    private static final Identifier LDLIB_EDIT_OFF = Identifier.fromNamespaceAndPath("ldlib2", "textures/gui/icon/edit_off.png");
    private static final Identifier LDLIB_PLAY_FILL = Identifier.fromNamespaceAndPath("ldlib2", "textures/gui/icon/play_fill.png");
    private static final Identifier LDLIB_PLAY_EMPTY = Identifier.fromNamespaceAndPath("ldlib2", "textures/gui/icon/play_empty.png");
    private static final Identifier LDLIB_EXPAND_VERTICAL = Identifier.fromNamespaceAndPath("ldlib2", "textures/gui/icon/expand_vertical.png");
    private static final Identifier LDLIB_COLLAPSE_VERTICAL = Identifier.fromNamespaceAndPath("ldlib2", "textures/gui/icon/collapse_vertical.png");

    private static final int TOGGLE_ON_COLOR = 0xFF62E36A;
    private static final int TOGGLE_ON_HOVER = 0xFFA3FFA8;
    private static final int TOGGLE_OFF_COLOR = 0xFF9AA0A6;
    private static final int TOGGLE_OFF_HOVER = 0xFFE0E4E8;
    private static final Identifier TOGGLE_BG = Identifier.fromNamespaceAndPath("ldlib2", "textures/gui/button.png");
    private static final int TOGGLE_BG_BORDER = 2;
    private static final int TOGGLE_BG_COLOR = 0xFFD2D2D2;
    private static final int TOGGLE_BG_HOVER = 0xFFFFFFFF;
    private static final int TOGGLE_BG_PRESSED = 0xFFA8A8A8;
    private static final float TOGGLE_ICON_SCALE = 0.65f;

    private static final int UI_SIDE_MARGIN = 7;
    private static final int UI_WIDTH = 176;
    private static final int TOGGLE_SIZE = 12;
    public static final int TOGGLE_Y = 69;
    public static final int TOGGLE_LEFT_X = UI_SIDE_MARGIN;
    public static final int TOGGLE_RIGHT_X = UI_WIDTH - UI_SIDE_MARGIN - TOGGLE_SIZE;

    private KERMachineBlockUIFactory() {}

    public static UIElement createRoot(Identifier background) {
        return new UIElement()
                .layout(layout -> {
                    layout.width(176);
                    layout.height(166);
                })
                .style(style -> style.backgroundTexture(fullTexture(background, 176, 166)));
    }

    public static ModularUI buildModularUI(UIElement root, Player player) {
        return new ModularUI(
                UI.of(root, List.of(StylesheetManager.INSTANCE.getStylesheetSafe(StylesheetManager.MC))),
                player);
    }

    public static ModularUI createFallback(BlockUIMenuType.BlockUIHolder holder) {
        var root = new UIElement()
                .layout(layout -> {
                    layout.width(176);
                    layout.height(80);
                    layout.paddingAll(6);
                })
                .style(style -> style.backgroundTexture(fullTexture(HANDLER, 176, 80)));
        root.addChild(new Label().setText(Component.literal("Missing block entity UI")));
        return new ModularUI(
                UI.of(root, List.of(StylesheetManager.INSTANCE.getStylesheetSafe(StylesheetManager.MC))),
                holder.player);
    }

    public static void addPlayerInventory(UIElement root) {
        var inventory = absolute(new InventorySlots(), 7, 83, 162, 58);
        inventory.hotbar.getLayout().marginTop(4.0f);
        inventory.apply(slot -> {
            slot.style(style -> style.backgroundTexture(IGuiTexture.EMPTY));
            slot.slotStyle(style -> style.slotOverlay(IGuiTexture.EMPTY).showSlotOverlayOnlyEmpty(false));
        });
        root.addChild(inventory);
    }

    public static void addUpgradeSlots(UIElement root, CmMachineBlockEntity machine) {
        addUpgradeSlots(root, machine.upgradeHandler, machine.upgradeHandler.getSlots());
    }

    /**
     * 通用升级槽行（手持容器等非方块机器界面用）：与机器同款 131×36 底条 + 18×18 槽，
     * 槽位由传入的 {@link IItemHandler} 驱动（如便携式能量单元的 {@code EnergyUnitUpgradeHandler}）。
     * 槽位坐标与机器升级槽一致（x=32,51,70,89,108,127，y=-28，底条在 y=-37）。
     */
    public static void addUpgradeSlots(UIElement root, IItemHandler handler, int slotCount) {
        root.addChild(textureElement(23, -37, 131, 36, sprite(HANDLER, 0, 211, 131, 36), null, null, null, null));
        int[] xs = { 32, 51, 70, 89, 108, 127 };
        for (int i = 0; i < xs.length && i < slotCount; i++) {
            root.addChild(upgradeSlot(handler, i, xs[i], -28));
        }
    }

/** 右缘配置 tab 头尺寸（与左缘图标列 26×26 一致）。 */
    private static final int CONFIG_TAB_SIZE = 26;
    /** 九宫格源图固定尺寸（panel_sliced.png 本体）；角 4×4 固定，边/心源区随之确定。 */
    private static final int PANEL_SRC_SIZE = 128;
    /** 九宫格边框厚度：四角 4×4 固定，边/心拉伸适配任意目标宽高。 */
    private static final int CONFIG_PANEL_BORDER = 4;
    /** 主 GUI 宽 176，tab 邻主 GUI 间隙 1px → tab 左缘 177。 */
    private static final int CONFIG_TAB_X = 176 + 1;
    /** 面板左缘锚定 x = tab 左缘（左→右生长，覆盖主 GUI 右半）。 */
    private static final int CONFIG_PANEL_LEFT_X = CONFIG_TAB_X;
    /** 面板锚定 y：与功率 tab（左缘 -27,27）平齐。 */
    private static final int CONFIG_PANEL_Y = 27;
    /** 低于此宽度不绘制面板（边角 4px×2 + 中缝最小可见宽）。 */
    private static final int CONFIG_PANEL_MIN_VISIBLE = 2 * CONFIG_PANEL_BORDER;
    /** 升级面板内容区到九宫格底图内边框的间距（四边均为 6px）。 */
    private static final int UPGRADE_CONTENT_GAP = 6;
    /**
     * 升级面板内容区原点 inset = border(4) + gap(6) = 10，仅供升级槽面板（尺寸/边框/槽位基准）。
     * 配置面板的内容坐标系原点是 CONFIG_UNDERLAY_XY（=8），两者不可混用。
     */
    private static final int UPGRADE_CONTENT_INSET = CONFIG_PANEL_BORDER + UPGRADE_CONTENT_GAP;
    /** 配置面板叠加层纹理尺寸（50×75）。 */
    private static final int OVERLAY_TEX_W = 50;
    private static final int OVERLAY_TEX_H = 75;
    /** 配置面板内边距：legacy 图形可见边缘到九宫格底图内边框，与升级面板附加底图对齐为 4px。 */
    private static final int CONFIG_CONTENT_GAP = 4;
    /**
     * 中间叠加层原点，同时是配置面板内容钮的坐标系原点：inset = border 4 + 内容间距 4 = 8。
     */
    private static final int CONFIG_UNDERLAY_XY = CONFIG_PANEL_BORDER + CONFIG_CONTENT_GAP;
    /** 展开面板目标尺寸 = 叠加层尺寸 + 四边 inset 8 → 66×91。 */
    private static final int CONFIG_PANEL_WIDTH = OVERLAY_TEX_W + 2 * CONFIG_UNDERLAY_XY;
    private static final int CONFIG_PANEL_HEIGHT = OVERLAY_TEX_H + 2 * CONFIG_UNDERLAY_XY;

    // ───── 升级槽 tab（右缘、配置 tab 上侧，与左缘机器信息 tab 对齐 y=0）─────
    /** 升级槽尺寸（18×18）。 */
    private static final int UPGRADE_SLOT_SIZE = 18;
    /** 升级槽 2x3 网格：槽间距/行距 2px。 */
    private static final int UPGRADE_SLOT_GAP = 2;
    private static final int UPGRADE_COLS = 2;
    private static final int UPGRADE_ROWS = 3;
    /** 升级面板内容区宽：2×18 + 列间 2 = 38。 */
    private static final int UPGRADE_CONTENT_W = UPGRADE_COLS * UPGRADE_SLOT_SIZE + (UPGRADE_COLS - 1) * UPGRADE_SLOT_GAP;
    /** 升级面板内容区高：3×18 + 行间 2×2 = 58。 */
    private static final int UPGRADE_CONTENT_H = UPGRADE_ROWS * UPGRADE_SLOT_SIZE + (UPGRADE_ROWS - 1) * UPGRADE_SLOT_GAP;
    /** 升级面板目标尺寸：内容区 + 四边 (gap 6 + border 4)。 */
    private static final int UPGRADE_PANEL_WIDTH = UPGRADE_CONTENT_W + 2 * UPGRADE_CONTENT_INSET;
    private static final int UPGRADE_PANEL_HEIGHT = UPGRADE_CONTENT_H + 2 * UPGRADE_CONTENT_INSET;
    /** 升级槽 tab 头 y：与左缘机器信息 tab（y=0）平齐，位于配置 tab（y=27）上侧。 */
    private static final int UPGRADE_TAB_Y = 0;
    private static final int UPGRADE_PANEL_Y = UPGRADE_TAB_Y;
    /** 升级面板附加底图尺寸（42x62，内容区每边外扩 2px）。 */
    private static final int PANEL_UPGRADE_UNDERLAY_W = 42;
    private static final int PANEL_UPGRADE_UNDERLAY_H = 62;
    /** 升级面板附加底图内边距：内容区原点 10 外扩 2px → (8,8)。 */
    private static final int UPGRADE_PANEL_BORDER = UPGRADE_CONTENT_INSET - 2;

    // ───── 范围调节 tab（右缘第三个，y=54）─────
    /** 第三个右侧 tab 头 y：与左缘红石 tab 平齐，避开升级 (0) 与配置 (27)。 */
    private static final int ADJUST_TAB_Y = 54;
    /** 附加底图 64×90（6 行 × 2 个 12×12 占位格）贴 (8,8) → 面板 80×106。 */
    private static final int ADJUST_UNDERLAY_W = 64;
    private static final int ADJUST_UNDERLAY_H = 90;
    private static final int ADJUST_PANEL_WIDTH = ADJUST_UNDERLAY_W + 2 * CONFIG_UNDERLAY_XY;
    private static final int ADJUST_PANEL_HEIGHT = ADJUST_UNDERLAY_H + 2 * CONFIG_UNDERLAY_XY;
    /** 加减按钮：底图像素实测左列 x=5、右列 x=47，6 行 y=4+14i，中间 x=17..46 是数值区。 */
    private static final int ADJUST_BUTTON_SIZE = 12;
    private static final int ADJUST_ROWS = 6;
    private static final int ADJUST_PLUS_X = 5;
    private static final int ADJUST_MINUS_X = 47;
    private static final int ADJUST_ROW_Y = 4;
    private static final int ADJUST_ROW_STEP = 14;
    private static final int ADJUST_LABEL_X = 17;
    private static final int ADJUST_LABEL_W = 30;
    /** 中间 30px 里名称占左侧 18px、数值占右侧 12px：名称靠左，数字不参与左对齐。 */
    private static final int ADJUST_NAME_W = 18;
    /** 数值区本地化键：0..2 = X/Y/Z 半径，3..5 = X/Y/Z 偏移（中文见 KERLangHandler）。 */
    private static final String[] ADJUST_LANG_KEYS = {
            "kenergyengineering.info.adjust.range_x", "kenergyengineering.info.adjust.range_y", "kenergyengineering.info.adjust.range_z",
            "kenergyengineering.info.adjust.offset_x", "kenergyengineering.info.adjust.offset_y", "kenergyengineering.info.adjust.offset_z" };

    // 右缘侧栏层级：tab 按钮 < 展开面板 < 面板内 root 级内容/关闭按钮。
    // 面板向 x=177 右侧展开时正覆盖 y=27/54 的 tab；分层后首帧/动画期面板与内容都压在 tab 之上。
    private static final int Z_SIDEBAR_TAB = 10;
    private static final int Z_SIDEBAR_PANEL = 20;
    private static final int Z_SIDEBAR_CONTENT = 30;

    public static void addCommonSidebar(UIElement root, BlockUIMenuType.BlockUIHolder holder, CmMachineBlockEntity machine, UIState uiState) {
        // 无物品资源页的机器回落到能量/流体页；物品页是新的默认页。
        uiState.normalizeTransferMode(machine);
        // 侧栏 tab 使用独立 26×26 图标（icons/*.png）。
        root.addChild(textureElement(-27, 0, 26, 26, fullTexture(KERConstants.ICON_INFO, 26, 26), () -> ideaTooltips(holder), null, null, null));
        root.addChild(textureElement(-27, 27, 26, 26, fullTexture(KERConstants.ICON_ENERGY_INFO, 26, 26), () -> energyInfoTooltips(machine), null, null, null));

        root.addChild(dynamicTextureElement(
                -27, 54, 26, 26,
                () -> switch (machine.redstoneMode) {
                    case RedstoneMode.HIGH -> fullTexture(KERConstants.ICON_REDSTONE_HIGH, 26, 26);
                    case RedstoneMode.LOW -> fullTexture(KERConstants.ICON_REDSTONE_LOW, 26, 26);
                    default -> fullTexture(KERConstants.ICON_REDSTONE_OFF, 26, 26);
                },
                () -> redstoneTooltips(machine),
                null,
                () -> cycleRedstone(machine),
                null));

        // ───── 配置 tab（右缘）：常显 tab 头 + 平滑展开面板（九宫格拼接）─────
        int configTabY = machine.supportsUpgradeSlots() ? CONFIG_PANEL_Y : 0;
        var configButton = textureElement(CONFIG_TAB_X, configTabY, CONFIG_TAB_SIZE, CONFIG_TAB_SIZE,
                fullTexture(KERConstants.ICON_CONFIG, CONFIG_TAB_SIZE, CONFIG_TAB_SIZE),
                () -> controlTooltip(),
                () -> {
                    // 互斥：开配置面板先关升级面板
                    uiState.setUpgradeOpen(false);
                    uiState.setControlOpen(!uiState.isControlOpen());
                },
                null, null).style(style -> style.zIndex(Z_SIDEBAR_TAB));

        var configPanel = absolute(new UIElement(), CONFIG_PANEL_LEFT_X, configTabY, CONFIG_PANEL_WIDTH, CONFIG_PANEL_HEIGHT)
                .style(style -> style.zIndex(Z_SIDEBAR_PANEL));
        configPanel.setDisplay(false);
        List<PanelSlice> configPanelSlices = panelSlices();
        for (PanelSlice s : configPanelSlices) {
            configPanel.addChild(s.element());
        }
        var configUnderlay = new UIElement().style(style -> style.backgroundTexture(
                fullTexture(KERConstants.PANEL_CONFIG_LEGACY, OVERLAY_TEX_W, OVERLAY_TEX_H)));
        configUnderlay.layout(layout -> {
            layout.positionType(TaffyPosition.ABSOLUTE);
            layout.left(CONFIG_UNDERLAY_XY);
            layout.top(CONFIG_UNDERLAY_XY);
            layout.width(OVERLAY_TEX_W);
            layout.height(OVERLAY_TEX_H);
        });
        configPanel.addChild(configUnderlay);
        int overlayOriginX = CONFIG_PANEL_LEFT_X + CONFIG_UNDERLAY_XY;
        int overlayOriginY = configTabY + CONFIG_UNDERLAY_XY;

        var energyModeButton = textureElement(overlayOriginX + 2, overlayOriginY + 59, 14, 14,
                IGuiTexture.EMPTY, () -> transferModeTooltip(FaceOption.TYPE_ENERGY), () -> uiState.setSelectedTransferMode(FaceOption.TYPE_ENERGY), null, null)
                .style(style -> style.zIndex(Z_SIDEBAR_CONTENT));
        syncTexture(energyModeButton, () -> modeIconTexture(
                KERConstants.CONFIG_MODE_ENERGY_NORMAL, KERConstants.CONFIG_MODE_ENERGY_HOVER,
                KERConstants.CONFIG_MODE_ENERGY_SELECTED, KERConstants.CONFIG_MODE_ENERGY_SELECTED_HOVER,
                uiState.getSelectedTransferMode() == FaceOption.TYPE_ENERGY, energyModeButton.isHover()));
        var itemModeButton = textureElement(overlayOriginX + 18, overlayOriginY + 59, 14, 14,
                IGuiTexture.EMPTY, () -> transferModeTooltip(FaceOption.TYPE_ITEM), () -> uiState.setSelectedTransferMode(FaceOption.TYPE_ITEM), null, null)
                .style(style -> style.zIndex(Z_SIDEBAR_CONTENT));
        syncTexture(itemModeButton, () -> modeIconTexture(
                KERConstants.CONFIG_MODE_ITEM_NORMAL, KERConstants.CONFIG_MODE_ITEM_HOVER,
                KERConstants.CONFIG_MODE_ITEM_SELECTED, KERConstants.CONFIG_MODE_ITEM_SELECTED_HOVER,
                uiState.getSelectedTransferMode() == FaceOption.TYPE_ITEM, itemModeButton.isHover()));
        var fluidModeButton = textureElement(overlayOriginX + 34, overlayOriginY + 59, 14, 14,
                IGuiTexture.EMPTY, () -> transferModeTooltip(FaceOption.TYPE_FLUID), () -> uiState.setSelectedTransferMode(FaceOption.TYPE_FLUID), null, null)
                .style(style -> style.zIndex(Z_SIDEBAR_CONTENT));
        syncTexture(fluidModeButton, () -> modeIconTexture(
                KERConstants.CONFIG_MODE_FLUID_NORMAL, KERConstants.CONFIG_MODE_FLUID_HOVER,
                KERConstants.CONFIG_MODE_FLUID_SELECTED, KERConstants.CONFIG_MODE_FLUID_SELECTED_HOVER,
                uiState.getSelectedTransferMode() == FaceOption.TYPE_FLUID, fluidModeButton.isHover()));

        var frontButton = faceModeElement(machine, uiState, overlayOriginX + 19, overlayOriginY + 17, 0, "kenergyengineering.info.front").style(style -> style.zIndex(Z_SIDEBAR_CONTENT));
        var backButton = faceModeElement(machine, uiState, overlayOriginX + 33, overlayOriginY + 31, 1, "kenergyengineering.info.back").style(style -> style.zIndex(Z_SIDEBAR_CONTENT));
        var leftButton = faceModeElement(machine, uiState, overlayOriginX + 5, overlayOriginY + 17, 2, "kenergyengineering.info.left").style(style -> style.zIndex(Z_SIDEBAR_CONTENT));
        var rightButton = faceModeElement(machine, uiState, overlayOriginX + 33, overlayOriginY + 17, 3, "kenergyengineering.info.right").style(style -> style.zIndex(Z_SIDEBAR_CONTENT));
        var upButton = faceModeElement(machine, uiState, overlayOriginX + 19, overlayOriginY + 3, 4, "kenergyengineering.info.up").style(style -> style.zIndex(Z_SIDEBAR_CONTENT));
        var downButton = faceModeElement(machine, uiState, overlayOriginX + 19, overlayOriginY + 31, 5, "kenergyengineering.info.down").style(style -> style.zIndex(Z_SIDEBAR_CONTENT));
        var activeInputButton = dynamicTextureElement(
                overlayOriginX + 5, overlayOriginY + 45, 12, 12,
                () -> fullTexture(machine.isFaceActiveInput(uiState.getSelectedTransferMode()) ? KERConstants.ICON_FACE_ACTIVE_IN : KERConstants.ICON_FACE_ACTIVE_OFF, 12, 12),
                () -> activeSwitchTooltip(machine, uiState, false),
                () -> machine.rpcToServer("rpcToggleFaceActive", uiState.getSelectedTransferMode(), 0),
                null,
                uiState::isPanelFullyOpen)
                .style(style -> style.zIndex(Z_SIDEBAR_CONTENT));
        var activeOutputButton = dynamicTextureElement(
                overlayOriginX + 33, overlayOriginY + 45, 12, 12,
                () -> fullTexture(machine.isFaceActiveOutput(uiState.getSelectedTransferMode()) ? KERConstants.ICON_FACE_ACTIVE_OUT : KERConstants.ICON_FACE_ACTIVE_OFF, 12, 12),
                () -> activeSwitchTooltip(machine, uiState, true),
                () -> machine.rpcToServer("rpcToggleFaceActive", uiState.getSelectedTransferMode(), 1),
                null,
                uiState::isPanelFullyOpen)
                .style(style -> style.zIndex(Z_SIDEBAR_CONTENT));
        var clearFacesButton = dynamicTextureElement(
                overlayOriginX + 19, overlayOriginY + 45, 12, 12,
                () -> fullTexture(KERConstants.ICON_FACE_ALL_OFF, 12, 12),
                () -> List.of(ComponentHelper.translated(ComponentHelper.GOLD, "kenergyengineering.info.face_clear")),
                () -> machine.rpcToServer("rpcClearFaceModes", uiState.getSelectedTransferMode()),
                null,
                uiState::isPanelFullyOpen)
                .style(style -> style.zIndex(Z_SIDEBAR_CONTENT));
        var closeButton = textureElement(CONFIG_PANEL_LEFT_X + CONFIG_PANEL_WIDTH - 14, configTabY, 10, 10, IGuiTexture.EMPTY,
                () -> controlTooltip(), () -> uiState.setControlOpen(false), null, null)
                .style(style -> style.zIndex(Z_SIDEBAR_CONTENT));

        root.addChild(configPanel);
        configPanel.addEventListener(UIEvents.CLICK, event -> {
            if (event.button == 0 && !isUnderlayTarget(event.target, configUnderlay)) {
                uiState.setControlOpen(false);
            }
        });
        root.addChild(configButton);
        root.addChild(energyModeButton);
        root.addChild(itemModeButton);
        root.addChild(fluidModeButton);
        root.addChild(frontButton);
        root.addChild(backButton);
        root.addChild(leftButton);
        root.addChild(rightButton);
        root.addChild(upButton);
        root.addChild(downButton);
        root.addChild(activeInputButton);
        root.addChild(activeOutputButton);
        root.addChild(clearFacesButton);
        root.addChild(closeButton);

        List<UIElement> configContents = new ArrayList<>(List.of(energyModeButton, itemModeButton, fluidModeButton,
                frontButton, backButton, leftButton, rightButton, upButton, downButton,
                activeInputButton, activeOutputButton, clearFacesButton, closeButton));
        configContents.add(configUnderlay);

        int[] panelWidth = { uiState.isControlOpen() ? -1 : 0 };
        int[] xeiAreaState = { -1 };

        Runnable syncSidebar = () -> {
            boolean open = uiState.isControlOpen();
            int w = panelWidth[0];
            if (open) {
                if (w < 0) {
                    panelWidth[0] = 0;
                    configPanel.setDisplay(false);
                    for (UIElement content : configContents) {
                        content.setDisplay(false);
                    }
                    applyPanelSlices(configPanelSlices, 0, 0);
                } else if (w < CONFIG_PANEL_WIDTH) {
                    int next = Math.min(w + KERConfig.CLIENT.panelAnimationSpeed("config"), CONFIG_PANEL_WIDTH);
                    panelWidth[0] = next;
                    configPanel.setDisplay(next >= CONFIG_PANEL_MIN_VISIBLE);
                    applyPanelSlices(configPanelSlices, next, panelHeightFor(next, CONFIG_PANEL_WIDTH, CONFIG_PANEL_HEIGHT));
                } else {
                    configPanel.setDisplay(true);
                    applyPanelSlices(configPanelSlices, CONFIG_PANEL_WIDTH, CONFIG_PANEL_HEIGHT);
                }
                boolean fullyOpen = panelWidth[0] >= CONFIG_PANEL_WIDTH;
                uiState.setPanelFullyOpen(fullyOpen);
                for (UIElement content : configContents) {
                    content.setDisplay(fullyOpen);
                }
            } else {
                for (UIElement content : configContents) {
                    content.setDisplay(false);
                }
                if (w > 0) {
                    int next = Math.max(w - KERConfig.CLIENT.panelAnimationSpeed("config"), 0);
                    panelWidth[0] = next;
                    configPanel.setDisplay(next >= CONFIG_PANEL_MIN_VISIBLE);
                    applyPanelSlices(configPanelSlices, next, panelHeightFor(next, CONFIG_PANEL_WIDTH, CONFIG_PANEL_HEIGHT));
                } else {
                    panelWidth[0] = -1;
                    configPanel.setDisplay(false);
                }
            }
            configButton.setDisplay(!uiState.isUpgradeOpen() && panelWidth[0] < CONFIG_TAB_SIZE);
            int areaState = (configPanel.isDisplayed() ? 1 : 0) | (configButton.isDisplayed() ? 2 : 0);
            if (areaState != xeiAreaState[0]) {
                xeiAreaState[0] = areaState;
                invalidateXeiExtraAreas(root);
            }
        };
        syncSidebar.run();
        root.addEventListener(UIEvents.TICK, event -> syncSidebar.run());
        if (machine.supportsRangeAdjust()) {
            addAdjustTab(root, machine, uiState);
        }
    }

    /** 空位收敛判定：event.target 是否位于中间叠加层元素上（自身或其子元素）。 */
    private static boolean isUnderlayTarget(UIElement target, UIElement underlay) {
        for (UIElement e = target; e != null; e = e.getParent()) {
            if (e == underlay) {
                return true;
            }
        }
        return false;
    }

    /** 对角展开的高度插值：宽度按比例折算高度（从 tab 左上角向右下生长/收回）。 */
    private static int panelHeightFor(int width, int fullWidth, int fullHeight) {
        if (width <= 0) {
            return 0;
        }
        return Math.min(fullHeight, width * fullHeight / fullWidth);
    }

    /**
     * 清空 LDLib2 缓存的 XEI 额外排除区，使其下次查询时按当前侧栏/面板可见性重算。
     * LDLib2 只在缓存为空时重算，展开/收起右侧面板后若不清理，JEI/EMI 的物品列表仍留在原处，
     * 既与侧栏重叠又会在点击面板时误触物品列表。
     */
    private static void invalidateXeiExtraAreas(UIElement root) {
        ModularUI modularUI = root.getModularUI();
        if (modularUI == null) {
            return;
        }
        var areas = ModularUIClientAccess.getGuiExtraAreas(modularUI);
        if (!areas.isEmpty()) {
            areas.clear();
        }
    }

    /**
     * 升级槽 tab（右缘，配置 tab 上侧，与左缘机器信息 tab y=0 对齐）：
     * 面板内容为 2×3 六升级槽；开合时经 C→S RPC 同步到服务端，供 quickMoveStack 门控。
     */
    public static void addUpgradeSlotsTab(UIElement root, CmMachineBlockEntity machine, UIState uiState,
                                          Player player) {
        addUpgradeSlotsTab(root, uiState, machine.upgradeHandler.getSlots(),
                index -> upgradeMenuSlot(machine, player, index),
                open -> {
                    if (player.level().isClientSide()) {
                        machine.rpcToServer("rpcSetUpgradePanelOpen", open ? 1 : 0);
                    }
                },
                () -> {
                    machine.rpcToServer("rpcRequestUpgradeData");
                });
    }

    /**
     * 升级槽侧边 tab 的通用实现：右缘按钮 + 收起态隐藏的九宫格面板。
     * 便携式能量单元走容器槽同步，reportOpen / onFullyOpen 传 null。
     */
    public static void addUpgradeSlotsTab(UIElement root, UIState uiState, int slotCount,
                                          java.util.function.IntFunction<Slot> slotProvider,
                                          java.util.function.Consumer<Boolean> reportOpen, Runnable onFullyOpen) {
        var upgradeButton = textureElement(CONFIG_TAB_X, UPGRADE_TAB_Y, CONFIG_TAB_SIZE, CONFIG_TAB_SIZE,
                fullTexture(KERConstants.ICON_UPGRADE, CONFIG_TAB_SIZE, CONFIG_TAB_SIZE),
                () -> List.of(ComponentHelper.translated("kenergyengineering.info.bar_upgrade")),
                () -> {
                    uiState.setControlOpen(false);
                    uiState.setUpgradeOpen(!uiState.isUpgradeOpen());
                },
                null, null).style(style -> style.zIndex(Z_SIDEBAR_TAB));

        var upgradePanel = absolute(new UIElement(), CONFIG_PANEL_LEFT_X, UPGRADE_PANEL_Y, UPGRADE_PANEL_WIDTH, UPGRADE_PANEL_HEIGHT)
                .style(style -> style.zIndex(Z_SIDEBAR_PANEL));
        upgradePanel.setDisplay(false);
        List<PanelSlice> upgradePanelSlices = panelSlices();
        for (PanelSlice s : upgradePanelSlices) {
            upgradePanel.addChild(s.element());
        }
        var upgradeUnderlay = new UIElement().style(style -> style.backgroundTexture(
                fullTexture(KERConstants.PANEL_UPGRADE_UNDERLAY, PANEL_UPGRADE_UNDERLAY_W, PANEL_UPGRADE_UNDERLAY_H)));
        upgradeUnderlay.layout(layout -> {
            layout.positionType(TaffyPosition.ABSOLUTE);
            layout.left(UPGRADE_PANEL_BORDER);
            layout.top(UPGRADE_PANEL_BORDER);
            layout.width(PANEL_UPGRADE_UNDERLAY_W);
            layout.height(PANEL_UPGRADE_UNDERLAY_H);
        });
        upgradePanel.addChild(upgradeUnderlay);

        int slotBaseX = UPGRADE_CONTENT_INSET;
        int slotBaseY = UPGRADE_CONTENT_INSET;
        List<UIElement> upgradeContents = new ArrayList<>();

        upgradePanel.addEventListener(UIEvents.CLICK, event -> {
            if (event.button == 0 && !(event.target instanceof ItemSlot) && !isUnderlayTarget(event.target, upgradeUnderlay)) {
                uiState.setUpgradeOpen(false);
            }
        });

        for (int i = 0; i < slotCount; i++) {
            int col = i % UPGRADE_COLS;
            int row = i / UPGRADE_COLS;
            int sx = slotBaseX + col * (UPGRADE_SLOT_SIZE + UPGRADE_SLOT_GAP);
            int sy = slotBaseY + row * (UPGRADE_SLOT_SIZE + UPGRADE_SLOT_GAP);
            ItemSlot slot = upgradePanelSlot(slotProvider.apply(i), sx, sy);
            upgradePanel.addChild(slot);
            upgradeContents.add(slot);
        }

        root.addChild(upgradePanel);
        root.addChild(upgradeButton);
        var upgradeCloseButton = textureElement(CONFIG_PANEL_LEFT_X + UPGRADE_PANEL_WIDTH - 14, UPGRADE_PANEL_Y, 10, 10,
                IGuiTexture.EMPTY, () -> List.of(ComponentHelper.translated("kenergyengineering.info.bar_upgrade")),
                () -> uiState.setUpgradeOpen(false), null, null).style(style -> style.zIndex(Z_SIDEBAR_CONTENT));
        root.addChild(upgradeCloseButton);
        upgradeContents.add(upgradeCloseButton);
        upgradeContents.add(upgradeUnderlay);

        int[] panelWidth = { uiState.isUpgradeOpen() ? -1 : 0 };
        int[] reportedOpen = { -1 };
        boolean[] fullOpenReported = { false };
        int[] xeiAreaState = { -1 };
        Runnable syncUpgrade = () -> {
            boolean open = uiState.isUpgradeOpen();
            int desiredOpen = open ? 1 : 0;
            if (reportOpen != null && reportedOpen[0] != desiredOpen) {
                reportedOpen[0] = desiredOpen;
                reportOpen.accept(open);
            }
            int w = panelWidth[0];
            if (open) {
                if (w < 0) {
                    panelWidth[0] = 0;
                    upgradePanel.setDisplay(false);
                    for (UIElement content : upgradeContents) {
                        content.setDisplay(false);
                    }
                    applyPanelSlices(upgradePanelSlices, 0, 0);
                } else if (w < UPGRADE_PANEL_WIDTH) {
                    int next = Math.min(w + KERConfig.CLIENT.panelAnimationSpeed("upgrade"), UPGRADE_PANEL_WIDTH);
                    panelWidth[0] = next;
                    upgradePanel.setDisplay(next >= CONFIG_PANEL_MIN_VISIBLE);
                    applyPanelSlices(upgradePanelSlices, next, panelHeightFor(next, UPGRADE_PANEL_WIDTH, UPGRADE_PANEL_HEIGHT));
                } else {
                    upgradePanel.setDisplay(true);
                    applyPanelSlices(upgradePanelSlices, UPGRADE_PANEL_WIDTH, UPGRADE_PANEL_HEIGHT);
                }
                boolean fullyOpen = panelWidth[0] >= UPGRADE_PANEL_WIDTH;
                uiState.setUpgradePanelFullyOpen(fullyOpen);
                for (UIElement content : upgradeContents) {
                    content.setDisplay(fullyOpen);
                }
                if (fullyOpen && !fullOpenReported[0]) {
                    fullOpenReported[0] = true;
                    if (onFullyOpen != null) {
                        onFullyOpen.run();
                    }
                }
            } else {
                fullOpenReported[0] = false;
                for (UIElement content : upgradeContents) {
                    content.setDisplay(false);
                }
                if (w > 0) {
                    int next = Math.max(w - KERConfig.CLIENT.panelAnimationSpeed("upgrade"), 0);
                    panelWidth[0] = next;
                    upgradePanel.setDisplay(next >= CONFIG_PANEL_MIN_VISIBLE);
                    applyPanelSlices(upgradePanelSlices, next, panelHeightFor(next, UPGRADE_PANEL_WIDTH, UPGRADE_PANEL_HEIGHT));
                } else {
                    panelWidth[0] = -1;
                    upgradePanel.setDisplay(false);
                }
            }
            upgradeButton.setDisplay(panelWidth[0] < CONFIG_TAB_SIZE);
            int areaState = (upgradePanel.isDisplayed() ? 1 : 0) | (upgradeButton.isDisplayed() ? 2 : 0);
            if (areaState != xeiAreaState[0]) {
                xeiAreaState[0] = areaState;
                invalidateXeiExtraAreas(root);
            }
        };
        syncUpgrade.run();
        root.addEventListener(UIEvents.TICK, event -> syncUpgrade.run());
    }

    /**
     * 范围调节 tab（右缘第三个，y=54）：展开 80×106 面板，6 行加减按钮调节 XYZ 跨度与偏移。
     * 与配置/升级面板三选一互斥。
     */
    private static void addAdjustTab(UIElement root, CmMachineBlockEntity machine, UIState uiState) {
        var adjustButton = textureElement(CONFIG_TAB_X, ADJUST_TAB_Y, CONFIG_TAB_SIZE, CONFIG_TAB_SIZE,
                fullTexture(KERConstants.ICON_ADJUST, CONFIG_TAB_SIZE, CONFIG_TAB_SIZE),
                () -> List.of(ComponentHelper.translated(ComponentHelper.GOLD, "kenergyengineering.info.adjust.tab")),
                () -> uiState.setAdjustOpen(!uiState.isAdjustOpen()),
                null, null).style(style -> style.zIndex(Z_SIDEBAR_TAB));

        var adjustPanel = absolute(new UIElement(), CONFIG_PANEL_LEFT_X, ADJUST_TAB_Y,
                ADJUST_PANEL_WIDTH, ADJUST_PANEL_HEIGHT).style(style -> style.zIndex(Z_SIDEBAR_PANEL));
        adjustPanel.setDisplay(false);
        List<PanelSlice> adjustSlices = panelSlices();
        for (PanelSlice s : adjustSlices) {
            adjustPanel.addChild(s.element());
        }
        var adjustUnderlay = new UIElement().style(style -> style.backgroundTexture(
                fullTexture(KERConstants.PANEL_ADJUST, ADJUST_UNDERLAY_W, ADJUST_UNDERLAY_H)));
        adjustUnderlay.layout(layout -> {
            layout.positionType(TaffyPosition.ABSOLUTE);
            layout.left(CONFIG_UNDERLAY_XY);
            layout.top(CONFIG_UNDERLAY_XY);
            layout.width(ADJUST_UNDERLAY_W);
            layout.height(ADJUST_UNDERLAY_H);
        });
        adjustPanel.addChild(adjustUnderlay);
        adjustPanel.addEventListener(UIEvents.CLICK, event -> {
            if (event.button == 0 && !isUnderlayTarget(event.target, adjustUnderlay)) {
                uiState.setAdjustOpen(false);
            }
        });

        int originX = CONFIG_PANEL_LEFT_X + CONFIG_UNDERLAY_XY;
        int originY = ADJUST_TAB_Y + CONFIG_UNDERLAY_XY;
        List<UIElement> adjustContents = new ArrayList<>();
        adjustContents.add(adjustUnderlay);

        for (int row = 0; row < ADJUST_ROWS; row++) {
            final int index = row;
            int y = originY + ADJUST_ROW_Y + row * ADJUST_ROW_STEP;
            boolean locked = machine.isAdjustRowLocked(index);
            if (!machine.hidesAdjustRowButton(index)) {
                var plus = adjustValueButton(machine, index, 1, originX + ADJUST_PLUS_X, y);
                var minus = adjustValueButton(machine, index, -1, originX + ADJUST_MINUS_X, y);
                root.addChild(plus);
                root.addChild(minus);
                adjustContents.add(plus);
                adjustContents.add(minus);
            }
            var name = new Label();
            name.textStyle(style -> style.textColor(0xFFB5B5B5).textShadow(false).fontSize(7)
                    .textAlignVertical(Vertical.CENTER).textAlignHorizontal(Horizontal.LEFT));
            name.setText(ComponentHelper.translated(ADJUST_LANG_KEYS[index]));
            absolute(name, originX + ADJUST_LABEL_X, y, ADJUST_NAME_W, ADJUST_BUTTON_SIZE)
                    .style(style -> style.zIndex(Z_SIDEBAR_CONTENT));

            var value = new Label();
            value.textStyle(style -> style.textColor(0xFFB5B5B5).textShadow(false).fontSize(7)
                    .textAlignVertical(Vertical.CENTER).textAlignHorizontal(Horizontal.RIGHT));
            Runnable refresh = () -> value.setText(locked ? ComponentHelper.translated("kenergyengineering.info.adjust.auto") : Component.literal(machine.adjustDisplayValue(index)));
            refresh.run();
            value.addEventListener(UIEvents.TICK, event -> refresh.run());
            absolute(value, originX + ADJUST_LABEL_X + (locked ? ADJUST_NAME_W - 6 : ADJUST_NAME_W), y,
                    ADJUST_LABEL_W - ADJUST_NAME_W + (locked ? 6 : 0), ADJUST_BUTTON_SIZE)
                    .style(style -> style.zIndex(Z_SIDEBAR_CONTENT));

            root.addChild(name);
            root.addChild(value);
            adjustContents.add(name);
            adjustContents.add(value);
        }

        var adjustClose = textureElement(CONFIG_PANEL_LEFT_X + ADJUST_PANEL_WIDTH - 14, ADJUST_TAB_Y, 10, 10,
                IGuiTexture.EMPTY, null,
                () -> uiState.setAdjustOpen(false), null, null).style(style -> style.zIndex(Z_SIDEBAR_CONTENT));
        root.addChild(adjustClose);
        adjustContents.add(adjustClose);

        root.addChild(adjustPanel);
        root.addChild(adjustButton);

        int[] panelWidth = { uiState.isAdjustOpen() ? -1 : 0 };
        int[] xeiAreaState = { -1 };
        Runnable syncAdjust = () -> {
            boolean open = uiState.isAdjustOpen();
            int w = panelWidth[0];
            if (open) {
                if (w < 0) {
                    panelWidth[0] = 0;
                    adjustPanel.setDisplay(false);
                    for (UIElement content : adjustContents) content.setDisplay(false);
                    applyPanelSlices(adjustSlices, 0, 0);
                } else if (w < ADJUST_PANEL_WIDTH) {
                    int next = Math.min(w + KERConfig.CLIENT.panelAnimationSpeed("adjust"), ADJUST_PANEL_WIDTH);
                    panelWidth[0] = next;
                    adjustPanel.setDisplay(next >= CONFIG_PANEL_MIN_VISIBLE);
                    applyPanelSlices(adjustSlices, next, panelHeightFor(next, ADJUST_PANEL_WIDTH, ADJUST_PANEL_HEIGHT));
                } else {
                    adjustPanel.setDisplay(true);
                    applyPanelSlices(adjustSlices, ADJUST_PANEL_WIDTH, ADJUST_PANEL_HEIGHT);
                }
                boolean fullyOpen = panelWidth[0] >= ADJUST_PANEL_WIDTH;
                for (UIElement content : adjustContents) content.setDisplay(fullyOpen);
            } else {
                for (UIElement content : adjustContents) content.setDisplay(false);
                if (w > 0) {
                    int next = Math.max(w - KERConfig.CLIENT.panelAnimationSpeed("adjust"), 0);
                    panelWidth[0] = next;
                    adjustPanel.setDisplay(next >= CONFIG_PANEL_MIN_VISIBLE);
                    applyPanelSlices(adjustSlices, next, panelHeightFor(next, ADJUST_PANEL_WIDTH, ADJUST_PANEL_HEIGHT));
                } else {
                    panelWidth[0] = -1;
                    adjustPanel.setDisplay(false);
                }
            }
            adjustButton.setDisplay(!uiState.isControlOpen() && !uiState.isUpgradeOpen() && panelWidth[0] < CONFIG_TAB_SIZE);
            int areaState = (adjustPanel.isDisplayed() ? 1 : 0) | (adjustButton.isDisplayed() ? 2 : 0);
            if (areaState != xeiAreaState[0]) {
                xeiAreaState[0] = areaState;
                invalidateXeiExtraAreas(root);
            }
        };
        syncAdjust.run();
        root.addEventListener(UIEvents.TICK, event -> syncAdjust.run());
    }

    /** 一行里的加/减按钮：12×12 独立素材，常态/悬停两张；只读行保留原样外观，悬停提示已被机器接管。 */
    private static UIElement adjustValueButton(CmMachineBlockEntity machine, int row, int delta, int x, int y) {
        var button = textureElement(x, y, ADJUST_BUTTON_SIZE, ADJUST_BUTTON_SIZE, IGuiTexture.EMPTY,
                null, null, null, null).style(style -> style.zIndex(Z_SIDEBAR_CONTENT));
        button.addEventListener(UIEvents.MOUSE_DOWN, event -> {
            if (event.button != 0) return;
            if (machine.isAdjustRowLocked(row)) return;
            int mode = event.isShiftDown() ? delta : 0;
            machine.rpcToServer("rpcAdjustRange", row, delta, mode);
        });
        button.addEventListener(UIEvents.HOVER_TOOLTIPS, event -> {
            if (machine.isAdjustRowLocked(row)) {
                event.hoverTooltips = HoverTooltips.create(
                        ComponentHelper.translated("kenergyengineering.info.adjust.locked"));
            }
        });
        syncTexture(button, () -> fullTexture(
                delta > 0
                        ? (button.isHover() ? KERConstants.ADJUST_PLUS_HOVER : KERConstants.ADJUST_PLUS_NORMAL)
                        : (button.isHover() ? KERConstants.ADJUST_MINUS_HOVER : KERConstants.ADJUST_MINUS_NORMAL),
                ADJUST_BUTTON_SIZE, ADJUST_BUTTON_SIZE));
        return button;
    }

    /** 配置面板类型按钮贴图（14×14 整图）：未选中取 normal/hover，选中取 selected/selected_hover。 */
    private static IGuiTexture modeIconTexture(Identifier normal, Identifier hover, Identifier selected,
                                               Identifier selectedHover, boolean isSelected, boolean isHover) {
        Identifier texture = isSelected ? (isHover ? selectedHover : selected) : (isHover ? hover : normal);
        return fullTexture(texture, 14, 14);
    }

    private static List<PanelSlice> panelSlices() {
        return List.of(
                slice(0, 0, CONFIG_PANEL_BORDER, CONFIG_PANEL_BORDER, 0, 0),
                slice(PANEL_SRC_SIZE - CONFIG_PANEL_BORDER, 0, CONFIG_PANEL_BORDER, CONFIG_PANEL_BORDER, 2, 0),
                slice(0, PANEL_SRC_SIZE - CONFIG_PANEL_BORDER, CONFIG_PANEL_BORDER, CONFIG_PANEL_BORDER, 0, 2),
                slice(PANEL_SRC_SIZE - CONFIG_PANEL_BORDER, PANEL_SRC_SIZE - CONFIG_PANEL_BORDER, CONFIG_PANEL_BORDER, CONFIG_PANEL_BORDER, 2, 2),
                slice(CONFIG_PANEL_BORDER, 0, PANEL_SRC_SIZE - 2 * CONFIG_PANEL_BORDER, CONFIG_PANEL_BORDER, 1, 0),
                slice(CONFIG_PANEL_BORDER, PANEL_SRC_SIZE - CONFIG_PANEL_BORDER, PANEL_SRC_SIZE - 2 * CONFIG_PANEL_BORDER, CONFIG_PANEL_BORDER, 1, 2),
                slice(0, CONFIG_PANEL_BORDER, CONFIG_PANEL_BORDER, PANEL_SRC_SIZE - 2 * CONFIG_PANEL_BORDER, 0, 1),
                slice(PANEL_SRC_SIZE - CONFIG_PANEL_BORDER, CONFIG_PANEL_BORDER, CONFIG_PANEL_BORDER, PANEL_SRC_SIZE - 2 * CONFIG_PANEL_BORDER, 2, 1),
                slice(CONFIG_PANEL_BORDER, CONFIG_PANEL_BORDER, PANEL_SRC_SIZE - 2 * CONFIG_PANEL_BORDER, PANEL_SRC_SIZE - 2 * CONFIG_PANEL_BORDER, 1, 1));
    }

    /**
     * 机器侧升级槽的容器槽：叠加展开态门控，收起时把它从快捷移动候选里剔除，
     * 物品不会被 Shift 进不可见的槽。
     */
    private static Slot upgradeMenuSlot(CmMachineBlockEntity machine, Player player, int index) {
        return new SlotItemHandler(machine.upgradeHandler, index, 0, 0) {

            @Override
            public boolean mayPlace(net.minecraft.world.item.ItemStack stack) {
                if (!player.level().isClientSide() && !machine.isUpgradePanelOpenFor(player)) {
                    return false;
                }
                return super.mayPlace(stack);
            }
        };
    }

    /** 升级面板内 18×18 槽：升级槽专用底图 + quickMovePriority(1000) + 空槽 tooltip。 */
    private static ItemSlot upgradePanelSlot(Slot slot, int x, int y) {
        var itemSlot = itemSlot(slot, x, y, false, UPGRADE_SLOT_SIZE, fullTexture(KERConstants.UPGRADE_SLOT_BG, UPGRADE_SLOT_SIZE, UPGRADE_SLOT_SIZE));
        itemSlot.slotStyle(style -> style.quickMovePriority(1000));
        itemSlot.addEventListener(UIEvents.HOVER_TOOLTIPS, event -> {
            if (slot.getItem().isEmpty()) {
                event.hoverTooltips = HoverTooltips.create(emptyUpgradeSlotTooltip());
            }
        });
        return itemSlot;
    }

    /**
     * 九宫格切片：源矩形（panel_sliced.png 内）+ 列/行角色。
     * colRole: 0=左列（固定宽）、1=中列（伸缩）、2=右列（固定宽）；rowRole 同理。
     */
    private record PanelSlice(UIElement element, SpriteTexture texture, int srcU, int srcV, int srcW, int srcH,
                              int colRole, int rowRole) {}

    private static PanelSlice slice(int srcU, int srcV, int srcW, int srcH, int colRole, int rowRole) {
        var tex = SpriteTexture.of(KERConstants.PANEL_SLICED).setSprite(srcU, srcV, srcW, srcH);
        var element = new UIElement().style(style -> style.backgroundTexture(tex));
        return new PanelSlice(element, tex, srcU, srcV, srcW, srcH, colRole, rowRole);
    }

    /** 应用面板尺寸（左缘钉住，左→右生长）：四角固定，边/心随目标宽高拉伸填充。 */
    private static void applyPanelSlices(List<PanelSlice> slices, int width, int height) {
        int b = CONFIG_PANEL_BORDER;
        int midW = Math.max(width - 2 * b, 0);
        int midH = Math.max(height - 2 * b, 0);
        for (PanelSlice s : slices) {
            int x = switch (s.colRole()) {
                case 0 -> 0;
                case 1 -> b;
                default -> width - b;
            };
            int w = s.colRole() == 1 ? midW : b;
            int y = switch (s.rowRole()) {
                case 0 -> 0;
                case 1 -> b;
                default -> height - b;
            };
            int h = s.rowRole() == 1 ? midH : b;
            s.element().layout(layout -> {
                layout.positionType(TaffyPosition.ABSOLUTE);
                layout.left(x);
                layout.top(y);
                layout.width(w);
                layout.height(h);
            });
        }
    }
    /**
     * Creates a standard 18x18 machine item slot with no background
     * ({@link IGuiTexture#EMPTY}).
     * <p>
     * Used by all non-modular machines: their legacy background PNG already
     * draws the slot frame, so adding a modular slot background would cause a
     * double border.
     */
    public static ItemSlot machineSlot(CmMachineBlockEntity machine, int index, int x, int y) {
        return machineSlot(machine, index, x, y, 18, IGuiTexture.EMPTY);
    }

    /**
     * Creates an 18x18 machine item slot with the modular small-slot background
     * ({@link KERConstants#ITEM_SLOT_SMALL}).
     * <p>
     * Modular-only (smelter/pulverizer/compressor/refiner/indfur/psionicant/encflu):
     * their background is the blank {@link KERConstants#MACHINE_GUI}, so the
     * slot frame must come from the modular texture family.
     */
    public static ItemSlot machineSlotModular(CmMachineBlockEntity machine, int index, int x, int y) {
        return machineSlot(machine, index, x, y, 18, fullTexture(KERConstants.ITEM_SLOT_SMALL, 18, 18));
    }

    /**
     * Creates an 18x18 channel item slot bound to the channel facade handler
     * ({@link com.modularmc.ker.common.blockentity.channel.ChannelItemHandlerFacade}).
     * <p>
     * 末影箱模式（T003）：接入后槽位直接绑定共享存储（服务端动态解析），未接入/客户端
     * 绑定本地缓冲。join/leave 切换后槽位自动指向新后端，无需重建 UI。
     */
    public static ItemSlot channelItemSlot(com.modularmc.ker.common.blockentity.channel.AbstractChannelBlockEntity channel, int index, int x, int y) {
        Slot slot = new SlotItemHandler(channel.getChannelItemFacade(), index, 0, 0) {

            @Override
            public boolean mayPlace(net.minecraft.world.item.ItemStack stack) {
                var type = channel.slotType(getSlotIndex());
                return type.canIn() && channel.valid(getSlotIndex(), stack) && super.mayPlace(stack);
            }

            @Override
            public int getMaxStackSize(net.minecraft.world.item.ItemStack stack) {
                // 末影箱动态堆叠（P3-T8）：上限=共享槽位上限（64×成员数），不按物品原版 64 封顶。
                // 否则 Slot.safeInsert/getMaxStackSize(stack) 会把 GUI 堆叠/快速移动钳制在原版上限。
                return getMaxStackSize();
            }
        };
        return itemSlot(slot, x, y, false, 18, fullTexture(KERConstants.ITEM_SLOT_SMALL, 18, 18));
    }

    /**
     * Creates a large (26x26) machine item slot.
     * <p>
     * Background: {@link KERConstants#ITEM_SLOT_LARGE}. The slot element is
     * 26x26 with 5px padding so the 16x16 content renders centered; the whole
     * 26x26 area remains interactive (P1: LDLib2 ItemSlot native 26x26).
     * Modular-only: only the 7 modular machines use the 26x26 output slot.
     */
    public static ItemSlot machineSlotLarge(CmMachineBlockEntity machine, int index, int x, int y) {
        return machineSlot(machine, index, x, y, 26, fullTexture(KERConstants.ITEM_SLOT_LARGE, 26, 26));
    }

    private static ItemSlot machineSlot(CmMachineBlockEntity machine, int index, int x, int y, int size, IGuiTexture background) {
        Slot slot = new SlotItemHandler(machine.itemHandler, index, 0, 0) {

            @Override
            public boolean mayPlace(net.minecraft.world.item.ItemStack stack) {
                var type = machine.slotType(getSlotIndex());
                return type.canIn() && machine.canPlaceItem(getSlotIndex(), stack) && super.mayPlace(stack);
            }

            @Override
            public int getMaxStackSize(net.minecraft.world.item.ItemStack stack) {
                // 动态堆叠（容量改革）：上限=底层 itemHandler 的槽位上限（64×B 等），
                // 不按物品原版 64 封顶。否则 Slot.safeInsert/getMaxStackSize(stack)
                // 会把 GUI 堆叠/快速移动/取出钳制在原版上限，导致批量堆叠不生效。
                // 对齐 channelItemSlot 的末影箱动态堆叠实现（P3-T8）。
                return getMaxStackSize();
            }

            @Override
            public net.minecraft.world.item.ItemStack safeInsert(net.minecraft.world.item.ItemStack stack, int amount) {
                if (machine instanceof FurnaceBlockEntity furnace && furnace.canBalanceInsert(getSlotIndex(), stack)) {
                    return furnace.insertBalancedIntoInputs(stack, amount, false);
                }
                return super.safeInsert(stack, amount);
            }
        };
        return itemSlot(slot, x, y, false, size, background);
    }

    /**
     * Creates an upgrade slot with the standard item-slot background (HANDLER 227,0,18,18).
     * <p>
     * <strong>Tooltip behavior:</strong>
     * <ul>
     * <li><em>Empty slot:</em> Shows the localized "Upgrade Slot" tooltip
     * ({@code kenergyengineering.upgrade_slot}).</li>
     * <li><em>Non-empty slot:</em> The HOVER_TOOLTIPS handler does NOT override
     * the event, preserving the native ItemStack tooltip from the ItemSlot.</li>
     * </ul>
     */
    private static ItemSlot upgradeSlot(CmMachineBlockEntity machine, int index, int x, int y) {
        return upgradeSlot(machine.upgradeHandler, index, x, y);
    }

    /** 升级槽的通用实现：槽位只认传入的 {@link IItemHandler}（机器或手持容器）。 */
    private static ItemSlot upgradeSlot(IItemHandler handler, int index, int x, int y) {
        SlotItemHandler slot = new SlotItemHandler(handler, index, 0, 0);
        var itemSlot = itemSlot(slot, x, y, false, 18, IGuiTexture.EMPTY);
        // 升级槽优先：高 quickMovePriority 使 shift 快速移动时优先把升级物品放入升级槽
        // （LDLib ModularUIContainerMenu 按 quickMovePriority 降序尝试目标槽）。
        itemSlot.slotStyle(style -> style.quickMovePriority(1000));
        // Use the standard item-slot background sprite so the slot is visible
        itemSlot.style(style -> style.backgroundTexture(sprite(HANDLER, 227, 0, 18, 18)));
        // Register tooltip: only for empty slots; non-empty preserves native ItemStack tooltip
        itemSlot.addEventListener(UIEvents.HOVER_TOOLTIPS, event -> {
            if (slot.getItem().isEmpty()) {
                event.hoverTooltips = HoverTooltips.create(emptyUpgradeSlotTooltip());
            }
            // Non-empty: do NOT set event.hoverTooltips → native ItemStack tooltip is preserved
        });
        return itemSlot;
    }

    private static ItemSlot itemSlot(Slot slot, int x, int y, boolean isPlayerSlot, int size, IGuiTexture background) {
        var itemSlot = absolute(new CompactCountItemSlot(slot), x, y, size, size);
        itemSlot.style(style -> style.backgroundTexture(background));
        itemSlot.slotStyle(style -> style
                .slotOverlay(IGuiTexture.EMPTY)
                .showSlotOverlayOnlyEmpty(false)
                .isPlayerSlot(isPlayerSlot));
        if (size == 26) {
            // 26x26 大槽：padding 5px → 内容 16x16 居中（P1 结论）
            itemSlot.layout(layout -> layout.paddingAll(5));
        }
        return itemSlot;
    }

    /** 面按钮图标（KERConstants.ICON_FACE_*，12x12 整图）：7 种显示变体，索引对应 FaceOption.VARIANT_*。 */
    private static final IGuiTexture[] FACE_MODE_ICONS = {
            fullTexture(KERConstants.ICON_FACE_OFF, 12, 12),           // VARIANT_OFF 禁用
            fullTexture(KERConstants.ICON_FACE_BE_OUT, 12, 12),        // VARIANT_BE_OUT 输出
            fullTexture(KERConstants.ICON_FACE_BE_IN, 12, 12),         // VARIANT_BE_IN 输入
            fullTexture(KERConstants.ICON_FACE_BOTH, 12, 12),          // VARIANT_BOTH 输入/输出
            fullTexture(KERConstants.ICON_FACE_IN, 12, 12),            // VARIANT_IN 主动输入
            fullTexture(KERConstants.ICON_FACE_OUT, 12, 12),           // VARIANT_OUT 主动输出
            fullTexture(KERConstants.ICON_FACE_BOTH_IN_OUT, 12, 12),   // VARIANT_BOTH_IN_OUT 主动输入/输出
    };

    private static int faceVariant(CmMachineBlockEntity machine, UIState uiState, int logicalSide) {
        int selected = uiState.getSelectedTransferMode();
        int state = faceMode(machine, selected, logicalSide);
        return FaceOption.displayVariant(state, machine.isFaceActiveInput(selected), machine.isFaceActiveOutput(selected));
    }

    private static UIElement faceModeElement(CmMachineBlockEntity machine, UIState uiState, int x, int y, int logicalSide, String tooltipKey) {
        return dynamicTextureElement(
                x, y, 12, 12,
                () -> {
                    int variant = faceVariant(machine, uiState, logicalSide);
                    return variant >= 0 && variant < FACE_MODE_ICONS.length ? FACE_MODE_ICONS[variant] : FACE_MODE_ICONS[FaceOption.VARIANT_OFF];
                },
                () -> {
                    List<Component> lines = new ArrayList<>(3);
                    lines.add(ComponentHelper.translated(ComponentHelper.GOLD, tooltipKey));
                    lines.add(ComponentHelper.translated("kenergyengineering.info." + FaceOption.variantKey(faceVariant(machine, uiState, logicalSide))));
                    // 第三行：相邻方块名称（保留 Component 自带格式修饰符，不压平成字符串）
                    Component adjacent = adjacentBlockName(machine, logicalSide);
                    if (adjacent != null) {
                        lines.add(adjacent);
                    }
                    return lines;
                },
                () -> {
                    Direction direction = logicalDirection(machine, logicalSide);
                    if (direction != null) {
                        // LDLib2 不拦截 @RPCMethod 方法调用：直接调用会在客户端本地执行
                        // （服务端状态不变，静默失败），必须经 rpcToServer 显式发包到服务端。
                        machine.rpcToServer("rpcCycleFaceMode", uiState.getSelectedTransferMode(), direction.get3DDataValue());
                    }
                },
                null,
                uiState::isControlOpen);
    }

    /** 相邻方块名称；world 或逻辑方向不可得时返回 null（tooltip 跳过该行）。 */
    @Nullable
    private static Component adjacentBlockName(CmMachineBlockEntity machine, int logicalSide) {
        Direction direction = logicalDirection(machine, logicalSide);
        if (direction == null || machine.getLevel() == null) {
            return null;
        }
        net.minecraft.world.level.block.state.BlockState state = machine.getLevel().getBlockState(machine.getBlockPos().relative(direction));
        return state.getBlock().getName();
    }

    /** 主动输入/输出切换按钮 tooltip：标题（gold）+ 当前开关状态。 */
    private static List<Component> activeSwitchTooltip(CmMachineBlockEntity machine, UIState uiState, boolean output) {
        int selected = uiState.getSelectedTransferMode();
        boolean enabled = output ? machine.isFaceActiveOutput(selected) : machine.isFaceActiveInput(selected);
        return List.of(
                ComponentHelper.translated(ComponentHelper.GOLD, output ? "kenergyengineering.info.out" : "kenergyengineering.info.in"),
                ComponentHelper.translated(enabled ? "kenergyengineering.info.active_on" : "kenergyengineering.info.active_off"));
    }

    public static RevealProgressBar energyGauge(CmMachineBlockEntity machine, int x, int y, int width, int height, int xOff, int yOff, boolean displayValue) {
        return verticalGauge(machine, x, y, width, height, xOff, yOff, KERMachineBlockUIFactory::energyPercent, energyGaugeTooltip(machine, displayValue), displayValue);
    }

    public static RevealProgressBar fuelGauge(CmMachineBlockEntity machine, int x, int y, int width, int height, int xOff, int yOff, boolean displayValue) {
        return verticalGauge(machine, x, y, width, height, xOff, yOff, KERMachineBlockUIFactory::fuelPercent, fuelTooltip(machine, displayValue), displayValue);
    }

    private static RevealProgressBar verticalGauge(CmMachineBlockEntity machine,
                                                   int x, int y, int width, int height,
                                                   int xOff, int yOff,
                                                   java.util.function.ToDoubleFunction<CmMachineBlockEntity> percent,
                                                   Supplier<List<Component>> tooltipSupplier,
                                                   boolean displayValue) {
        var filled = SpriteTexture.of(HANDLER).setSprite(xOff, yOff + height, width, height);
        var progress = absolute(new RevealProgressBar(filled), x, y, width, height);
        progress.barContainer(container -> container.style(style -> style.backgroundTexture(sprite(HANDLER, xOff, yOff, width, height)))
                .layout(layout -> layout.paddingAll(0)));
        progress.barBackground.style(style -> style.backgroundTexture(IGuiTexture.EMPTY));
        progress.label.setDisplay(false);
        progress.progressBarStyle(style -> style.fillDirection(FillDirection.DOWN_TO_UP).interpolate(false));
        progress.bindDataSource(SupplierDataSource.of(() -> (float) percent.applyAsDouble(machine)));
        progress.addEventListener(UIEvents.HOVER_TOOLTIPS, event -> event.hoverTooltips = HoverTooltips.create(tooltipSupplier.get().toArray()));
        return progress;
    }

    // ───── Modular 素材族 gauge（D1：机器 GUI 部件素材切换）─────

    /**
     * Modular 素材族能量条（14x46）：背景 ENERGY_GAUGE_BG、填充 ENERGY_GAUGE_FILL。
     */
    public static RevealProgressBar energyGaugeModular(CmMachineBlockEntity machine, int x, int y, boolean displayValue) {
        return verticalGaugeModular(machine, x, y, 14, 46,
                KERConstants.ENERGY_GAUGE_BG, KERConstants.ENERGY_GAUGE_FILL,
                KERMachineBlockUIFactory::energyPercent, energyGaugeTooltip(machine, displayValue), displayValue);
    }

    /**
     * Modular 素材族燃料条（13x13）：背景 FUEL_GAUGE_BG、填充 FUEL_GAUGE_FILL。
     */
    public static RevealProgressBar fuelGaugeModular(CmMachineBlockEntity machine, int x, int y, boolean displayValue) {
        return verticalGaugeModular(machine, x, y, 13, 13,
                KERConstants.FUEL_GAUGE_BG, KERConstants.FUEL_GAUGE_FILL,
                KERMachineBlockUIFactory::fuelPercent, fuelTooltip(machine, displayValue), displayValue);
    }

    /**
     * 光合引擎独立燃料表（13x13，DOWN_TO_UP 渐显）：
     * 与通用 fuelGaugeModular 同构但引用独立图集，配色/视觉独立于通用燃料表。
     */
    public static RevealProgressBar fuelGaugeModular13(CmMachineBlockEntity machine, int x, int y, boolean displayValue) {
        return verticalGaugeModular(machine, x, y, 13, 13,
                KERConstants.FUEL_GAUGE_SOLAR_BG, KERConstants.FUEL_GAUGE_SOLAR_FILL,
                KERMachineBlockUIFactory::fuelPercent, fuelTooltip(machine, displayValue), displayValue);
    }

    /**
     * Modular 素材族进度箭头（22x16）：按机器类型映射 PROGRESS_ARROW_&lt;机器&gt;_BG/FILL。
     */
    public static RevealProgressBar progressGaugeModular(CmMachineBlockEntity machine, int x, int y, boolean showPercent) {
        return progressGaugeModular(machine, x, y, -1, showPercent);
    }

    /**
     * 进度箭头绑定指定流水线：多流水线机器（熔炼机）用这个重载把每条箭头
     * 只接到对应 lane 的进度上，彼此不串数据。{@code lane = -1} 表示本机单进度。
     */
    public static RevealProgressBar progressGaugeModular(CmMachineBlockEntity machine, int x, int y, int lane, boolean showPercent) {
        int type = machine.machineType();
        return horizontalProgressModular(machine, x, y, 22, 16,
                progressArrowBg(type), progressArrowFill(type), lane, showPercent);
    }

    /**
     * Modular 素材族宽进度条（80x5，L2R）：背景 PROGRESS_BAR_WIDE_BG、填充 PROGRESS_BAR_WIDE_FILL。
     * <p>
     * GUI 翻新 002：5 台未翻新机器（condenser/beacon/mob_ripper/quarry/farm）进度统一使用
     * 宽进度条，与旧 handler(97,0)/(97,5) 逐像素一致。
     */
    public static RevealProgressBar progressGaugeWide(CmMachineBlockEntity machine, int x, int y, boolean showPercent) {
        return horizontalProgressModular(machine, x, y, 80, 5,
                KERConstants.PROGRESS_BAR_WIDE_BG, KERConstants.PROGRESS_BAR_WIDE_FILL, -1, showPercent);
    }

    /**
     * 冷却器专用冷却剂消耗进度栏（80x5，PROGRESS_BAR_WIDE_COOLANT 素材）。
     * 绑定 {@link CoolerBlockEntity#getCoolantPercent()}：剩余作用次数 / 总次数。
     */
    public static RevealProgressBar coolantProgressBar(CoolerBlockEntity cooler, int x, int y) {
        var filled = SpriteTexture.of(KERConstants.PROGRESS_BAR_WIDE_COOLANT).setSprite(0, 0, 80, 5);
        var progress = absolute(new RevealProgressBar(filled), x, y, 80, 5);
        progress.barContainer(container -> container.style(style -> style.backgroundTexture(SpriteTexture.of(KERConstants.PROGRESS_BAR_WIDE_BG).setSprite(0, 0, 80, 5)))
                .layout(layout -> layout.paddingAll(0)));
        progress.barBackground.style(style -> style.backgroundTexture(IGuiTexture.EMPTY));
        progress.label.setDisplay(false);
        progress.progressBarStyle(style -> style.fillDirection(FillDirection.LEFT_TO_RIGHT).interpolate(false));
        progress.bindDataSource(SupplierDataSource.of(() -> (float) cooler.getCoolantPercent()));
        progress.addEventListener(UIEvents.HOVER_TOOLTIPS, event -> event.hoverTooltips = HoverTooltips.create(
                ComponentHelper.translated("kenergyengineering.info.coolant_progress")));
        MachineProgressShortcut.bind(progress, cooler);
        return progress;
    }

    /**
     * LDLib2 通用小图标按钮：12×12、无文字，信息只挂在 tooltip。
     * 底盘按 {@link #TOGGLE_BG_BORDER} 九宫格伸缩，图标以 {@link GuiTextureGroup} 叠在上面并按
     * {@link #TOGGLE_ICON_SCALE} 内缩（图形保持等比），因此不需要自制按钮素材。
     * 三态只用色调表达，图标颜色按开关态与 hover 每帧重算（{@link IGuiTexture#dynamic(Supplier)}）。
     */
    public static Button smallIconToggleButton(Runnable onClick,
                                               Supplier<List<Component>> tooltipSupplier,
                                               Identifier onIcon,
                                               Identifier offIcon,
                                               int iconSize,
                                               BooleanSupplier active,
                                               int x, int y) {
        Button button = new Button();
        button.noText();
        Supplier<IGuiTexture> texture = () -> {
            boolean on = active.getAsBoolean();
            Button.State state = button.getState();
            boolean hover = state != Button.State.DEFAULT;
            int bgTint = state == Button.State.PRESSED ? TOGGLE_BG_PRESSED : (hover ? TOGGLE_BG_HOVER : TOGGLE_BG_COLOR);
            int iconColor = on ? (hover ? TOGGLE_ON_HOVER : TOGGLE_ON_COLOR) : (hover ? TOGGLE_OFF_HOVER : TOGGLE_OFF_COLOR);
            return GuiTextureGroup.of(
                    SpriteTexture.of(TOGGLE_BG).setSprite(0, 0, 32, 32).setBorder(TOGGLE_BG_BORDER).setColor(bgTint),
                    SpriteTexture.of(on ? onIcon : offIcon).setSprite(0, 0, iconSize, iconSize).setColor(iconColor).scale(TOGGLE_ICON_SCALE));
        };
        IGuiTexture dynamic = IGuiTexture.dynamic(texture);
        button.buttonStyle(style -> {
            style.baseTexture(dynamic);
            style.hoverTexture(dynamic);
            style.pressedTexture(dynamic);
        });
        button.setOnClick(event -> onClick.run());
        button.addEventListener(UIEvents.HOVER_TOOLTIPS, event -> event.hoverTooltips = HoverTooltips.create(tooltipSupplier.get().toArray()));
        button.layout(layout -> {
            layout.positionType(TaffyPosition.ABSOLUTE);
            layout.left(x);
            layout.top(y);
            layout.width(TOGGLE_SIZE);
            layout.height(TOGGLE_SIZE);
        });
        return button;
    }

    /**
     * 范围显示切换按钮（默认右缘：x=157、y=69，右/下均留 7px 边距）：点击经 rpcToServer 发包。
     * BE 必须提供 rpcToggleRangeVisible；不支持时服务端会忽略请求。
     */
    public static Button rangeDisplayToggleButton(CmMachineBlockEntity machine) {
        return rangeDisplayToggleButton(machine, TOGGLE_RIGHT_X, TOGGLE_Y);
    }

    public static Button rangeDisplayToggleButton(CmMachineBlockEntity machine, int x, int y) {
        return smallIconToggleButton(
                () -> machine.rpcToServer("rpcToggleRangeVisible"),
                () -> List.of(
                        ComponentHelper.translated(ComponentHelper.GOLD, "kenergyengineering.info.range_display"),
                        machine.rangeVisible ? ComponentHelper.translated("kenergyengineering.info.range_display_on_tip") : ComponentHelper.translated("kenergyengineering.info.range_display_off_tip"),
                        ComponentHelper.translated("kenergyengineering.info.range_display_click")),
                LDLIB_EYE, LDLIB_EYE_OFF, 32,
                () -> machine.rangeVisible, x, y);
    }

    /** 应用工具/武器附魔切换按钮：点击经 rpcToServer 发包，服务端切换 useEnchantments。 */
    public static Button useEnchantmentsToggleButton(CmMachineBlockEntity machine, int x, int y) {
        return smallIconToggleButton(
                () -> machine.rpcToServer("rpcToggleUseEnchantments"),
                () -> List.of(
                        ComponentHelper.translated(ComponentHelper.GOLD, "kenergyengineering.info.use_enchantments"),
                        machine.useEnchantments ? ComponentHelper.translated("kenergyengineering.info.use_enchantments_on_tip") : ComponentHelper.translated("kenergyengineering.info.use_enchantments_off_tip"),
                        ComponentHelper.translated("kenergyengineering.info.use_enchantments_click")),
                LDLIB_EDIT_ON, LDLIB_EDIT_OFF, 32,
                () -> machine.useEnchantments, x, y);
    }

    /** 采矿场扫描模式小按钮：fast 用实心播放键，标准用空心播放键。 */
    public static Button scanModeToggleButton(BooleanSupplier fast, Runnable onClick, int x, int y) {
        return smallIconToggleButton(
                onClick,
                () -> List.of(
                        ComponentHelper.translated(ComponentHelper.GOLD, "kenergyengineering.info.quarry.scan_mode"),
                        fast.getAsBoolean() ? ComponentHelper.translated("kenergyengineering.info.quarry.scan_fast_tip") : ComponentHelper.translated("kenergyengineering.info.quarry.scan_normal_tip"),
                        ComponentHelper.translated("kenergyengineering.info.quarry.scan_click")),
                LDLIB_PLAY_FILL, LDLIB_PLAY_EMPTY, 64,
                fast, x, y);
    }

    /** 熔炼机物品输入均分小按钮：开启向外展开到三条 lane，关闭收拢为按槽序优先。 */
    public static Button balanceInputToggleButton(BooleanSupplier active, Runnable onClick, int x, int y) {
        return smallIconToggleButton(
                onClick,
                () -> List.of(
                        ComponentHelper.translated(ComponentHelper.GOLD, "kenergyengineering.info.balance_input"),
                        active.getAsBoolean() ? ComponentHelper.translated("kenergyengineering.info.balance_input_on_tip")
                                : ComponentHelper.translated("kenergyengineering.info.balance_input_off_tip"),
                        ComponentHelper.translated("kenergyengineering.info.balance_input_click")),
                LDLIB_EXPAND_VERTICAL, LDLIB_COLLAPSE_VERTICAL, 32,
                active, x, y);
    }

    /**
     * 创建一个 18x18 能量充放电槽（modular 素材族）。
     * <p>
     * GUI 翻新 002（D2）：Cell/CreativeCell 双槽语义——{@code chargeIn=true} 使用
     * ITEM_SLOT_SMALL_CHARGE（绿流入=充电），否则使用 ITEM_SLOT_SMALL_DISCHARGE（红流出=放电）。
     *
     * @param machine  所属机器
     * @param index    槽索引（绑定 machine.itemHandler）
     * @param x        槽左缘 x
     * @param y        槽顶 y
     * @param chargeIn true=充电槽（charge），false=放电槽（discharge）
     */
    public static ItemSlot machineSlotPower(CmMachineBlockEntity machine, int index, int x, int y, boolean chargeIn) {
        var texture = chargeIn ? KERConstants.ITEM_SLOT_SMALL_CHARGE : KERConstants.ITEM_SLOT_SMALL_DISCHARGE;
        return machineSlot(machine, index, x, y, 18, fullTexture(texture, 18, 18));
    }

    /**
     * 创建一个通用 18x18 modular 小槽背景槽（ITEM_SLOT_SMALL）。
     * <p>
     * GUI 翻新 002（P4）：Pipe filterSlot 复用——槽对象来自 {@link net.minecraft.world.Container}
     * 包装的 filterContainer（非 itemHandler），因此不走 machineSlot 系列。
     *
     * @param slot 任意 Slot（可为非 itemHandler 来源，如 Pipe 过滤容器）
     * @param x    槽左缘 x
     * @param y    槽顶 y
     */
    public static ItemSlot itemSlotModular(Slot slot, int x, int y) {
        return itemSlot(slot, x, y, false, 18, fullTexture(KERConstants.ITEM_SLOT_SMALL, 18, 18));
    }

    private static RevealProgressBar verticalGaugeModular(CmMachineBlockEntity machine,
                                                          int x, int y, int width, int height,
                                                          Identifier bgTexture, Identifier fillTexture,
                                                          java.util.function.ToDoubleFunction<CmMachineBlockEntity> percent,
                                                          Supplier<List<Component>> tooltipSupplier,
                                                          boolean displayValue) {
        var filled = SpriteTexture.of(fillTexture).setSprite(0, 0, width, height);
        var progress = absolute(new RevealProgressBar(filled), x, y, width, height);
        progress.barContainer(container -> container.style(style -> style.backgroundTexture(SpriteTexture.of(bgTexture).setSprite(0, 0, width, height)))
                .layout(layout -> layout.paddingAll(0)));
        progress.barBackground.style(style -> style.backgroundTexture(IGuiTexture.EMPTY));
        progress.label.setDisplay(false);
        progress.progressBarStyle(style -> style.fillDirection(FillDirection.DOWN_TO_UP).interpolate(false));
        progress.bindDataSource(SupplierDataSource.of(() -> (float) percent.applyAsDouble(machine)));
        progress.addEventListener(UIEvents.HOVER_TOOLTIPS, event -> event.hoverTooltips = HoverTooltips.create(tooltipSupplier.get().toArray()));
        return progress;
    }

    private static RevealProgressBar horizontalProgressModular(CmMachineBlockEntity machine,
                                                               int x, int y, int width, int height,
                                                               Identifier bgTexture, Identifier fillTexture,
                                                               int lane,
                                                               boolean showPercent) {
        var filled = SpriteTexture.of(fillTexture).setSprite(0, 0, width, height);
        var progress = absolute(new RevealProgressBar(filled), x, y, width, height);
        progress.barContainer(container -> container.style(style -> style.backgroundTexture(SpriteTexture.of(bgTexture).setSprite(0, 0, width, height)))
                .layout(layout -> layout.paddingAll(0)));
        progress.barBackground.style(style -> style.backgroundTexture(IGuiTexture.EMPTY));
        progress.label.setDisplay(false);
        progress.progressBarStyle(style -> style.fillDirection(FillDirection.LEFT_TO_RIGHT).interpolate(true).interpolateStep(0.1f));
        progress.bindDataSource(SupplierDataSource.of(() -> (float) machine.progressFraction(lane)));
        if (showPercent) {
            // 读数用配方刻度而不是百分比：已推进刻度 / 配方耗时刻度，与进度条填充同源。
            progress.addEventListener(UIEvents.HOVER_TOOLTIPS, event -> event.hoverTooltips = HoverTooltips.create(
                    Component.translatable("kenergyengineering.info.progress_ticks",
                            machine.progressDoneTicks(lane), machine.progressTotalTicks(lane))));
        }
        MachineProgressShortcut.bind(progress, machine);
        return progress;
    }

    /**
     * Modular 素材族 mini 装饰组件（整件 8x54 素材），用于「上下组合输入槽」机器
     * （compressor / encflu），静态标示上下输入槽的流向关系。
     * <p>
     * 纯装饰：整件 blit，不绑定 progressPercent 动画；加工进度由各机器另行添加的
     * 进度箭头（progressGaugeModular）承担，二者水平错开不重叠。
     * <p>
     * 几何（素材画布 8x54 与槽位垂直跨度精确对齐）：
     * <ul>
     * <li>水平：紧贴输入槽右缘，anchorX = inputX + slotSize（无间距）</li>
     * <li>垂直：画布顶 = 上方输入槽 y（inputTopY），画布高 54 恰好覆盖到
     * 下方输入槽底（inputBottomY + slotSize）；素材内非透明 8x41 区域
     * （箭头/方块一体）按素材原样呈现</li>
     * </ul>
     * 两版素材互为垂直镜像、方向内嵌于素材：compressor 顶尖朝上（目标在上），
     * encflu 尖朝下（目标在下）。{@code targetOnTop} 为调用方意图声明，与素材
     * 内嵌方向保持一致；垂直位置由画布与槽位对齐决定，不参与几何计算。
     *
     * @param inputX      输入槽左缘 x（上下两槽同 x）
     * @param inputTopY   上方输入槽 y
     * @param slotSize    输入槽尺寸（18）
     * @param texture     mini 素材常量（PROGRESS_ARROW_MINI_COMPRESSOR_BG / PROGRESS_ARROW_MINI_ENCFLU_BG）
     * @param targetOnTop 目标点箭头是否位于上方槽位（compressor=true，encflu=false）
     */
    public static UIElement verticalProgressMini(int inputX, int inputTopY, int slotSize,
                                                 Identifier texture, boolean targetOnTop) {
        // 整件 8x54：紧贴输入槽右缘（无间距），垂直对齐上方输入槽顶（画布底恰好覆盖下方槽底）
        return textureElement(inputX + slotSize, inputTopY, 8, 54,
                fullTexture(texture, 8, 54), null, null, null, null);
    }

    /**
     * 机器类型 → modular 进度箭头背景常量映射（集中一处）。
     */
    private static Identifier progressArrowBg(int machineType) {
        return switch (machineType) {
            case MachineType.FURNACE -> KERConstants.PROGRESS_ARROW_SMELTER_BG;
            case MachineType.PULVERIZER -> KERConstants.PROGRESS_ARROW_PULVERIZER_BG;
            case MachineType.COMPRESSOR -> KERConstants.PROGRESS_ARROW_COMPRESSOR_BG;
            case MachineType.REFINER -> KERConstants.PROGRESS_ARROW_REFINER_BG;
            case MachineType.INDUCTION_FURNACE -> KERConstants.PROGRESS_ARROW_INDUCTION_FURNACE_BG;
            case MachineType.PSIONICANT -> KERConstants.PROGRESS_ARROW_PSIONICANT_BG;
            case MachineType.ENCHANTMENT_FLUSHER -> KERConstants.PROGRESS_ARROW_SMELTER_BG;
            // 仅 7 台 Modular 机器有 progressArrow 素材；其他机器走旧版 progressGauge（HANDLER 素材）。
            // 误用 progressGaugeModular 时 fail-fast（设计如此，勿改为静默返回空纹理）。
            default -> throw new IllegalStateException("No modular progress arrow background for machine type " + machineType);
        };
    }

    /**
     * 机器类型 → modular 进度箭头填充常量映射（集中一处）。
     */
    private static Identifier progressArrowFill(int machineType) {
        return switch (machineType) {
            case MachineType.FURNACE -> KERConstants.PROGRESS_ARROW_SMELTER_FILL;
            case MachineType.PULVERIZER -> KERConstants.PROGRESS_ARROW_PULVERIZER_FILL;
            case MachineType.COMPRESSOR -> KERConstants.PROGRESS_ARROW_COMPRESSOR_FILL;
            case MachineType.REFINER -> KERConstants.PROGRESS_ARROW_REFINER_FILL;
            case MachineType.INDUCTION_FURNACE -> KERConstants.PROGRESS_ARROW_INDUCTION_FURNACE_FILL;
            case MachineType.PSIONICANT -> KERConstants.PROGRESS_ARROW_PSIONICANT_FILL;
            case MachineType.ENCHANTMENT_FLUSHER -> KERConstants.PROGRESS_ARROW_SMELTER_FILL;
            // 仅 7 台 Modular 机器有 progressArrow 素材；其他机器走旧版 progressGauge（HANDLER 素材）。
            // 误用 progressGaugeModular 时 fail-fast（设计如此，勿改为静默返回空纹理）。
            default -> throw new IllegalStateException("No modular progress arrow fill for machine type " + machineType);
        };
    }

    public static RevealProgressBar progressGauge(CmMachineBlockEntity machine, int x, int y, int width, int height, int xOff, int yOff, boolean showPercent) {
        var filled = SpriteTexture.of(HANDLER).setSprite(xOff, yOff + height, width, height);
        var progress = absolute(new RevealProgressBar(filled), x, y, width, height);
        progress.barContainer(container -> container.style(style -> style.backgroundTexture(sprite(HANDLER, xOff, yOff, width, height)))
                .layout(layout -> layout.paddingAll(0)));
        progress.barBackground.style(style -> style.backgroundTexture(IGuiTexture.EMPTY));
        progress.label.setDisplay(false);
        progress.progressBarStyle(style -> style.fillDirection(FillDirection.LEFT_TO_RIGHT).interpolate(false));
        progress.bindDataSource(SupplierDataSource.of(() -> (float) progressPercent(machine)));
        if (showPercent) {
            progress.addEventListener(UIEvents.HOVER_TOOLTIPS, event -> event.hoverTooltips = HoverTooltips.create(ComponentHelper.make((int) (progressPercent(machine) * 100) + "%")));
        }
        MachineProgressShortcut.bind(progress, machine);
        return progress;
    }

    /**
     * Creates a fluid gauge with no background.
     * <p>
     * Non-modular machines (e.g. Condenser) keep the legacy behavior: their
     * background PNG already draws the fluid tank frame, so adding the modular
     * FLUID_SLOT texture would cause a double border.
     */
    public static FluidSlot fluidGauge(CmMachineBlockEntity machine, int x, int y, int width, int height, int tankIndex) {
        return fluidGaugeBase(machine, x, y, width, height, tankIndex, IGuiTexture.EMPTY);
    }

    /**
     * Creates a fluid gauge with the modular fluid-slot background
     * ({@link KERConstants#FLUID_SLOT}, 18x50).
     * <p>
     * Modular-only: the 6 modular machines render on the blank
     * {@link KERConstants#MACHINE_GUI} background, so the tank frame must come
     * from the modular texture family.
     */
    public static FluidSlot fluidGaugeModular(CmMachineBlockEntity machine, int x, int y, int width, int height, int tankIndex) {
        return fluidGaugeBase(machine, x, y, width, height, tankIndex,
                SpriteTexture.of(KERConstants.FLUID_SLOT).setSprite(0, 0, 18, 50));
    }

    /**
     * Creates a fixed XP fluid output slot for the Furnace smelter.
     * <p>
     * Always visible — not gated by Knowledge. The tank and its capability
     * are permanent; Knowledge only controls whether XP fluid is produced
     * during recipe processing.
     * <p>
     * Uses the standard {@link FluidSlot#bind(ResourceHandler, int)} pattern
     * from LDLib2, with no per-tick manual refresh or custom sync protocol.
     *
     * @param machine the furnace block entity
     * @param x       horizontal position
     * @param y       vertical position
     * @param width   slot width (typically 18)
     * @param height  slot height (typically 50)
     * @return a configured FluidSlot bound to tank index 0
     */
    public static FluidSlot createXpFluidSlot(CmMachineBlockEntity machine, int x, int y, int width, int height) {
        // XP 槽为标准 18x50 流体槽（refiner 样式）→ 使用 modular FLUID_SLOT 背景，tank 0 绑定保持
        return fluidGaugeModular(machine, x, y, width, height, 0);
    }

    public static FluidSlot fluidGaugeWithBackground(CmMachineBlockEntity machine, int x, int y, int width, int height, int tankIndex) {
        var background = SpriteTexture.of(HANDLER).setSprite(0, 92, width, height);
        background.transform(-2.0f, -2.0f);
        return fluidGaugeBase(machine, x, y, width, height, tankIndex, background);
    }

    private static FluidSlot fluidGaugeBase(CmMachineBlockEntity machine, int x, int y, int width, int height, int tankIndex, IGuiTexture background) {
        var slot = absolute(new KERFluidSlot(), x, y, width, height);
        slot.style(style -> style.backgroundTexture(background));
        slot.slotStyle(style -> style
                .slotOverlay(IGuiTexture.EMPTY)
                .showSlotOverlayOnlyEmpty(false)
                .fillDirection(FillDirection.DOWN_TO_UP)
                .showFluidTooltips(true));
        slot.amountLabel.setDisplay(false);
        var handler = machine.getFluidResourceHandler(null);
        if (handler == null) {
            throw new IllegalStateException("fluidGauge on machine with no tanks: " + machine);
        }
        slot.bind(handler, tankIndex);
        return slot;
    }

    private static UIElement textureElement(int x, int y, int width, int height,
                                            IGuiTexture texture,
                                            @Nullable Supplier<List<Component>> tooltipSupplier,
                                            @Nullable Runnable localClick,
                                            @Nullable Runnable serverClick,
                                            @Nullable BooleanSupplier visibleSupplier) {
        var element = absolute(new UIElement(), x, y, width, height)
                .style(style -> style.backgroundTexture(texture));
        if (tooltipSupplier != null) {
            element.addEventListener(UIEvents.HOVER_TOOLTIPS, event -> event.hoverTooltips = HoverTooltips.create(tooltipSupplier.get().toArray()));
        }
        if (localClick != null) {
            element.addEventListener(UIEvents.MOUSE_DOWN, event -> {
                if (event.button == 0) {
                    localClick.run();
                }
            });
        }
        if (serverClick != null) {
            element.addServerEventListener(UIEvents.MOUSE_DOWN, event -> {
                if (event.button == 0) {
                    serverClick.run();
                }
            });
        }
        if (visibleSupplier != null) {
            syncDisplay(element, visibleSupplier);
        }
        return element;
    }

    private static UIElement dynamicTextureElement(int x, int y, int width, int height,
                                                   Supplier<IGuiTexture> textureSupplier,
                                                   @Nullable Supplier<List<Component>> tooltipSupplier,
                                                   @Nullable Runnable localClick,
                                                   @Nullable Runnable serverClick,
                                                   @Nullable BooleanSupplier visibleSupplier) {
        var element = textureElement(x, y, width, height, IGuiTexture.EMPTY, tooltipSupplier, localClick, serverClick, visibleSupplier);
        syncTexture(element, textureSupplier);
        return element;
    }

    private static void syncTexture(UIElement element, Supplier<IGuiTexture> textureSupplier) {
        Runnable update = () -> element.style(style -> style.backgroundTexture(textureSupplier.get()));
        update.run();
        element.addEventListener(UIEvents.TICK, event -> update.run());
    }

    /**
     * Registers a tick-driven display visibility supplier for the given element.
     * <p>
     * Initially sets visibility via {@code visibleSupplier.getAsBoolean()},
     * then re-evaluates on every {@link UIEvents#TICK} event.
     *
     * @param element         the UI element whose display is controlled
     * @param visibleSupplier supplies true/false each tick for visibility
     */
    private static void syncDisplay(UIElement element, BooleanSupplier visibleSupplier) {
        Runnable update = () -> element.setDisplay(visibleSupplier.getAsBoolean());
        update.run();
        element.addEventListener(UIEvents.TICK, event -> update.run());
    }

    /**
     * Creates a transfer mode button element and its refresh runnable.
     * The texture switches between unselected/selected × normal/hover
     * based on {@link UIState#getSelectedTransferMode()} and the element's hover state.
     * <p>
     * Callers should compose the individual refresh runnables into a
     * combined {@code refreshAll} and pass it to {@link #rebindClickToRefreshAll}.
     */
    private static TransferModeBinding createTransferModeBinding(int x, int y, int textureU, int modeIndex, UIState uiState) {
        var element = absolute(new UIElement(), x, y, TransferModeButtonState.SIZE, TransferModeButtonState.SIZE);
        Runnable refresh = () -> {
            boolean selected = uiState.getSelectedTransferMode() == modeIndex;
            int stateIndex = TransferModeButtonState.stateIndex(selected, element.isHover());
            int v = TransferModeButtonState.textureV(stateIndex);
            element.style(style -> style.backgroundTexture(
                    sprite(HANDLER, textureU, v, TransferModeButtonState.SIZE, TransferModeButtonState.SIZE)));
        };
        refresh.run();
        element.addEventListener(UIEvents.TICK, event -> refresh.run());
        element.addEventListener(UIEvents.HOVER_TOOLTIPS, event -> {
            event.hoverTooltips = HoverTooltips.create(transferModeTooltip(modeIndex).toArray());
        });
        return new TransferModeBinding(element, refresh);
    }

    /**
     * Replaces the mouse-down handler on a transfer mode button so that
     * clicking sets the new mode and immediately refreshes all three buttons
     * within the same event cycle.
     */
    private static void rebindClickToRefreshAll(UIElement element, int modeIndex, UIState uiState, Runnable refreshAll) {
        // Remove existing MOUSE_DOWN listeners by clearing and re-adding with priority
        element.addEventListener(UIEvents.MOUSE_DOWN, event -> {
            if (event.button == 0) {
                uiState.setSelectedTransferMode(modeIndex);
                refreshAll.run();
            }
        });
    }

    /**
     * Bundles a transfer mode button element with its texture refresh runnable.
     */
    private record TransferModeBinding(UIElement element, Runnable refresh) {}

    private static List<Component> transferModeTooltip(int modeIndex) {
        return switch (modeIndex) {
            case FaceOption.TYPE_ENERGY -> List.of(ComponentHelper.translated(ComponentHelper.GOLD, "kenergyengineering.info.bar_mode", "kenergyengineering.info.energy"));
            case FaceOption.TYPE_ITEM -> List.of(ComponentHelper.translated(ComponentHelper.GOLD, "kenergyengineering.info.bar_mode", "kenergyengineering.info.item"));
            case FaceOption.TYPE_FLUID -> List.of(ComponentHelper.translated(ComponentHelper.GOLD, "kenergyengineering.info.bar_mode", "kenergyengineering.info.fluid"));
            default -> List.of();
        };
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

    private static IGuiTexture sprite(Identifier resourceLocation, int x, int y, int width, int height) {
        return SpriteTexture.of(resourceLocation).setSprite(x, y, width, height);
    }

    private static IGuiTexture fullTexture(Identifier resourceLocation, int width, int height) {
        return SpriteTexture.of(resourceLocation).setSprite(0, 0, width, height);
    }

    public static Identifier backgroundFor(int machineType) {
        return switch (machineType) {
            // D1/P3：七台 Modular 机器统一使用空面板 machine_gui.png（部件素材由 modular 素材族绘制）
            case MachineType.FURNACE, MachineType.PULVERIZER, MachineType.COMPRESSOR, MachineType.REFINER, MachineType.INDUCTION_FURNACE, MachineType.PSIONICANT, MachineType.ENCHANTMENT_FLUSHER -> KERConstants.MACHINE_GUI;
            // GUI 翻新 002（D6）：11 台未翻新机器背景统一切换 MACHINE_GUI（专属背景 PNG 保留回退）
            case MachineType.MATTER_CONDENSER, MachineType.BEACON, MachineType.MOB_RIPPER, MachineType.QUARRY, MachineType.FARM, MachineType.CELL, MachineType.CREATIVE_CELL, MachineType.ENGINE_SOLAR, MachineType.ENGINE_EXTRACTION, MachineType.ENGINE_METAL, MachineType.ENGINE_BIOMASS, MachineType.BLOCK_BREAKER, MachineType.BLOCK_FORMER, MachineType.COOLER -> KERConstants.MACHINE_GUI;
            default -> HANDLER;
        };
    }

    private static double fuelPercent(CmMachineBlockEntity machine) {
        return machine.maxFuel == 0 ? 0 : (double) machine.fuel / machine.maxFuel;
    }

    private static double progressPercent(CmMachineBlockEntity machine) {
        return machine.maxProgress == 0 ? 0 : (double) machine.progress / machine.maxProgress;
    }

    private static double energyPercent(CmMachineBlockEntity machine) {
        return machine.maxEnergyStored == 0 ? 0 : (double) machine.energyStored / machine.maxEnergyStored;
    }

    private static int redstoneY(CmMachineBlockEntity machine) {
        return switch (machine.redstoneMode) {
            case RedstoneMode.HIGH -> 211;
            case RedstoneMode.LOW -> 184;
            default -> 157;
        };
    }

    private static void cycleRedstone(CmMachineBlockEntity machine) {
        int mode = machine.redstoneMode + 1;
        if (mode >= RedstoneMode.size()) {
            mode = RedstoneMode.OFF;
        }
        // 同 rpcCycleFaceMode：必须经 rpcToServer 显式发包到服务端。
        machine.rpcToServer("rpcSetRedstoneMode", mode);
    }

    private static int faceMode(CmMachineBlockEntity machine, int selectedMode, int logicalSide) {
        int[] list = selectedMode == 0 ? machine.energyFaceData : selectedMode == 1 ? machine.itemFaceData : machine.fluidFaceData;
        if (list.length < 6) {
            return FaceOption.OFF;
        }
        Direction direction = logicalDirection(machine, logicalSide);
        return direction == null ? FaceOption.OFF : list[direction.get3DDataValue()];
    }

    @Nullable
    private static Direction logicalDirection(CmMachineBlockEntity machine, int logicalSide) {
        Direction facing = Direction.from3DDataValue(machine.facingVal);
        return switch (logicalSide) {
            case 0 -> facing;
            case 1 -> facing.getOpposite();
            case 2 -> facing.getClockWise();
            case 3 -> facing.getCounterClockWise();
            case 4 -> Direction.UP;
            case 5 -> Direction.DOWN;
            default -> null;
        };
    }

    private static Supplier<List<Component>> fuelTooltip(CmMachineBlockEntity machine, boolean displayValue) {
        return () -> List.of(Component.translatable("kenergyengineering.info.fuel_ticks", machine.fuelDoneTicks(), machine.fuelTotalTicks()));
    }

    private static Supplier<List<Component>> energyGaugeTooltip(CmMachineBlockEntity machine, boolean displayValue) {
        return () -> displayValue ? List.of(DisplayHelper.join(machine.energyStored, machine.maxEnergyStored)) : List.of(ComponentHelper.make((int) (energyPercent(machine) * 100) + "%"));
    }

    private static List<Component> ideaTooltips(BlockUIMenuType.BlockUIHolder holder) {
        var list = new ArrayList<Component>();
        list.add(ComponentHelper.translated(ComponentHelper.GOLD, "kenergyengineering.info.bar_ideas"));
        String path = BuiltInRegistries.BLOCK.getKey(holder.blockState.getBlock()).getPath();
        String keyBase = ComponentHelper.exceptMachineOrGiveCell(path);
        for (int i = 0; !keyBase.isEmpty(); i++) {
            String key = "kenergyengineering.info." + keyBase + "." + i;
            Component tooltip = ComponentHelper.translated(key);
            if (tooltip.getString().equals(key)) {
                break;
            }
            list.add(tooltip);
        }
        return list;
    }

    private static List<Component> energyInfoTooltips(CmMachineBlockEntity machine) {
        var list = new ArrayList<Component>();
        list.add(ComponentHelper.translated(ComponentHelper.GOLD, "kenergyengineering.info.bar_energy"));
        list.add(ComponentHelper.translated("kenergyengineering.info.bar_energy_use"));
        list.add(ComponentHelper.translated(ComponentHelper.RED, machine.energyUse + " FE/t"));
        list.add(ComponentHelper.translated("kenergyengineering.info.bar_energy_use_max"));
        list.add(ComponentHelper.translated(ComponentHelper.RED, machine.energyUseMax + " FE/t"));
        // 1.21.1 面权限语义下外部传输不限速，旧的 FE/t、IS/t、mB/t 速率上限提示已移除
        return list;
    }

    private static List<Component> redstoneTooltips(CmMachineBlockEntity machine) {
        String mode = switch (machine.redstoneMode) {
            case RedstoneMode.HIGH -> "kenergyengineering.info.high";
            case RedstoneMode.LOW -> "kenergyengineering.info.low";
            default -> "kenergyengineering.info.off";
        };
        return List.of(ComponentHelper.translated(ComponentHelper.GOLD, "kenergyengineering.info.bar_redstone", mode));
    }

    private static List<Component> controlTooltip() {
        return List.of(ComponentHelper.translated(ComponentHelper.GOLD, "kenergyengineering.info.bar_control"));
    }

    /**
     * Returns the localized component for an empty upgrade slot tooltip.
     * Used by {@link #upgradeSlot(CmMachineBlockEntity, int, int, int)}
     * when the slot contains no item.
     */
    private static Component emptyUpgradeSlotTooltip() {
        return ComponentHelper.translated("kenergyengineering.upgrade_slot");
    }

public static final class UIState {

        private static final Map<String, Snapshot> CACHE = new ConcurrentHashMap<>();

        private final String key;
        private int selectedTransferMode = FaceOption.TYPE_ITEM;
        private boolean controlOpen;
        private boolean upgradeOpen;
        private boolean adjustOpen;
        /** 视图态（不入快照）：展开面板动画是否已到全开；仅供 faceModeElement 等内部 syncDisplay 联动查询。 */
        private boolean panelFullyOpen;
        /** 视图态（不入快照）：升级槽面板动画是否已全开。 */
        private boolean upgradePanelFullyOpen;

        public UIState(BlockUIMenuType.BlockUIHolder holder) {
            this(holder.player.getUUID() + "@" + holder.pos.asLong());
        }

        /** 非方块界面（便携式能量单元等）用自造 key 复用同一套面板开合记忆。 */
        public UIState(String key) {
            this.key = key;
            Snapshot snapshot = CACHE.computeIfAbsent(key, ignored -> new Snapshot());
            this.selectedTransferMode = snapshot.selectedTransferMode;
            this.controlOpen = snapshot.controlOpen;
            this.upgradeOpen = snapshot.upgradeOpen;
            this.adjustOpen = snapshot.adjustOpen;
            this.panelFullyOpen = false;
            this.upgradePanelFullyOpen = false;
        }

        public int getSelectedTransferMode() {
            return selectedTransferMode;
        }

        public void setSelectedTransferMode(int selectedTransferMode) {
            this.selectedTransferMode = selectedTransferMode;
            snapshot().selectedTransferMode = selectedTransferMode;
        }

        /** 当前方块没有所选资源页时回落到可用页（优先物品页，其次能量、流体）。 */
        public void normalizeTransferMode(CmMachineBlockEntity machine) {
            if (machine.hasFaceResource(selectedTransferMode)) {
                return;
            }
            int fallback = FaceOption.TYPE_ITEM;
            if (!machine.hasFaceResource(fallback)) {
                fallback = machine.hasFaceResource(FaceOption.TYPE_ENERGY) ? FaceOption.TYPE_ENERGY
                        : machine.hasFaceResource(FaceOption.TYPE_FLUID) ? FaceOption.TYPE_FLUID
                        : FaceOption.TYPE_ITEM;
            }
            setSelectedTransferMode(fallback);
        }

        public boolean isControlOpen() {
            return controlOpen;
        }

        public void setControlOpen(boolean controlOpen) {
            // 三选一互斥：展开配置面板时收起升级与范围调节面板（快照同步写回，跨次打开不串态）
            if (controlOpen) {
                this.upgradeOpen = false;
                this.adjustOpen = false;
                snapshot().upgradeOpen = false;
                snapshot().adjustOpen = false;
            }
            this.controlOpen = controlOpen;
            snapshot().controlOpen = controlOpen;
            if (!controlOpen) {
                panelFullyOpen = false;
            }
        }

        public boolean isUpgradeOpen() {
            return upgradeOpen;
        }

        public void setUpgradeOpen(boolean upgradeOpen) {
            if (upgradeOpen) {
                this.controlOpen = false;
                this.adjustOpen = false;
                snapshot().controlOpen = false;
                snapshot().adjustOpen = false;
            }
            this.upgradeOpen = upgradeOpen;
            snapshot().upgradeOpen = upgradeOpen;
            if (!upgradeOpen) {
                upgradePanelFullyOpen = false;
            }
        }

        public boolean isAdjustOpen() {
            return adjustOpen;
        }

        public void setAdjustOpen(boolean adjustOpen) {
            if (adjustOpen) {
                this.controlOpen = false;
                this.upgradeOpen = false;
                snapshot().controlOpen = false;
                snapshot().upgradeOpen = false;
            }
            this.adjustOpen = adjustOpen;
            snapshot().adjustOpen = adjustOpen;
        }

        /** 展开面板动画是否已全开（视图态，仅当前帧有效）。 */
        public boolean isPanelFullyOpen() {
            return panelFullyOpen;
        }

        private void setPanelFullyOpen(boolean panelFullyOpen) {
            this.panelFullyOpen = panelFullyOpen;
        }

        /** 升级槽面板动画是否已全开（视图态）。 */
        public boolean isUpgradePanelFullyOpen() {
            return upgradePanelFullyOpen;
        }

        private void setUpgradePanelFullyOpen(boolean upgradePanelFullyOpen) {
            this.upgradePanelFullyOpen = upgradePanelFullyOpen;
        }

        private Snapshot snapshot() {
            return CACHE.computeIfAbsent(key, ignored -> new Snapshot());
        }
    }

    private static final class Snapshot {

        private int selectedTransferMode = FaceOption.TYPE_ITEM;
        private boolean controlOpen;
        private boolean upgradeOpen;
        private boolean adjustOpen;
    }
}
