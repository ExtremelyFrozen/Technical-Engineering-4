# Kenergy Engineering Retechnicalized 架构手册

给接手这套代码的人：这页讲代码怎么组织、东西放在哪、改哪里。
玩法自述在 `../README.md`，注册与编码约定在 `../CONTRIBUTING.md`，待发改动在 `../CHANGELOG_UNRELEASED.md`，
发版流程在 `RELEASE.md`，未完成事项在 `TODO.md`。本手册不重复它们。

版本基线：Minecraft 1.21.1 / NeoForge 21.1.243 / Java 21 / LDLib2 2.2.44。
取数口径是 `gradle/libs.versions.toml`、`gradle/forge.versions.toml` 与 `gradle.properties`，构建脚本里的版本目录才是权威。

三条工程约束：

- **生成资源不手改**：`src/generated/resources/` 由 DataGen 产出。模型、blockstate、语言、配方、矿石生成数据要改生成器。
- **客户端边界**：客户端类放 `src/client/java`；`src/main` 里的 `client` 子包必须带 `Dist.CLIENT` 防护。
  可选集成的类型名不得漏进总是加载的类。
- **同步在主线程**：`CmBlockEntity` 关闭了 LDLib2 的异步 sync 线程，改为主线程 tick 末尾 `passivelySync()`。
  不要恢复异步线程。

---

## 1. 源集与包地图

### 源集

| 源集 | 位置 | 说明 |
|---|---|---|
| `main` | `src/main/java` | 公共与服务端：方块、方块实体、注册、配方、GUI 工厂、网络 |
| `client` | `src/client/java` | 只在客户端加载：客户端初始化、BER、JEI/Jade；产物要在 `gradle/scripts/jars.gradle` 里显式 `from sourceSets.client.output` 才进发布 jar，`neoForge.mods` 的 sourceSet 绑定只喂 dev run |
| `test` | `src/test/java` | NeoForge GameTest，走 `runGameTestServer`，不是 JUnit |
| `extra` / `clientExtra` | 构建脚本声明的运行源集 | 服务端 / 客户端运行配置分别挂这两个源集；当前没有独立源文件 |
| `generated` | `src/generated/resources` | DataGen 输出，构建时并入 main 资源 |

`src/main/templates/META-INF/neoforge.mods.toml` 是模组元数据模板，构建期展开；不要改构建产物。

### 包地图

| 包 | 文件数 | 职责 |
|---|---:|---|
| （根包） | 2 | 模组入口 `KER`、常量 `KERConstants` |
| `api/blockentity` | 10 | BE 抽象体系：同步基座、机器基类、处理/效果/引擎/配方/范围机器 |
| `api/capability` | 3 | 能量、物品、流体能力封装 |
| `api/option` | 7 | 面配置、机器类型、红石模式、冷却剂 |
| `api/recipe` | 9 | `FormsCombinedRecipe` 配方体系与序列化 |
| `api/registry/registrate` | 1 | `KERRegistrate` |
| `api/transmission` | 8 | 线缆/管道传输网络与连接渲染态（另有 `energy/` 3、`item/` 3） |
| `client`（main 源集） | 2 | 键位与按键处理，带 `Dist.CLIENT` 防护 |
| `common` | 1 | `CommonProxy`：注册入口与 capability 注册 |
| `common/block` | 4 | 矿石、金属块、原矿块等基础方块 |
| `common/block/machine` | 5 | 方块继承体系（`BaseMachineBlock` 及其派生） |
| `common/blockentity` | 5 | 线缆、管道、传输网络与燃料匹配 |
| `common/blockentity/channel` | 6 | 频道方块实体与共享存储门面 |
| `common/blockentity/machine` | 21 | 各机器 BE 实现 |
| `common/channel` | 4 | `ChannelKey` / `ChannelType` / `ChannelRegistry` / `SharedStorage` |
| `common/data` | 11 | 注册声明、模型 helper、配方类型、标签、拆解服务 |
| `common/gui` | 4 | LDLib2 UI 工厂、进度条、流体槽、面配置按钮 |
| `common/item` | 8 | 物品、能量单元、频道连接器、扳手等 |
| `common/item/upgrades` | 17 | 升级组件与升级常量 |
| `common/registry` | 1 | `Registration`：`KERRegistrate` 单例 |
| `component` | 1 | `EnergyUnitData` 数据组件 |
| `config` | 2 | `KERConfig` / `ConfigHolder`，NeoForge `ModConfigSpec` |
| `core/mixin` | 2 | Mixin，含开发环境专用项 |
| `data` | 7 | DataGen 编排、配方与标签生成、原版打包/拆分配方、矿石世界生成 |
| `data/lang` | 2 | 中英文语言入口与标签本地化 |
| `integration/emi` | 4 | EMI 集成（main 源集） |
| `integration/xei` | 1 | JEI/EMI 共享绘制组件 |
| `network` | 2 | `CustomPacketPayload` 与 JEI 缓存状态机 |
| `utils` | 9 | 通用工具 |
| `src/client/java`（客户端源集） | 17 | 客户端初始化、BER、线缆动态模型 2 个、JEI 6 个、Jade 4 个 |
| `src/test/java` | 4 | GameTest：面暴露、网络逻辑、机器 UI、测试 helper |

### 分层规矩

- `api/` 放会被机器实现或外部复用的抽象与数据对象，不反向依赖具体机器。
- `common/blockentity/machine/` 只放具体机器；横切机制（升级、面配置、并行运行数锁定、主动 IO）在 `CmMachineBlockEntity`。
- `integration/<邻居>` 只写那个邻居的适配。邻居的类型名不得漏进总是加载的类。
- 客户端专属代码不要放进 main 源集；`src/main` 里的 `client` 子包只放必须与公共代码同源、且带 `Dist.CLIENT` 防护的键位类。

---

## 2. 机器框架

### 2.1 方块继承

```
Block
└── BaseMachineBlock (implements EntityBlock, BlockUIMenuType.BlockUI)
    ├── HorizontalMachineBlock (FACING: 水平四向)
    ├── DirectionalMachineBlock (FACING: 六向)
    │   └── ChannelBlock (频道方块)
    ├── CableBased (WATERLOGGED)
    └── 具体机器方块（熔炼机、粉碎机、压缩机…）
```

- `BaseMachineBlock`：`ACTIVE` 状态、GUI 打开、Ticker 分发、流体交互、掉落处理、红石连接。
- `HorizontalMachineBlock`：水平朝向，放置时按玩家朝向决定 `FACING`。
- `DirectionalMachineBlock`：六向朝向，按点击面反向放置。
- `CableBased`：线缆/管道；只挂 `WATERLOGGED`（`ACTIVE` 来自父类，恒为 false）。
  直接继承 `BaseMachineBlock`：连接外观与 `active` 都不进方块状态，用不到 `FACING`。

### 2.2 BlockEntity 继承

```
CmBlockEntity (implements ISyncPersistRPCBlockEntity)
└── CmMachineBlockEntity (implements IUpgradableMachine)
    ├── ProcessingMachineBlockEntity
    │   └── RecipeMachineBlockEntity
    ├── EffectMachineBlockEntity
    │   └── RadiusMachineBlockEntity
    └── EngineBlockEntity
```

- `CmBlockEntity`：同步、NBT 持久化、RPC 通道与主线程被动同步。`serverTick()` 在服务端依次执行
  `tick()`、`onEndTick()`、`passivelySync()`；客户端只走 `onClientTick()`。
- `CmMachineBlockEntity`：能量/物品/流体三能力、升级、面配置、并行运行数锁定、主动 IO、范围显示。
  多数子类按机器形态选择下级抽象基类；能量单元与创造能量单元直接继承本类。
- `ProcessingMachineBlockEntity`：逐 tick 加工主循环。子类实现 `baseTickTime()`，可覆盖
  `conditionStart()`、`cooking()`、`onProcessTick()`、`onCookFinish()`。
- `RecipeMachineBlockEntity`：配方查找、配方身份检测、四维 B 锁定、七阶段原子产出（堆叠上限见 `CmMachineBlockEntity`）。
- `EffectMachineBlockEntity`：按 `effectInterval()` 周期触发 `applyEffect()`，不走逐 tick 配方。
- `RadiusMachineBlockEntity`：维护 `radius` 与客户端预览半径，配合 `RangeDisplayBER` 画工作范围。
- `EngineBlockEntity`：燃料或光照驱动产能，能量面强制 OUT 主动推送。

### 2.3 机器清单与基类

| 基类 | 机器 |
|---|---|
| `ProcessingMachineBlockEntity` | 熔炼机、物质结晶器、祛魔机 |
| `RecipeMachineBlockEntity` | 粉碎机、压缩机、感应炉、灵能处理器、精炼机 |
| `EffectMachineBlockEntity` | 冷却器 |
| `RadiusMachineBlockEntity` | 信标模拟机、方块破坏器、方块成型器、农场管理机、生物啃噬者、采矿场 |
| `EngineBlockEntity` | 萃取引擎、金属引擎、生物质引擎、光合引擎 |
| `CmMachineBlockEntity` | 能量单元、创造能量单元 |

熔炼机走原版 `SMELTING` / `BLASTING` / `SMOKING` 配方；其余五类配方机器使用 `FormsCombinedRecipe`。

### 2.4 处理循环与停机语义

`ProcessingMachineBlockEntity.process()` 的顺序：

1. 客户端直接返回。
2. 光合注能（`LevelupSyn`）先于所有门禁执行；有光就允许补能。
3. 检查 `conditionStart()`、`signalAllowRun()`、`energyAllowRun()`。
4. 计算期望 FE/t：`getActualEfficiency() × getLockedBatchSize()`；越界则停机。
5. 能量不足、输出满 → 保留进度，等待恢复。
6. 首次进入周期时锁定 `maxProgress = scaledDuration(baseTickTime())`，耗时倍率只在此刻计入。
7. 原子扣能：先 `simulate` 验证全量可提取，再真实提取；真实提取少于期望直接抛异常。
8. `advanceProgressBySpeed()` 按自然数 `runSpeed` 推进，执行 `onProcessTick()`；
   到 `maxProgress` 调用 `onCookFinish()`，清并行运行数锁定并归零。

停机的边界：

- 缺能、断信号、输出满：保留进度等待恢复。
- 输入消失或配方失配：处理型/配方型机器的 `conditionStart()` 为 false，进度归零；
  效果型机器在原料消失时同样归零。
- 部分取出：并行运行锁定期间保持 `lockedB`，取出部分输入不改变本周期的并行运行数。
- 采矿场另有「等工具」态：一轮扫到维度底却空手、且过程中有方块被当前工具挡下（`canBreak` 为 false 或无掉落），
  判为暂无可用工具而不是挖尽——游标回到本轮起点 `passStartY`、`conditionStart()` 转 false（不耗能、位置不动），
  工具特征（物品或耐久）一变即从该点续扫。判定表在 `QuarryScanDecision.decide()`，与方块实体解耦以便脱机单测。
- ATM 三种特色矿石（含板岩/次级变种）只豁免 `destroyTime = -1` 这道机器挖掘门禁；
  **工具等级不豁免**：仍由 `ItemStack.isCorrectToolForDrops` 按工具的 `TOOL` 组件与
  `c:needs_*_tool` 标签链判定，不限定 ATM 自家镐——别的模组只要声明了覆盖这些标签的
  correct/incorrect 规则就能通过（下界合金 → allthemodium → vibranium → unobtainium）。
  掉落走各自数据包表（粗矿 + 时运），
  移除方块走 `removeBlock` 而非 `destroyBlock`，避开 ATM 的 `canEntityDestroy` 拒绝。
  用字符串而非类引用，缺模组时照常加载。
- 领地被保护时跳过目标格：采矿场、方块破坏器、方块成型器一律先问
  `MachineActionGuard.canBreak / canPlace`（固定假玩家 + `BlockEvent.BreakEvent` /
  `EventHooks#onBlockPlace`），被取消就放弃该格。判定必须排在「掉落入库 / 扣物品」之前，
  否则会出现先给物品再放弃破坏的凭空复制。没有装领地保护时没人取消，行为与以前一致。
- 极速跳层 `findNextNonAirLayer` 每层只采 5 个点：工作盒中心列与盒子四角的列（用户 2026-11-24 定）。
  5 点全空即整层跳过，任一非空即停在该层由正常扫描逐格处理；只落在采样列之外的孤立方块会被跳过，
  这是急速模式「以速度为先」的取舍。单次最多探 `MAX_LAYER_SKIP`（32）层，**不提供不限步版本**：
  机器悬空时那会让第一 tick 就跳到几十层以下。游标起点另有一条硬规矩——`initScanCursor()` 一律取
  `机器 Y - 1`，既不信任存档 `scanY`（新机器默认 0，机器放得低时它正好落在合法区间，
  扫描会从 y=0 开始），也不在起手做跳层。
- 采矿场的可挖下界 `minScanY()` 等于设备探测出的世界内容底（见 §6.1 自动 Y 轴），
  既不写死 `KERConstants.WORLD_MIN`，也不只信维度声明高度：主世界 -64、下界 -128、末地 0，
  而模组维度常把声明值放得比实际地形宽松几十层，两者都会让采矿场在虚空里空转或在深层提前判挖尽。

**熔炼机是三路并行，不走上面的单流水线循环**：`FurnaceBlockEntity` 覆写 `tick()` 自己逐 lane 推进，
不调用 `ProcessingMachineBlockEntity.process()`。槽位 `0..2` 是输入、`3..5` 是输出，lane i 独占输入槽 i、
输出槽 `i+3` 与一条进度箭头；三条 lane 上下堆叠、间隔 0px，slot 0 画在中间，因此「槽位索引顺序」同时就是
输入优先级——快捷移动按 UI 树注册顺序、主动拉取按 `insertIntoInputSlots` 顺序、外部 capability 按索引顺序，
都优先进中间输入槽。每条 lane 自持进度、配方身份与并行运行数锁定（六个 `@DescSynced` 字段承载客户端镜像），
能量与 XP 罐三路共享、按 lane 顺序扣减；缺能或输出满只让该 lane 停机，不影响另外两条。
`enforcesUniqueItemSlots()` 在熔炼机覆写为 false：原版单物品配方没有「占用槽数决定配方」的歧义，
同款原料分占三条输入槽是正常用法。基类的 `progress` / `maxProgress` 降级为「第一条在跑 lane」的镜像，
只供冷却器这类横切逻辑判定；外部推进统一走 `advanceProgress(int)` 钩子，熔炼机覆写为分派到所有在跑的
lane，不要直接改基类字段。信息栏峰值能耗按三路放大。旧档 2 槽读入 6 槽时，旧输入落中间输入槽、
旧输出落中间输出槽，避免产物被塞进上排输入位。

### 2.5 能量模型

`maxProgress = max(1, round(baseTickTime() × durationMultiplier))`（进程启动时锁定一轮），
进度每 tick 推进 `runSpeed`（N，**自然数**）。
处理时间 = `ceil(配方刻度 ÷ N)`，与配方总能耗不绑定。实际每 tick 扣能是
`实际效率 × 锁定并行运行数 B`，所以并行运行数越大，总 FE/t 越高，但单件时间不变。
`runSpeed` 只由速度通道决定、`durationMultiplier` 只由耗时通道决定、
`powerMultiplier` 只由功率通道决定，三者互不影响。

机器 IO 全面取消每 tick 限速：能量侧 `MachineEnergyStorage` 的 `maxReceive`/`maxExtract` 恒为
`Integer.MAX_VALUE`，进出只受储能容量与接收方上限约束（线缆仍按各自档位限速）；物品侧面 capability 的
`extractItem` 不再按 `maxExtractItem` 截断，流体侧本就只有显示镜像、从不截断。三者统一为
「只按面权限 / 槽位类型 / 信号门控，数量由调用方决定」。储能容量仍随 B 缩放，`doBaseData()` 每 tick 重算。
`LevelupStream`（原「解除传输速率限制」）因此不再有可观察效果，保留待升级内容重构重新定义。

左侧能量信息栏读 `energyUse` / `energyUseMax` 两个 `@DescSynced` 镜像：当前消耗是
最近 5 tick 的实测平均（处理型/效果型机器在成功扣能后 `recordEnergyUse(fePerTick)` 记账，
`doBaseData()` 每 tick 推进环形缓冲取均值，停机后随窗口滑出归零）；
最大消耗 = `getActualEfficiency() × 理论 B`，即当前升级配置可达的峰值。

### 2.6 面配置与 capability

- `FaceOption` 定义每面的能量/物品/流体状态，`CmMachineBlockEntity` 为六个方向各存一份；
  另有**每资源页独立**的主动开关掩码 `faceActiveSwitches`（能量/物品/流体各自一组主动输入 +
  主动输出位，共 6 bit）。**面状态 4 种**：
  - `OFF` 禁用、`BE_OUT` 输出、`BE_IN` 输入、`BOTH` 输入/输出。
  - 状态决定**开放方向与外部权限**：`BE_OUT` 允许外部抽取、`BE_IN` 允许外部塞入、`BOTH` 两者皆可；
    `OFF` 全部拒绝。对外这层是基础权限，不再随主动开关回收。
  - 主动开关只**追加**机器自身的搬运：`machinePulls(state, activeIn)` 在面状态含输入方向且该页
    主动输入开启时成立，`machinePushes(state, activeOut)` 同理。同一面 `BOTH` 且主动输入/输出
    双开时可同时拉与推。行为判定只走 `FaceOption` 的四个方法（`machinePulls` / `machinePushes` /
    `allowsExternalInsert` / `allowsExternalExtract` 及 `isActive`），不要在调用点散写状态比较。

| 面状态（GUI 标签） | 外部可塞 | 外部可抽 | 主动输入开启后 | 主动输出开启后 |
|---|:--:|:--:|:--:|:--:|
| `OFF` 禁用 | – | – | – | – |
| `BE_OUT` 输出 | – | ✓ | – | 机器自推 ✓ |
| `BE_IN` 输入 | ✓ | – | 机器自拉 ✓ | – |
| `BOTH` 输入/输出 | ✓ | ✓ | 机器自拉 ✓ | 机器自推 ✓ |

  三类 IO（物/流/能）共用这一张表，任何一类都不例外。GUI 有 7 个显示变体：`off` / `be_out` /
  `be_in` / `both` / `in`（`BE_IN` + 主动输入）/ `out`（`BE_OUT` + 主动输出）/
  `both_in_out`（`BOTH` 且任一主动开关开启，双开也显示此态）。变体由
  `FaceOption.displayVariant(state, activeIn, activeOut)` 现算，不持久化。

- **面配置可选范围由三层判定决定**，面板不是四态全开。`CmMachineBlockEntity.allowsFaceMode()`
  是唯一判定，关闭恒可选，余下按顺序过滤：
  - `supportsFaceOnSide()`：该世界方向是不是这台设备的面入口。默认六面都是；频道方块收窄成
    只有朝向外侧、模型突出的那一面——capability 也只在这一面暴露，其余五面配了无处可用。
  - `supportsFaceResource()`：该方块有没有这种资源（有槽位 / 有罐体 / 有储能）。频道方块
    覆写成只认自己的 `channelType()`——三个频道都建了本地缓冲，照基类算会让物品频道也冒出
    能量面这种无意义页。
  - `supportsFaceDirection()`：按设备功能性判定该状态有没有实际用途。四态归成「向内 / 向外」
    两种能力：`BE_IN` / `BOTH` 的收侧需要可进项，`BE_OUT` / `BOTH` 的发侧需要可出项。
    主动开关是页级修饰，不改变状态可选范围；开关本身另由 `allowsFaceActiveSwitch()` 门控：
    要求 `supportsFaceResource()` 为真且 `allowsActiveFace()` 未收回该资源。
  - `allowsActiveFace()`：查 `kenergyengineering:no_active_face_energy` / `_item` / `_fluid` 三个方块标签。
    **标签是「去除」，不是「赋予」**：主动开关默认允许，带标签的方块被去掉该资源的主动输入/输出。
    基础模组当前不打任何条目——这是留给整合包整体收回某类资源自搬的覆盖点，不是内部配置表。

| 方向需要的能力 | 物品 | 流体 | 能量 |
|---|---|---|---|
| 向内（`BE_IN` / `BOTH` 的收侧） | 存在 `slotType().canIn()` 槽 | 存在 `tankType().canIn()` 罐 | `canPullEnergy()`（引擎除外） |
| 向外（`BE_OUT` / `BOTH` 的发侧） | 存在 `slotType().canOut()` 槽 | 存在 `tankType().canOut()` 罐 | `canExternalExtract()`（产能类） |

  方向级判定直接吃设备已有的事实，**不需要额外标签**，新加机器自动正确。最典型的两个边界：
  15 台加工机器失去全部能量「向外」状态（没有产能路径）；4 台引擎失去全部能量「向内」状态
  （纯电源被灌电只会立刻推回网络）。

  标签极性仍必须一致（都是去除）、判定走同一条分支，禁止某个资源白名单、另一个黑名单的
  混搭，否则同一份配置在不同资源页上行为不对称。GUI 状态循环走
  `FaceOption.nextAllowed(current, allowed)` 跳过不可选状态（顺序 `OFF → BE_OUT → BE_IN → BOTH → OFF`），
  读档在 `initMachine()` 末尾 `normalizeFaceModes()` 把非法项落回 `OFF`，并归一化主动开关掩码。
  轮换表因此是**按设备现算的活列表**：判定改了，下一次点击就按新集合走。
  `FaceModeRangeGameTest` 守住这些边界。

- **默认面来自 `initialFaceMode*()`**：`CmMachineBlockEntity` 构造函数逐面写入。产能类机器
  （`EngineBlockEntity`、能量单元、创造单元）能量面覆写为 `BE_OUT`，并通过 `initialActiveOutput()`
  默认开启能量页主动输出；频道方块覆写为 `OFF`，普通机器能量面为 `BE_IN`（耗能方只收不发，
  外部线缆可塞电），物品/流体面仍为 `BOTH`。构造期覆写只能返回常量，不能读未初始化子类字段。

- **旧档迁移**：`writeTileData` 恒写 `faceSemantics=3` 与 `faceActiveSwitches` 掩码，按版本逐级补：
  - `faceSemantics < 1`：产能类机器（`canExternalExtract()` 为 true）的能量 `BOTH` 面按旧 6 态语义
    改写为旧 `OUT`——旧版靠 `BOTH` 主动放电；
  - `faceSemantics < 2`：耗能机器的能量 `BOTH` / `OUT` 面改写为旧 `BE_IN`——新版本不再允许这类
    机器被外部抽电，保留它们唯一的有效半边「外部可塞电」。判定走 `migratesEnergyOutputToPassiveInput()`
    （非产能类**且**没有能量向外状态），共享存储型方块（频道）因此被排除；
  - 随后把旧 6 态折算为新 4 态（`FaceOption.migrateLegacyState`）：`IN → BE_IN + 该页主动输入位`、
    `OUT → BE_OUT + 该页主动输出位`、`BE_IN/BE_OUT/BOTH/OFF` 原样对应。页级开关无法表达同一页内
    混合主动/被动面，出现 `IN`/`OUT` 即开启该页对应主动位。
  - 频道连接器物品的 `ChannelConfigComponent` 同样带 `activeSwitches` 字段，旧组件缺字段时按
    `LEGACY_SWITCHES=-1` 走同一折算。扳手拆卸快照 `preEncoded` 必须写 `faceSemantics=3` 与掩码，
    否则重放会被当旧档再迁移一次。
  迁移只跑一次，玩家在新版显式重配的面不会被反复改写。

- **主动推出按单元取源**：物品逐个 `canOut` 槽搬空，流体逐个 `canOut` 罐调用
  `pushFluidTank`。流体不能用 `combinedFluidHandler` 当源——它的 `drain(int)` 恒定从第一个
  可输出罐出液，罐 0 的流体被相邻拒收时后面的罐全被堵死（两罐装不同流体时必现）。
  两条路径都按 capability 的实际返回值记账：模拟取 → 模拟收 → 实取 → 实收，实收不足的部分
  原样退回，超堆叠与多罐场景都不复制、不蒸发。

- **主动拉取与推出来源同一套 capability**：主动开关开启后，`machinePulls` / `machinePushes`
  成立的面每 tick 调 `activePull*` / `activePush*`，源是相邻方块经 `level.getCapability(...)`
  暴露的 handler，不按方块类型特判。三条路径都按「模拟取 → 模拟收 → 实取 → 实收」记账，实收不足
  退回源。能量侧的推仍限定产能类（`canExternalExtract()`）——普通机器可以「主动输入」供电，
  但不会把输入电反推回网络；拉对所有带储能、且该面暴露能量能力的机器生效。

- **管道不是容器，主动面贴管道不动是预期语义**：`activePull*` / `activePush*` 遇到
  `PipeBlockEntity` 一律跳过。管道是传输网络节点，只按自己的连接类型（`PULL` / `NORMAL`）
  从边缘抽取或投放，不是可被推入的容器。因此：
  - 要让管道从机器取料：机器面设 `BE_OUT` / `BOTH`（允许外部抽取），管道设备边用扳手切 `PULL`；
  - 机器 `BE_OUT` + 主动输出面直接贴管道不会工作，也不应放宽——主动开关的语义是机器把物品交给
    相邻容器，管道不在其列。要改的是接法，不是语义边界；不要为「面贴管道能用」软化这条线。

- **GUI 逻辑面必须经 `getFacing()` 映射，且映射必须是双射**：面板上的前/后/左/右是相对机器
  朝向的逻辑面，`logicalDirection` 必须读方块状态的 `FACING`。`facingVal` 只是持久化镜像，
  机器放置时没有写入（`setFacing` 无调用点），直接读它会让所有机器都按北向解释，面配置看起来
  永远落在固定世界方向。映射表收在 `CmMachineBlockEntity.faceForLogicalSide()`，与拆卸重放的
  存档旋转共用同一张表；**任意朝向（含六向方块朝上/朝下）都必须是双射**。竖直朝向没有屏幕
  意义上的「上」，约定以北方为向上参考、左右按水平叉积补齐；旧实现把上/下固定成 `UP`/`DOWN`，
  频道朝下放置时「前（正面）」与「下」都映射到 `DOWN`、「后」与「上」都映射到 `UP`，表现为
  面板上改一个面会连带改另一个面。`FaceModeRangeGameTest` 逐朝向断言六个逻辑面互不重复。

- **频道方块的移除顺序**：`AbstractChannelBlockEntity.setRemoved()` 必须先 `super.setRemoved()`
  再 `leave()`。`leave()` → `setActive(false)` 会尝试回写方块的 `ACTIVE` 状态；若在 `super`
  之前执行，方块刚被破坏的位置会被重新写回一个「未接入」的频道方块，表现为挖掘/扳手拆解
  不掉落、只是解绑。`setActive()` 里只有 `isRemoved()` 为 true 时才跳过回写，所以顺序即契约。

- **频道方块主动双向搬运，两侧都落在共享存储**：`AbstractChannelBlockEntity.supportsFaceDirection()`
  恒返回 `true`——共享存储向内向外都真实存在，四态全可选，资源页仍由 `supportsFaceResource()`
  收窄成自己那一种。三条 `doActive*Io()` 按该资源页的主动开关分派：输入开启时在 `BE_IN`/`BOTH`
  面从相邻容器拉，输出开启时在 `BE_OUT`/`BOTH` 面朝相邻容器推，两侧落点都是 `SharedStorage`
  的 handler / tanks / energy，
  **不能写本地缓冲**：接入态 UI 槽位绑定的是共享存储，写本地缓冲会出现「界面槽位不刷新」，
  而外部经 capability 塞入走的是共享包装，所以看起来只有主动侧有问题。记账同机器主动面：
  模拟取 → 模拟收 → 实取 → 实收，实收不足退回源。三个频道都只在自己朝向的那一面暴露能力
  （`getFacing()`），搬运对象只看该面相邻方块；`supportsFaceOnSide()` 也收窄到这一面，
  另外五面在面板上只允许关闭——不这样做，玩家能在死面上配出档位，看起来像配置生效了。

- `CommonProxy.registerCapabilities()` 遍历所有 `BaseMachineBlock`，按方块实体类型分发：
  - 线缆走 `CableBlockEntity.getEnergy(side)`；
  - 管道走 `PipeBlockEntity.getTransportHandler(side)`；
  - 机器走 `CmMachineBlockEntity.getEnergyStorage(side)` / `getItemHandler(side)` / `getFluidHandler(side)`。
- 面配置数组 `energyFaceData` / `itemFaceData` / `fluidFaceData` 是服务端权威镜像，不持久化、不 `@DescSynced`。
  打开 GUI 时 `buildMachineUI()` 推一次，变更时 `syncAllFacesToClients()` 推一次。
- **观察读与抽取权限分离**：读侧返回机器真实内容，写/抽侧按面权限拒绝。
  这是 AE2 样板供应器阻挡模式能正确判断目标机器是否为空的前提。

### 2.7 升级

升级组件在 `common/item/upgrades/`，由 `IUpgradableMachine` 与 `CmMachineBlockEntity` 消费。
类别由 `UpgradeCategory` 声明，数值由 `UpgradeEffect` 声明式给出。

**数据职责**（规范 v2，两端对称）：

| 来源 | 提供 | 代码位置 |
|---|---|---|
| 消费端机器 | 基准 FE/t（P） | `initialEfficientIn`，由 `setEfficiency` 赋值 |
| 消费端配方 | 配方耗时（T） | `FormsCombinedRecipe.time`，缺省 150 |
| 生产端机器 | 基准 FE/t（P） | `BASE_GENERATION_RATE` → `setEfficiency`，产能的唯一来源 |
| 生产端配方 | 持续时间（T）与 FE/t 修正倍率（m） | 数据包配方 `kenergyengineering:engine_fuel` → `EngineFuelRecipe` |
| 升级组件 | 只声明功率 / 速度 / 耗时 / 并行运行四类系数 | `UpgradeEffect(power, speed, duration, batch)` |

`T` 是基准刻度：消费端取配方耗时（`FormsCombinedRecipe.time`），生产端取持续时间（`engine_fuel.duration`）。

**结算公式**：

```
派生量（每次事件/配置重算时一次性写入）：
运行速度 N   = (1 + Σ速度增量) × k            自然数，基准 1；速度增量与 k 都是整数
运行耗时倍率 D = 1 + Σ(耗时系数 − 1)          基准 1.0（工序精简给 0.90 / 0.80 / 0.70）
并行运行数 B = (1 + Σ并行增量) × k            不支持并行运行的机器恒为 1

消费端：
配方刻度   = round(T × D)                     进度条的总刻度
运行功率   = P × Σpower × B                   面板上直接可见的那个 FE/t
实际耗时   = ceil(配方刻度 ÷ N) = ceil(T × D ÷ N)
一个周期的耗电 = 运行功率 × 实际耗时
           = P × T × D × Σpower × B ÷ N
每份耗电   = P × T × D × Σpower ÷ N           与 B 无关
FE / 流体 / 堆叠容量 = 基础容量 × B

生产端：
实际产出率 = P × m × Σpower × B
每份燃料的能量 = P × m × T                    与 N、B、D 都无关
实际耗时   = ceil(T ÷ N)                     引擎不读配方刻度，D 对它不生效
```

- 配方不声明绝对 FE/t：产能在两端都只由机器给出，配方只声明耗时与修正倍率，
  两者相乘才落到实际值。旧口径里「配方写 20 FE/t、机器写 30 FE/t」的两份绝对量互相覆盖，
  是歧义来源，现已收敛为「机器额定 × 配方修正」。

- 运行速度 N 基准 1，是**独立通道**：它只决定「每 tick 推进几格」——
  `实际耗时 = ceil(配方刻度 ÷ N)`——不参与每 tick 的耗电。速度是**自然数**：
  进度每 tick 推进整 N 格，不再有余数累积，进度条的两个读数因此恒为整数。
  功率只决定每 tick 耗多少电，并行运行数只决定一个周期做几份。四条通道各管一头，互不推导。
- 运行耗时倍率 D 是另一条独立通道：它缩短的是「配方本身有多长」——
  `配方刻度 = round(T × D)`——同样不碰每 tick 的 FE/t。两条通道同时装时相乘，
  互不冒充：超频回路管「每 tick 推进几格」，工序精简管「这道工序一共多少格」。
  之所以不把两者合成一个旋钮：玩家要能分别表达「同样的活干得更快」与
  「这道工序本身就变短了」，卡面也才能各写一行自己的量。
- 速度之所以不写成倍率：机器的基础速度恒为 1，倍率式提速（×1.20）会立刻产生
  1.2 这种小数 N，进度读数与推进格数都失去整除性。改写成「+N」后，
  一张卡就是明确的 N 格 / tick，玩家在进度条上看到的跳格数就是他实际拿到的速度。
  配方长度的缩减交给耗时倍率 D（百分比），两者分工不重叠。
- 并行运行数 B 是一个周期并行处理的份数：每份仍按同样的速度推进、耗时不变，整机吞吐则是单条流水线的 B 倍。
  熔炼机的三条 lane 是**结构并行**，每条 lane 各持自己的 B——两者相乘，整机一轮最多 `3 × B` 份。
  它乘 FE/t、产出、物品堆叠、流体容量与 FE 容量；生产端的 B 是「同时燃烧 B 份燃料」，
  产出、燃料消耗、总能量都 ×B，每份燃料烧的时间不变。`supportsBatch()=false` 的机器（光伏）B 恒为 1。
- 全局倍率 k 同时乘速度、除耗时、乘并行运行数：`N = (1 + Σ速度增量) × k`、`B = (1 + Σ并行增量) × k`。
  k 只取整数（2 / 3 / 4），速度增量也是整数，所以 N 与 B 始终是自然数；
  速度 ×k 与 B ×k 叠加后整机吞吐为 k² 倍，总 FE/t 同步 k²，每份耗电仍是 `P × T × D × Σpower ÷ N`。

| 术语 | 定义 | 代码旋钮 | 派生关系 |
|---|---|---|---|
| 运行功率 | 每 tick 的耗能强度 FE/t | `power` 倍率 | `fePerTick = initialEff × power × B` |
| 运行速度 | 每 tick 推进多少格配方进度，基准 1，**自然数** | `speed` 整数增量 | `N = (1 + Σspeed) × k` |
| 运行耗时倍率 | 配方本身长度的缩放，1.0 = 不改 | `duration` 倍率 | `D = 1 + Σ(d − 1)`，配方刻度 `= round(T × D)` |
| 运行耗时 | 一份产出的处理时间 tick | 无（派生） | `运行耗时 = ceil(T × D ÷ N)` |
| 耗电 | 运行功率 × 运行耗时 | 无（派生） | `P × T × D × Σpower ÷ N`（每份） |
| 并行运行 | 一个周期并行处理的份数 B | `batch` 增量 + 全局倍率 | `B = (1 + Σ增量) × k`，上限 76 |
| 全局倍率 | 整合组件的单一倍率 k | `UpgradeEffect.global(k)` | 速度 ×k、耗时 ÷k、并行运行数 ×k，耗电不变 |
| 配方功率修正 | 生产端配方对引擎额定 FE/t 的倍率 m | `EngineFuelRecipe.rateMultiplier` | `实际产出率 = P × m`，总能量 `P × m × T` |
| 整合组件唯一 | 全局倍率整机只能有一个 | `validUpgrade()` | 槽里有整合组件卡时，第二张直接拒绝插入 |
| 全机唯一 | 独特组件整机只有一个生效 | `activeSpecialization` | 第二张在 `validUpgrade()` 被拒 |

为什么要把速度、耗时、功率分成三条通道：若只留一个「速度 = 功率」的旋钮，就无法分别表达
「同样的活干得更快」（超频回路）、「这道工序本身变短了」（工序精简）与
「只改每份耗电、不改时间」（节能回路）这三类卡。现在每个量只有一个出口——
速度只乘推进格数、耗时倍率只乘配方刻度、功率只乘 FE/t——
叠多少张都不会凭空产生或吞掉能量。

三类别：

- **整合组件**（`TIER`）：只提供全局倍率，整机仅一个。三档分别为「升级：增强组件」（k=2）、
  「升级：充能组件」（k=3）、「升级：潜影组件」（k=4）。
  一个 k 同时覆盖三处：运行速度 ×k、运行耗时 ÷k、并行运行数 ×k，每份耗电不变。
  卡面只写「全局倍率 ×k」一行——它就是这三件事的总称，再列并行运行数 +n 属于重复。
  槽里已有一张整合组件卡时，`validUpgrade()` 拒绝后续任何一张（换档需先取出旧卡）。
- **增益组件**（`MODIFIER`）：提供单项参数增量，可叠加；四个系列各有 I / II / III 三级变体。
  每张卡只声明它真的要改的通道，不为了「留个代价」去动无关参数：
  「升级：超频回路」只加运行速度（+1 / +2 / +3），功率与配方长度不变，每份耗电随之 ÷2、÷3、÷4；
  「升级：工序精简」只缩短运行耗时（配方刻度 ×0.90 / ×0.80 / ×0.70，即 -10% / -20% / -30%），
  速度与功率不变，每份耗电同比降；
  「升级：节能回路」只压功率（-10% / -20% / -25%），速度与耗时都不动，每份耗电同比降；
  「升级：并行处理核心」只加并行运行数（+1 / +2 / +3），功率与运行耗时都不动。
  速度一律是自然数增量，功率与耗时倍率一律取 0.05 的整数倍（卡面百分比因此恒为 5% 的整数倍）。
  适用性由 `IUpgradableMachine.supportsBatch()` 判定：加工 / 配方 / 效果三类基类、熔炼机
  （每条 lane 各持 `laneB`）与燃料引擎为 true；光伏引擎（无燃料槽）覆写为 false。
  另有「升级：光合供能抑制」（只压功率 -20%，并注能）、
  「升级：作用范围扩展」（半径或可调上限，不改能量学）。
- **独特组件**（`SPECIALIZATION`）：提供模式 / 产出特化，整机仅一个生效，`validUpgrade()` 拒绝第二张。
  十一张专用卡都属于此类；`hasUpgrade(Class)` 只认本 tick 生效的那张，旧档里多插的独特组件不会误触发。
  熔炼机三张（配方模式 / 经验流体）、采矿场三张（产出模式）、信标一张（药水等级）、
  粉碎机两张（副产物压榨 / 筛选，互斥）、农场两张（奇异催生 / 幼芽复种，互斥）。
  后四张按能力声明放行：`supportsByproductTuning()` 与 `supportsHarvestSpecialization()`，
  不往 `isType()` 的机型字符串分支里继续塞条目。

结算入口是 `CmMachineBlockEntity.applyUpgradeEffects()`，每次事件或配置重算时由
`doBaseDataHeavy()` 在 `resetUpgradeEffects()` 之后调用一次：先筛 `canApply` 与 `maxPerMachine`，再按类别分组，
整合组件取最高档（放入已被拦截为一张，此分支只兜底旧存档、导入库存等多张残留）、
独特组件取第一个、增益组件线性叠加，然后一次性写入四个派生量——
`powerMultiplier = Σpower`、`runSpeed = (1 + Σ速度增量) × 整合组件 k`、
`durationMultiplier = 1 + Σ(耗时系数 − 1)`、`batchMultiplier = 整合组件 k`，
并只对生效的卡调用 `effect()`（模式 marker、范围、光合标记）。
容量侧由 `doBaseData()` 统一走 `scaledCapacity(基准, 扩充倍率)`：储能 `initialEnergyStorage × 并行份数 × k × 储能扩充`、
流体罐 `initialCapacity × 并行份数 × k × 储液扩充`、输出槽上限 `64 × B`。
支持并行的机器 k 已含在 `理论B` 里，不再重复乘；`supportsBatch()=false` 的机器（能量单元、熔炉）
并行份数按 1、另行补乘一次 k，所以它们装整合组件同样抬高容量。容量用长整型结算后钳到 int 上限，
避免 ×8 扩充叠 4 倍 k 溢出。`energyCapacityMultiplier / fluidCapacityMultiplier` 只由增益组件写入，
按卡面倍率直接相加（2 张 ×8 = ×16，未装卡回落 1.0），`resetUpgradeEffects()` 里回落 1.0。

便携式能量单元（物品）走 LDLib2 的手持物品界面：`EnergyUnitItem` 实现 `HeldItemUIMenuType.HeldItemUI`，
服务端由 `OpenEnergyUnitPayload` 按主手/副手判定后 `openUI(player, hand)` 打开。
界面不缓存 ItemStack 快照：能量表与升级槽处理器都经 `Supplier<ItemStack>` 现取手持栈，
背包同步把槽里的对象换成新实例后仍连着真数据；升级槽是真实容器槽，
服务端改卡即写回 `CUSTOM_DATA`（energy / charging / upgrades 三键整体重写），
再由容器槽同步推回客户端。`item_ids` / 指南页与方块能量单元共用「整合组件 + 储能扩充」两族白名单。

生产端另有两条：`EngineBlockEntity.tick()` 按 `P × m × s × B` 产出、按实际写入量扣燃料
（缓冲满时不扣，避免「燃料烧掉电没发出」）。`m` 与 `T` 来自数据包配方见 2.8，
`fuelRateMultiplier` 在开始烧一份燃料时锁定、烧完归 1.0，`getActualEfficiency()` 乘上它，
保证面板显示与实际产出同口径；同一时刻把 `fuelTicksTotal = ceil(能量 ÷ (效率 × B))`
写入同步字段，燃料条据此显示「已消耗 / 总 tick」（B 与效率在这一刻锁定，中途换升级不会失真）。
范围面板 cap 的通用化仍属二期。

tooltip 由 `UpgradeTooltipFormatter` 生成，只写升级组件自身带来的收益，且只写实际改动的通道——
整合组件给「全局倍率 x2 / x3 / x4」一个关键词行（该关键词已定义速度、耗时与耗电的变化，
并行运行数没有变化也不再补一行「+0」）；增益组件只出现运行速度（+N）、运行耗时（±n%）、
运行功率（FE/t）、并行运行数里被改动的那几行，**没有变化的维度整行不写**，不再有「不变」行。
速度与耗时是两条独立通道（每 tick 推进几格 / 配方有多长），两张卡各写各的行，不互相折算。
数值写法：速度行写整数增量（`+1`），倍率行整数写 `x2`、其余一律百分比（`+20%` / `-25%`），
功率与耗时倍率都保证是 5% 的整数倍。
**不新造词条**：完成一份产出的耗电是功率与耗时的乘积，玩家自己相乘即可，卡面不单独成行。
**不写插件类别，也不写「仅一个生效」「与某者互斥」「仅某类机器可用」之类的约束文案**——这些约束由
`validUpgrade()` / `canApply()` 在放入槽位时直接拒绝（右键快捷安装会落到「不支持安装」提示），
玩家不需要先读文案再避坑。

例外与现状：

- 粉碎机的副产物倍率只作用于 `0 < chance < 1` 的概率输出；确定性产出与催化剂不受影响。
  `collectBatchOutputs` 用有效概率掷骰并按压榨倍率放大产出量，`canFitOutputs` /
  `canFitOutputsForBatch` 取同一倍率算最坏容量，保证快照-模拟-提交一致。
- 农场的催生按固定生长阶段推进（不消耗骨粉、不产生掉落）；复种不消耗种子槽物品，
  只铺到四邻的空耕地。两张卡都只写 marker，收获路径通过 `hasUpgrade(Class)` 查询。
- 「升级：星辉能量传输」归增益组件但 `modifiers()` 为空，能量限速取消后暂无可观察效果，二期接入缓冲 / 传输维度。
- 所有带范围的机器统一接范围调节面板，`LevelupRg.canApply` 改以 `supportsRangeAdjust()` 为门禁
  （`RadiusMachineBlockEntity` 全线 true，破坏器 / 成型器各自覆写 true，其余机型 false）。
  `LevelupRg` 不再 `setCurrentRadius`，只调用 `applyAdjustRangeCapMultiplier(2)`：每张把面板的
  **可设上限**翻倍，实际范围始终由面板决定。上限底数由 `baseRangeCap()` 给出——采矿场 16、
  模拟信标 48、农场与生物粉碎器 9、破坏器与成型器 `ADJUST_BASE_CAP=1`（半单位），硬上限 64；
  `resetUpgradeEffects()` 在每次事件或配置重算时重新打底再叠升级，`doBaseData()` 把越界的范围与偏移收回。
  旧档里 `rangeX/Y/Z` 是未接面板时的占位值 1，`RadiusMachineBlockEntity` 用 `@Persisted rangeMigrated`
  哨兵在首次 tick 把设备默认跨度写回，破坏器 / 成型器不迁移（它们本来就在用面板）。

### 2.8 引擎燃料（数据包）

燃料是**生产端的数据包配方**，不是 Java 里的表：每一项 `data/<ns>/recipe/engine_fuel/*.json`
声明「这个物品（或标签）在某台引擎上烧多久、产出率打几折」。

```json
{
  "type": "kenergyengineering:engine_fuel",
  "ingredient": { "tag": "c:ingots" },
  "engines": ["metalizer"],
  "duration": 250,
  "rate_multiplier": 1.0
}
```

| 字段 | 必需 | 含义 |
|---|---|---|
| `ingredient` | 是 | 物品或标签，不能为空 |
| `engines` | 否 | 适用的引擎 id 列表；省略 = 全部引擎 |
| `duration` | 是 | 持续时间 T（tick），即额定功率下这份燃料的燃烧时长 |
| `rate_multiplier` | 否 | 对引擎额定 FE/t 的修正倍率 m，缺省 1.0 |

引擎 id 由各 `EngineBlockEntity` 的 `fuelEngineId()` 给出：`extractor` / `metalizer` /
`biomass` / `solar`。被认领时只读两件事——`duration` 进 `maxFuel`，
`rate = round(引擎额定 × m)` 进实际产出率；因此一份燃料的总能量
`round(额定 × m) × duration` 是引擎与配方共同决定的固定量，升级只抬产出率、按同样倍率缩短持续时间。

查询入口只有 `EngineFuels.profile(level, engineId, engineRate, stack)`：精确物品先于标签
（按 `ingredient.getItems().length` 升序），同优先级取先注册者。索引按 `RecipeManager` 实例
缓存在 `WeakHashMap` 里——单人游戏客户端与服务端各有一个 `RecipeManager`，共用单字段缓存会
互相挤掉、每 tick 重建一次索引。数据包没覆盖的物品再回退到原版燃烧时间
（`getBurnTime(SMELTING)`，按旧口径 20 FE/燃烧 tick 折算），这条兜底**只给萃取引擎**：
金属与生物质引擎的燃料是白名单，不能被兜底放进来。

`MatchFuel` 退化为纯值对象（`FuelProfile(rate, durationTicks, rateMultiplier)` 加
`of` / `budget` / `isEmpty`），旧版约 50 项的硬编码燃烧表已删。初始数据由 `KERFuelGen` 在
`runData` 生成 59 个 `recipe/engine_fuel/<引擎>/<物品|标签>_<id>.json`，数值与旧硬编码逐位一致
（`duration = ceil(能量密度 × 原版燃烧 tick ÷ 引擎额定)`）；此后增改燃料只动数据包或 KJS。
JEI / EMI 的燃料页读同一份数据（`EngineFuelDisplay` 只是展示记录，与 `CoolantRecipe` 同构），
展示层不再出现 `MatchFuel`。

KubeJS 侧 `KERRecipeSchemas` 为 `kenergyengineering:engine_fuel` 注册了 schema，
字段名与数据包一致，可用 `event.custom({ ... })` 直接增改；`engines` 与 `rate_multiplier`
可省略，落回「全部引擎 / 1.0」。

### 2.9 冷却剂

冷却器（`CoolerBlockEntity`）按 `effectInterval` 周期把**正面一格**机器的 `progress` 直接推进
`reductionTicks × lockedB` tick；一份冷却剂作用 `uses` 次后消耗。它不启动机器——`conditionStart()`
要求目标机器已在运行。

准入与数值都是数据驱动（`api/option/Coolants`），与金属燃料按品位标签分档同构：

| 标签 | 周期 | 每次推进 | 次数 | 内置成员 |
|---|---|---|---|---|
| `c:coolants` | — | 准入总标签 | — | 三个分档标签 |
| `c:coolants/basic` | 10 s | 20 tick | 64 | `minecraft:ice` |
| `c:coolants/standard` | 8 s | 40 tick | 64 | `minecraft:packed_ice` |
| `c:coolants/premium` | 5 s | 80 tick | 64 | `minecraft:blue_ice` |

数据包或第三方往标签加物品即可新增冷却剂，无需改代码；`Coolants.register(Item, Coolant)`
保留为代码侧覆盖，优先级高于标签。展示条目 `CoolantRecipe` 是伪配方（无 `RecipeType`），
形状与引擎燃料的展示记录 `EngineFuelDisplay` 一致，由 JEI 在运行时按标签合成。
`usesRemaining` / `coolantTotalUses` 是服务端每 tick 写的 `@DescSynced` 镜像——GUI 进度栏在客户端求值，
不经 `@DescSynced`/RPC 的字段到不了客户端。

**非机器页面靠一份清单登记**：`KERJeiPlugin.buildAuxCategories()` 同时供
`registerCategories` 与 `registerRecipeCatalysts` 使用（熔炉桥接 3 页、引擎燃料 3 页、冷却剂 1 页）。
JEI 的模组分页按 `RecipeType` uid 的命名空间归组，这些页面全是 `kenergyengineering:` 前缀，
所以「同一模组一组」要靠同一份清单保证；此前冷却剂页是两处手写清单末尾各追一行，
加页面时漏一处就会与其余 KER 页面脱节——不再保留那种写法。

### 2.10 槽位堆叠、插入去重与超 99 持久化

堆叠上限由 `CmMachineBlockEntity.installBatchSlotLimit()` 一处给出，全机器统一：
可进/可出的槽 = `物品 maxStackSize × 理论 B`，不可堆叠物品（工具/武器槽）保持 1，
其余槽用 64。各机器不再自写 provider（旧实现按 `slotInfo` 或硬编码索引各算一份，
且固定 `64 × B` 会凭空放大非 64 上限的物品）。`MachineItemHandler` 的
`getSlotLimit`/`getStackLimit` 在 provider 生效时绕过 `maxStackSize`，并保证不低于槽内既有数量。

超 99 的数量必须走自定义读写：vanilla `ItemStack.CODEC` 的 count 是 `intRange(1, 99)`，
`ItemStackHandler.serializeNBT` 经 `ItemStack.save()` 编码超限堆叠会抛。
`MachineItemHandler` 因此覆写 `serializeNBT`/`deserializeNBT`，以 count=1 走 vanilla 编码、
真实数量另存 int 键 `BigCount`；`SharedStorage`（频道物品存储，上限 64×成员数）与
扩容迁移分支共用同一对 `saveStack`/`readStack`。网络侧不受此限（`OPTIONAL_STREAM_CODEC`
写 varint），所以只有一条持久化通道需要覆盖。

提取侧与堆叠侧同源：`MachineItemHandler` 覆写 `extractItem`，单次上限取槽内实际数量，
不用 `ItemStack#getMaxStackSize()`。NeoForge 父类把单次提取封顶在物品自身堆叠上限（通常 64），
超堆叠槽在「先插目标、再按插入量扣槽」的调用方（主动输出）会按意欲量记账而复制物品，
在「只调一次、忽略返回值」的调用方（扳手拆卸）会留下搬不走的余量。

provider 只统一了「上限从哪来」，写入侧仍要各自去问：走 `RecipeMachineBlockEntity`
的机器由 `computeEffectiveSlotLimit` 给出 `64 × lockedB`，自带并行运行数学的机器
（熔炼机）必须改问 `itemHandler.getEffectiveSlotLimit(slot, stack)`——直接用
`ItemStack#getMaxStackSize()` 判余量会把输出槽悄悄封顶在 64，倍增上限形同不存在。

同一物品在本机只能占用一个槽位，由 `CmMachineBlockEntity.canPlaceItem()` 统一把关：
它是 `valid(int, ItemStack)` 之上的合成入口，item handler 的 validator、面 capability、
GUI `mayPlace`、管道与主动 IO 都走它，所以子类的 `valid` 覆写不会绕过这条规则。
判定按槽位角色分组（可插入的槽之间互斥、可抽出的槽之间互斥，输入与输出互不影响），
只比物品本体不比 components——与 `FormsCombinedIngredient#contains` 的匹配口径一致，
感应炉那类严格匹配（占用槽数必须等于原料种类数）因此能在放置时就被拦住。
机器自身产出走 `setStackInSlot`/`grow`，不经这道门，产物可以正常跨输出槽溢出。
电池仓、创造单元与频道共享存储覆写 `enforcesUniqueItemSlots()` 返回 false 退出：
同款电池分放充/放两槽、同物品跨成员槽聚合都是正常用法。

---

## 3. 注册与数据生成

### 3.1 Registrate

所有方块、物品、方块实体、流体走 `Registration.REGISTRATE`（`KERRegistrate` 单例）。
`CommonProxy.onRegister(RegisterEvent)` 的初始化顺序：

```
KERBlocks → KERFluids → KERBlockEntities → KERRecipeTypes → KERItems
```

`KERBlocks` / `KERItems` / `KERFluids` 里的 helper 负责统一模型、blockstate 与语言；具体模式见
`../CONTRIBUTING.md` 的「Registrate 注册」一节。

### 3.2 数据生成

| 入口 | 位置 | 职责 |
|---|---|---|
| `DataGenerators.gatherData` | `data/DataGenerators.java` | `zh_cn` 语言 Provider、材料变体配方、材料聚合标签、邻居兼容配方、原版打包/拆分配方、动态注册表补丁（矿石生成） |
| `KERDataGen.init` | `data/KERDataGen.java` | 给 Registrate 挂语言 Provider（`KERLangHandler`、`KERTagLangGen`） |
| `KERRecipeGen` | `data/KERRecipeGen.java` | 材料变体配方 |
| `KERMaterialTagGen` | `data/KERMaterialTagGen.java` | `c:mats/<材料>` 聚合标签（锭或粉）；含 `NEIGHBOUR_MATS` 的邻居材料与合金 |
| `KERCompatGen` | `data/KERCompatGen.java` | 邻居模组兼容配方（EIO 系，`mod_loaded` 条件门控） |
| `KERVanillaPackGen` | `data/KERVanillaPackGen.java` | 原版打包/拆分配方 |
| `KERWorldGenGen` | `data/KERWorldGenGen.java` | 主世界锡/镍的 configured·placed feature 与 `neoforge:add_features`，经 `DatapackBuiltinEntriesProvider` 产出到 `worldgen/` 与 `neoforge/biome_modifier/` |

跨模组的「材料族」标签一律放 `c:` 命名空间、由 DataGen 生成，成员写成
`{"id": "#c:ingots/x", "required": false}`：材料缺席时条目自动落空、引用它的配方因输入标签为空
而不匹配，不需要为每个邻居模组维护文件，也不需要运行期注入——NeoForge 1.21.1 没有受支持的
加载期标签写入点（`TagsUpdatedEvent` 已在冻结之后）。判据只看粉形态：铁/铜/金的锭用原版物品，
`isRegistered("ingot")` 为 false 而 `c:ingots/X` 照样存在，拿它当判据会静默丢掉配方输入。

Registrate 自动产出方块/物品模型、blockstate 与英文语言；`src/generated/resources/` 是输出目录。
中文由多路合并：

1. `KERBlocks.ZH_NAMES` / `KERItems.ZH_NAMES` / `KERFluids.ZH_NAMES`；
2. `KERLangHandler.ZH_ENTRIES` 与 `KERTagLangGen.ZH_ENTRIES`；
3. `KERCreativeModeTabs.ZH_NAMES`、`KERFluids.ZH_FLUID_KEYS` 与 `DataGenerators` 里的硬编码杂项；
4. 手写 `src/main/resources/assets/kenergyengineering/lang/zh_cn.json` 补全。

英文名在注册链的 `.lang("English Name")` 设置，同时维护 `EN_NAMES` 以生成裸键；
`KERItems` / `KERBlocks` 的 `EN_NAMES` 与 `ZH_NAMES` 还会生成 `kenergyengineering.<id>` 裸键。
新增中文条目时同时提供英文原文；中文字符串文件保持 UTF-8。

### 3.3 配方

`FormsCombinedRecipe` 支持物品与流体输入/输出的组合形式，由 `FormsCombinedRecipeSerializer` 序列化。
当前注册五类：

| 配方类型 | 输入槽 | 输出槽 |
|---|---:|---:|
| `pulverizer` | 1 | 4 |
| `compressor` | 2 | 1 |
| `psionicant` | 2 | 1 |
| `induction_furnace` | 3 | 1 |
| `refiner` | 2 | 2 |

配方机器的 `findRecipe()` 返回当前配方；`RecipeMachineBlockEntity` 负责 B 锁定与原子产出。
配方变化会重置进度。

第六类 `engine_fuel` 不参与槽位循环（见 2.8）：没有输出槽、`isSpecial()` 为 true，
只被引擎与 JEI / EMI 查询，初始数据由 `KERFuelGen` 生成。

矿石处理是「矿石→粗料→粉」三段式，由 `KERRecipeGen.ORE_CHAIN` 生成（`recipe/pulverizer/chain/`）：
输入用标签（`c:ores/X`、`c:raw_materials/X`），输出写具体物品。材料缺席时靠 `neoforge:conditions` 的
`not(tag_empty)` 在加载期剔除，所以别的模组只要给这些标签加成员就能接上；但输出侧要求粗料与粉都能
落到具体物品，解析不到的材料就不生成。同一输入标签不得再留旧的直出配方
（旧的 `*_dust_ore` / `*_dust_raw` 已删，否则 `findRecipe` 匹配歧义）。

每段把「谁能提供这一样」列成候选：铁/铜/金的粗料只有原版、粉有本模组/Mekanism/沉浸工程/ATO 四家；
锡/镍本模组与邻居都有；铅/锇/铀/铝/银来自邻居；铱/铂/锌来自 ATO；万用金/振金/不可得金来自 Allthemodium。
只有一个候选时按输出归属写 `neoforge:mod_loaded`（原版与本模组不写）；多个候选时每个候选各写一条**互斥变体**，
由自定义条件 `kenergyengineering:provider_priority` 在加载期按 `compat.providerPriority` 选出唯一赢家。
变体之间输入签名相同，但只有一条进配方表，所以不算 `findRecipe` 歧义（`RecipeSignature` 认这个例外）。
两段各自选人，粗料与粉允许来自不同模组——第二段吃 `c:raw_materials/X` 标签，接得住任何一家的粗料。
新增邻居后由兼容层转换器按同一优先级报出可补候选，再往表里加候选，不必重新决定归属。
默认顺序是「本模组 → ECO（自带铝/钨矿石与铝/钨/铁粉，排第二）→ EIO 进化 → EIO → 通用机械 →
沉浸工程 → ATO → Allthemodium → 原版」，写在 `KERConfig.CompatConfig.DEFAULT_PROVIDER_PRIORITY`；
`tools/compat/config.json` 里的同名列表是编写期版本，两者要一起改。
安装了 Almost Unified 且 `compat.preferAlmostUnified` 开启时，条件在数据包加载期通过其 API
`getVariantItemTarget` 查询候选输出的统一目标：目标属于本候选组时由其模组获胜，未配置统一标签、
目标不在候选组或来源被关闭时退回 `compat.providerPriority`。每个 `provider_priority` 条件带
`outputs`（与 `candidates` 同序的具体物品 id）供查询，老数据缺省时按空列表处理并走内置顺序。

**同一台机器不得有两条可匹配配方**：`RecipeSignature` 定义「类型 + 输入集合」签名，两处强制——
生成期 `KERRecipeGen`/`KERCompatGen` 落盘前 `claim`，撞车直接让 DataGen 失败；运行期 `KERRecipeAudit`
在 `RecipesUpdatedEvent` 里按机器类型分组复查，冲突打 ERROR（它看的是条件过滤与数据包覆盖之后真正加载的那份）。
NeoForge 1.21.1 只有客户端的 `RecipesUpdatedEvent`，没有加载后增删配方的钩子，
所以专用服务器上的冲突要等配方同步到客户端才报得出来；成批的机械导入还要靠 `tools/compat` 的校验脚本兜底。
`claim` 另外登记「输出文件 → 签名」：邻居按材料分层存放配方（ATO 的 `sag_milling/aluminum/ingot.json`），
只取文件名会让几十条写进同一个输出路径、静默互相覆盖，这条检测专门拦它。

**同输入的条件分流不算撞车**：`mod_loaded(X)` 与 `not(and(mod_loaded(X), compat_enabled(X)))`
成对出现的两条同签名配方，加载期只有一条成立，`claim` 与 `KERRecipeAudit` 因此放行——
判据是「两条能否同时生效」，无条件配方仍与任何同签名配方冲突。兜底侧否定的是「来源可用」而不是
「模组在场」：玩家用 `compat.disabledSources` 关掉某个来源后，兜底分支要能接上，否则那些输入一条配方都不剩。`KERCompatGen.GRIND_SPLIT` 靠这个在邻居之间二选一：
煤按 EIO → 通用机械出粉（Mek 在时带硫粉副产），木炭与焦炭装了沉浸工程时按对方的黑染料、焦炭粉走，
砂岩装了沉浸工程用它的（带硝石）、只有 EIO 时用 EIO 的（双倍概率），红砂岩两版都出红沙。
手写兜底分支（`recipe/pulverizer/` 里带 `not(mod_loaded(X))` 的那几条）与兼容行成对。

**素材不需要邻居的兼容行不留在兼容层**：输入输出全是原版物品或通用标签的行转正为原生配方
（烈焰棒、骨头、深板岩、石头、石英块、紫水晶块、粗土、下界疣块、海晶系列、骨粉染白），
不再随 `compat_enabled` 一起消失。不导入的邻居条目登记在 `tools/compat/config.json` 的 `droppedRows`
并写明原因，重跑转换器不会塞回来。

**自适应池里不只有矿石链**：`KERRecipeGen` 还按材料生成 `c:storage_blocks/raw_X → 粉 9(+9×40%)`
与 `c:ingots/X → 粉`（后一段只补本模组没注册粉的材料，否则与 `PULV` 表撞同一输入），
输入全部走标签，所以邻居材料自动接得上。固定比率合金（默认配比按 ATO 的
`crafting/<alloy>/alloy_blending_from_dust.json`：青铜 3 铜 + 1 锡 → 4、黄铜 3 铜 + 1 锌 → 4、
因瓦 2 铁 + 1 镍 → 3、电子与康铜 1 + 1 → 2）也在池里，表内只写材料 id 与份数，
实际标签由 `KERRecipeGen#matInput` 决定——该材料有 `c:mats/X` 聚合标签就自动升级成粉或锭皆可入，
聚合标签由 `KERMaterialTagGen` 生成，成员是对 `#c:ingots/X` / `#c:dusts/X` 的可选引用，
所以「谁提供这种金属」完全交给数据，不在代码里点名物品；`NEIGHBOUR_MATS` 那批邻居材料与五种合金
因此也自动进池。**这套标签只服务感应炉**：合金只看元素种类，粉与锭等价；粉碎机与压缩机按工序只认锭，
否则会出现「1 粉压出 2 板」这类与原生不对等的产出。输出侧仍必须是具体物品，按候选模组写互斥变体（`provider_priority`）。

**兼容层每源可关**：`KERCompatGen` 每条配方除 `neoforge:mod_loaded` 外还带
`kenergyengineering:compat_enabled`（`source` = 该行首个门控模组），`compat.disabledSources` 列出的来源
其配方在加载期整体消失，JEI 也就无从显示——「关闭」与「隐藏」是同一件事。
关掉某来源同时让它退出上面的材料归属竞选，两个开关语义一致。
邻居配方自带的第三方 `mod_loaded`（如 EVO 只在装了 Industrial Foregoing 时才有的合金行）与
`not(tag_empty)` 材料门控都要一并带过来：少了它们，JEI 会显示一条原料或前置根本不在场、
永远跑不起来的配方——「同步的兼容显示」靠的就是这两条。

**转换器只打基底，判断留给人**：`convert.js` 做机械转译，凡是它替人做的判断（排除、同输入取代、
与原生配方撞车而跳过、输出无人提供）都写进 `tools/compat/out/review.md`，逐条列出来。
`inject.js` 在清单缺失或早于 `rows.json` 时拒绝写回，确需跳过用 `--force`——
「跑完转换器就注入」会把没人看过的决定带进代码，邻居更新时最难查的就是这类静默改写。

**配置界面入口**：`KERClientSetup` 里注册 `IConfigScreenFactory` → `ConfigurationScreen::new`。
NeoForge 自带这套配置界面，FML 的 Mods 面板与 Mod Menu 读的都是同一个扩展点，
不注册则两边都不出现 Config 按钮；注册留在客户端源集，专用服不会加载这些客户端类型。
界面文案的键由 NeoForge 拼成 `<modid>.configuration.<点分路径>` 与 `...<路径>.tooltip`
（没有 tooltip 时回退 TOML 注释原文），少一条就在界面上直接暴露键名。因此**每个 define 都要在
`KERLangHandler#addConfig` 里有名字**，分组（`machine`/`energyUnit`/`farm`/`compat`/`client`/`panelAnimation`）
与 `section.common`/`section.client`/`title` 同样要写；加配置项时按同一处补中英文。

**配方输出一律是具体物品**：标准语义里输出是一个确定的 ItemStack，写成标签按标准处理会得到空产物，
而且症状是「产物少了一件」而不是报错（输入侧走实时 `contains()`，照常匹配）。需要标签匹配时，
在编写期按「期望兼容 mod 优先级」（本模组 → NEO ECO AE → EVO → EIO → Mekanism → 沉浸工程 → ATO → Allthemodium → 原版）
取该标签的第一个可用成员落成具体物品，解析不到就不导入，邻居增减后重跑转换器对齐。
配方行的 `neoforge:mod_loaded` 门控按输出物品所属命名空间自动推导，可叠加多个模组。
**冲压承接按源顺序取赢家**：`neighbourRecipes.compressor` 同时列 ATO 与沉浸工程的 metalpress 目录，两者是同一个机器类型（ATO 的冲压配方就写成 `immersiveengineering:metal_press`），模具换成本模组的对应模具（`mold_plate`/`mold_gear`/`mold_rod`/`mold_wire` → `mould_plate`/`mould_gear`/`mould_rod`/`mould_string`），`mold_bullet_casing` 与 `mold_unpacking` 无对应模具（各 1 条配方）所以跳过。同一「材料 + 模具 + 份数」只留一个赢家：`convert.js` 的 `seen` 按源顺序先到先得，后面的来源报「同输入已由前一个来源提供」；同来源内出现相同签名不静默丢弃，会照样写出让生成期断言报出来。赢家落在前一来源的目录与 `compat_enabled` 开关上，所以只装沉浸工程的包拿不到与 ATO 同材料的那批板与杆（9 条本可回收，缺口记在 `docs/TODO.md`）。对方的杆与线把产物写成 basePredicate 包 tag 再加 count 的形状，读结果时也要先摊平，否则整批 `c:rods/*`、`c:wires/*` 会被当成「输出无人提供」静默丢掉（这个坑以前只在 `inputOf` 侧防住了）。

**模具只用一个通用标签**：压缩机 `valid(slot, stack)` 只读 `c:moulds` 决定模具能否进催化槽，
不再有 `c:moulds/shape` 那类功能子标签（成员直接列在 `c:moulds` 里，`KERTagLangGen` 也不再为子标签出语言键）；
具体用哪种模具由配方自己写明 `kenergyengineering:mould_*` 的静态输入（`chance: 0` = 催化位，不消耗、不随并行运行数倍增），
分类标签对匹配没有任何作用，留着只会让人以为删掉某个子标签会改变行为。
全部模具（含空白模具本身）先由 8 铁锭围圈或 4 铁板空心十字合成空白模具，再经切石机一对一切成具体模具；
旧的「锡锭摆形状」工作台配方已删，新增模具只需往 `KERRecipeGen.MOULDS` 加 id 并补材质。
`FormsCombinedIngredient#itemMembers`/`fluidMembers` 的惰性解析只服务于标签输入的判定与展示，
不是允许标签输出的理由。

跨模组内容集中在 `KERCompatGen`：一条表 = 一份配方，输出到 `recipe/compat/<modid>/<机器类型>/`
（必须分子目录——EIO 的 `alloy_smelting` 与 `sag_milling` 存在同名文件，平铺会互相覆盖），
每条带 `neoforge:mod_loaded` 条件，未装邻居时整体消失，所以生成结果与本机是否安装邻居无关，
CI 与本地产出一致。机械导入的合金表与研磨表都来自对方数据（AE2 家族的水晶行例外，见下）：时间按对方每次总能耗折算到本模组的
15 FE/t 换算已废弃——IE 一次 51200 FE 会顶到旧的 1200 tick 上限，与原生差一个数量级；
现在按机器尺规给时长：感应炉 50 tick × 输入物料份数、粉碎机一次操作 120（粗矿块类 9 份输入 200）、
压缩机恒 100（规则写在 `tools/compat/config.json` 的 `timeRule`，与 `KERRecipeGen#furnaceTime` 同一套）；
金属输入写 `c:ingots/X`，只有感应炉会在该材料存在 `c:mats/X` 时升级成「锭或粉皆可入」，粉碎机与压缩机不收粉；
输入签名与本模组已有配方相同的条目不导入，本模组语义优先；两张表在同一次 DataGen 里互相 `claim`，
漏网的重复会在生成期直接失败，而不是等到实机里发现某条配方永远匹配不上。

**AE2 家族的水晶承接是手写行**，不走转换器：对方用的是 `ae2:inscriber`／`mekanism:crushing` 这类外部机器类型，导入它们等于替邻居重述配方。写法是一条表行对应一个 `c:gems/<水晶>` 输入标签（`ae2` 的 certus 与 fluix、`extendedae` 的 entro、`extendedae_plus` 的 lattra、`data_energistics` 的 data_crystal、`ae2cs` 的 resonating，以及只由 `ae2cs` 填充的 `c:gems/sky_stone_crystal`），输出恒为同一模组自己的粉，所以 `neoforge:mod_loaded` 按输出所属命名空间门控就能保证产物存在，输入侧靠 `not(tag_empty)` 在标签无人填充时整条消失。这些行不参与 `providerPriority` 归属竞选：同一条输入标签只有一个赢家（那位水晶的主人），没有多家争同一材料的情形。`neoecoae` 的两条水晶行原先连着 `mekanism` 门控（数据取自对方的 `crushing`），而对方另有不依赖通用机械的 `inscriber` 路线，故已放宽为只门控 `neoecoae`。

---

## 4. 频道系统

频道是跨维度、跨机器的虚拟共享存储，按类型隔离：

- `ChannelKey(name, type)`：名称 + 类型，同名称不同类型是不同频道。
- `ChannelType`：`ITEM` / `FLUID` / `ENERGY`。
- `ChannelRegistry`：频道注册与查找。
- `SharedStorage`：共享存储本体。

方块实体在 `common/blockentity/channel/`：

- `AbstractChannelBlockEntity`：频道接入、共享存储绑定与生命周期。
- `ChannelItemBlockEntity` / `ChannelFluidBlockEntity` / `ChannelEnergyBlockEntity`：三类频道。
- `ChannelItemHandlerFacade` / `ChannelFluidHandlerFacade`：对外的 capability 门面。

主动搬运（`IN` / `OUT` 面）与外部接入走同一份共享存储：拉进来直接落到共享槽位 / 罐 / 单元，
推出去也从共享取源；本地缓冲只承担未接入时的面板占位与断开回流的最后一程，见 2.6。

GUI 走「末影箱模式」：频道目录、创建、接入、退出、删除（仅空频道）。Jade 显示接入状态。

---

## 5. 传输系统

线缆与管道在 `api/transmission/` 与 `common/blockentity/`：

- `CableBlockEntity`：能量线缆，四档。基础 200 FE/t（1 kFE 缓冲）、石英 1 kFE/t（20 kFE）、
  蔚蓝 4 kFE/t（50 kFE）、星光 200 kFE/t（无限缓冲）。GUI 旧文案写 1/10/100/无限 kFE，以代码为准。
- `PipeBlockEntity`：物品管道，三档（普通 / 白 / 黑）。
- `TransferNetworks`：网络连接与传输调度。
- `CableBased`：共用方块形态；连接外观由 `CableRenderState` 承载，不进方块状态。

管道连接模式对齐 TE4-New 基准：`NONE` / `NORMAL` / `PUSH` / `PULL`。
源边只有显式 `PULL` 面才主动从设备抽取；默认 `NORMAL` 不再自动搬运。
**旧档已放置管道升级后需要用扳手重新设定模式**，物品不会丢失，留在原容器。

传输系统当前冻结维护：只修 bug，不做结构改造。

### 5.1 连接外观（渲染态）

连接本质是渲染态，不进 `BlockState`。旧实现给六个方向各挂一个 `IntegerProperty(0..2)`，
连同 `ACTIVE` 与 `WATERLOGGED` 让单方块有 3^6 × 2 × 2 = 2916 个状态、7 个方块合计 2 万余个；
注册表冻结时要逐个建碰撞箱与 `faceSturdy` 缓存，是启动期最大的一笔固定开销。现在分四层：

| 层 | 位置 | 职责 |
|---|---|---|
| 数据 | `api/transmission/CableRenderState` | 六向连接值（0 无 / 1 管道间 / 2 设备）+ `active` 位，打包进一个 `int` |
| 权威 | `CableBlockEntity` / `PipeBlockEntity` 的 `renderPacked` | 服务端重算；碰撞箱在服务端也读它 |
| 传输 | `getUpdateTag` / `getUpdatePacket` | 随区块下发与 `sendBlockUpdated` 送达客户端 |
| 渲染 | `client/model` 的 `CableBakedModel` + `CableModelParts` | 按打包值拼 quad，按值缓存（至多 1458 项） |

- 方块状态只剩 `ACTIVE` × `WATERLOGGED`，7 个方块合计 28 个；blockstate 四个 variant 都指向占位核心模型。
- 服务端 `refreshRenderState()` 从 transmitter 位图重算，值变了才 `sendBlockUpdated(..., UPDATE_CLIENTS)`；
  flags 不含 `UPDATE_NEIGHBORS`，不会走 `neighborChanged → refreshConnections` 递归。
- 客户端 `applyRenderTag` 落值后要做两件事：`requestModelDataUpdate()` 只把坐标记进 `ModelDataManager`
  的待刷新表，真正让区块重新烘焙的是 `sendBlockUpdated`。缺一个就只剩旧外观。
- `getUpdateTag` / `getUpdatePacket` 必须覆写：原版默认返回空标签与 `null`，不覆写客户端永远收不到渲染态，
  建 BE 时打包值恒为 0。
- 零件模型在 `RegisterAdditional` 登记，`ModifyBakingResult` 里把 7 个方块的全部状态换成动态模型；
  `CableModelParts` 用 `QuadTransformers` 预旋转六个方向，并同步旋转 `BakedQuad#getDirection()`——
  面剔除按它判断，只转顶点会留下错误方向。
- 旧档方块状态里的连接属性会被静默忽略，首 tick 重新组网后外观自动恢复。

---

## 6. GUI、同步与网络

### 6.1 GUI

- `KERMachineBlockUIFactory`：机器 UI 的统一工厂。
- **GUI 素材目录按控件角色划分**（`textures/gui/`）：`panels/` 底图（机器窗口、九宫格面板、面板叠加底图、
  频道条目与列表底图、配方查看器底图）；`buttons/` 带交互状态的按钮图（频道按钮、接入状态小按钮、配置类型钮、
  范围调节加减钮）；`icons/` 语义图标（左/右缘页签头、面配置七变体 `face_off` / `face_be_out` /
  `face_be_in` / `face_both` / `face_in` / `face_out` / `face_both_in_out`、主动开关三态
  `face_active_off` / `face_active_in` / `face_active_out`、清空按钮 `face_all_off`、红石模式三态）；`slots/` 槽位；
  `gauges/` 仪表；`progress/` 进度条与箭头；`legacy/` 旧图集兜底。共用目录内的文件名带归属前缀
  （`channel_` / `config_mode_` / `adjust_` / `face_` / `redstone_` / `panel_`），所有路径只在 `KERConstants` 登记。
- `RevealProgressBar`：渐显进度条，按 UV 裁切显示能量/燃料/进度。
- `KERFluidSlot`：流体槽。
- `TransferModeButtonState`：面配置按钮状态。
- 机器界面的三个切换（扫描模式 / 范围显示 / 应用附魔）已由 44×16 文字长按钮改为
  `KERMachineBlockUIFactory.smallIconToggleButton`：12×12、`Button.noText()`、
  `GuiTextureGroup.of(底盘, 图标)` 叠加——底盘取 LDLib2 的 `ldlib2:textures/gui/button.png`（32×32，1px 描边 + 1px 斜面），
  用 `SpriteTexture#setBorder(2)` 做九宫格伸缩（与侧边展开面板同一策略：框角按源像素钉住、边与心拉伸），
  12×12 下描边仍是 1px 实线；**不可整体等比缩放**，32→12 会把那圈 1px 边框压成亚像素糊成灰边。
  图标按 `TOGGLE_ICON_SCALE`（0.65）等比内缩居中（图标是图形，仍走等比），1px 斜面边框不被盖住；
  三态只改色调（底盘 `DEFAULT/HOVERED/PRESSED` 用 `Button#getState()`，图标按开关态 + hover），
  由 `IGuiTexture.dynamic(Supplier)` 每帧求值，不需要 hover / pressed 专用贴图，信息只靠 tooltip。
  切换按钮统一落在背包栏（y=83）上方的 y=69 空带：左缘按钮从 x=7 起（扫描、附魔），
  范围显示按用户要求放右缘 `TOGGLE_RIGHT_X = 176-7-12 = 157`。
- **GUI 四边 7px 内缩是硬约束**：`0..6` 与 `169..175` 两条竖带、`0..6` 与 `159..165` 两条横带
  不得被元素遮盖，只有顶栏标题可以越界。`addPlayerInventory` 的 `(7,83,162,58)` 就是照此对齐的，
  新增按钮/图标时先按 `TOGGLE_LEFT_X` / `TOGGLE_RIGHT_X` 取横向落点，别写 `x=2` 这类贴边值。
- `RangeDisplayBER`（客户端源集）：范围机器的工作区线框。
- 配置面板与升级槽面板由 LDLib2 的 `ModularUI` 组装；面板底图与钮槽坐标要按纹理实测，不要凭感觉改。
- **服务端 UI 树不跑样式计算**：`StyleEngine` 只在客户端 `init()` 时把 `SlotStyle` 的声明值算进
  `computedSlots`；服务端容器只由 `tickServer()` 驱动，读 `quickMovePriority` / `acceptQuickMove`
  会回退到属性默认值。而 `quickMoveStack` 偏偏在服务端执行，所以跨端可靠的快捷移动优先级只能靠
  **容器槽注册顺序**（= UI 树遍历顺序），不能只靠 `slotStyle`。升级槽面板因此先于机器槽挂进 UI 树。
- 升级槽面板的展开态是客户端 `UIState` 视图（服务端读不到），经 `rpcSetUpgradePanelOpen` 按玩家
  镜像到服务端；升级槽的 `mayPlace` 据此门控，收起时把升级槽从快捷移动候选里剔除。
- **进度条读数与用途快捷键**：进度条悬停显示配方刻度而不是百分比——加工条给「已推进 / 配方耗时」，
  引擎燃料条给「已消耗 / 持续时间」（`progressDoneTicks` / `progressTotalTicks` /
  `fuelDoneTicks` / `fuelTotalTicks`）。加工条的两个读数都不除 `runSpeed`：进度每 tick 加 N，
  读数就一次跳 N，与进度条填充同源；燃料条按已耗 FE 占比折算；冷却剂消耗条仍显示剩余百分比。
  进度条有两条入口、指向同一页：悬停时按 XEI 的「显示用途」键，或直接点击进度条。
  按键不自己读键位，而是走 LDLib2 的两个 XEI 事件——JEI 的 `IGuiContainerHandler` 派发
  `clickableIngredient`、EMI 的 `addGenericStackProvider` 派发 `stackProvider`，两者都把事件交给
  `ModularUI.getLastHoveredElement()`。点击由 `MachineProgressShortcut` 自己装一个 `UIEvents.CLICK`
  监听器，按注册顺序问各 `ClickOpener`，第一个打开成功即 `stopPropagation()` 接管。
  `KERMachineBlockUIFactory` 把**机器方块自身的物品**绑到进度条上，该物品已被登记为
  JEI recipe catalyst / EMI workstation，所以两条入口都落在本机配方页：JEI 侧按「用途」语义组
  `RecipeIngredientRole.INPUT` + `CATALYST` 双焦点调 `IRecipesGui.show`——`OUTPUT` 焦点是「合成
  来源」，R 键就走那条路；EMI 侧调 `EmiApi.displayUses`。
  桥 `MachineProgressShortcut` 只认 `UIElement` 与 `ItemStack`，不含任何 XEI 类型；带类型的
  `JeiProgressShortcutBinder`（client 源集）与 `EmiProgressShortcutBinder`（main 源集）在各自插件
  初始化时注册，缺邻居时绑定表为空、`bind()` 是空操作。没有配方类别的机器按用途键只会看到该方块
  自身的用途，这是正常边界，不要为此伪造类别。
- **配方查看器拖入标记**：管道黑白名单的 27 个标记槽在客户端挂 LDLib2 的拖入入口——JEI 走
  `LDLibJEIPlugin#ghostIngredient`、EMI 走 `LDLibEMIPlugin#dropStackHandler`——
  拖入物品等同左键点击该槽（标记到本槽、同物品在别槽时搬运、服务端去重）。
  桥 `GhostItemDropTarget` 与进度条同口径，只认 `UIElement` 与 `ItemStack`；带类型的 binder 各自在
  插件初始化时注册，写入口仍是 `rpcSetFilterMark`。注册只在客户端做：`createUI` 在服务端也执行，
  在专用服或单人生成的服务端 UI 树上挂 XEI 监听会触到客户端类。
- **第三个右侧 tab 与范围调节面板**：只有 `supportsRangeAdjust()` 为 true 的机器注册该入口
  （基类默认 false；`RadiusMachineBlockEntity` 作为整体覆写 true，破坏器 / 成型器各自覆写 true）；`addCommonSidebar` 按钩子调用 `addAdjustTab`，
  tab 在 y=54（图标 `adjust.png`），展开 80×106 面板（64×90 附加底图贴 (8,8)），
  6 行 12×12 加减按钮按底图实测坐标贴（左列 x=5 加、
  右列 x=47 减、行 y=4+14i）。中间 30px 拆成两个文本：名称占左 18px（`Vertical.CENTER` +
  `Horizontal.LEFT`），数值占右 12px（`Vertical.CENTER` + `Horizontal.RIGHT`）——名称相对
  12px 按钮上下居中且靠左，数字不参与左对齐；加减钮与关闭钮不带 tooltip，
  只有 y=54 的大按钮有本地化 tooltip「范围调节」（键 `info.adjust.tab`）。
  八个键 `info.adjust.tab`、`info.adjust.range_x/y/z`、`info.adjust.offset_x/y/z`、`info.adjust.auto`
  由 `KERLangHandler` 生成，中文为「范围调节」「X半径 / Y半径 / Z半径 / X偏移 / Y偏移 / Z偏移」与「自动」，
  改文案要改生成器再跑 `runData`。
  数据是 `CmMachineBlockEntity` 上的 `@Persisted @DescSynced` 字段：`rangeX/Y/Z` 以 0.5 方块
  跨度为单位（1 = 每轴 1 方块 = 0.5 半径；16 = 每轴 16 方块 = 半径 8），钳 1..`adjustRangeCap`；
  `offsetX/Y/Z` 是整数格，上限**跟着同一轴的范围跨度走**（`adjustOffsetCap` = 2×范围半径，
  即最多把盒子挪出自身一个身位），硬上限 64。`rpcAdjustRange(row, delta, mode)` 在服务端改写并
  `markDirty` 推送：mode 0 步进、1 为 Shift+加号直接到最大、-1 为 Shift+减号直接到最小；
  只有 Shift 一个修饰键（加减两个按钮已能表达两端，Alt 属重复，已删）。
  **所有带范围的机器都已接入**（采矿场 / 模拟信标 / 农场管理器 / 生物粉碎器 / 破坏器 / 成型器），
  工作区数据源统一为 `adjustedBounds()`：中心 = 机器自身 + XYZ 偏移（偏移默认 0 → 自身即 0 点），
  每轴方块数 = `range`，对称取整展开。Y 轴有两处特例，`autoYRange()` 为 true 时面板的
  Y 半径 / Y 偏移两行只读（数值位显示「自动」）：采矿场「探测到的世界内容底 → 自身下方一格」，
  模拟信标「探测到的世界内容底 → 内容顶」，两者都忽略 `rangeY` / `offsetY`。只读行的按钮分两种处理：
  `hidesAdjustRowButton` 默认跟随 `isAdjustRowLocked`，采矿场因此把加减钮摘掉；
  模拟信标覆写成 false，按钮留在原位但点击无效（客户端 `MOUSE_DOWN` 直接 return，
  服务端 `rpcAdjustRange` 另有一道只读行拒绝）。农场与生物粉碎器已从原来的
  「背面矩形」改为以自身为中心的对称盒（朝向只决定外观）；生物粉碎器 Y 默认 3 层，其余默认 1 层。
  自动 Y 轴的两个端点是**设备自己探出来的，不是维度声明值**：`VerticalExtent.probe` 用
  `ChunkSource#getChunkNow`（只取已加载区块，绝不为探测拉加载）扫工作盒覆盖的 3×3~5×5 区块，
  从生态段两端各找首个 `!hasOnlyAir()` 的段，反推最低 / 最高有方块的层。维度声明的构建高度只在
  「第一 tick 还没探出来」与结果钳位两处出现——模组维度常把 min / max 声明得比实际地形宽松几十层，
  照声明画框会在虚空里空转、扫描会白走空气层。探测结果不持久化也不同步，服务端与客户端各按本地
  已加载区块计算（内容会随玩家挖 / 建变化，`REFRESH_TICKS` = 100 tick 重探；采样区没加载好时
  `RETRY_TICKS` = 10 tick 后重试，失败则继续用上一次结果）。
  遍历用 `ADJUST_SCAN_LIMIT` 截断防卡顿，输出满判定也不再看 B。冷却器的范围是固定的前方一格，
  没有半径可调，因此不注册该入口。
  `UIState` 三个 setter 在展开时互相关闭并写回快照，保证三选一互斥。
  素材 `adjust.png` / `panel_adjust.png` 由两张副本直接改名而来，原有 `upgrade.png` /
  `panel_config_legacy.png` 保留不动（尺寸不同，覆盖会破坏现有配置面板）。按钮图标统一拆为
  `buttons/` 下的独立切片：`adjust_{plus,minus}_{normal,hover}.png`（12×12）与
  `config_mode_{fluid,energy,item}_{normal,hover,selected,selected_hover}.png`（14×14）。
- **面配置面板**：`panel_config_legacy.png` 第 4 行为面按钮网格，左右各新增一个 12×12 主动开关位
  `(5,45,12,12)` 输入切换、`(33,45,12,12)` 输出切换，中间新增清空按钮 `(19,45,12,12)`（均相对 `overlayOrigin`）。
  主动开关图标取 `face_active_{off,in,out}.png`，点击发 `rpcToggleFaceActive(changeType, output)`，切换的是当前
  资源页的主动输入/输出开关；清空按钮图标取 `face_all_off.png`，tooltip 为 `info.face_clear`，点击发
  `rpcClearFaceModes(changeType)`，将该资源页六个面全部置为 `OFF` 并关闭该页主动输入/输出开关（不影响其他资源页）。
  面按钮 tooltip 在状态名后追加一行相邻方块名称
  （`State.getBlock().getName()` 保留格式修饰符；世界或方向为空时跳过该行）。
  面按钮图标按 `FaceOption.displayVariant` 在七变体间切换，文案键为 `info.<off|be_out|be_in|
  both|in|out|both_in_out>`；主动开关 tooltip 标题复用 `info.in` / `info.out`，状态行用
  `info.active_on` / `info.active_off`。改这些文案要改 `KERLangHandler` 再跑 `runData`。
- **侧栏主按钮 tooltip**：6 个 `info.bar_*` 标题键（`bar_mode/ideas/redstone/control/energy/upgrade`）
  文案不带冒号，只留尾空格给拼接用（如「面配置 能量」）。红石按钮 `redstoneTooltips` 分两行：
  第一行金色标题「红石控制」，第二行是 `info.off/low/high` 三选一的当前类型；
  `info.bar_energy_use*` 是内容标签，保留冒号。改这些文案要改 `KERLangHandler` 再跑 `runData`。

### 6.2 同步

`CmBlockEntity` 实现 LDLib2 的 `ISyncPersistRPCBlockEntity`：

- `useAsyncThread()` 固定返回 `false`。异步线程与主线程写字段存在竞争，实测会把
  `progress` / `maxProgress` 推成 0/0，导致渐显进度条闪烁。
- 主线程 `serverTick()` 末尾统一调用 `passivelySync()`，推送脏字段。
- 持久化字段用 `@Persisted`，客户端同步字段用 `@DescSynced`，RPC 方法用 `@RPCMethod`。
- 面配置的 `int[]` 不走 `@DescSynced`（初始同步不可靠），改由 GUI 打开与变更时主动推送。
- 线缆/管道的 `renderPacked` 也标了 `@DescSynced`，但重绘不靠它：触发重绘的是 `sendBlockUpdated`，
  数据走 BE 自己的 `getUpdateTag`；两条路径都可能在客户端写 `readTileData`，所以它只认带
  `renderPacked` 键的标签，空标签直接跳过。

### 6.3 网络

- `ToggleEnergyUnitPayload`：`playToServer`，切换玩家背包中能量单元的充能开关。
- `JeiSyncState`：纯状态机，不依赖 JEI/Minecraft，协调客户端配方缓存与会话生命周期；
  设计为可独立测试，当前测试源集尚未覆盖。

---

## 7. 集成

| 邻居 | 位置 | 说明 |
|---|---|---|
| JEI | `src/client/java` + `integration/xei` | 配方查看、幽灵物品、熔炼机原版熔炉催化剂、引擎燃料与冷却剂页 |
| EMI | `integration/emi` | 配方查看与共享绘制组件；运行时待验证 |
| Jade | `src/client/java/com/modularmc/ten/integration/jade` | 频道状态、管道过滤与抽取面 |
| KubeJS | `integration/kubejs` + `kubejs.plugins.txt` | 六个数据包配方的 `RecipeSchema`：五台配方机器加 `engine_fuel` |
| GuideME | `src/client/java/.../client/guide` + `common/data/KERGuideItems` | 可选独立指南；GuideME 缺席时指南物品不注册。`folder` 是跨命名空间内容根（`assets/<ns>/<folder>/**.md`），页面 id = `<ns>:folder 内相对路径`（含 `.md`）；起始页交给 GuideME 缺省 `<ns>:index.md`，不要手写 |
| AE2 | capability 层 + 开发期依赖 | 样板供应器阻挡模式依赖面观察读语义；不直接 import `appeng` |
| Curios | 编译期可选 | 饰品槽支持 |
| FTB Chunks 等领地保护 | 无依赖、事件层 | 机器以固定假玩家（`[KER]Quarry` / `[KER]BlockBreaker` / `[KER]BlockFormer`）发 `BlockEvent.BreakEvent` 与 `EntityPlaceEvent`，只认取消结果。FTB 的「允许假玩家」名单就是按这几个名字匹配的 |
| Sodium / Iris / ModernFix | 编译期可选 | 开发期依赖，仓库暂无直接引用 |

硬前置分两种分发方式：LDLib2 是活动前置，由 `neoforge.mods.toml` 声明 `required`，
玩家自行安装，不再 `jarJar` 内嵌；Registrate 仍由 `jarJar` 分发，玩家无需另装。
taffy / yoga 由 LDLib2 2.2.44 自动传递，仓库不再声明它们的坐标或 `compileOnly`。
`ldlib2` 在 `dependencies.gradle` 用 `api(...)` 暴露给编译期；`jarJar(api(...))`
只用于仍需内嵌的 Registrate，会把依赖暴露到编译期类路径。
`neoforge.mods.toml` 里 `ldlib2` 的 `required` 版本下限与 `gradle/forge.versions.toml`
的 Maven 版本必须同步升级；该版本范围参与 FML 校验。

集成红线：

- 按 mod id 门禁，门禁类与带类型的桥分开写。
- 编译期可选类型不得出现在总是加载的类里；缺邻居时整包要能启动。
- 开发运行期的 localRuntime 只用于实测，不构成玩家侧硬依赖。
- **没有配方类型的机器靠「信息页」补链路，不伪造配方**：物质结晶器是纯流程产出
  （催化剂 + FE → 液态奇异物质），配方查看器里本来没有任何入口。做法是把
  `CondenserBlockEntity.infoPages()`（读 `info.matter_condenser.N`，与机器「想法」页同一组键）
  同时挂给 JEI 的 `addIngredientInfo` / `addItemStackInfo` 与 EMI 的 `EmiInfoRecipe`，
  覆盖机器方块、奇异物质、液态奇异物质桶与流体本体。新增同类机器照这个模式补，
  新增语言行只改 `KERLangHandler` 并跑 `runData`。

---

## 8. 测试与验证

| 测试 | 覆盖 |
|---|---|
| `MachineFaceExposureGameTest` | 机器面 capability 的暴露与观察读 |
| `NetworkLogicGameTest` | 网络逻辑与同步 |
| `MachineBlockUITest` | 机器 UI 结构 |
| `KERGameTestHelpers` | GameTest 辅助 |

- `./gradlew runGameTestServer` 执行全部 GameTest；`test` 源集不是 JUnit，
  `build.gradle` 已关闭 `failOnNoDiscoveredTests`。
- `./gradlew build` 负责编译与打包，不执行 GameTest；GameTest 用 `./gradlew runGameTestServer` 单独跑，
  CI 的 `test-on-push.yml` 也单独跑它。
- `./gradlew spotlessCheck` 是 CI 格式门禁；提交前跑 `spotlessApply`。
- 界面交互、时序、粒子与渲染仍需 `runClient` 实机验证。

---

## 9. 常见改动指引

**加一台机器**：`KERBlocks` 注册方块 → `KERBlockEntities` 注册 BE 并 `validBlocks` →
选择合适的 BE 基类 → `KERModels` / blockstate → 中英文语言 → `CommonProxy.registerCapabilities()` 已按
`BaseMachineBlock` 自动覆盖，确认你的 BE 类型实现了对应 getter → （可选）JEI/Jade 分类 → GameTest。
注册走 `machine()` / `engine()` / `cell()` helper 不需要额外标签：面配置的四个状态由
`supportsFaceDirection()` 按设备功能性现算（能量向外只给产能类、物品/流体按槽位与罐体方向），
主动输入/输出是资源页开关，另由 `kenergyengineering:no_active_face_*` 标签整体收回——
覆写 `allowsActiveFace()` 或补标签即可，不要往状态枚举里加回主动态。
六向方块（能朝上/朝下放置）若要收窄可配面，覆写 `supportsFaceOnSide()`——**不要**改
`faceForLogicalSide()` 的映射，那张表必须对任意朝向保持双射。共享存储型方块若要禁止某个方向
自搬，覆写 `supportsFaceDirection()` 或补 `kenergyengineering:no_active_face_energy` / `_item` / `_fluid` 标签
（见 2.6）；基础模组的三个频道两个方向都放行，但只有朝向面可配。

**加一个升级**：`common/item/upgrades/` 新建类 → `KERItems` 注册 → `IUpgradableMachine` 的效果分支 →
`KERLangHandler.addUpgradeTips()` 补中英文 → 掉落表或配方（如需要）。

**加一条线缆/管道**：`KERBlocks` 用 `cable()` helper → `CableRenderState.VARIANTS` 加注册名 →
blockstate 占位核心模型与 `src/main/resources` 下的零件模型（见 5.1）→
`CableBlockEntity.capacityFor/transferFor` 或 `PipeBlockEntity` 的档位参数 → 语言 → 传输上限测试。

**加一个频道类型**：`ChannelType` 增加枚举 → `ChannelKey` 已按类型隔离 → 新 BE 与 capability 门面 →
`ChannelRegistry` 注册（含类型分支）→ GUI/Jade 显示。

**加一个邻居集成**：新建 `integration/<邻居>`（客户端侧放 `src/client/java/.../integration/<邻居>`）→
门禁类独立 → 只在门禁通过后碰邻居类型 → 语言与配置 → 文档记录依赖下限。

**加一个配置项**：`KERConfig` 对应内部类 → `define` / `defineInRange` → 中英文 lang 键 →
`ConfigHolder` 读取 → 配置屏验证。

**改机器 GUI**：先量纹理与 `panel_*.png` 的钮槽坐标，再改 `KERMachineBlockUIFactory` 与面板类；
改完在 1080p / 720p 与不同 GUI 缩放下对比底图。像素级对齐不要凭目测。

---

## 10. 维护者要守住的东西

- **生成的资源**：`src/generated/resources/` 只由 DataGen 写；手工改会在下次 `runData` 被覆盖。
- **同步线程**：不要恢复 `useAsyncThread() = true`；所有同步走主线程 `passivelySync()`。
- **面 capability**：观察读与抽取权限分离；不要让权限判断把读侧内容藏空。
- **面配置的限制放在代码，不放在标签**：`supportsFaceDirection()` 吃 `slotType` / `tankType` /
  `canExternalExtract` 这些设备自己已经声明的能力，主动与被动档位共用同一条判定，新增机器
  零配置即正确。标签（`no_active_face_*`）只表达「整套资源都不该自搬」这类玩法策略，且基础
  模组默认不打条目——它是给整合包的覆盖点，不是内部配置表。不要按「资源 × 方向」把标签拆成
  6 个以上：组合爆炸、漏打标签是静默失效，而且每加一个标签都要迁移旧存档语义。
- **面配置写入必须走方向级判定**：GUI 循环、连接器粘贴、拆卸重放都用
  `allowsFaceMode(direction, type, mode)`，不要退回不带方向的 `allowsFaceMode(type, mode)`——
  后者不知道「这一面是不是设备的面入口」，会在频道这类单面设备上留下配了不生效的档位。
  逻辑面映射（`faceForLogicalSide`）必须对任意朝向保持双射，`getClockWise()` 不得作用于 Y 轴朝向。
- **并行运行数锁定**：`lockedB` / `lockedMaxProgress` 在周期开始时锁定，完成后清理；中途改语义会破坏停机契约。
- **原子产出**：`RecipeMachineBlockEntity` 的快照-模拟-提交不能改成边产边写；失败必须回滚。
- **客户端边界**：可选集成类型不进总是加载的类；客户端类不进 main 源集。
- **版本目录**：新增依赖优先走 `gradle/libs.versions.toml` 与 `gradle/forge.versions.toml`；
  现有硬编码坐标（Lombok、Curios、开发运行期模组、Kotlin 插件）暂按现状，迁移时再收编。
- **更新日志**：玩家可见的改动写 `CHANGELOG_UNRELEASED.md`，体例见 `CHANGELOG_STYLE.md`；不要直接改已封版段落。
- **源码注释只写当前契约**：单位、取值范围、调用前提、反直觉约束（「必须九宫格不能等比压」
  「这段代码不能挪到客户端」）留在注释里；**为什么改、改过什么、哪次迭代纠正了什么**写进本文档、
  更新日志或提交说明，不进源码。注释越堆越长的根因是把沿革当契约，后来的人分不清哪句还有效。

---

## 11. 维护日志

### 2026-11-26 注释清理归档

- 升级效果曾在一轮内重复应用，乘子升级被平方，范围与并行运行数逐 tick 累加。
- LDLib2 的自动值比较曾漏掉高频镜像变化，导致待机时仍每 tick 发包。
- GUI 空同步标签曾清掉 RPC 刚推送的升级槽、面配置与管道过滤标记。
- 配置面板底图裁掉四边 5px 透明留白后，内容坐标与点击热区一起变化；当前叠加层为 50×75、内缩 8px，保留像素测量约束。
- 升级面板 `zIndex=200` 曾让槽内物品落入更深的深度层级并被内容剔除；当前安全值为 1。
- 面配置的 `serverClick` 曾读到面板打开时的旧页；当前必须由客户端读取实时页后经 RPC 提交。
- `RevealProgressBar` 的 flex-only 缩放曾拉伸整张 UV，`setDisplay` 切换也可能无法恢复；当前尺寸与 UV 同步裁切，零进度使用 `width(0)`。
- JEI 在分类绘制阶段输出的 chance/rolls 文本曾被后续槽内物品遮盖；当前由 `IDrawable` 在物品之后绘制。
- 升级组件安装曾依赖潜行右键，交互链被开 GUI 分支抢先消费；当前普通右键直接安装且不开 GUI。
- 流体槽覆盖层曾画在流体柱之下而失去玻璃质感；当前顺序固定为底图、流体、覆盖层、悬停。
- 配方审计曾把注册表里的每个 `RecipeType` 强转为机器配方，非机器类型触发异常并踢出客户端；当前按实例类型过滤，诊断异常不得逃逸。
- GuideME 不自动登记各册自带的 `itemModel`，遗漏 `RegisterAdditional` 会得到 missing model；当前指南物品模型显式登记。
- KubeJS 的 Rhino 不能直接把 JS 对象转成 `FormsCombinedIngredient`；当前先转 JSON 再交 codec，字符串走简写。
- 熔炼机基础周期曾误将配方 `cookingTime` 除以 2；当前直接返回配方值。
- 物质结晶器曾把催化剂次数初始化放在周期效果里，首 tick 白丢一个周期；当前放入或更换催化剂时立即初始化。
- Configuration 3.1.1 的配置屏不支持 `ModConfigSpec`，曾打开空屏；当前界面选型见 §3.3。
- Allthemodium 缺少 GeckoLib 4.7.5.1 时会在预加载阶段直接终止；当前开发运行期同时提供该硬前置。
- NEO ECO AE Extension 21.2.18 的 `AsyncThreadDataMixin` 依赖 LDLib2 2.2.44 的 `CopyOnWriteArrayList`；当前版本目录保留这组兼容约束。
- 客户端源集曾只在开发运行期生效、未进入发布 jar。
- GameTest 的能量网络用例曾把启动卡顿误判为传输失败；当前 tick 25 未动时延后到 tick 60，并输出两端储能辅助诊断。
