# ChangeLog

## [26.4.0.1] - 2026-12-27

本版本记录自 2.0.0 以来的玩家可见变化。

### 新增

- 新增**频道公开/私有可见性**：可指定新建频道为公开或私有
- 新增**升级体系**：整合、数值、功能与互斥的独特组件
- 新增**便携式能量单元**：支持物品栏充能与配置界面快捷键
- 新增**便携式能量单元、扳手与储能/储液扩充配方**
- 新增**储能扩充 I / II / III 与储液扩充 I / II / III**
- 新增**虚拟采掘数据包配方**：冰川与熔岩采掘产物和概率可配置
- 新增**虚拟采掘 JEI 页**：展示升级槽、9 物品槽、2 流体槽与概率
- 新增**物质结晶器催化剂 JEI 页**：按 9×3 分页并按标签分组
- 新增**KubeJS 升级注册**：开放升级参数与 `KERUpgrades` 函数
- 新增**Fancy Tab Sections 创造栏分节**：材料、升级与模具可折叠
- 新增**机器标签页图标**：轮换显示带机器标签的方块

### 支持

- 支持 **JEI / EMI**：配方查看、幽灵物品、用途页与信息页
- 支持 **Jade**：显示机器状态、线缆网络、管道过滤与频道接入
- 支持 **GuideME**：新增科能工程指南书与物品索引
- 支持 **KubeJS**：配方、引擎燃料、兼容覆盖与自定义升级

### 改进

- 改进**机器界面**：模块化布局、侧栏滑出面板与点击进度条查用途
- 改进**机器侧栏**：新增升级、范围调节与机器信息面板
- 改进**范围机器**：采矿场、信标模拟机、农场、破坏器与成型器支持范围面板
- 改进**面配置**：六面能量、物品与流体模式支持主动与被动 IO
- 改进**熔炼机**：三组输入、输出与进度条上下对齐，三路并行
- 改进**采矿场**：三工具槽、工具附魔生效、自动 Y 范围支持偏移
- 改进**工具供能**：采矿场与方块破坏器用机器自身 FE 为 FE/AE 工具充能
- 改进**物质结晶器**：缺催化剂时暂停并保留进度，补入后继续
- 改进**便携式能量单元**：充能时显示附魔光效，提示显示存储与充能状态
- 改进**频道界面**：断开频率按钮改为公开/私有切换按钮
- 改进**物品提示与指南**：精简 tooltip，机器说明移入信息按钮并补全索引
- 改进**能量与超堆叠读数**：1000 起使用 K / M / G 字母计数
- 改进**矿石链与合金配方**：补齐矿石处理链、合金与世界矿石生成
- 改进**兼容层**：邻居模组材料与配方按条件加载并支持优先级与关闭

### 修复

- 修复**频道方块**竖直朝向打开界面时崩溃的问题
- 修复**采矿场范围调节按钮**未显示的问题
- 修复**展开面板**短暂被下方标签页遮挡的问题
- 修复**面配置面板**未同步导致图标不刷新的问题
- 修复**物质结晶器**首个运行 tick 即消耗催化剂的问题
- 修复**采矿场与方块破坏器**工具电量无法充至上限的问题
- 修复**便携式能量单元配置界面**打开时崩溃的问题
- 修复**粉碎机**重复配方显示的问题
- 修复**升级卡**语言格式占位错误的问题

### 调整与依赖

- 调整**线缆与管道**：采用网络式传输、过滤与升级体系
- 调整**升级配方材料**：按铁、充能锡、叶绿与蘑菇材料统一取材
- 调整**采矿场虚拟采掘**：需安装对应冰川或熔岩升级卡才运行
- 依赖 **Fancy Tab Sections 7.0**

## [2.0.0] — Pipe hop-by-hop redesign + machine IO lifecycle (化繁为简)
- **Pipe**: removed the upgrade system (Pull/Push/Speed/Page/Ender items and levels) and the network-level root matching + active/passive complement roles. Pipes now use a **hop-by-hop transfer model**: every pipe ticks independently, pulls from adjacent containers into an internal buffer (64 items/tick) and pushes the buffer to adjacent containers (arrival) or adjacent pipes (relay); items move one hop per tick. All pipes share a unified **64 items/tick** rate. Buffer is persisted in tile data (items in pipes survive saves).
- **Pipe pull points**: use the Spanner (扳手) on a pipe's connection face to toggle it as an active **pull point**; unconfigured faces are passive IO (the pipe does not actively pull from them).
- **Machine IO lifecycle**: face modes now have explicit semantics — 无(OFF)=disabled, 被动输入(BE_IN)=passive input only (external may insert, machine does not pull), 被动输出(BE_OUT)=passive output only (external may extract), 被动双向(BOTH)=passive in+out, 主动输入(IN)=machine actively pulls from adjacent container (64/tick), 主动输出(OUT)=machine actively pushes output slots to adjacent container (64/tick). Item face gating now only allows external insert on BE_IN/BOTH and external extract on BE_OUT/BOTH.
- **Face config ecosystem**: faceData client mirror now syncs fully (initial @DescSynced + syncAllFacesToClients on change, all 6 faces x 3 types), fixing IO icons not updating until GUI reopen.
- **Breaking**: old pipe networks with upgrades rely on the new pull-point config; machine faces set to IN/OUT now require the machine's own active IO (previously external-facing).

## [1.1.0] — Pipe active/passive complementary IO
- **Pipe network IO redesigned to active/passive complement model**: previously a network needed a Pull-upgraded source pipe (sticky piston) AND a Push-upgraded target pipe (piston) paired to transfer items. Now active endpoints (Pull or Push upgraded) define network direction, and passive endpoints (no Pull/Push upgrade) automatically adopt the complementary role — upgrade one end, the other complements automatically. See `docs/pipe-transport-redesign.md` §3.
  - Active Pull (no Push) → passive endpoints become Push
  - Active Push (no Pull) → passive endpoints become Pull
  - Active Pull+Push both present → passive neutral
  - No active endpoint → network does not transfer
- **Breaking**: networks that relied on auto/passive transfer without upgrades now stay idle. Add a Pull (sticky piston) or Push (piston) upgrade to one pipe to reactivate.

## [1.0.0] — P5-T1 old save compatibility
- **readTileData unconditional progress reset**: loading old/pre-refactor NBT now resets `progress`, `maxProgress`, `lockedB`, `lockedMaxProgress` to 0 regardless of value. Previously only values exceeding 72000 ticks were reset, missing low-value old-format saves (e.g. furnace ~3000 FE). Without a schema version field to distinguish formats, unconditional reset is the only safe strategy. Inventory, energy storage, upgrades, and face configuration are preserved on load. Next `conditionStart()` rebuilds tick-based progress from the current recipe/effect.
