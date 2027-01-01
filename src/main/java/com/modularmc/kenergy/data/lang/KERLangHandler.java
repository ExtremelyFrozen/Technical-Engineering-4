package com.modularmc.kenergy.data.lang;

import com.modularmc.kenergy.KER;
import com.modularmc.kenergy.common.data.KERBlocks;
import com.modularmc.kenergy.common.data.KERItems;
import com.modularmc.kenergy.config.KERConfig;

import net.neoforged.neoforge.common.ModConfigSpec;

import com.tterrag.registrate.providers.RegistrateLangProvider;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class KERLangHandler {

    public static final java.util.LinkedHashMap<String, String> ZH_ENTRIES = new java.util.LinkedHashMap<>();

    public static void init(RegistrateLangProvider provider) {
        // 裸键（kenergyengineering.xxx）与 item./block. 前缀键同值；
        // Registrate 的 .lang() 只生成前缀键，裸键在此补充。
        KERItems.EN_NAMES.forEach((id, en) -> provider.add(KER.MOD_ID + "." + id, en));
        KERBlocks.EN_NAMES.forEach((id, en) -> provider.add(KER.MOD_ID + "." + id, en));

        addDirections(provider);
        addCommon(provider);
        addChannel(provider);
        addUpgradeTips(provider);
        addSpannerInfo(provider);
        addMachineInfo(provider);
        addAdvancements(provider);
        addEmi(provider);
        addJei(provider);
        addConfig(provider);
        addGuide(provider);
        verifyTranslationKeys();
    }

    private static void addDirections(RegistrateLangProvider provider) {
        addRaw(provider, "kenergyengineering.dire.down", "Down", "底侧");
        addRaw(provider, "kenergyengineering.dire.up", "Up", "顶侧");
        addRaw(provider, "kenergyengineering.dire.north", "North", "北侧");
        addRaw(provider, "kenergyengineering.dire.south", "South", "南侧");
        addRaw(provider, "kenergyengineering.dire.west", "West", "西侧");
        addRaw(provider, "kenergyengineering.dire.east", "East", "东侧");
        addRaw(provider, "kenergyengineering.dire.front", "Front", "前侧");
        addRaw(provider, "kenergyengineering.dire.back", "Back", "后侧");
        addRaw(provider, "kenergyengineering.dire.left", "Left", "左侧");
        addRaw(provider, "kenergyengineering.dire.right", "Right", "右侧");
    }

    private static void addCommon(RegistrateLangProvider provider) {
        // 线缆规格：数值来自 CableTier，由 CableBlockItem 拼进 tooltip
        add(provider, "cable.tooltip.rate", "Transfer: %s FE/t", "传输速率：%s FE/t");
        add(provider, "cable.tooltip.buffer", "Buffer: %s FE", "能量缓冲：%s FE");
        add(provider, "cable.tooltip.infinite", "Infinite", "无限");
        add(provider, "not_consumed", "Not consumed", "不消耗");
        add(provider, "shift", "Press [SHIFT] to see more", "按住 [SHIFT] 查看更多信息");
        add(provider, "info.too_much_upgrades", "This machine has too many upgrades!", "这台机器的升级组件太多了！");
        add(provider, "info.not_support_upgrade", "This machine does not support this upgrade!", "这台机器不支持这个升级！");
        add(provider, "info.upgrade_successfully", " installed successfully.", " 安装成功。");
        add(provider, "key.c", "Change Holding Item Mode", "切换手持物品模式");
        add(provider, "locked_slot", "This slot has not been unlocked yet.", "未解锁槽位");
        add(provider, "energy_capacity.charging_on", "Charging enabled", "全身充能已开启");
        add(provider, "energy_capacity.charging_off", "Charging disabled", "全身充能已关闭");
        add(provider, "energy_capacity.tooltip.storage", "Storage: ", "存储：");
        add(provider, "energy_capacity.tooltip.charging", "Full-body charging: ", "全身充能：");
        add(provider, "energy_capacity.tooltip.enabled", "Enabled", "启用");
        add(provider, "energy_capacity.tooltip.disabled", "Disabled", "禁用");
        // 按键键名由游戏直接查表，不经 MOD_ID 前缀；必须用 addRaw，避免再叠加一层 kenergyengineering.。
        addRaw(provider, KER.KEY_CATEGORY, "Kenergy Engineering Retechnicalized", "科能工程:再技术化");
        addRaw(provider, KER.KEY_TOGGLE_CHARGE, "Toggle Portable Energy Unit Charging", "切换便携式能量单元充能");
        addRaw(provider, KER.KEY_OPEN_UNIT, "Open Portable Device Config", "打开便携式设备配置界面");
    }

    private static void addChannel(RegistrateLangProvider provider) {
        // 末影箱模式 UI：频道目录 + 创建/接入/退出；删除（仅空频道）
        add(provider, "channel.create", "Create", "创建");
        add(provider, "channel.leave", "Leave", "退出");
        add(provider, "channel.current", "Current: ", "当前频道: ");
        add(provider, "channel.delete", "Delete", "删除");
        add(provider, "channel.none", "(none)", "(无)");
        // 公开/私有频道可见性：右侧切换按钮 tooltip 与频道条目状态提示
        add(provider, "channel.visibility.title", "Channel visibility", "频道可见性");
        add(provider, "channel.visibility.public", "Public", "公开");
        add(provider, "channel.visibility.private", "Private", "私有");
        add(provider, "channel.visibility.only_owner", "Only the channel owner can change this", "仅频道所有者可切换");
        add(provider, "channel.visibility.create_hint", "Sets the visibility of the next channel you create", "决定下一个新建频道的可见性");
        add(provider, "channel.visibility.switch_hint", "Click to toggle public/private", "点击切换公开/私有");
        // 操作区「当前频道」紧凑显示
        add(provider, "channel.not_joined", "Not joined", "未接入");
        // Jade 集成：频道接入状态高亮
        add(provider, "channel.jade.joined", "Joined: %s", "已接入: %s");
        add(provider, "channel.jade.not_joined", "Not joined to a channel", "未接入频道");
        // Jade 集成：管道过滤模式（PipeJadeProvider）
        add(provider, "pipe.filter.whitelist", "Whitelist", "白名单");
        add(provider, "pipe.filter.blacklist", "Blacklist", "黑名单");
        add(provider, "channel", "Channel", "频道");
        // Jade 集成：管道自动抽取面（ker 体系连接面单一形态，Jade 辅助显示 PULL 面）
        add(provider, "jade.auto_extract", "Output faces: %s", "输出面：%s");

        // 频道连接器（ChannelConnectorItem，配置复制/应用工具）
        add(provider, "channel_connector.copied", "Copied channel configuration", "已复制频道面配置");
        add(provider, "channel_connector.applied", "Applied channel configuration", "已应用频道面配置");
        add(provider, "channel_connector.applied_join_failed", "Face config applied, but failed to join channel", "面配置已应用，但频道接入失败");
        add(provider, "channel_connector.cleared", "Cleared channel configuration", "已清空频道面配置");
        add(provider, "channel_connector.invalid_config", "Invalid channel configuration data", "频道面配置数据无效");
        add(provider, "channel_connector.0", "Sneak + right-click a channel: copy config", "潜行 + 右键频道：复制配置");
        add(provider, "channel_connector.1", "Sneak + right-click again: apply config", "再次潜行 + 右键：应用配置");
        add(provider, "channel_connector.2", "Sneak + right-click elsewhere: clear config", "潜行 + 右键其他位置：清空配置");
    }

    private static void addUpgradeTips(RegistrateLangProvider provider) {
        // 通用格式键（跨升级共享，UpgradeTooltipFormatter 消费）。
        // 术语口径：卡面只写真正被声明的量——运行速度（+N）、运行耗时（±n%）、
        // 运行功率（FE/t）、并行运行数。没有变化的维度不生成整行；
        // 速度与耗时是两条独立通道（每 tick 推进几格 / 配方有多长），两张卡各写各的行；
        // 完成一次配方的耗电是功率与耗时的乘积，作为派生量不设词条。
        // 数值写法：运行速度是自然数增量（+1 / +2 / +3），其余倍率是整数 xN 或百分比（+20% / -25%）。
        add(provider, "upgrade_tip.batch.add", "Parallel runs %s", "并行运行 %s");
        add(provider, "machine_disabled", "This machine is disabled by the server config or data pack", "这台机器已被服务端配置或数据包禁用");
        add(provider, "upgrade_tip.photosyn.fe", "Photosynthetic power %s FE/t", "光合供能 %s FE/t");
        add(provider, "upgrade_tip.range.mult", "Working radius x%s", "工作范围半径 x%s");
        add(provider, "upgrade_tip.potion.amplifier", "Potion effect level %s", "药水效果等级 %s");
        add(provider, "upgrade_tip.unknown.0", "Unknown upgrade", "未知升级组件");
        add(provider, "upgrade_tip.global.multiply", "Global multiplier x%s", "全局倍率 x%s");
        add(provider, "upgrade_tip.run.speed", "Run speed %s", "运行速度 %s");
        add(provider, "upgrade_tip.run.duration", "Run duration %s", "运行耗时 %s");
        add(provider, "upgrade_tip.run.power", "Power %s", "运行功率 %s");
        // 容量通道：卡片写整数倍率，实际容量还要再乘全局倍率 k。
        add(provider, "upgrade_tip.storage.energy", "Energy capacity %s", "储能容量 %s");
        add(provider, "upgrade_tip.storage.fluid", "Fluid capacity %s", "储液容量 %s");
        add(provider, "upgrade_slot", "Upgrade Slot", "升级槽位");

        // === 各升级标题（.0）与纯文本行 ===
        add(provider, "augmented_levelup.0", "In machines:", "在机器中：");
        add(provider, "powered_levelup.0", "In machines:", "在机器中：");
        add(provider, "relic_levelup.0", "In machines:", "在机器中：");
        add(provider, "photosyn_levelup.0", "In machines:", "在机器中：");
        add(provider, "photosyn_levelup.4", "Only works under open sky", "仅在露天时生效");
        add(provider, "photosyn_levelup.5", "Requires daytime and clear weather", "需要白天且无雨");
        add(provider, "range_levelup.0", "In effect machines:", "在功能性机器中：");
        add(provider, "blast_levelup.0", "In smelter:", "在熔炼机中：");
        add(provider, "blast_levelup.1", "Enables Blast Furnace smelting", "启用高炉配方");
        add(provider, "smoke_levelup.0", "In smelter:", "在熔炼机中：");
        add(provider, "smoke_levelup.1", "Enables Smoker smelting", "启用烟熏配方");
        add(provider, "potion_levelup.0", "In beacon simulator:", "在信标模拟机中：");
        add(provider, "ice_levelup.0", "In quarry:", "在采矿场中：");
        add(provider, "ice_levelup.1", "Quarry mode: Ice", "采矿场模式：冰块");
        add(provider, "magma_levelup.0", "In quarry:", "在采矿场中：");
        add(provider, "magma_levelup.1", "Quarry mode: Magma", "采矿场模式：岩浆");
        add(provider, "mineral_levelup.0", "In quarry:", "在采矿场中：");
        add(provider, "mineral_levelup.1", "Quarry mode: Mineral", "采矿场模式：矿物");
        add(provider, "knowledge_levelup.0", "In smelter:", "在熔炼机中：");
        add(provider, "knowledge_levelup.1", "Produces liquid XP while smelting", "熔炼时产出液态经验");
        add(provider, "knowledge_levelup.2", "XP rate: 1 mB per 10 ticks", "经验产率：每 10 tick 1 mB");
        add(provider, "efficiency_levelup.0", "In machines:", "在机器中：");
        add(provider, "efficiency_levelup_2.0", "In machines:", "在机器中：");
        add(provider, "efficiency_levelup_3.0", "In machines:", "在机器中：");
        add(provider, "parallel_levelup.0", "In machines:", "在机器中：");
        add(provider, "parallel_levelup_2.0", "In machines:", "在机器中：");
        add(provider, "parallel_levelup_3.0", "In machines:", "在机器中：");
        add(provider, "duration_levelup.0", "In machines:", "在机器中：");
        add(provider, "duration_levelup_2.0", "In machines:", "在机器中：");
        add(provider, "duration_levelup_3.0", "In machines:", "在机器中：");
        add(provider, "speed_levelup.0", "In machines:", "在机器中：");
        add(provider, "speed_levelup_2.0", "In machines:", "在机器中：");
        add(provider, "speed_levelup_3.0", "In machines:", "在机器中：");
        add(provider, "energy_expand_levelup.0", "In machines:", "在机器中：");
        add(provider, "energy_expand_levelup_2.0", "In machines:", "在机器中：");
        add(provider, "energy_expand_levelup_3.0", "In machines:", "在机器中：");
        add(provider, "fluid_expand_levelup.0", "In machines:", "在机器中：");
        add(provider, "fluid_expand_levelup_2.0", "In machines:", "在机器中：");
        add(provider, "fluid_expand_levelup_3.0", "In machines:", "在机器中：");
        add(provider, "stream_levelup.0", "In machines:", "在机器中：");
        add(provider, "stream_levelup.1", "Currently has no effect", "目前无实际效果");
        add(provider, "press_levelup.0", "In pulverizer:", "在粉碎机中：");
        add(provider, "press_levelup.1", "Byproduct chance ×50%", "副产概率 ×50%");
        add(provider, "press_levelup.2", "Byproduct output ×3", "副产物产出量 ×3");
        add(provider, "filter_levelup.0", "In pulverizer:", "在粉碎机中：");
        add(provider, "filter_levelup.1", "Byproduct chance ×200% (max 100%)", "副产概率 ×200%（最高 100%）");
        add(provider, "oddgrowth_levelup.0", "In farm manager:", "在农场管理机中：");
        add(provider, "oddgrowth_levelup.1", "Grows 1 random crop within 8 blocks", "催生周围 8 格内随机 1 株作物");
        add(provider, "oddgrowth_levelup.2", "Growth +1 stage", "生长 +1 阶段");
        add(provider, "resprout_levelup.0", "In farm manager:", "在农场管理机中：");
        add(provider, "resprout_levelup.1", "Reseed chance +25%", "复种概率 +25%");
        add(provider, "resprout_levelup.2", "Plants into 4 nearby empty farmland", "种植到周围 4 格空耕地");
        add(provider, "resprout_levelup.3", "No seed cost", "不消耗种子");
    }

    private static void addSpannerInfo(RegistrateLangProvider provider) {
        add(provider, "info.spanner.dire.energy", "Energy Transfer: ", "能量传输: ");
        add(provider, "info.spanner.dire.item", "Item Transfer: ", "物品传输: ");
        add(provider, "info.spanner.dire.redstone", "Redstone Mode: ", "红石模式: ");
        add(provider, "info.spanner.work_radius", "Work Radius: ", "工作半径: ");
        add(provider, "info.spanner.bind_pos", "Bound Position: ", "绑定坐标: ");
        add(provider, "info.spanner.mode", "Mode: ", "模式:");
        add(provider, "info.mode.0", "Energy", "能量");
        add(provider, "info.mode.1", "Item", "物品");
        add(provider, "info.mode.2", "Redstone", "红石");
        add(provider, "info.mode.3", "Binding", "绑定");
        add(provider, "info.mode.4", "Destroy", "拆除");
        // 进度条 / 燃料条读数：加工条给「已推进刻度 / 配方耗时刻度」（每 tick 按 N 跳格，不除 N），
        // 燃料条给「已消耗 tick / 持续时间 tick」。
        add(provider, "info.progress_ticks", "%s / %s tick", "%s / %s tick");
        add(provider, "info.fuel_ticks", "%s / %s tick", "%s / %s tick");
        add(provider, "spanner.0", "Right-click a machine to rotate", "右键机器旋转");
        add(provider, "spanner.1", "Sneak + right-click a machine to dismantle", "潜行 + 右键拆卸机器");
        add(provider, "spanner.2", "Keeps contents and upgrades when dismantled", "拆下后保留内部物品与升级");
        add(provider, "connection_mode", "Pipe connection mode", "管道连接模式");
        add(provider, "connection_mode.none", "Disconnected", "断开");
        add(provider, "connection_mode.normal", "Connected", "连接");
        add(provider, "connection_mode.push", "Input", "输入");
        add(provider, "connection_mode.pull", "Output (active pull)", "输出（主动抽取）");
        add(provider, "connection_mode.device_none", "Disabled", "禁用");
        add(provider, "connection_mode.device_normal", "None", "无");
        add(provider, "connection_mode.pipe_none", "Disconnected", "断开");
        add(provider, "connection_mode.pipe_normal", "Connected", "连接");
    }

    private static void addMachineInfo(RegistrateLangProvider provider) {
        add(provider, "info.front", "Front", "前侧");
        add(provider, "info.back", "Back", "后侧");
        add(provider, "info.left", "Left", "左侧");
        add(provider, "info.right", "Right", "右侧");
        add(provider, "info.up", "Up", "顶侧");
        add(provider, "info.down", "Down", "底侧");
        add(provider, "info.energy", "Energy", "能量");
        add(provider, "info.item", "Item", "物品");
        add(provider, "info.fluid", "Fluid", "流体");
        add(provider, "info.bar_mode", "Face Config ", "面配置 ");
        add(provider, "info.in", "Active Input", "主动输入");
        add(provider, "info.out", "Active Output", "主动输出");
        add(provider, "info.both_in_out", "Active Input/Output", "主动输入/输出");
        add(provider, "info.be_in", "Input", "输入");
        add(provider, "info.be_out", "Output", "输出");
        add(provider, "info.both", "Input/Output", "输入/输出");
        add(provider, "info.none", "None", "无");
        add(provider, "info.off", "Off", "禁用");
        add(provider, "info.active_on", "Enabled", "已开启");
        add(provider, "info.active_off", "Disabled", "已关闭");
        add(provider, "info.face_clear", "Clear", "清空");
        add(provider, "info.low", "Low", "低电平");
        add(provider, "info.high", "High", "高电平");
        add(provider, "info.bar_ideas", "Information ", "信息 ");
        add(provider, "info.bar_redstone", "Redstone Control ", "红石控制 ");
        add(provider, "info.bar_control", "Face Config ", "面配置 ");
        add(provider, "info.bar_energy", "Power ", "功率");
        add(provider, "info.bar_upgrade", "Upgrades ", "升级 ");
        add(provider, "info.bar_energy_use", "Current FE/t: ", "当前 FE/t: ");
        add(provider, "info.bar_energy_use_max", "Peak FE/t: ", "峰值 FE/t: ");
        // 采石场扫描模式切换（小按钮无文字，仅 tooltip）
        add(provider, "info.quarry.scan_mode", "Scan Mode", "扫描模式");
        add(provider, "info.quarry.scan_normal_tip", "Mines layer by layer; stops when the column is mined out", "逐层向下挖掘，挖尽整列后停机");
        add(provider, "info.quarry.scan_fast_tip", "Skips air layers to the nearest solid layer", "跳过空气层，直达最近的实心层");
        add(provider, "info.quarry.scan_click", "Click to toggle scan mode", "点击切换扫描模式");
        // 范围显示切换按钮（rangeDisplayToggleButton）
        add(provider, "info.range_display", "Range Display", "范围显示");
        add(provider, "info.range_display_on_tip", "Shows the working range outline", "正在显示工作范围线框");
        add(provider, "info.range_display_off_tip", "Hides the working range outline", "工作范围线框已隐藏");
        add(provider, "info.range_display_click", "Click to toggle the range outline", "点击切换范围显示");
        // 范围调节面板：大按钮 tooltip + 六行标签（12 个小加减钮与关闭钮不带 tooltip）
        add(provider, "info.adjust.tab", "Range Adjustment", "范围调节");
        add(provider, "info.adjust.range_x", "X Radius", "X半径");
        add(provider, "info.adjust.range_y", "Y Radius", "Y半径");
        add(provider, "info.adjust.range_z", "Z Radius", "Z半径");
        add(provider, "info.adjust.offset_x", "X Offset", "X偏移");
        add(provider, "info.adjust.offset_y", "Y Offset", "Y偏移");
        add(provider, "info.adjust.offset_z", "Z Offset", "Z偏移");
        // 只读行的数值位：Y 由设备自动接管（采矿场到自身下方 / 信标全高）
        add(provider, "info.adjust.auto", "Auto", "自动");
        add(provider, "info.adjust.locked", "Adjustment is taken over by the machine", "调节功能已被机器接管");
        // 应用工具/武器附魔切换按钮（useEnchantmentsToggleButton）
        add(provider, "info.use_enchantments", "Use Enchantments", "应用附魔");
        add(provider, "info.use_enchantments_on_tip", "Applies tool and weapon enchantments", "应用工具与武器的附魔");
        add(provider, "info.use_enchantments_off_tip", "Ignores tool and weapon enchantments", "忽略工具与武器的附魔");
        add(provider, "info.use_enchantments_click", "Click to toggle enchantment use", "点击切换附魔应用");
        // 熔炼机物品输入均分开关
        add(provider, "info.balance_input", "Balance Item Input", "物品输入均分");
        add(provider, "info.balance_input_on_tip", "Incoming items split evenly across the 3 input slots", "进入的物品平均分到 3 个输入槽");
        add(provider, "info.balance_input_off_tip", "Incoming items fill slot 0, then the rest", "物品优先填入第 1 个输入槽，再填其余槽位");
        add(provider, "info.balance_input_click", "Click to toggle balanced input", "点击切换物品输入均分");
        // Jade 配置界面（Jade 约定 config.jade.plugin_<modid>.<uid>，不加 modid 前缀）
        addRaw(provider, "config.jade.plugin_kenergyengineering.channel_status", "Channel Status", "频道状态");
        addRaw(provider, "config.jade.plugin_kenergyengineering.pipe_status", "Pipe Status", "管道状态");
        addRaw(provider, "config.jade.plugin_kenergyengineering.pipe_pull", "Pipe Output Faces", "管道输出面");
        add(provider, "info.smelter.0", "Uses energy for smelting", "使用能量熔炼");
        add(provider, "info.smelter.1", "Faster than a vanilla Furnace", "速度快于原版熔炉");
        add(provider, "info.smelter.2", "More stored energy speeds it up", "储能越多，运行越快");
        add(provider, "info.pulverizer.0", "Crushes ores into dust for higher yield", "粉碎矿石成粉，提高产量");
        add(provider, "info.pulverizer.1", "Also processes Blaze Rods and Bones", "也可处理烈焰棒与骨头");
        add(provider, "info.pulverizer.2", "Stone → Gravel → Sand → Dirt", "石头 → 砂砾 → 沙子 → 泥土");
        add(provider, "info.compressor.0", "Turns ingots into plates", "将金属锭压成金属板");
        add(provider, "info.compressor.1", "Handles compression recipes", "处理压缩类配方");
        add(provider, "info.energy_cell.0", "Stores a large amount of FE", "可存储大量 FE");
        add(provider, "info.energy_cell.1", "Can charge items", "可为物品充能");
        add(provider, "info.mob_ripper.0", "Damages mobs in range", "攻击范围内的生物");
        add(provider, "info.mob_ripper.1", "Collects their drops", "自动收集掉落物");
        add(provider, "info.mob_ripper.2", "Accepts a weapon; enchantments apply", "可放武器，附魔会生效");
        add(provider, "info.beacon_simulator.0", "Gives nearby players the potion effect", "为附近玩家施加药水效果");
        add(provider, "info.beacon_simulator.1", "Uses a potion item as the template", "放入药水作为效果模板");
        add(provider, "info.beacon_simulator.2", "Range scales with tier", "范围随等级提升");
        add(provider, "info.beacon_simulator.3", "Consumes energy while running", "运行消耗能量");
        add(provider, "info.farm_manager.0", "Plants seeds and harvests mature crops", "自动播种并收获成熟作物");
        add(provider, "info.farm_manager.1", "Default area: 9×9", "默认区域：9×9");
        add(provider, "info.farm_manager.2", "Range can be adjusted in the GUI", "范围可在界面中调节");
        add(provider, "info.engine_extraction.0", "Burns fuel to generate FE", "燃烧燃料发电");
        add(provider, "info.engine_extraction.1", "Accepts common furnace fuels", "接受常见熔炉燃料");
        add(provider, "info.engine_metal.0", "Burns metal ingots to generate FE", "燃烧金属锭发电");
        add(provider, "info.engine_metal.1", "Netherite yields the most energy", "下界合金产能最高");
        add(provider, "info.engine_biomass.0", "Burns plant items to generate FE", "燃烧植物发电");
        add(provider, "info.engine_biomass.1", "Accepts leaves, logs and more", "接受树叶、原木等植物");
        add(provider, "info.engine_solar.0", "Generates FE from sunlight", "利用阳光发电");
        add(provider, "info.engine_solar.1", "Requires open sky", "需要露天");
        add(provider, "info.engine_solar.2", "Only works in daytime, clear weather", "仅白天且无雨时运行");
        add(provider, "info.quarry.0", "Mines blocks in its working range", "开采工作范围内的方块");
        add(provider, "info.quarry.1", "Has 3 tool slots", "共有 3 个工具槽");
        add(provider, "info.quarry.2", "Normal tools consume durability", "普通工具会消耗耐久");
        add(provider, "info.quarry.3", "FE/AE tools are charged by the machine", "FE/AE 工具由机器充能");
        add(provider, "info.quarry.4", "Tool enchantments apply", "工具附魔会生效");
        add(provider, "info.quarry.5", "Adjust range and offsets in the GUI", "范围与偏移可在界面中调节");
        add(provider, "info.psionicant.0", "Runs Psionicant recipes", "执行灵能配方");
        add(provider, "info.psionicant.1", "Each recipe needs its material pair", "每种配方需要对应材料组合");
        add(provider, "info.induction_furnace.0", "Makes alloys", "用于制作合金");
        add(provider, "info.induction_furnace.1", "Higher ingot yield than crafting", "锭产量高于手动合成");
        add(provider, "info.enchantment_flusher.0", "Removes enchantments from items", "解除物品上的附魔");
        add(provider, "info.enchantment_flusher.1", "Produces liquid XP", "产出液态经验");
        add(provider, "info.enchantment_flusher.2", "Accepts enchanted books and tools", "接受附魔书与附魔工具");
        add(provider, "info.refiner.0", "Refines fluids into advanced materials", "精炼流体，产出高级材料");
        add(provider, "info.refiner.1", "Solidifies liquid Bizarrerie", "可将液态奇异物质固化");
        add(provider, "info.matter_condenser.0", "Condenses liquid Bizarrerie", "凝聚液态奇异物质");
        add(provider, "info.matter_condenser.1", "Consumes FE and a catalyst", "消耗能量与催化剂");
        add(provider, "info.matter_condenser.2", "Catalyst is consumed while running", "运行时持续消耗催化剂");
        add(provider, "info.matter_condenser.3", "Catalysts:", "可用催化剂：");
        add(provider, "info.matter_condenser.4", "See the Matter Condenser Catalysts JEI page", "完整列表见物质结晶器催化剂 JEI 页");
        add(provider, "info.matter_condenser.5", "Missing catalyst pauses progress without resetting", "缺少催化剂时暂停，进度不会清零");
        add(provider, "info.matter_condenser.6", "Refill catalyst to continue from the same point", "补入催化剂后从原进度继续");
        add(provider, "info.matter_condenser.7", "Refine the liquid to obtain Bizarrerie", "送入精炼机可固化为奇异物质");
        // 能量单元旧语言键，保留用于第三方兼容。
        add(provider, "info.cell.0", "Stores a large amount of FE", "可存储大量 FE");
        add(provider, "info.cell.1", "Can charge items", "可为物品充能");
        // 新机器信息文案
        add(provider, "info.block_breaker.0", "Breaks the block in front", "破坏正面一格的方块");
        add(provider, "info.block_breaker.1", "Uses the tool in the left slot", "使用左侧工具槽中的工具");
        add(provider, "info.block_breaker.2", "Damages the tool on each block", "每次破坏消耗工具耐久");
        add(provider, "info.block_breaker.3", "FE/AE tools are charged by the machine", "FE/AE 工具由机器充能");
        add(provider, "info.block_former.0", "Places a block in front", "在正面一格放置方块");
        add(provider, "info.block_former.1", "Candidates auto-refill the input slot", "候选栏会自动补充输入槽");
        add(provider, "info.cooler.0", "Speeds up the machine in front", "加速正前方的机器");
        add(provider, "info.cooler.1", "Consumes Ice, Packed Ice or Blue Ice", "消耗冰、浮冰或蓝冰");
        add(provider, "info.coolant_progress", "Coolant left", "剩余冷却剂");
    }

    private static void addAdvancements(RegistrateLangProvider provider) {
        add(provider, "adv.root", "Kenergy Engineering Retechnicalized", "科能工程:再技术化");
        add(provider, "adv.root.0", "And the dream begins.", "梦开始的地方");
        add(provider, "adv.copper", "Isn't that copper?", "这不是铜吗？");
        add(provider, "adv.copper.0", "Get a copper ore from caves.", "从山洞里搞个铜矿石。");
        add(provider, "adv.engine", "Fire Energy", "火力发电");
        add(provider, "adv.engine.0", "Craft an Extraction Engine.", "制作萃取引擎。");
        add(provider, "adv.compress", "Do not put your hand in there!", "别把手伸里头！");
        add(provider, "adv.compress.0", "Craft a Compressor.", "制作压缩机。");
        add(provider, "adv.crush", "Double Ores", "双倍矿产");
        add(provider, "adv.crush.0", "Craft a Pulverizer and get doubled ores.", "制作粉碎机，然后获得双倍矿物。");
        add(provider, "adv.cable", "Where will it go?", "它要去哪？");
        add(provider, "adv.cable.0", "Craft some Glass Energy Cables.", "制作一点玻璃能量线缆。");
        add(provider, "adv.energy_cell", "Where it will go.", "它要去那。");
        add(provider, "adv.energy_cell.0", "Craft an Energy Cell to store energy.", "制作一个能量单元来储存能量。");
        add(provider, "adv.span", "Machine Engineer", "机械工程师");
        add(provider, "adv.span.0", "Craft a Spanner to configure machines.", "扳手，它会帮助你调配机器的。");
        add(provider, "adv.relic", "Present and Past", "过去与现在");
        add(provider, "adv.relic.0", "Get an Upgrade: Shulker Kit, wherever it may be.", "得到一个 升级：潜影组件，无论在哪。");
        add(provider, "adv.bizarrerie", "UU?", "UU?");
        add(provider, "adv.bizarrerie.0", "Create a Bizarrerie with the Psionicant.", "用灵能处理器制作一个奇异物质。");
        add(provider, "adv.psionic", "It Is Not Scientific", "这不科学");
        add(provider, "adv.psionic.0", "Craft a Psionicant.", "制作一个灵能处理器。");
    }

    private static void addEmi(RegistrateLangProvider provider) {
        // EMI 分类标题使用裸键 emi.category.<ns>.<path>（KERRecipeWidget.titleEmi），不叠加模组前缀。
        addRaw(provider, "emi.category.kenergyengineering.pulverizer", "Pulverizer", "粉碎机");
        addRaw(provider, "emi.category.kenergyengineering.compressor", "Compressor", "压缩机");
        addRaw(provider, "emi.category.kenergyengineering.refiner", "Refiner", "精炼机");
        addRaw(provider, "emi.category.kenergyengineering.induction_furnace", "Induction Furnace", "感应炉");
        addRaw(provider, "emi.category.kenergyengineering.psionicant", "Psionicant", "灵能处理器");
    }

    private static void addJei(RegistrateLangProvider provider) {
        // JEI 引擎燃料信息：引擎额定 × 配方修正 = 实际 FE/t，配方另行给出持续时间
        // 时间单位口径：完整文案（jei.duration_ticks / jei.coolant_* / info.*_ticks）用 tick；
        // 紧凑读数（*_short）统一用 t，与 FE/t 的 t 同义。
        add(provider, "jei.base_rate", "Output: %s FE/t", "实际产能: %s FE/t");
        add(provider, "jei.engine_rate", "Engine Rating: %s FE/t", "引擎额定: %s FE/t");
        add(provider, "jei.rate_multiplier", "Power Modifier: %s×", "功率修正: %s×");
        add(provider, "jei.duration_ticks", "Duration: %s ticks", "持续时间: %s tick");
        add(provider, "jei.total_energy", "Total Energy: %s FE", "总能量: %s FE");
        add(provider, "jei.base_rate_short", "%s FE/t", "%s FE/t");
        add(provider, "jei.duration_short", "%s t", "%s t");
        add(provider, "jei.total_short", "%s FE", "%s FE");
        // JEI 冷却剂分类（数值来自 c:coolants 分档标签）
        add(provider, "jei.coolant_interval", "Cooling cycle: %s ticks", "冷却周期: %s tick");
        add(provider, "jei.coolant_reduction", "Progress per cycle: %s ticks", "每周期推进: %s tick");
        add(provider, "jei.coolant_uses", "Uses per item: %s", "每份可用次数: %s");
        add(provider, "jei.coolant_total", "Total progress per item: %s ticks", "每份累计推进: %s tick");
        add(provider, "jei.coolant_lifetime", "One item lasts: %s ticks", "一份可持续: %s tick");
        add(provider, "jei.coolant_interval_short", "cycle %s t", "周期 %s t");
        add(provider, "jei.coolant_reduction_short", "cut %s t", "推进 %s t");
        add(provider, "jei.coolant_uses_short", "%s uses", "可用 %s 次");
        add(provider, "jei.virtual_mining", "Virtual Mining", "虚拟采掘");
        add(provider, "jei.virtual_mining.chance", "Chance: %s", "概率：%s");
        add(provider, "jei.matter_condenser_catalysts", "Matter Condenser Catalysts", "物质结晶器催化剂");
        // JEI 冶炼分类标题
        add(provider, "jei.category.smelter_smelting", "Smelter \u2014 Smelting", "熔炼机 \u2014 熔炉");
        add(provider, "jei.category.smelter_blasting", "Smelter \u2014 Blasting", "熔炼机 \u2014 高炉");
        add(provider, "jei.category.smelter_smoking", "Smelter \u2014 Smoking", "熔炼机 \u2014 烟熏");
        // JEI 槽位覆盖（chance/rolls）
        // 位置参数：en_ud 由 Registrate 翻转 en_us 自动生成，翻转后 %s 视觉顺序颠倒，
        // %1$s/%2$s 锚定参数语义，避免「副产概率: 9% × 40 次」式错乱
        add(provider, "jei_addition_chance", "Additional Chance: %1$s%%", "副产概率: %1$s%%");
        add(provider, "jei_addition_chance_rolls", "Additional Chance: %1$s%% × %2$s rolls", "副产概率: %1$s%% × %2$s 次");
    }

    private static void add(RegistrateLangProvider provider, String suffix, String en, String cn) {
        addRaw(provider, KER.MOD_ID + "." + suffix, en, cn);
    }

    private static void addGuide(RegistrateLangProvider provider) {
        addRaw(provider, "item.kenergyengineering.guide", "Kenergy Engineering Guide", "科能工程指南");
        addRaw(provider, "item.kenergyengineering.guide.tooltip", "Open the in-game guide", "打开游戏内指南");
    }

    /**
     * 配置界面的键由 NeoForge 拼：{@code <modid>.configuration.<路径>}（分区/组同理，点分）
     * 与 {@code ...<路径>.tooltip}（没有 tooltip 时回退 TOML 注释原文）。
     * 少一条就在界面上直接显示键名，所以每个 define 项都要有名字，说明按需要补 tooltip。
     */
    private static void addConfig(RegistrateLangProvider provider) {
        addRaw(provider, "kenergyengineering.configuration.title", "Kenergy Engineering Configuration", "科能工程:再技术化 配置");
        addRaw(provider, "kenergyengineering.configuration.section.common", "Common", "通用");
        addRaw(provider, "kenergyengineering.configuration.section.client", "Client", "客户端");

        addRaw(provider, "kenergyengineering.configuration.client", "Client", "客户端");
        addRaw(provider, "kenergyengineering.configuration.client.tooltip",
                "Client-side display options; never affects server behaviour.",
                "客户端显示选项，不影响服务端行为。");
        addRaw(provider, "kenergyengineering.configuration.client.showMachineHUD", "Show machine HUD", "显示机器 HUD");
        addRaw(provider, "kenergyengineering.configuration.client.showMachineHUD.tooltip", "Show the machine information overlay on HUD.", "在 HUD 上显示机器信息栏。");
        // 术语对齐方块名：cable 一律作「线缆」，pipe 才作「管道」（这个开关控的是线缆网络）
        addRaw(provider, "kenergyengineering.configuration.client.showCableHUD", "Show cable HUD", "显示线缆 HUD");
        addRaw(provider, "kenergyengineering.configuration.client.showCableHUD.tooltip", "Show the cable network statistics overlay on HUD.", "在 HUD 上显示线缆的能量传输统计。");

        addRaw(provider, "kenergyengineering.configuration.machine", "Machines", "机器");
        addRaw(provider, "kenergyengineering.configuration.machine.tooltip",
                "Defaults shared by every machine of the same type.",
                "同一类机器共享的默认参数。");
        addRaw(provider, "kenergyengineering.configuration.machine.energyMultiplier", "Energy consumption multiplier", "耗能倍率");
        addRaw(provider, "kenergyengineering.configuration.machine.energyMultiplier.tooltip",
                "Global FE/t consumption multiplier for consuming machines; engines and energy cells are not scaled.",
                "作用于耗能机器的全局 FE/t 耗能倍率；引擎与能量单元不受影响。");
        addRaw(provider, "kenergyengineering.configuration.machine.generationMultiplier", "Generation multiplier", "产能倍率");
        addRaw(provider, "kenergyengineering.configuration.machine.generationMultiplier.tooltip",
                "Global FE output multiplier for engines; scales both output FE/t and total energy per fuel.",
                "作用于引擎的全局产能倍率；同时缩放输出 FE/t 与每份燃料的总产能。");
        addRaw(provider, "kenergyengineering.configuration.machine.baseEnergyCapacityMultiplier", "Base energy capacity multiplier", "基础能量容量倍率");
        addRaw(provider, "kenergyengineering.configuration.machine.baseEnergyCapacityMultiplier.tooltip",
                "Global multiplier applied to machine base energy capacity and derived charge/discharge limits.",
                "作用于机器基础能量容量及其派生充放速率的全局倍率。");
        addRaw(provider, "kenergyengineering.configuration.machine.disabledMachines", "Disabled machines", "禁用的机器");
        addRaw(provider, "kenergyengineering.configuration.machine.disabledMachines.tooltip",
                "Machine ids disabled globally, e.g. kenergyengineering:machine_smelter. Disabled machines stop running, hide from creative tabs and drop recipes/XEI entries.",
                "全局禁用的机器 id，例如 kenergyengineering:machine_smelter。被禁用的机器停止运行，并从创造物品栏、配方与 XEI 中隐藏。");

        addRaw(provider, "kenergyengineering.configuration.energyUnit", "Portable Energy Unit", "便携式能量单元");
        addRaw(provider, "kenergyengineering.configuration.energyUnit.tooltip",
                "Charging and output behaviour of Portable Energy Units.",
                "便携式能量单元的充电与输出行为。");
        addRaw(provider, "kenergyengineering.configuration.energyUnit.maxEnergy", "Maximum energy", "最大能量");
        addRaw(provider, "kenergyengineering.configuration.energyUnit.maxEnergy.tooltip",
                "Base energy stored by one Portable Energy Unit before upgrades (FE).", "单个便携式能量单元升级前的基准储能（FE）。");
        addRaw(provider, "kenergyengineering.configuration.energyUnit.chargeRate", "Charge rate (FE/t)", "充电速率（FE/t）");
        addRaw(provider, "kenergyengineering.configuration.energyUnit.chargeRate.tooltip",
                "How fast a Portable Energy Unit charges other items.", "便携式能量单元给其它物品充能的速率。");
        addRaw(provider, "kenergyengineering.configuration.energyUnit.inputRate", "Input rate (FE/t)", "输入速率（FE/t）");
        addRaw(provider, "kenergyengineering.configuration.energyUnit.inputRate.tooltip",
                "Energy accepted per tick from outside.", "每 tick 可从外部接收的能量上限。");
        addRaw(provider, "kenergyengineering.configuration.energyUnit.outputRate", "Output rate (FE/t)", "输出速率（FE/t）");
        addRaw(provider, "kenergyengineering.configuration.energyUnit.outputRate.tooltip",
                "Energy emitted per tick to outside.", "每 tick 可向外部输出的能量上限。");
        addRaw(provider, "kenergyengineering.configuration.energyUnit.chargingDefault", "Charging mode by default", "默认充电模式");
        addRaw(provider, "kenergyengineering.configuration.energyUnit.chargingDefault.tooltip",
                "Initial mode of a newly crafted Portable Energy Unit.", "新制作的便携式能量单元的初始模式。");

        addRaw(provider, "kenergyengineering.configuration.farm", "Farm Manager", "农场管理机");
        addRaw(provider, "kenergyengineering.configuration.farm.tooltip",
                "Block lists the Farm Manager harvests.",
                "农场管理机识别的作物方块列表。");
        addRaw(provider, "kenergyengineering.configuration.farm.bushCrops", "Bush crop blocks", "灌木状作物");
        addRaw(provider, "kenergyengineering.configuration.farm.bushCrops.tooltip",
                "Block IDs harvested as bushes (multi-tile crops) instead of by age.",
                "按灌木整体收获（而非按生长阶段）的作物方块 id 列表。");

        addRaw(provider, "kenergyengineering.configuration.compat", "Neighbour mod compatibility", "邻居模组兼容");
        addRaw(provider, "kenergyengineering.configuration.compat.tooltip",
                "Which compat sources are active, and which mod provides a shared material.",
                "哪些兼容来源生效，同种材料由哪个模组提供。");
        addRaw(provider, "kenergyengineering.configuration.compat.disabledSources", "Disabled compat sources", "关闭的兼容来源");
        addRaw(provider, "kenergyengineering.configuration.compat.disabledSources.tooltip",
                "Sources whose compat recipes are dropped at load time and hidden in JEI, e.g. enderio_evolution.",
                "列出的来源其兼容配方在加载期整体消失，JEI 也不再显示，例如 enderio_evolution。");
        addRaw(provider, "kenergyengineering.configuration.compat.providerPriority", "Material provider priority", "材料归属优先级");
        addRaw(provider, "kenergyengineering.configuration.compat.providerPriority.tooltip",
                "Best first. Fallback order for shared materials (ore chain, alloys); a switched-off source is skipped. Ignored when Almost Unified supplies a target and preferAlmostUnified is on.",
                "从优到劣排列。同一种材料（矿石链、合金）的兜底归属；已关闭的来源跳过。安装 Almost Unified 且开启 preferAlmostUnified 并命中目标时以它为准。");
        addRaw(provider, "kenergyengineering.configuration.compat.preferAlmostUnified", "Prefer Almost Unified targets", "优先跟随 Almost Unified 归属");
        addRaw(provider, "kenergyengineering.configuration.compat.preferAlmostUnified.tooltip",
                "When Almost Unified is installed, use its target item for shared materials instead of providerPriority. Unmatched targets and switched-off sources fall back to providerPriority.",
                "安装 Almost Unified 时按它选定的目标物品决定共享材料归属，不必重复维护两套优先级。目标不在候选组或来源已关闭时退回 providerPriority。");

        addRaw(provider, "kenergyengineering.configuration.panelAnimation", "Panel Animation", "面板动画");
        addRaw(provider, "kenergyengineering.configuration.panelAnimation.tooltip",
                "Expand/collapse animation of the config and upgrade panels.",
                "配置面板与升级面板的展开、收起动画。");
        addRaw(provider, "kenergyengineering.configuration.panelAnimation.enabled", "Enable panel animation", "启用面板展开动画");
        addRaw(provider, "kenergyengineering.configuration.panelAnimation.enabled.tooltip", "Animate the config & upgrade panels expanding/collapsing. Disable for instant toggle.", "配置面板与升级面板展开/收起时播放动画。关闭后立即展开/收起（无动画）。");
        addRaw(provider, "kenergyengineering.configuration.panelAnimation.speed", "Common panel speed (px/tick)", "通用面板速度（像素/tick）");
        addRaw(provider, "kenergyengineering.configuration.panelAnimation.speed.tooltip", "Expand/collapse speed shared by all panels. Higher = faster. Per-panel override takes precedence when nonzero.", "所有展开面板共用的展开/收起速度，数值越大越快。面板独立速度非 0 时优先生效。");
        addRaw(provider, "kenergyengineering.configuration.panelAnimation.upgradeSpeed", "Upgrade panel speed override (px/tick)", "升级面板独立速度（像素/tick）");
        addRaw(provider, "kenergyengineering.configuration.panelAnimation.upgradeSpeed.tooltip", "Speed override for the upgrade panel only. 0 = use common speed.", "仅升级面板使用的独立展开/收起速度，0 = 使用通用面板速度。");
    }

    /**
     * 校验「游戏直接查表」的两类键：配置项（label + tooltip）与按键绑定（分类 + 键名）。
     * 缺一条就让 datagen 失败，而不是等玩家在界面里看到原始键名。
     * <p>
     * 配置侧遍历 {@link ModConfigSpec#getSpec()} 的树：分组与叶子都要求 tooltip（配置界面两者都读）。
     * 按键侧取 {@link KER#KEY_CATEGORY} / {@link KER#KEY_TOGGLE_CHARGE}，
     * 与 {@code KERKeybinds} 共用同一份常量。键集合取自 {@link #ZH_ENTRIES}——{@code addRaw}
     * 每写一条都会登记，所以校验的是这次 datagen 实际产出的键，不是另抄一份清单。
     */
    private static void verifyTranslationKeys() {
        List<String> missing = new ArrayList<>();
        collectMissingKeys(KERConfig.COMMON_SPEC, missing);
        collectMissingKeys(KERConfig.CLIENT_SPEC, missing);
        for (String key : new String[] { KER.KEY_CATEGORY, KER.KEY_TOGGLE_CHARGE, KER.KEY_OPEN_UNIT }) {
            if (!ZH_ENTRIES.containsKey(key)) missing.add(key);
        }
        if (!missing.isEmpty()) {
            throw new IllegalStateException("界面键缺少本地化 " + missing.size() + " 条，游戏里会显示原始键名：\n  " + String.join("\n  ", missing) + "\n在 KERConfig 补 .translation()、在 KERLangHandler 对应 addXxx() 补条目后再跑 datagen。");
        }
    }

    /**
     * 遍历 spec 树，检查界面**实际会查**的翻译键，而不是按路径猜键名。
     * <p>
     * 分组走 {@link ModConfigSpec#getLevelTranslationKey(List)}，配置项走
     * {@link ModConfigSpec.ValueSpec#getTranslationKey()}。两者为 null 说明 {@code push}/{@code define}
     * 没接 {@code .translation()}，NeoForge 会退回不带分组前缀的裸键名——嵌套在 {@code compat} 里的
     * {@code disabledSources} 于是去找 {@code ...configuration.disabledSources}，界面显示原文。
     */
    private static void collectMissingKeys(ModConfigSpec spec, List<String> missing) {
        collectMissingKeys(spec, spec.getSpec().valueMap(), List.of(), missing);
    }

    private static void collectMissingKeys(ModConfigSpec spec, Map<?, ?> specTree, List<String> path, List<String> missing) {
        for (Map.Entry<?, ?> entry : specTree.entrySet()) {
            List<String> child = new ArrayList<>(path);
            child.add(String.valueOf(entry.getKey()));
            if (entry.getValue() instanceof Map<?, ?> sub) {
                checkKey(spec.getLevelTranslationKey(child), String.join(".", child), "分组", missing);
                collectMissingKeys(spec, sub, child, missing);
            } else if (entry.getValue() instanceof ModConfigSpec.ValueSpec valueSpec) {
                checkKey(valueSpec.getTranslationKey(), String.join(".", child), "配置项", missing);
                // 列表没有 newElementSupplier 时配置界面无法新增条目，默认空列表会整页空白。
                if (valueSpec instanceof ModConfigSpec.ListValueSpec listSpec && listSpec.getNewElementSupplier() == null) {
                    missing.add("列表 " + String.join(".", child) + " 缺少 newElementSupplier，界面无法新增条目");
                }
            }
        }
    }

    private static void checkKey(String translationKey, String path, String kind, List<String> missing) {
        if (translationKey == null) {
            missing.add(kind + " " + path + " 未设 .translation()");
            return;
        }
        if (!ZH_ENTRIES.containsKey(translationKey)) missing.add(translationKey);
        if (!ZH_ENTRIES.containsKey(translationKey + ".tooltip")) missing.add(translationKey + ".tooltip");
    }

    /** 机器开关：中英文都跟着方块术语走，避免界面里出现第二套机器名称。 */
    private static void addMachineToggle(RegistrateLangProvider provider, String path, String en, String cn) {
        addRaw(provider, "kenergyengineering.configuration.machine." + path, "Enable the " + en, "启用" + cn);
        addRaw(provider, "kenergyengineering.configuration.machine." + path + ".tooltip",
                "Whether the " + en + " is available.", cn + "是否可用。");
    }

    private static void addRaw(RegistrateLangProvider provider, String key, String en, String cn) {
        ZH_ENTRIES.put(key, cn);
        provider.add(key, en);
    }

    private KERLangHandler() {}
}
