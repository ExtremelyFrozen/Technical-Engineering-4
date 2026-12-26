package com.modularmc.ker;

import net.minecraft.resources.Identifier;

public class KERConstants {

    /*
     * GUI 素材（textures/gui/）按控件角色分目录（对齐 1.21.1）：panels=底图（窗口/面板/叠加底图/列表与条目/配方底图）、
     * buttons=带交互状态的按钮图、icons=语义图标（页签头/面朝向/红石模式）、slots=槽位、gauges=仪表、
     * progress=进度条与箭头、legacy=旧图集兜底。共用目录内的文件名带归属前缀（channel_/config_mode_/adjust_/等）。
     */

    /** 旧图集兜底（线缆/管道等非机器窗口界面与回退路径）。 */
    public static final Identifier GUI_HANDLER = KER.id("textures/gui/legacy/handler.png");
    public static final Identifier MACHINE_GUI = KER.id("textures/gui/panels/machine_gui.png"); // 176x166 内容于 256x256 画布

    // 侧边展开面板素材（1.21.1 分离式 tab：九宫格底图 + 图标）
    public static final Identifier PANEL_SLICED = KER.id("textures/gui/panels/panel_sliced.png"); // 128x128，四角 4x4 固定
    public static final Identifier ICON_CONFIG = KER.id("textures/gui/icons/config.png"); // 26x26
    public static final Identifier ICON_UPGRADE = KER.id("textures/gui/icons/upgrade.png"); // 26x26
    public static final Identifier ICON_INFO = KER.id("textures/gui/icons/info.png"); // 26x26
    public static final Identifier ICON_ENERGY_INFO = KER.id("textures/gui/icons/energy_info.png"); // 26x26
    public static final Identifier ICON_REDSTONE_OFF = KER.id("textures/gui/icons/redstone_off.png"); // 26x26
    public static final Identifier ICON_REDSTONE_LOW = KER.id("textures/gui/icons/redstone_low.png"); // 26x26
    public static final Identifier ICON_REDSTONE_HIGH = KER.id("textures/gui/icons/redstone_high.png"); // 26x26
    public static final Identifier PANEL_UPGRADE_UNDERLAY = KER.id("textures/gui/panels/panel_upgrade_underlay.png"); // 42x62
    public static final Identifier UPGRADE_SLOT_BG = KER.id("textures/gui/slots/upgrade_slot.png"); // 18x18
    // 配置面板资源页按钮（14x14）：能量 / 物品 / 流体 × 常态 / 悬停 / 选中 / 选中悬停
    public static final Identifier CONFIG_MODE_ENERGY_NORMAL = KER.id("textures/gui/buttons/config_mode_energy_normal.png");
    public static final Identifier CONFIG_MODE_ENERGY_HOVER = KER.id("textures/gui/buttons/config_mode_energy_hover.png");
    public static final Identifier CONFIG_MODE_ENERGY_SELECTED = KER.id("textures/gui/buttons/config_mode_energy_selected.png");
    public static final Identifier CONFIG_MODE_ENERGY_SELECTED_HOVER = KER.id("textures/gui/buttons/config_mode_energy_selected_hover.png");
    public static final Identifier CONFIG_MODE_ITEM_NORMAL = KER.id("textures/gui/buttons/config_mode_item_normal.png");
    public static final Identifier CONFIG_MODE_ITEM_HOVER = KER.id("textures/gui/buttons/config_mode_item_hover.png");
    public static final Identifier CONFIG_MODE_ITEM_SELECTED = KER.id("textures/gui/buttons/config_mode_item_selected.png");
    public static final Identifier CONFIG_MODE_ITEM_SELECTED_HOVER = KER.id("textures/gui/buttons/config_mode_item_selected_hover.png");
    public static final Identifier CONFIG_MODE_FLUID_NORMAL = KER.id("textures/gui/buttons/config_mode_fluid_normal.png");
    public static final Identifier CONFIG_MODE_FLUID_HOVER = KER.id("textures/gui/buttons/config_mode_fluid_hover.png");
    public static final Identifier CONFIG_MODE_FLUID_SELECTED = KER.id("textures/gui/buttons/config_mode_fluid_selected.png");
    public static final Identifier CONFIG_MODE_FLUID_SELECTED_HOVER = KER.id("textures/gui/buttons/config_mode_fluid_selected_hover.png");

    // 范围调节面板素材（从 1.21.1 移植）
    public static final Identifier ICON_ADJUST = KER.id("textures/gui/icons/adjust.png"); // 26x26
    public static final Identifier PANEL_ADJUST = KER.id("textures/gui/panels/panel_adjust.png"); // 64x90
    public static final Identifier ADJUST_PLUS_NORMAL = KER.id("textures/gui/buttons/adjust_plus_normal.png"); // 12x12
    public static final Identifier ADJUST_PLUS_HOVER = KER.id("textures/gui/buttons/adjust_plus_hover.png");
    public static final Identifier ADJUST_MINUS_NORMAL = KER.id("textures/gui/buttons/adjust_minus_normal.png");
    public static final Identifier ADJUST_MINUS_HOVER = KER.id("textures/gui/buttons/adjust_minus_hover.png");

    // 面配置面板素材（从 1.21.1 移植：4 态 + 每资源页主动开关）
    public static final Identifier PANEL_CONFIG_LEGACY = KER.id("textures/gui/panels/panel_config_legacy.png"); // 50x75
    public static final Identifier ICON_FACE_OFF = KER.id("textures/gui/icons/face_off.png"); // 12x12
    public static final Identifier ICON_FACE_BE_OUT = KER.id("textures/gui/icons/face_be_out.png");
    public static final Identifier ICON_FACE_BE_IN = KER.id("textures/gui/icons/face_be_in.png");
    public static final Identifier ICON_FACE_BOTH = KER.id("textures/gui/icons/face_both.png");
    public static final Identifier ICON_FACE_IN = KER.id("textures/gui/icons/face_in.png");
    public static final Identifier ICON_FACE_OUT = KER.id("textures/gui/icons/face_out.png");
    public static final Identifier ICON_FACE_BOTH_IN_OUT = KER.id("textures/gui/icons/face_both_in_out.png");
    public static final Identifier ICON_FACE_ACTIVE_OFF = KER.id("textures/gui/icons/face_active_off.png");
    public static final Identifier ICON_FACE_ACTIVE_IN = KER.id("textures/gui/icons/face_active_in.png");
    public static final Identifier ICON_FACE_ACTIVE_OUT = KER.id("textures/gui/icons/face_active_out.png");
    public static final Identifier ICON_FACE_ALL_OFF = KER.id("textures/gui/icons/face_all_off.png");

    // 频道面板素材（底图在 panels/，按钮与接入状态在 buttons/）
    public static final Identifier CHANNEL_LIST_BG = KER.id("textures/gui/panels/channel_list_bg.png"); // 69x73
    public static final Identifier CHANNEL_ENTRY_BG_HOVER = KER.id("textures/gui/panels/channel_entry_bg_hover.png"); // 46x13
    public static final Identifier CHANNEL_ENTRY_BG_NORMAL = KER.id("textures/gui/panels/channel_entry_bg_normal.png"); // 46x13
    // 条目行右侧接入状态小按钮（10x15）：out=未接入、in=已接入，各 normal、hover 两态
    public static final Identifier CHANNEL_ENTRY_STATE_OUT_NORMAL = KER.id("textures/gui/buttons/channel_entry_state_out_normal.png");
    public static final Identifier CHANNEL_ENTRY_STATE_OUT_HOVER = KER.id("textures/gui/buttons/channel_entry_state_out_hover.png");
    public static final Identifier CHANNEL_ENTRY_STATE_IN_NORMAL = KER.id("textures/gui/buttons/channel_entry_state_in_normal.png");
    public static final Identifier CHANNEL_ENTRY_STATE_IN_HOVER = KER.id("textures/gui/buttons/channel_entry_state_in_hover.png");
    // 频道面板按钮图标（12x12）：上翻 / 下翻 / 创建 / 删除 / 断开，各 normal、hover 两态
    public static final Identifier CHANNEL_SCROLL_UP_NORMAL = KER.id("textures/gui/buttons/channel_scroll_up_normal.png");
    public static final Identifier CHANNEL_SCROLL_UP_HOVER = KER.id("textures/gui/buttons/channel_scroll_up_hover.png");
    public static final Identifier CHANNEL_SCROLL_DOWN_NORMAL = KER.id("textures/gui/buttons/channel_scroll_down_normal.png");
    public static final Identifier CHANNEL_SCROLL_DOWN_HOVER = KER.id("textures/gui/buttons/channel_scroll_down_hover.png");
    public static final Identifier CHANNEL_CREATE_NORMAL = KER.id("textures/gui/buttons/channel_create_normal.png");
    public static final Identifier CHANNEL_CREATE_HOVER = KER.id("textures/gui/buttons/channel_create_hover.png");
    public static final Identifier CHANNEL_DELETE_NORMAL = KER.id("textures/gui/buttons/channel_delete_normal.png");
    public static final Identifier CHANNEL_DELETE_HOVER = KER.id("textures/gui/buttons/channel_delete_hover.png");
    public static final Identifier CHANNEL_VISIBILITY_PUBLIC_NORMAL = KER.id("textures/gui/buttons/channel_visibility_public_normal.png");
    public static final Identifier CHANNEL_VISIBILITY_PUBLIC_HOVER = KER.id("textures/gui/buttons/channel_visibility_public_hover.png");
    public static final Identifier CHANNEL_VISIBILITY_PRIVATE_NORMAL = KER.id("textures/gui/buttons/channel_visibility_private_normal.png");
    public static final Identifier CHANNEL_VISIBILITY_PRIVATE_HOVER = KER.id("textures/gui/buttons/channel_visibility_private_hover.png");

    // 机器 / JEI / XEI 共用素材族
    public static final Identifier JEI_HANDLER_MODULAR = KER.id("textures/gui/panels/recipe_bg.png"); // 底图：上层 150x50，精炼机下层 170x50
    public static final Identifier ITEM_SLOT_SMALL = KER.id("textures/gui/slots/item_slot_small.png"); // 18x18
    public static final Identifier ITEM_SLOT_LARGE = KER.id("textures/gui/slots/item_slot_large.png"); // 26x26
    public static final Identifier ITEM_SLOT_SMALL_CHARGE = KER.id("textures/gui/slots/item_slot_small_charge.png"); // 18x18
    public static final Identifier ITEM_SLOT_SMALL_DISCHARGE = KER.id("textures/gui/slots/item_slot_small_discharge.png"); // 18x18
    public static final Identifier FLUID_SLOT = KER.id("textures/gui/slots/fluid_slot.png"); // 18x50
    public static final Identifier FLUID_SLOT_OVERLAY = KER.id("textures/gui/slots/fluid_slot_overlay.png"); // 18x50
    public static final Identifier ENERGY_GAUGE_BG = KER.id("textures/gui/gauges/energy_gauge_bg.png"); // 14x46
    public static final Identifier ENERGY_GAUGE_FILL = KER.id("textures/gui/gauges/energy_gauge_fill.png"); // 14x46
    public static final Identifier FUEL_GAUGE_BG = KER.id("textures/gui/gauges/fuel_gauge_bg.png"); // 13x13
    public static final Identifier FUEL_GAUGE_FILL = KER.id("textures/gui/gauges/fuel_gauge_fill.png"); // 13x13
    /** 太阳能引擎专用燃料表（13x13，配色独立于通用燃料表） */
    public static final Identifier FUEL_GAUGE_SOLAR_BG = KER.id("textures/gui/gauges/fuel_gauge_solar_bg.png");
    public static final Identifier FUEL_GAUGE_SOLAR_FILL = KER.id("textures/gui/gauges/fuel_gauge_solar_fill.png");
    public static final Identifier PROGRESS_ARROW_SMELTER_BG = KER.id("textures/gui/progress/arrow_smelter_bg.png"); // 22x16
    public static final Identifier PROGRESS_ARROW_SMELTER_FILL = KER.id("textures/gui/progress/arrow_smelter_fill.png"); // 22x16
    public static final Identifier PROGRESS_ARROW_PULVERIZER_BG = KER.id("textures/gui/progress/arrow_pulverizer_bg.png"); // 22x16
    public static final Identifier PROGRESS_ARROW_PULVERIZER_FILL = KER.id("textures/gui/progress/arrow_pulverizer_fill.png"); // 22x16
    public static final Identifier PROGRESS_ARROW_COMPRESSOR_BG = KER.id("textures/gui/progress/arrow_compressor_bg.png"); // 22x16
    public static final Identifier PROGRESS_ARROW_COMPRESSOR_FILL = KER.id("textures/gui/progress/arrow_compressor_fill.png"); // 22x16
    public static final Identifier PROGRESS_ARROW_REFINER_BG = KER.id("textures/gui/progress/arrow_refiner_bg.png"); // 22x16
    public static final Identifier PROGRESS_ARROW_REFINER_FILL = KER.id("textures/gui/progress/arrow_refiner_fill.png"); // 22x16
    public static final Identifier PROGRESS_ARROW_INDUCTION_FURNACE_BG = KER.id("textures/gui/progress/arrow_induction_furnace_bg.png"); // 22x16
    public static final Identifier PROGRESS_ARROW_INDUCTION_FURNACE_FILL = KER.id("textures/gui/progress/arrow_induction_furnace_fill.png"); // 22x16
    public static final Identifier PROGRESS_ARROW_PSIONICANT_BG = KER.id("textures/gui/progress/arrow_psionicant_bg.png"); // 22x16
    public static final Identifier PROGRESS_ARROW_PSIONICANT_FILL = KER.id("textures/gui/progress/arrow_psionicant_fill.png"); // 22x16
    public static final Identifier PROGRESS_ARROW_MINI_COMPRESSOR_BG = KER.id("textures/gui/progress/arrow_mini_compressor_bg.png"); // 8x54
    public static final Identifier PROGRESS_ARROW_MINI_ENCFLU_BG = KER.id("textures/gui/progress/arrow_mini_encflu_bg.png"); // 8x54
    public static final Identifier PROGRESS_BAR_WIDE_BG = KER.id("textures/gui/progress/bar_wide_bg.png"); // 80x5
    public static final Identifier PROGRESS_BAR_WIDE_FILL = KER.id("textures/gui/progress/bar_wide_fill.png"); // 80x5
    public static final Identifier PROGRESS_BAR_WIDE_COOLANT = KER.id("textures/gui/progress/bar_wide_coolant.png"); // 80x5

    public static int WORLD_MIN = -64;
    public static int WORLD_MAX = 256;
}