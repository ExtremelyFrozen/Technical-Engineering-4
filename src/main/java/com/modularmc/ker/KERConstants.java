package com.modularmc.ker;

import net.minecraft.resources.Identifier;

public class KERConstants {

    public static final Identifier GUI_HANDLER = KER.id("textures/gui/handler.png");
    public static final Identifier JEI_HANDLER_1 = KER.id("textures/gui/jei_handler1.png");
    public static final Identifier JEI_HANDLER_2 = KER.id("textures/gui/jei_handler2.png");
    public static final Identifier MACHINE_GUI = KER.id("textures/gui/machine_gui.png"); // 176x166 内容于 256x256 画布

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

    // Modular 素材族（JEI 兼容层与 XEI 共享布局引擎专用）
    public static final Identifier JEI_HANDLER_MODULAR = KER.id("textures/gui/modular/jei_handler.png"); // 底图：上层
                                                                                                         // 150x50，精炼机下层
                                                                                                         // 170x50
    public static final Identifier ITEM_SLOT_SMALL = KER.id("textures/gui/modular/item_slot_small.png"); // 18x18
    public static final Identifier ITEM_SLOT_LARGE = KER.id("textures/gui/modular/item_slot_large.png"); // 26x26
    public static final Identifier FLUID_SLOT = KER.id("textures/gui/modular/fluid_slot.png"); // 18x50
    public static final Identifier FLUID_SLOT_OVERLAY = KER.id("textures/gui/modular/fluid_slot_overlay.png"); // 18x50
    public static final Identifier ENERGY_GAUGE_BG = KER.id("textures/gui/modular/energy_gauge_background.png"); // 14x46
    public static final Identifier ENERGY_GAUGE_FILL = KER.id("textures/gui/modular/energy_gauge_fill.png"); // 14x46
    public static final Identifier PROGRESS_ARROW_SMELTER_BG = KER.id("textures/gui/modular/progress_arrow_smelter_background.png"); // 22x16
    public static final Identifier PROGRESS_ARROW_SMELTER_FILL = KER.id("textures/gui/modular/progress_arrow_smelter_fill.png"); // 22x16
    public static final Identifier PROGRESS_ARROW_PULVERIZER_BG = KER.id("textures/gui/modular/progress_arrow_pulverizer_background.png"); // 22x16
    public static final Identifier PROGRESS_ARROW_PULVERIZER_FILL = KER.id("textures/gui/modular/progress_arrow_pulverizer_fill.png"); // 22x16
    public static final Identifier PROGRESS_ARROW_COMPRESSOR_BG = KER.id("textures/gui/modular/progress_arrow_compressor_background.png"); // 22x16
    public static final Identifier PROGRESS_ARROW_COMPRESSOR_FILL = KER.id("textures/gui/modular/progress_arrow_compressor_fill.png"); // 22x16
    public static final Identifier PROGRESS_ARROW_REFINER_BG = KER.id("textures/gui/modular/progress_arrow_refiner_background.png"); // 22x16
    public static final Identifier PROGRESS_ARROW_REFINER_FILL = KER.id("textures/gui/modular/progress_arrow_refiner_fill.png"); // 22x16
    public static final Identifier PROGRESS_ARROW_INDUCTION_FURNACE_BG = KER.id("textures/gui/modular/progress_arrow_induction_furnace_background.png"); // 22x16
    public static final Identifier PROGRESS_ARROW_INDUCTION_FURNACE_FILL = KER.id("textures/gui/modular/progress_arrow_induction_furnace_fill.png"); // 22x16
    public static final Identifier PROGRESS_ARROW_PSIONICANT_BG = KER.id("textures/gui/modular/progress_arrow_psionicant_background.png"); // 22x16
    public static final Identifier PROGRESS_ARROW_PSIONICANT_FILL = KER.id("textures/gui/modular/progress_arrow_psionicant_fill.png"); // 22x16
    public static final Identifier PROGRESS_ARROW_MINI_COMPRESSOR_BG = KER.id("textures/gui/modular/progress_arrow_mini_compressor_background.png"); // 8x54
                                                                                                                                                     // 整件：顶尖朝上=目标在上
    public static final Identifier PROGRESS_ARROW_MINI_ENCFLU_BG = KER.id("textures/gui/modular/progress_arrow_mini_encflu_background.png"); // 8x54
                                                                                                                                             // 整件：尖朝下=目标在下
    public static final Identifier FUEL_GAUGE_BG = KER.id("textures/gui/modular/fuel_gauge_background.png"); // 13x13
    public static final Identifier FUEL_GAUGE_FILL = KER.id("textures/gui/modular/fuel_gauge_fill.png"); // 13x13
    /** 太阳能引擎专用燃料表（13x13，配色独立于通用燃料表） */
    public static final Identifier FUEL_GAUGE_SOLAR_BG = KER.id("textures/gui/modular/fuel_gauge_solar_background.png");
    public static final Identifier FUEL_GAUGE_SOLAR_FILL = KER.id("textures/gui/modular/fuel_gauge_solar_fill.png");

    // GUI 翻新 002（11 台未翻新机器 modular 化）素材接线
    public static final Identifier PROGRESS_BAR_WIDE_BG = KER.id("textures/gui/modular/progress_bar_wide_background.png"); // 80x5
                                                                                                                           // 横向进度条灰底槽
    public static final Identifier PROGRESS_BAR_WIDE_FILL = KER.id("textures/gui/modular/progress_bar_wide_fill.png"); // 80x5
                                                                                                                       // 横向进度条绿填充
    public static final Identifier PROGRESS_BAR_WIDE_COOLANT = KER.id("textures/gui/modular/progress_bar_wide_coolant.png"); // 80x5
                                                                                                                             // 冷却器冷却剂消耗进度栏
    public static final Identifier ITEM_SLOT_SMALL_CHARGE = KER.id("textures/gui/modular/item_slot_small_charge.png"); // 18x18
                                                                                                                       // 槽+右下绿流入符号（充电）
    public static final Identifier ITEM_SLOT_SMALL_DISCHARGE = KER.id("textures/gui/modular/item_slot_small_discharge.png"); // 18x18
                                                                                                                             // 槽+右下红流出符号（放电）
    public static final Identifier CHANNEL_LIST_BG = KER.id("textures/gui/modular/channel_list_bg.png"); // 69x73
                                                                                                         // 频道目录列表容器底图
                                                                                                         // （深色容器 + 4
                                                                                                         // 条行分隔线
                                                                                                         // + 右下高亮边框；条目行
                                                                                                         // channel_entry_*
                                                                                                         // 绘制其上）
    public static final Identifier CHANNEL_ENTRY_BG_HOVER = KER.id("textures/gui/modular/channel_entry_hover.png"); // 46x13
                                                                                                                    // 条目行
                                                                                                                    // 悬停（hover）高亮背景（独立切片）
    public static final Identifier CHANNEL_ENTRY_BG_NORMAL = KER.id("textures/gui/modular/channel_entry_normal.png"); // 46x13
                                                                                                                      // 条目行
                                                                                                                      // 未悬停普通背景（独立切片）
    // 每条目行右侧接入状态小按钮雪碧图：2列×2行，每格 10x15（列0=未接入 / 列1=已接入；行0=normal、行1=hover）
    public static final Identifier CHANNEL_ENTRY_STATE = KER.id("textures/gui/modular/channel_entry_state.png"); // 20x30
    public static final Identifier CHANNEL_BUTTONS = KER.id("textures/gui/modular/channel_buttons.png"); // 60x24
                                                                                                         // 频道面板翻页/创建/删除/断开按钮雪碧图：5列×2行，每格
                                                                                                         // 12x12
                                                                                                         // （列0▲上翻 /
                                                                                                         // 列1▼下翻 /
                                                                                                         // 列2＋创建 /
                                                                                                         // 列3✕删除 /
                                                                                                         // 列4断连（退出频道）；行0=normal，行1=hover）

    /** 雪碧图内精灵区域（像素坐标：u, v, 宽, 高）。 */
    public record SheetUV(int u, int v, int width, int height) {}

    // channel_entry_state.png（20x30）各格 UV：列0=未接入、列1=已接入；行0=normal、行1=hover
    public static final SheetUV MINI_OUT_NORMAL = new SheetUV(0, 0, 10, 15);
    public static final SheetUV MINI_OUT_HOVER = new SheetUV(0, 15, 10, 15);
    public static final SheetUV MINI_IN_NORMAL = new SheetUV(10, 0, 10, 15);
    public static final SheetUV MINI_IN_HOVER = new SheetUV(10, 15, 10, 15);

    // channel_buttons.png 各按钮 UV：normal 在行0、hover 在行1
    public static final SheetUV SCROLL_UP_NORMAL = new SheetUV(0, 0, 12, 12);
    public static final SheetUV SCROLL_UP_HOVER = new SheetUV(0, 12, 12, 12);
    public static final SheetUV SCROLL_DOWN_NORMAL = new SheetUV(12, 0, 12, 12);
    public static final SheetUV SCROLL_DOWN_HOVER = new SheetUV(12, 12, 12, 12);
    public static final SheetUV CREATE_NORMAL = new SheetUV(24, 0, 12, 12);
    public static final SheetUV CREATE_HOVER = new SheetUV(24, 12, 12, 12);
    public static final SheetUV DELETE_NORMAL = new SheetUV(36, 0, 12, 12);
    public static final SheetUV DELETE_HOVER = new SheetUV(36, 12, 12, 12);
    // 列4断连（u=48）：操作区主按钮「断开 = 退出频道」（rpcLeaveChannel）。素材已移除旧的
    // 滚动列中位 ⇌ 断链（原 col4=UNLINK 删除双入口）——删除频道仅保留操作区列3✕一处。
    public static final SheetUV DISCONNECT_NORMAL = new SheetUV(48, 0, 12, 12);
    public static final SheetUV DISCONNECT_HOVER = new SheetUV(48, 12, 12, 12);
    // 注：channel.png / channel_item.png（textures/gui/）已无常量引用——全部部件已切为 modular/ 独立素材，
    // 两文件保留作回退。channel_item.png 仅比 channel.png 多 4 个预绘物品槽（x[7,43) y[26,62) 区域）。

    public static int WORLD_MIN = -64;
    public static int WORLD_MAX = 256;
}
