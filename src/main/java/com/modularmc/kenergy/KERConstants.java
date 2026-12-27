package com.modularmc.kenergy;

import net.minecraft.resources.ResourceLocation;

public class KERConstants {

    /*
     * GUI 素材（textures/gui/）按控件角色分目录：panels=底图（窗口/面板/叠加底图/列表与条目/配方底图）、
     * buttons=带交互状态的按钮图、icons=语义图标（页签头/面朝向/红石模式）、slots=槽位、gauges=仪表、
     * progress=进度条与箭头、legacy=旧图集兜底。共用目录内的文件名带归属前缀（channel_/config_mode_/adjust_/等）。
     */

    public static final ResourceLocation LEGACY_SHEET = KER.id("textures/gui/legacy/handler.png");
    public static final ResourceLocation MACHINE_GUI = KER.id("textures/gui/panels/machine_gui.png");

    // ───── 频道 UI 素材（底图在 panels/，按钮在 buttons/）─────
    public static final ResourceLocation CHANNEL_LIST_BG = KER.id("textures/gui/panels/channel_list_bg.png"); // 69x73
    public static final ResourceLocation CHANNEL_ENTRY_BG_HOVER = KER.id("textures/gui/panels/channel_entry_bg_hover.png"); // 46x13
    public static final ResourceLocation CHANNEL_ENTRY_BG_NORMAL = KER.id("textures/gui/panels/channel_entry_bg_normal.png"); // 46x13
    // 条目行右侧接入状态小按钮（10x15）：out=未接入、in=已接入，各 normal、hover 两态
    public static final ResourceLocation CHANNEL_ENTRY_STATE_OUT_NORMAL = KER.id("textures/gui/buttons/channel_entry_state_out_normal.png");
    public static final ResourceLocation CHANNEL_ENTRY_STATE_OUT_HOVER = KER.id("textures/gui/buttons/channel_entry_state_out_hover.png");
    public static final ResourceLocation CHANNEL_ENTRY_STATE_IN_NORMAL = KER.id("textures/gui/buttons/channel_entry_state_in_normal.png");
    public static final ResourceLocation CHANNEL_ENTRY_STATE_IN_HOVER = KER.id("textures/gui/buttons/channel_entry_state_in_hover.png");
    // 频道面板按钮图标（12x12）：上翻 / 下翻 / 创建 / 删除 / 断开，各 normal、hover 两态
    public static final ResourceLocation CHANNEL_SCROLL_UP_NORMAL = KER.id("textures/gui/buttons/channel_scroll_up_normal.png");
    public static final ResourceLocation CHANNEL_SCROLL_UP_HOVER = KER.id("textures/gui/buttons/channel_scroll_up_hover.png");
    public static final ResourceLocation CHANNEL_SCROLL_DOWN_NORMAL = KER.id("textures/gui/buttons/channel_scroll_down_normal.png");
    public static final ResourceLocation CHANNEL_SCROLL_DOWN_HOVER = KER.id("textures/gui/buttons/channel_scroll_down_hover.png");
    public static final ResourceLocation CHANNEL_CREATE_NORMAL = KER.id("textures/gui/buttons/channel_create_normal.png");
    public static final ResourceLocation CHANNEL_CREATE_HOVER = KER.id("textures/gui/buttons/channel_create_hover.png");
    public static final ResourceLocation CHANNEL_DELETE_NORMAL = KER.id("textures/gui/buttons/channel_delete_normal.png");
    public static final ResourceLocation CHANNEL_DELETE_HOVER = KER.id("textures/gui/buttons/channel_delete_hover.png");
    public static final ResourceLocation CHANNEL_VISIBILITY_PUBLIC_NORMAL = KER.id("textures/gui/buttons/channel_visibility_public_normal.png");
    public static final ResourceLocation CHANNEL_VISIBILITY_PUBLIC_HOVER = KER.id("textures/gui/buttons/channel_visibility_public_hover.png");
    public static final ResourceLocation CHANNEL_VISIBILITY_PRIVATE_NORMAL = KER.id("textures/gui/buttons/channel_visibility_private_normal.png");
    public static final ResourceLocation CHANNEL_VISIBILITY_PRIVATE_HOVER = KER.id("textures/gui/buttons/channel_visibility_private_hover.png");

    // ───── 进度条素材 ─────
    public static final ResourceLocation PROGRESS_BAR_WIDE_BG = KER.id("textures/gui/progress/bar_wide_bg.png"); // 80x5
                                                                                                                 // 横向灰底槽
    public static final ResourceLocation PROGRESS_BAR_WIDE_FILL = KER.id("textures/gui/progress/bar_wide_fill.png"); // 80x5
                                                                                                                     // 绿填充
    public static final ResourceLocation PROGRESS_PROGRESS_BAR_WIDE_COOLANT = KER.id("textures/gui/progress/bar_wide_coolant.png"); // 80x5
    // 冷却剂消耗进度栏
    public static final ResourceLocation PROGRESS_ARROW_MINI_COMPRESSOR_BG = KER.id("textures/gui/progress/arrow_mini_compressor_bg.png"); // 8x54
                                                                                                                                           // 顶尖朝上
    public static final ResourceLocation PROGRESS_ARROW_MINI_ENCFLU_BG = KER.id("textures/gui/progress/arrow_mini_encflu_bg.png"); // 8x54
                                                                                                                                   // 尖朝下

    // ───── 机器 GUI 素材族（modular 独立切片）─────
    public static final ResourceLocation ITEM_SLOT_SMALL = KER.id("textures/gui/slots/item_slot_small.png"); // 18x18
    public static final ResourceLocation ITEM_SLOT_LARGE = KER.id("textures/gui/slots/item_slot_large.png"); // 26x26
    public static final ResourceLocation ITEM_SLOT_SMALL_CHARGE = KER.id("textures/gui/slots/item_slot_small_charge.png"); // 18x18
                                                                                                                           // 充电动画
    public static final ResourceLocation ITEM_SLOT_SMALL_DISCHARGE = KER.id("textures/gui/slots/item_slot_small_discharge.png"); // 18x18
                                                                                                                                 // 放电动画
    public static final ResourceLocation ENERGY_GAUGE_BG = KER.id("textures/gui/gauges/energy_gauge_bg.png"); // 14x46
    public static final ResourceLocation ENERGY_GAUGE_FILL = KER.id("textures/gui/gauges/energy_gauge_fill.png"); // 14x46
    public static final ResourceLocation FUEL_GAUGE_BG = KER.id("textures/gui/gauges/fuel_gauge_bg.png"); // 13x13
    public static final ResourceLocation FUEL_GAUGE_FILL = KER.id("textures/gui/gauges/fuel_gauge_fill.png"); // 13x13
    /** 太阳能引擎专用燃料表（13x13，配色独立于通用燃料表） */
    public static final ResourceLocation FUEL_GAUGE_SOLAR_BG = KER.id("textures/gui/gauges/fuel_gauge_solar_bg.png");
    public static final ResourceLocation FUEL_GAUGE_SOLAR_FILL = KER.id("textures/gui/gauges/fuel_gauge_solar_fill.png");
    public static final ResourceLocation PROGRESS_ARROW_SMELTER_BG = KER.id("textures/gui/progress/arrow_smelter_bg.png"); // 22x16
    public static final ResourceLocation PROGRESS_ARROW_SMELTER_FILL = KER.id("textures/gui/progress/arrow_smelter_fill.png"); // 22x16
    public static final ResourceLocation PROGRESS_ARROW_PULVERIZER_BG = KER.id("textures/gui/progress/arrow_pulverizer_bg.png"); // 22x16
    public static final ResourceLocation PROGRESS_ARROW_PULVERIZER_FILL = KER.id("textures/gui/progress/arrow_pulverizer_fill.png"); // 22x16
    public static final ResourceLocation PROGRESS_ARROW_COMPRESSOR_BG = KER.id("textures/gui/progress/arrow_compressor_bg.png"); // 22x16
    public static final ResourceLocation PROGRESS_ARROW_COMPRESSOR_FILL = KER.id("textures/gui/progress/arrow_compressor_fill.png"); // 22x16
    public static final ResourceLocation PROGRESS_ARROW_REFINER_BG = KER.id("textures/gui/progress/arrow_refiner_bg.png"); // 22x16
    public static final ResourceLocation PROGRESS_ARROW_REFINER_FILL = KER.id("textures/gui/progress/arrow_refiner_fill.png"); // 22x16
    public static final ResourceLocation PROGRESS_ARROW_INDUCTION_FURNACE_BG = KER.id("textures/gui/progress/arrow_induction_furnace_bg.png"); // 22x16
    public static final ResourceLocation PROGRESS_ARROW_INDUCTION_FURNACE_FILL = KER.id("textures/gui/progress/arrow_induction_furnace_fill.png"); // 22x16
    public static final ResourceLocation PROGRESS_ARROW_PSIONICANT_BG = KER.id("textures/gui/progress/arrow_psionicant_bg.png"); // 22x16
    public static final ResourceLocation PROGRESS_ARROW_PSIONICANT_FILL = KER.id("textures/gui/progress/arrow_psionicant_fill.png"); // 22x16
    public static final ResourceLocation RECIPE_BG = KER.id("textures/gui/panels/recipe_bg.png"); // 上层150x50/下层170x50
    public static final ResourceLocation FLUID_SLOT = KER.id("textures/gui/slots/fluid_slot.png"); // 18x50
    /** 流体槽覆盖层（18x50）：常驻顶层——空槽时叠在槽上，有流体时叠在流体层上 */
    public static final ResourceLocation FLUID_SLOT_OVERLAY = KER.id("textures/gui/slots/fluid_slot_overlay.png");

    // ───── 侧边展开面板素材（分离式 tab：面板独立底图，九宫格源图）─────
    public static final ResourceLocation PANEL_SLICED = KER.id("textures/gui/panels/panel_sliced.png"); // 128x128，四角
                                                                                                        // 4x4 固定
    /** 齿轮图标（26x26，配置 tab 头） */
    public static final ResourceLocation ICON_CONFIG = KER.id("textures/gui/icons/config.png");
    /** 面状态显示图标（12x12 整图）：4 状态 + 3 个主动修饰变体，索引对应 FaceOption.VARIANT_* */
    public static final ResourceLocation ICON_FACE_OFF = KER.id("textures/gui/icons/face_off.png");
    public static final ResourceLocation ICON_FACE_BE_OUT = KER.id("textures/gui/icons/face_be_out.png");
    public static final ResourceLocation ICON_FACE_BE_IN = KER.id("textures/gui/icons/face_be_in.png");
    public static final ResourceLocation ICON_FACE_BOTH = KER.id("textures/gui/icons/face_both.png");
    public static final ResourceLocation ICON_FACE_IN = KER.id("textures/gui/icons/face_in.png");
    public static final ResourceLocation ICON_FACE_OUT = KER.id("textures/gui/icons/face_out.png");
    public static final ResourceLocation ICON_FACE_BOTH_IN_OUT = KER.id("textures/gui/icons/face_both_in_out.png");
    /** 主动输入/输出切换按钮（12x12）：关闭共用 / 主动输入开启 / 主动输出开启 */
    public static final ResourceLocation ICON_FACE_ACTIVE_OFF = KER.id("textures/gui/icons/face_active_off.png");
    public static final ResourceLocation ICON_FACE_ACTIVE_IN = KER.id("textures/gui/icons/face_active_in.png");
    public static final ResourceLocation ICON_FACE_ACTIVE_OUT = KER.id("textures/gui/icons/face_active_out.png");
    /** 清空按钮（12x12）：当前资源页全部面配置归为禁用 */
    public static final ResourceLocation ICON_FACE_ALL_OFF = KER.id("textures/gui/icons/face_all_off.png");
    /** 配置面板类型按钮（14x14）：流体 / 能量 / 物品 × 常态 / 悬停 / 选中 / 选中悬停 */
    public static final ResourceLocation CONFIG_MODE_FLUID_NORMAL = KER.id("textures/gui/buttons/config_mode_fluid_normal.png");
    public static final ResourceLocation CONFIG_MODE_FLUID_HOVER = KER.id("textures/gui/buttons/config_mode_fluid_hover.png");
    public static final ResourceLocation CONFIG_MODE_FLUID_SELECTED = KER.id("textures/gui/buttons/config_mode_fluid_selected.png");
    public static final ResourceLocation CONFIG_MODE_FLUID_SELECTED_HOVER = KER.id("textures/gui/buttons/config_mode_fluid_selected_hover.png");
    public static final ResourceLocation CONFIG_MODE_ENERGY_NORMAL = KER.id("textures/gui/buttons/config_mode_energy_normal.png");
    public static final ResourceLocation CONFIG_MODE_ENERGY_HOVER = KER.id("textures/gui/buttons/config_mode_energy_hover.png");
    public static final ResourceLocation CONFIG_MODE_ENERGY_SELECTED = KER.id("textures/gui/buttons/config_mode_energy_selected.png");
    public static final ResourceLocation CONFIG_MODE_ENERGY_SELECTED_HOVER = KER.id("textures/gui/buttons/config_mode_energy_selected_hover.png");
    public static final ResourceLocation CONFIG_MODE_ITEM_NORMAL = KER.id("textures/gui/buttons/config_mode_item_normal.png");
    public static final ResourceLocation CONFIG_MODE_ITEM_HOVER = KER.id("textures/gui/buttons/config_mode_item_hover.png");
    public static final ResourceLocation CONFIG_MODE_ITEM_SELECTED = KER.id("textures/gui/buttons/config_mode_item_selected.png");
    public static final ResourceLocation CONFIG_MODE_ITEM_SELECTED_HOVER = KER.id("textures/gui/buttons/config_mode_item_selected_hover.png");
    /** 范围调节 tab 头（26x26） */
    public static final ResourceLocation ICON_ADJUST = KER.id("textures/gui/icons/adjust.png");
    /** 范围调节面板附加底图（64x90）：6 行，左右各一列 12x12 加减按钮占位格 */
    public static final ResourceLocation PANEL_ADJUST = KER.id("textures/gui/panels/panel_adjust.png");
    /** 范围调节加/减按钮（12x12）：默认 / 光标悬停两态 */
    public static final ResourceLocation ADJUST_PLUS_NORMAL = KER.id("textures/gui/buttons/adjust_plus_normal.png");
    public static final ResourceLocation ADJUST_PLUS_HOVER = KER.id("textures/gui/buttons/adjust_plus_hover.png");
    public static final ResourceLocation ADJUST_MINUS_NORMAL = KER.id("textures/gui/buttons/adjust_minus_normal.png");
    public static final ResourceLocation ADJUST_MINUS_HOVER = KER.id("textures/gui/buttons/adjust_minus_hover.png");
    /** 配置面板附加底图（50x75）：介入九宫格底图与内容钮之间 */
    public static final ResourceLocation PANEL_CONFIG_LEGACY = KER.id("textures/gui/panels/panel_config_legacy.png");
    /** 升级面板附加底图（42x62）：内容区 38x58 每边外扩 2px */
    public static final ResourceLocation PANEL_UPGRADE_UNDERLAY = KER.id("textures/gui/panels/panel_upgrade_underlay.png");
    /** 升级面板升级槽底图（18x18） */
    public static final ResourceLocation UPGRADE_SLOT_BG = KER.id("textures/gui/slots/upgrade_slot.png");
    /** 升级 tab 头（26x26） */
    public static final ResourceLocation ICON_UPGRADE = KER.id("textures/gui/icons/upgrade.png");
    /** 机器信息 tab 头（26x26） */
    public static final ResourceLocation ICON_INFO = KER.id("textures/gui/icons/info.png");
    /** 能量信息 tab 头（26x26） */
    public static final ResourceLocation ICON_ENERGY_INFO = KER.id("textures/gui/icons/energy_info.png");
    /** 红石模式 tab 三态（26x26） */
    public static final ResourceLocation ICON_REDSTONE_OFF = KER.id("textures/gui/icons/redstone_off.png");
    public static final ResourceLocation ICON_REDSTONE_LOW = KER.id("textures/gui/icons/redstone_low.png");
    public static final ResourceLocation ICON_REDSTONE_HIGH = KER.id("textures/gui/icons/redstone_high.png");

    /**
     * @deprecated 世界高度不是常数，模组维度各写各的。要用真实范围走
     *             {@code VerticalExtent.probe}（设备自主探测），要用维度声明值走
     *             {@code level.getMinBuildHeight()} / {@code getMaxBuildHeight()}。仅为旧脚本兼容保留。
     */
    @Deprecated
    public static int WORLD_MIN = -64;
    /** @deprecated 同 {@link #WORLD_MIN}。 */
    @Deprecated
    public static int WORLD_MAX = 256;
}
