package com.modularmc.ker.data.lang;

import com.modularmc.ker.KER;

import java.util.LinkedHashMap;

/**
 * Central registry for all Chinese (zh_cn) and English (en_us) lang entries.
 * <p>
 * Previously depended on {@code RegistrateLangProvider}. Now entries are populated
 * into static maps consumed by {@link com.modularmc.ker.data.DataGenerators}.
 * <p>
 * The two maps serve:
 * <ul>
 * <li>{@link #ZH_ENTRIES} → Chinese translations (consumed by DataGenerators)</li>
 * <li>{@link #EN_ENTRIES} → English translations (consumed by DataGenerators)</li>
 * </ul>
 */
public final class KERLangHandler {

    /** Chinese translation entries (key → zh_cn). */
    public static final LinkedHashMap<String, String> ZH_ENTRIES = new LinkedHashMap<>();
    /** English translation entries (key → en_us). */
    public static final LinkedHashMap<String, String> EN_ENTRIES = new LinkedHashMap<>();

    // ════════════════════════════════════════════════════════════════
    // Static initialiser — all entries populated at class load
    // ════════════════════════════════════════════════════════════════

    static {
        addDirections();
        addCommon();
        addPipeFilter();
        addPipeJade();
        addChannel();
        addUpgradeTips();
        addLevels();
        addSpannerInfo();
        addMachineInfo();
        addCoolant();
        addAdvancements();
        addJeiEngine();
        addEmi();
        addJade();
        addConfig();
    }

    // ── Directions ──────────────────────────────────────────────────
    private static void addDirections() {
        add("dire.down", "Down", "底侧");
        add("dire.up", "Up", "顶侧");
        add("dire.north", "North", "北侧");
        add("dire.south", "South", "南侧");
        add("dire.west", "West", "西侧");
        add("dire.east", "East", "东侧");
        add("dire.front", "Front", "前侧");
        add("dire.back", "Back", "后侧");
        add("dire.left", "Left", "左侧");
        add("dire.right", "Right", "右侧");
    }

    // ── Common ──────────────────────────────────────────────────────
    private static void addCommon() {
        add("cable.tooltip.rate", "Transfer: %s FE/t", "传输速率：%s FE/t");
        add("cable.tooltip.buffer", "Buffer: %s FE", "能量缓冲：%s FE");
        add("cable.tooltip.infinite", "Infinite", "无限");
        // 扳手切换连接模式的动作栏反馈（容器视角：设备边 输入→输出→禁用→无；管道间边 断开/连接）
        add("connection_mode", "Pipe connection mode", "管道连接模式");
        add("connection_mode.none", "Disconnected", "断开");
        add("connection_mode.normal", "Connected", "连接");
        add("connection_mode.push", "Input", "输入");
        add("connection_mode.pull", "Output (active pull)", "输出（主动抽取）");
        add("connection_mode.device_none", "Disabled", "禁用");
        add("connection_mode.device_normal", "None", "无");
        add("connection_mode.pipe_none", "Disconnected", "断开");
        add("connection_mode.pipe_normal", "Connected", "连接");
        add("not_consumed", "Not consumed", "不消耗");
        add("shift", "Press [SHIFT] to see more", "按住 [SHIFT] 查看更多信息");
        add("info.too_much_upgrades", "This machine has too many upgrades!", "这台机器的升级组件太多了！");
        add("info.not_support_upgrade", "This machine does not support this upgrade!", "这台机器不支持这个升级！");
        add("info.upgrade_successfully", " installed successfully.", " 安装成功。");
        add("key.c", "Change Holding Item Mode", "切换手持物品模式");
        add("locked_slot", "This slot has not been unlocked yet.", "未解锁槽位");
        add("upgrade_slot", "Upgrade Slot", "升级槽位");
        add("jei_addition_chance", "Additional Chance: %s%%", "副产概率: %s%%");
        add("jei_addition_chance_rolls", "Additional Chance: %s%% × %s rolls", "副产概率: %s%% × %s次");
        add("energy_capacity.charging_on", "Charging enabled", "全身充能已开启");
        add("energy_capacity.charging_off", "Charging disabled", "全身充能已关闭");
        add("energy_capacity.tooltip.storage", "Storage: ", "存储：");
        add("energy_capacity.tooltip.charging", "Full-body charging: ", "全身充能：");
        add("energy_capacity.tooltip.enabled", "Enabled", "启用");
        add("energy_capacity.tooltip.disabled", "Disabled", "禁用");
        // 按键绑定使用原版裸键（不叠加模组前缀）
        addRaw("key.categories." + KER.MOD_ID, "Kenergy Engineering Retechnicalized", "科能工程:再技术化");
        addRaw("key." + KER.MOD_ID + ".toggle_charge", "Toggle Portable Energy Unit Charging", "切换便携式能量单元充能");
        addRaw("key." + KER.MOD_ID + ".open_unit", "Open Portable Device Config", "打开便携式设备配置界面");
    }

    // ── Pipe Filter ─────────────────────────────────────────────────
    private static void addPipeFilter() {
        // 管道配置 GUI 标题（偏差 #1：pipe_white/pipe_black 标记物过滤）
        add("pipe.filter.whitelist", "Whitelist Filter", "白名单过滤");
        add("pipe.filter.blacklist", "Blacklist Filter", "黑名单过滤");
        // 扩写升级多页 GUI 页码（偏差 #3：第 x/共 y 页，x 为 1 基）
        add("pipe.filter.page", "Page %s/%s", "第 %s/%s 页");
    }

    // ── Pipe Upgrades ────────────────────────────────────────────────
    private static void addPipeJade() {
        // Jade 集成：管道状态 tooltip（PipeJadeProvider）——过滤模式复用 pipe.filter.*；
        // 统一传输速率 64/tick + 管道缓冲状态
        // 1.21.1 网络模型：每 5 tick 搬运 1 件（无管内缓冲）
        add("pipe.jade.io_rate", "Transfer: %s item / 5 ticks", "传输速率: %s 物品/5 tick");
        add("pipe.jade.buffer", "Buffer: %s x%s", "缓冲: %s x%s");
        add("pipe.jade.pull_side", "Pull: %s", "抽入: %s");
        add("jade.auto_extract", "Output faces: %s", "输出面：%s");
        // 扳手配置管道连接端为抽入点（管道主动拉取）的反馈消息
        add("pipe.pull_side.enabled", "Pull side %s enabled", "%s 抽入点已启用");
        add("pipe.pull_side.disabled", "Pull side %s disabled", "%s 抽入点已禁用");
        add("pipe.pull_side.down", "Down", "下");
        add("pipe.pull_side.up", "Up", "上");
        add("pipe.pull_side.north", "North", "北");
        add("pipe.pull_side.south", "South", "南");
        add("pipe.pull_side.west", "West", "西");
        add("pipe.pull_side.east", "East", "东");
    }

    // ── Channel ─────────────────────────────────────────────────────
    private static void addChannel() {
        // 末影箱模式 UI（T004）：频道目录 + 创建/接入/退出；T005：删除（仅空频道）
        add("channel.create", "Create", "创建");
        add("channel.leave", "Leave", "退出");
        add("channel.current", "Current: ", "当前频道: ");
        add("channel.delete", "Delete", "删除");
        add("channel.none", "(none)", "(无)");
        // 公开/私有频道可见性：右侧切换按钮 tooltip 与频道条目状态提示
        add("channel.visibility.title", "Channel visibility", "频道可见性");
        add("channel.visibility.public", "Public", "公开");
        add("channel.visibility.private", "Private", "私有");
        add("channel.visibility.only_owner", "Only the channel owner can change this", "仅频道所有者可切换");
        add("channel.visibility.create_hint", "Sets the visibility of the next channel you create", "决定下一个新建频道的可见性");
        add("channel.visibility.switch_hint", "Click to toggle public/private", "点击切换公开/私有");
        // 操作区「当前频道」紧凑显示：未接入状态（可见文本，tooltip 仍用 channel.current+none 全格式）
        add("channel.not_joined", "Not joined", "未接入");
        // Jade 集成：频道接入状态高亮（ChannelJadeProvider tooltip）
        add("channel.jade.joined", "Joined: %s", "已接入: %s");
        add("channel.jade.not_joined", "Not joined to a channel", "未接入频道");
        add("channel", "Channel", "频道");

        // 频道连接器（ChannelConnectorItem，配置复制/应用工具）
        add("channel_connector.copied", "Copied channel configuration", "已复制频道面配置");
        add("channel_connector.applied", "Applied channel configuration", "已应用频道面配置");
        add("channel_connector.applied_join_failed", "Face config applied, but failed to join channel", "面配置已应用，但频道接入失败");
        add("channel_connector.cleared", "Cleared channel configuration", "已清空频道面配置");
        add("channel_connector.invalid_config", "Invalid channel configuration data", "频道面配置数据无效");
        add("channel_connector.0", "Sneak + right-click a channel to copy its face config", "潜行+右键频道方块复制其面配置");
        add("channel_connector.1", "Sneak + right-click a channel again to apply", "再次潜行+右键频道方块应用配置");
        add("channel_connector.2", "Sneak + right-click air or a non-channel block to clear", "潜行+右键空气或非频道方块清空配置");
    }

    // ── Upgrade Tips ────────────────────────────────────────────────
    private static void addUpgradeTips() {
        // 通用格式键（跨升级共享，UpgradeTooltipFormatter 消费）。
        // 术语口径：卡面只写真正被声明的量——运行速度（+N）、运行耗时（±n%）、
        // 运行功率（FE/t）、并行运行数。没有变化的维度不生成整行。
        add("upgrade_tip.batch.add", "Parallel runs %s", "并行运行 %s");
        add("upgrade_tip.photosyn.fe", "Photosynthetic power %s FE/t.", "光合供能 %s FE/t");
        add("upgrade_tip.range.mult", "Working radius x%s", "工作范围半径 x%s");
        add("upgrade_tip.potion.amplifier", "Potion effect level %s.", "药水效果等级 %s");
        add("upgrade_tip.unknown.0", "Unknown upgrade", "未知升级组件");
        add("upgrade_tip.global.multiply", "Global multiplier x%s", "全局倍率 x%s");
        add("upgrade_tip.run.speed", "Run speed %s", "运行速度 %s");
        add("upgrade_tip.run.duration", "Run duration %s", "运行耗时 %s");
        add("upgrade_tip.run.power", "Power %s", "运行功率 %s");
        add("upgrade_tip.storage.energy", "Energy capacity %s", "储能容量 %s");
        add("upgrade_tip.storage.fluid", "Fluid capacity %s", "储液容量 %s");
        add("upgrade_slot", "Upgrade Slot", "升级槽位");

        // === 各升级标题（.0）与纯文本行 ===
        add("augmented_levelup.0", "In machines:", "在机器中：");
        add("powered_levelup.0", "In machines:", "在机器中：");
        add("relic_levelup.0", "In machines:", "在机器中：");
        add("photosyn_levelup.0", "In machines:", "在机器中：");
        add("photosyn_levelup.4", "Only generates in open sky, no rain, daytime", "仅在露天、无雨且昼间时供能");
        add("range_levelup.0", "In effect machines:", "在功能性机器中：");
        add("blast_levelup.0", "In smelter:", "在熔炼机中：");
        add("blast_levelup.1", "Enables Blast Furnace smelting", "启用高炉冶炼");
        add("smoke_levelup.0", "In smelter:", "在熔炼机中：");
        add("smoke_levelup.1", "Enables Smoker smelting", "启用烟熏冶炼");
        add("potion_levelup.0", "In beacon simulator:", "在信标模拟机中：");
        add("ice_levelup.0", "In quarry:", "在采矿场中：");
        add("ice_levelup.1", "Output mode: Ice", "产出模式修改为冰块");
        add("magma_levelup.0", "In quarry:", "在采矿场中：");
        add("magma_levelup.1", "Output mode: Magma", "产出模式修改为岩浆");
        add("mineral_levelup.0", "In quarry:", "在采矿场中：");
        add("mineral_levelup.1", "Mining mode: Mineral", "开采模式修改为矿物");
        add("knowledge_levelup.0", "In smelter:", "在熔炼机中：");
        add("knowledge_levelup.1", "Each recipe produces XP fluid based on cooking time", "每次处理配方按熔炼时间产出经验流体");
        add("knowledge_levelup.2", "XP rate 1 mB per 10 ticks (per unit)", "经验产率 1 mB/10 tick（每单位）");
        add("efficiency_levelup.0", "In machines:", "在机器中：");
        add("efficiency_levelup_2.0", "In machines:", "在机器中：");
        add("efficiency_levelup_3.0", "In machines:", "在机器中：");
        add("parallel_levelup.0", "In machines:", "在机器中：");
        add("parallel_levelup_2.0", "In machines:", "在机器中：");
        add("parallel_levelup_3.0", "In machines:", "在机器中：");
        add("duration_levelup.0", "In machines:", "在机器中：");
        add("duration_levelup_2.0", "In machines:", "在机器中：");
        add("duration_levelup_3.0", "In machines:", "在机器中：");
        add("speed_levelup.0", "In machines:", "在机器中：");
        add("speed_levelup_2.0", "In machines:", "在机器中：");
        add("speed_levelup_3.0", "In machines:", "在机器中：");
        add("energy_expand_levelup.0", "In machines:", "在机器中：");
        add("energy_expand_levelup_2.0", "In machines:", "在机器中：");
        add("energy_expand_levelup_3.0", "In machines:", "在机器中：");
        add("fluid_expand_levelup.0", "In machines:", "在机器中：");
        add("fluid_expand_levelup_2.0", "In machines:", "在机器中：");
        add("fluid_expand_levelup_3.0", "In machines:", "在机器中：");
        add("stream_levelup.0", "In machines:", "在机器中：");
        add("stream_levelup.1", "Energy transfer upgrade, pending redesign", "能量传输升级，待重新定义");
        add("press_levelup.0", "In pulverizer:", "在粉碎机中：");
        add("press_levelup.1", "Byproduct chance x50%%", "副产概率 ×50%%");
        add("press_levelup.2", "Byproduct output x3", "副产物产出量 ×3");
        add("filter_levelup.0", "In pulverizer:", "在粉碎机中：");
        add("filter_levelup.1", "Byproduct chance x200% (capped at 100%)", "副产概率 ×200%（上限 100%）");
        add("oddgrowth_levelup.0", "In farm manager:", "在农场管理器中：");
        add("oddgrowth_levelup.1", "Growth targets 1 random crop in 8 neighbours", "催生目标 周围8格随机1株作物");
        add("oddgrowth_levelup.2", "Growth ticks +1", "生长刻度 +1");
        add("resprout_levelup.0", "In farm manager:", "在农场管理器中：");
        add("resprout_levelup.1", "Reseed chance +25%%", "蔓延概率 +25%%");
        add("resprout_levelup.2", "Reseed targets 4 adjacent empty farmland", "蔓延目标 周围4格空耕地");
        add("resprout_levelup.3", "Seed consumption none", "种子消耗 无");
    }
    // ── Levels ──────────────────────────────────────────────────────
    private static void addLevels() {
        add("level.0", " (Common)", " (普通)");
        add("level.1", " (Hard)", " (坚硬)");
        add("level.2", " (Rapid)", " (迅捷)");
        add("level.3", " (Powered)", " (充能)");
        add("level.4", " (Shining)", " (闪耀)");
        add("level.5", " (Strong)", " (强力)");
        add("level.6", " (Top)", " (顶级)");
    }

    // ── Spanner Info ────────────────────────────────────────────────
    private static void addSpannerInfo() {
        add("info.spanner.dire.energy", "Energy Transfer: ", "能量传输: ");
        add("info.spanner.dire.item", "Item Transfer: ", "物品传输: ");
        add("info.spanner.dire.redstone", "Redstone Mode: ", "红石模式: ");
        add("info.spanner.work_radius", "Work Radius: ", "工作半径: ");
        add("info.spanner.bind_pos", "Bound Position: ", "绑定坐标: ");
        add("info.spanner.mode", "Mode: ", "模式:");
        add("info.mode.0", "Energy", "能量");
        add("info.mode.1", "Item", "物品");
        add("info.mode.2", "Redstone", "红石");
        add("info.mode.3", "Binding", "绑定");
        add("info.mode.4", "Destroy", "拆除");
        add("spanner.0", "Right-click a machine to rotate it", "右键机器旋转");
        add("spanner.1", "Sneak + right-click a machine to dismantle it", "潜行+右键机器拆卸");
    }

    // ── Machine Info ────────────────────────────────────────────────
    private static void addMachineInfo() {
        add("info.front", "Front", "前侧");
        add("info.back", "Back", "后侧");
        add("info.left", "Left", "左侧");
        add("info.right", "Right", "右侧");
        add("info.up", "Up", "顶侧");
        add("info.down", "Down", "底侧");
        add("info.energy", "Energy", "能量");
        add("info.item", "Item", "物品");
        add("info.fluid", "Fluid", "流体");
        add("info.bar_mode", "Mode: ", "传输模式: ");
        add("info.in", "Active Input", "主动输入");
        add("info.out", "Active Output", "主动输出");
        add("info.both_in_out", "Active Input/Output", "主动输入/输出");
        add("info.be_in", "Input", "输入");
        add("info.be_out", "Output", "输出");
        add("info.both", "Input/Output", "输入/输出");
        add("info.none", "None", "无");
        add("info.off", "Off", "禁用");
        add("info.active_on", "Enabled", "已开启");
        add("info.active_off", "Disabled", "已关闭");
        add("info.face_clear", "Clear", "清空");
        add("info.low", "Low", "低电平");
        add("info.high", "High", "高电平");
        add("info.bar_ideas", "Information: ", "信息: ");
        add("info.bar_redstone", "Redstone Control: ", "红石控制: ");
        add("info.bar_control", "Transfer Control: ", "传输配置: ");
        add("info.bar_energy", "Power: ", "功率:");
        add("info.bar_upgrade", "Upgrades: ", "升级: ");
        add("info.bar_energy_fact", "Actual Power: ", "实际功率: ");
        add("info.bar_energy_max", "Maximum Power: ", "最大功率: ");
        add("info.bar_energy_use", "Current FE/t: ", "当前 FE/t: ");
        add("info.bar_energy_use_max", "Peak FE/t: ", "峰值 FE/t: ");
        add("info.progress_ticks", "%s / %s tick", "%s / %s tick");
        add("info.fuel_ticks", "%s / %s tick", "%s / %s tick");
        add("info.bar_energy_in_max", "Maximum Energy Input: ", "最大能量输入功率: ");
        add("info.bar_energy_out_max", "Maximum Energy Output: ", "最大能量输出功率: ");
        add("info.bar_item_in_max", "Maximum Item Input: ", "最大物品输入功率: ");
        add("info.bar_item_out_max", "Maximum Item Output: ", "最大物品输出功率: ");
        add("info.bar_fluid_in_max", "Maximum Fluid Input: ", "最大流体输入功率: ");
        add("info.bar_fluid_out_max", "Maximum Fluid Output: ", "最大流体输出功率: ");
        add("info.smelter.0", "Turns energy into heat.", "使用能量加热，");
        add("info.smelter.1", "Provides higher speed than a Furnace.", "提供比熔炉更快的速度。");
        add("info.smelter.2", "The more energy it stores, the faster it works.", "储存的能量越多，熔炼速度越快。");
        add("info.pulverizer.0", "Crush ores into powder.", "将矿物打成粉末来增产。");
        add("info.pulverizer.1", "Classic tech-mod gameplay.", "科技模组经典的玩法 ~");
        add("info.pulverizer.2", "It also has other uses, such as pulverizing blaze rods and bones.", "兼具一些其它功能，例如研磨烈焰棒和骨粉。");
        add("info.pulverizer.3", "Stone can be pulverized into gravel, then into sand and dirt.", "还可以把石头打成砂砾，进而打成沙子和泥土，等等。");
        add("info.compressor.0", "Compresses items into necessary materials.", "压缩物品，制作必需材料。");
        add("info.compressor.1", "Put metal ingots in, then get plates out.", "放进金属锭，收获金属板。");
        add("info.energy_cell.0", "Stores plenty of energy.", "可以存储大量能量。");
        add("info.energy_cell.1", "It can also charge items.", "另外，它还有能力充能物品。");
        add("info.mob_ripper.0", "Attacks mobs in a range.", "对一定范围内的生物造成伤害。");
        add("info.mob_ripper.1", "Consider offering it a Netherite Sword?", "考虑给它一把下界合金剑吗？");
        add("info.beacon_simulator.0", "Applies potion effects to players in an area.", "在一定区域内扩散药水效果。");
        add("info.beacon_simulator.1", "It needs a potion item template.", "需要一个药水物品模板。");
        add("info.beacon_simulator.2", "Its range increases along with the level.", "范围随等级提升而增大。");
        add("info.beacon_simulator.3", "Keep an eye on your energy!", "不过，当心你的能量！");
        add("info.farm_manager.0", "Throw your farm work to it!", "把你的农活都交给它吧！");
        add("info.farm_manager.1", "Give it some seeds and they will be planted automatically.", "放点种子，它们就会自动被种下。");
        add("info.farm_manager.2", "Ripe crops will also be harvested.", "成熟的作物也会被采收。");
        add("info.engine_extraction.0", "A common generator.", "一台普通的发电机，");
        add("info.engine_extraction.1", "Extracts energy from fuel.", "可以从燃料当中提取能量。");
        add("info.engine_metal.0", "Generates energy from metal.", "使用金属发电。");
        add("info.engine_metal.1", "Throw all useless ingots into it now!", "现在把所有没用的锭扔进去吧！");
        add("info.engine_metal.2", "Besides, Netherite generates the most energy.", "还有，下界合金发电是最多的，");
        add("info.engine_metal.3", "But who would do that?", "（但是谁会这么干呢？）");
        add("info.engine_biomass.0", "Reuses biomass energy.", "把生物能重利用。");
        add("info.engine_biomass.1", "Leaves, logs, plants, and more all work!", "无论树叶，树干，还是其它植物都可以！");
        add("info.engine_solar.0", "Stores solar energy with photosynthesis.", "用光合作用存储太阳能。");
        add("info.engine_solar.1", "It must be placed under the sun on clear days.", "必须放在太阳下，而且是晴天。");
        add("info.quarry.0", "Automatically digs all blocks below it.", "自动挖掘它下方的所有方块。");
        add("info.quarry.1", "It needs a pickaxe!", "需要一把镐子！");
        add("info.quarry.2", "Pay attention to your underground builds.", "注意你的地下工事。");
        // 单元 B：标准/极速扫描模式切换（GUI 按钮文案与 tooltip）
        add("info.quarry.scan_mode", "Scan Mode", "扫描模式");
        add("info.quarry.scan_normal", "Normal", "标准");
        add("info.quarry.scan_fast", "Fast", "极速");
        add("info.quarry.scan_normal_tip", "Digs layer by layer; stops automatically when the column is fully mined.", "逐层向下挖掘；整列挖尽后自动停机。");
        add("info.quarry.scan_fast_tip", "Skips air layers to the nearest solid layer; faster progress.", "跳过空气层直达最近实心层，推进更快。");
        add("info.quarry.scan_click", "Click to toggle scan mode", "点击切换扫描模式");
        // 范围显示（Range Display）：有工作生效范围的机器 GUI 切换按钮
        add("info.range_display", "Range Display", "范围显示");
        add("info.range_display_on", "Range: On", "范围: 显示");
        add("info.range_display_off", "Range: Off", "范围: 隐藏");
        add("info.range_display_on_tip", "Showing the working range outline.", "正在显示工作范围线框。");
        add("info.range_display_off_tip", "Working range outline is hidden.", "工作范围线框已隐藏。");
        add("info.range_display_click", "Click to toggle range display", "点击切换范围显示");
        // 范围调节面板（Range Adjustment）：XYZ 半径 / XYZ 偏移
        add("info.adjust.tab", "Range Adjustment", "范围调节");
        add("info.adjust.auto", "Auto", "自动");
        add("info.adjust.range_x", "X Radius", "X半径");
        add("info.adjust.range_y", "Y Radius", "Y半径");
        add("info.adjust.range_z", "Z Radius", "Z半径");
        add("info.adjust.offset_x", "X Offset", "X偏移");
        add("info.adjust.offset_y", "Y Offset", "Y偏移");
        add("info.adjust.offset_z", "Z Offset", "Z偏移");
        add("info.adjust.locked", "Adjustment is taken over by the machine", "调节功能已被机器接管");
        // GuideME 指南书（动态物品，键不在注册表前缀下）
        EN_ENTRIES.put("item.kenergyengineering.guide", "Kenergy Engineering Guide");
        ZH_ENTRIES.put("item.kenergyengineering.guide", "科能工程指南");
        EN_ENTRIES.put("item.kenergyengineering.guide.tooltip", "Open the in-game guide");
        ZH_ENTRIES.put("item.kenergyengineering.guide.tooltip", "打开游戏内指南");
        // 应用工具/武器附魔切换按钮
        add("info.use_enchantments", "Use Enchantments", "应用附魔");
        add("info.use_enchantments_on", "Enchants: On", "附魔: 开启");
        add("info.use_enchantments_off", "Enchants: Off", "附魔: 关闭");
        add("info.use_enchantments_on_tip", "Tool/weapon enchantments (fortune, silk touch, sharpness) are applied.", "应用工具/武器附魔（时运、精准、锋利等）。");
        add("info.use_enchantments_off_tip", "Tool/weapon enchantments are ignored.", "忽略工具/武器附魔。");
        add("info.use_enchantments_click", "Click to toggle enchantment application", "点击切换附魔应用");
        // 熔炼机物品输入均分开关
        add("info.balance_input", "Balance Item Input", "物品输入均分");
        add("info.balance_input_on_tip", "On: incoming items are split evenly across the 3 input lanes.", "已开启：进入的物品在 3 条 lane 的输入槽之间均分。");
        add("info.balance_input_off_tip", "Off: incoming items fill slot 0 first, then the other input lanes.", "已关闭：进入的物品按槽序优先填满槽 0，再依次填入其余输入槽。");
        add("info.balance_input_click", "Click to toggle balanced item input", "点击切换物品输入均分");
        add("info.psionicant.0", "Transforms specific pairs of materials into new items.",
                "将特定的两种材料转化为新的物品。");
        add("info.psionicant.1", "Each recipe requires its own material pairing.",
                "每种产物都需要对应的材料组合。");
        add("info.induction_furnace.0", "The Induction Furnace can be used to make alloys.", "感应炉可以用来制作合金。");
        add("info.induction_furnace.1", "It produces more ingots than hand crafting.", "比你手工做的产量高！");
        add("info.enchantment_flusher.0", "Want to recycle enchantments from items?", "想回收物品上的附魔吗？");
        add("info.enchantment_flusher.1", "There is an easy way: the Enchantment Flusher.", "这有个简单的方法！用祛魔机。");
        add("info.enchantment_flusher.2", "Put in a book or a tool, then just wait.", "放本书，或者工具，然后只要等着就行了。");
        add("info.refiner.0", "Refines fluids into advanced materials.", "精炼流体以产出更高级的材料。");
        add("info.refiner.1", "If you want to progress further, this is essential.", "想在科技上走得更远，这是必不可少的。");
        add("info.matter_condenser.0", "The Matter Condenser condenses liquid Bizarrerie from energy and a catalyst.", "物质结晶器用能量和催化剂凝聚出液态奇异物质。");
        add("info.matter_condenser.1", "The catalyst slot must stay filled - catalysts are consumed while it runs.", "输入槽必须一直有催化剂，运行时会持续消耗。");
        add("info.matter_condenser.2", "Catalysts: iron/copper/gold/nickel dust, Nether Wart, Chorus Fruit, Blaze Powder, Redstone, Glowstone Dust, Mushrooms.", "催化剂：铁/铜/金/镍粉、下界疣、紫颂果、烈焰粉、红石、荧石粉、蘑菇。");
        add("info.matter_condenser.3", "Solidify the liquid in a Refiner to get Bizarrerie.", "把液态产物送进精炼机，即可固化成奇异物质。");
        add("info.matter_condenser.4", "Where do those even come from?", "这些玩意从哪来的？");
        add("info.cell.0", "Stores plenty of energy.", "可以存储大量能量。");
        add("info.cell.1", "It can also charge items.", "另外，它还有能力充能物品。");
    }

    // ── Coolant & new machines ────────────────────────────────────────
    private static void addCoolant() {
        add("info.coolant_progress", "Coolant left", "剩余冷却剂");
        add("info.block_breaker.0", "Breaks the block in front of it.", "破坏机器正面一格的方块。");
        add("info.block_breaker.1", "Place a tool in the left slot; it consumes durability.", "将工具放入左侧槽位，破坏会消耗耐久。");
        add("info.block_former.0", "Places the block in front of it.", "放置机器正面一格的方块。");
        add("info.block_former.1", "Candidates auto-refill the input slot until depleted.", "候选栏会自动补充输入槽，直到候选耗尽。");
        add("info.cooler.0", "Reduces the work time of the machine in front.", "减少正面机器的工作耗时。");
        add("info.cooler.1", "Uses coolant (Ice/Packed Ice/Blue Ice).", "消耗冷却剂（冰/浮冰/蓝冰）。");

        // JEI 冷却剂分类：紧凑三行 + 输入槽 rich tooltip
        add("jei.coolant_interval", "Cooling cycle: %s ticks", "冷却周期: %s tick");
        add("jei.coolant_reduction", "Progress per cycle: %s ticks", "每周期推进: %s tick");
        add("jei.coolant_uses", "Uses per item: %s", "每份可用次数: %s");
        add("jei.coolant_total", "Total progress per item: %s ticks", "每份累计推进: %s tick");
        add("jei.coolant_lifetime", "One item lasts: %s ticks", "一份可持续: %s tick");
        add("jei.coolant_interval_short", "cycle %s t", "周期 %s t");
        add("jei.coolant_reduction_short", "cut %s t", "推进 %s t");
        add("jei.coolant_uses_short", "%s uses", "可用 %s 次");
    }

    // ── Advancements ────────────────────────────────────────────────
    private static void addAdvancements() {
        add("adv.root", "Kenergy Engineering: Retechnicalized", "科能工程:再技术化");
        add("adv.root.0", "And the dream begins.", "梦开始的地方");
        add("adv.copper", "Isn't that copper?", "这不是铜吗？");
        add("adv.copper.0", "Get a copper ore from caves.", "从山洞里搞个铜矿石。");
        add("adv.engine", "Fire Energy", "火力发电");
        add("adv.engine.0", "Craft an Extraction Engine.", "制作萃取发电机。");
        add("adv.compress", "Do not put your hand in there!", "别把手伸里头！");
        add("adv.compress.0", "Craft a Compressor.", "制作压缩机。");
        add("adv.crush", "Double Ores", "双倍矿产");
        add("adv.crush.0", "Craft a Pulverizer and get doubled ores.", "制作粉碎机，然后获得双倍矿物。");
        add("adv.cable", "Where will it go?", "它要去哪？");
        add("adv.cable.0", "Craft some Glass Energy Cables.", "制作一点玻璃能量线缆。");
        add("adv.energy_cell", "Where it will go.", "它要去那。");
        add("adv.energy_cell.0", "Craft an Energy Cell to store energy.", "制作一个玻璃能量单元来储存能量。");
        add("adv.span", "Machine Engineer", "机械工程师");
        add("adv.span.0", "Craft a Spanner to configure machines.", "扳手，它会帮助你调配机器的。");
        add("adv.relic", "Present and Past", "过去与现在");
        add("adv.relic.0", "Get an Upgrade: Shulker Kit, wherever it may be.", "得到一个 升级：潜影组件，无论在哪。");
        add("adv.bizarrerie", "UU?", "UU?");
        add("adv.bizarrerie.0", "Create a Bizarrerie with the Psionicant.", "用灵能处理器制作一个奇异物质。");
        add("adv.psionic", "It Is Not Scientific", "这不科学");
        add("adv.psionic.0", "Craft a Psionicant.", "制作一个灵能处理器。");
    }

    // ── JEI Engine Fuel Tooltips ─────────────────────────────────────
    private static void addJeiEngine() {
        add("jei.base_rate", "Output: %s FE/t", "实际产能: %s FE/t");
        add("jei.engine_rate", "Engine Rating: %s FE/t", "引擎额定: %s FE/t");
        add("jei.rate_multiplier", "Power Modifier: %s×", "功率修正: %s×");
        add("jei.duration_ticks", "Duration: %s ticks", "持续时间: %s tick");
        add("jei.total_energy", "Total Energy: %s FE", "总能量: %s FE");
        add("jei.base_rate_short", "%s FE/t", "%s FE/t");
        add("jei.duration_short", "%s t", "%s t");
        add("jei.total_short", "%s FE", "%s FE");

        // P3: Smelter three JEI category titles
        add("jei.category.smelter_smelting", "Smelter — Smelting", "熔炼机 — 熔炉");
        add("jei.category.smelter_blasting", "Smelter — Blasting", "熔炼机 — 高炉");
        add("jei.category.smelter_smoking", "Smelter — Smoking", "熔炼机 — 烟熏");
    }

    // ── EMI ─────────────────────────────────────────────────────────
    private static void addEmi() {
        // EMI 分类标题使用裸键 emi.category.<ns>.<path>（KERRecipeWidget.titleEmi），不叠加模组前缀。
        addRaw("emi.category.kenergyengineering.pulverizer", "Pulverizer", "粉碎机");
        addRaw("emi.category.kenergyengineering.compressor", "Compressor", "压缩机");
        addRaw("emi.category.kenergyengineering.refiner", "Refiner", "精炼机");
        addRaw("emi.category.kenergyengineering.induction_furnace", "Induction Furnace", "感应炉");
        addRaw("emi.category.kenergyengineering.psionicant", "Psionicant", "灵能处理器");
    }

    // ── Jade 配置界面（key 无 modid 前缀，Jade 约定 config.jade.plugin_<modid>.<uid>）──
    private static void addJade() {
        EN_ENTRIES.put("config.jade.plugin_kenergyengineering.channel_status", "Channel Status");
        ZH_ENTRIES.put("config.jade.plugin_kenergyengineering.channel_status", "频道状态");
        EN_ENTRIES.put("config.jade.plugin_kenergyengineering.pipe_status", "Pipe Status");
        ZH_ENTRIES.put("config.jade.plugin_kenergyengineering.pipe_status", "管道状态");
        EN_ENTRIES.put("config.jade.plugin_kenergyengineering.pipe_pull", "Pipe Output Faces");
        ZH_ENTRIES.put("config.jade.plugin_kenergyengineering.pipe_pull", "管道输出面");
    }

    // ── Config screen (NeoForge ConfigurationScreen) ─────────────────
    private static void addConfig() {
        addRaw("kenergyengineering.configuration.title", "Kenergy Engineering Configuration", "科能工程:再技术化 配置");
        addRaw("kenergyengineering.configuration.section.common", "Common", "通用");
        addRaw("kenergyengineering.configuration.section.client", "Client", "客户端");

        addRaw("kenergyengineering.configuration.client", "Client", "客户端");
        addRaw("kenergyengineering.configuration.client.tooltip",
                "Client-side display options; never affects server behaviour.",
                "客户端显示选项，不影响服务端行为。");
        addRaw("kenergyengineering.configuration.client.showMachineHUD", "Show machine HUD", "显示机器 HUD");
        addRaw("kenergyengineering.configuration.client.showMachineHUD.tooltip",
                "Show the machine information overlay on HUD.", "在 HUD 上显示机器信息栏。");
        addRaw("kenergyengineering.configuration.client.showCableHUD", "Show cable HUD", "显示线缆 HUD");
        addRaw("kenergyengineering.configuration.client.showCableHUD.tooltip",
                "Show the cable network statistics overlay on HUD.", "在 HUD 上显示线缆的能量传输统计。");

        addRaw("kenergyengineering.configuration.machine", "Machines", "机器");
        addRaw("kenergyengineering.configuration.machine.tooltip",
                "Defaults shared by every machine of the same type.",
                "同一类机器共享的默认参数。");
        addRaw("kenergyengineering.configuration.machine.energyMultiplier", "Energy multiplier", "能量倍率");
        addRaw("kenergyengineering.configuration.machine.energyMultiplier.tooltip",
                "Global energy multiplier applied to every machine.", "作用于所有机器的全局能量倍率。");
        addRaw("kenergyengineering.configuration.machine.baseEnergyCapacity", "Base energy capacity", "基础能量容量");
        addRaw("kenergyengineering.configuration.machine.baseEnergyCapacity.tooltip",
                "Base FE buffer of a machine before upgrades.", "升级前机器自身的能量缓冲上限（FE）。");
        addMachineToggleConfig("enableSmelter", "Smelter", "熔炼机");
        addMachineToggleConfig("enablePulverizer", "Pulverizer", "粉碎机");
        addMachineToggleConfig("enableCompressor", "Compressor", "压缩机");
        addMachineToggleConfig("enableRefiner", "Refiner", "精炼机");
        addMachineToggleConfig("enableInductionFurnace", "Induction Furnace", "感应炉");
        addMachineToggleConfig("enablePsionicant", "Psionicant", "灵能处理器");
        addMachineToggleConfig("enableBeacon", "Beacon Simulator", "信标模拟机");
        addMachineToggleConfig("enableMobRipper", "Mob Ripper", "生物啃噬者");
        addMachineToggleConfig("enableQuarry", "Quarry", "采矿场");
        addMachineToggleConfig("enableEnchantmentFlusher", "Enchantment Flusher", "祛魔机");
        addMachineToggleConfig("enableCondenser", "Matter Condenser", "物质结晶器");
        addMachineToggleConfig("enableFarmManager", "Farm Manager", "农场管理机");

        addRaw("kenergyengineering.configuration.energyUnit", "Portable Energy Unit", "便携式能量单元");
        addRaw("kenergyengineering.configuration.energyUnit.tooltip",
                "Charging and output behaviour of Portable Energy Units.",
                "便携式能量单元的充电与输出行为。");
        addRaw("kenergyengineering.configuration.energyUnit.maxEnergy", "Maximum energy", "最大能量");
        addRaw("kenergyengineering.configuration.energyUnit.maxEnergy.tooltip",
                "Base energy stored by one Portable Energy Unit before upgrades (FE).", "单个便携式能量单元升级前的基准储能（FE）。");
        addRaw("kenergyengineering.configuration.energyUnit.chargeRate", "Charge rate (FE/t)", "充电速率（FE/t）");
        addRaw("kenergyengineering.configuration.energyUnit.chargeRate.tooltip",
                "How fast a Portable Energy Unit charges other items.", "便携式能量单元给其它物品充能的速率。");
        addRaw("kenergyengineering.configuration.energyUnit.inputRate", "Input rate (FE/t)", "输入速率（FE/t）");
        addRaw("kenergyengineering.configuration.energyUnit.inputRate.tooltip",
                "Energy accepted per tick from outside.", "每 tick 可从外部接收的能量上限。");
        addRaw("kenergyengineering.configuration.energyUnit.outputRate", "Output rate (FE/t)", "输出速率（FE/t）");
        addRaw("kenergyengineering.configuration.energyUnit.outputRate.tooltip",
                "Energy emitted per tick to outside.", "每 tick 可向外部输出的能量上限。");
        addRaw("kenergyengineering.configuration.energyUnit.chargingDefault", "Charging mode by default", "默认充电模式");
        addRaw("kenergyengineering.configuration.energyUnit.chargingDefault.tooltip",
                "Initial mode of a newly crafted Portable Energy Unit.", "新制作的便携式能量单元的初始模式。");

        addRaw("kenergyengineering.configuration.farm", "Farm Manager", "农场管理机");
        addRaw("kenergyengineering.configuration.farm.tooltip",
                "Block lists the Farm Manager harvests.", "农场管理机识别的作物方块列表。");
        addRaw("kenergyengineering.configuration.farm.bushCrops", "Bush crop blocks", "灌木状作物");
        addRaw("kenergyengineering.configuration.farm.bushCrops.tooltip",
                "Block IDs harvested as bushes (multi-tile crops) instead of by age.",
                "按灌木整体收获（而非按生长阶段）的作物方块 id 列表。");

        addRaw("kenergyengineering.configuration.compat", "Neighbour mod compatibility", "邻居模组兼容");
        addRaw("kenergyengineering.configuration.compat.tooltip",
                "Which compat sources are active, and which mod provides a shared material.",
                "哪些兼容来源生效，同种材料由哪个模组提供。");
        addRaw("kenergyengineering.configuration.compat.disabledSources", "Disabled compat sources", "关闭的兼容来源");
        addRaw("kenergyengineering.configuration.compat.disabledSources.tooltip",
                "Sources whose compat recipes are dropped at load time and hidden in JEI, e.g. enderio_evolution.",
                "列出的来源其兼容配方在加载期整体消失，JEI 也不再显示，例如 enderio_evolution。");
        addRaw("kenergyengineering.configuration.compat.providerPriority", "Material provider priority", "材料归属优先级");
        addRaw("kenergyengineering.configuration.compat.providerPriority.tooltip",
                "Best first. Decides which mod owns an item when several mods ship the same material (ore chain, alloys). A switched-off source is skipped here too.",
                "从优到劣排列。同一种材料（矿石链、合金）由列表中最先「已加载且未被关闭」的模组提供。");

        addRaw("kenergyengineering.configuration.panelAnimation", "Panel Animation", "面板动画");
        addRaw("kenergyengineering.configuration.panelAnimation.tooltip",
                "Expand/collapse animation of the config and upgrade panels.",
                "配置面板与升级面板的展开、收起动画。");
        addRaw("kenergyengineering.configuration.panelAnimation.enabled", "Enable panel animation", "启用面板展开动画");
        addRaw("kenergyengineering.configuration.panelAnimation.enabled.tooltip",
                "Animate the config & upgrade panels expanding/collapsing. Disable for instant toggle.",
                "配置面板与升级面板展开/收起时播放动画。关闭后立即展开/收起（无动画）。");
        addRaw("kenergyengineering.configuration.panelAnimation.speed", "Common panel speed (px/tick)", "通用面板速度（像素/tick）");
        addRaw("kenergyengineering.configuration.panelAnimation.speed.tooltip",
                "Expand/collapse speed shared by all panels. Higher = faster. Per-panel override takes precedence when nonzero.",
                "所有展开面板共用的展开/收起速度，数值越大越快。面板独立速度非 0 时优先生效。");
        addRaw("kenergyengineering.configuration.panelAnimation.upgradeSpeed", "Upgrade panel speed override (px/tick)", "升级面板独立速度（像素/tick）");
        addRaw("kenergyengineering.configuration.panelAnimation.upgradeSpeed.tooltip",
                "Speed override for the upgrade panel only. 0 = use common speed.",
                "仅升级面板使用的独立展开/收起速度，0 = 使用通用面板速度。");
    }

    private static void addMachineToggleConfig(String path, String en, String cn) {
        addRaw("kenergyengineering.configuration.machine." + path, "Enable the " + en, "启用" + cn);
        addRaw("kenergyengineering.configuration.machine." + path + ".tooltip",
                "Whether the " + en + " is available.", cn + "是否可用。");
    }

    private static void addRaw(String key, String en, String cn) {
        EN_ENTRIES.put(key, en);
        ZH_ENTRIES.put(key, cn);
    }

    // ════════════════════════════════════════════════════════════════
    // Internal helpers
    // ════════════════════════════════════════════════════════════════

    /** Add a translation entry prefixed with {@code kenergyengineering.}. */
    private static void add(String suffix, String en, String cn) {
        EN_ENTRIES.put(KER.MOD_ID + "." + suffix, en);
        ZH_ENTRIES.put(KER.MOD_ID + "." + suffix, cn);
    }

    private KERLangHandler() {}
}
