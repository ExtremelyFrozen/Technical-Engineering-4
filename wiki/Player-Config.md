# 玩家配置

本页面向普通玩家和整合包作者：只改配置文件或数据包，就能调整机器启停、耗电、产能、储能与兼容开关，不需要改源码。

## 配置文件位置

- 公共配置：`config/te4-config.toml`
- 客户端配置：`config/te4-client.toml`

配置属于 NeoForge `COMMON` / `CLIENT` 配置。修改后重启游戏或服务器生效；若只是调机器数值并希望按世界生效，优先使用下文的数据包方式。

## `te4-config.toml`

### `[machine]`

| 配置键 | 默认值 | 取值范围 | 说明 |
|---|---|---|---|
| `energyMultiplier` | `1.0` | `0.01` ~ `100.0` | 全局耗电机器 FE/t 耗电倍率；引擎和能量单元不参与缩放。 |
| `generationMultiplier` | `1.0` | `0.01` ~ `100.0` | 全局引擎发电倍率；同时缩放输出 FE/t 与每份燃料总能量；能量单元不参与缩放。 |
| `baseEnergyCapacityMultiplier` | `1.0` | `0.01` ~ `100.0` | 机器基础能量容量及派生充放电上限的全局倍率；`1.0` 保持现容量。注意它相对的是“基础容量 × 倍率”，不是把容量设成绝对绝对值。 |
| `disabledMachines` | `[]` | 带命名空间的 id 字符串列表 | 全局禁用机器列表；机器类型 id 或方块 id 都可以。 |

`disabledMachines` 示例：

```toml
[machine]
    disabledMachines = ["kenergyengineering:machine_pulverizer"]
```

也可以写机器类型 id（例如 `kenergyengineering:pulverizer`），或把附属模组的机器 id / 方块 id 填进来（例如 `ker_addon_example:example_machine`）。

被禁用的机器会：

- 停止服务端 tick，不再加工、发电或传输；
- 右键不再打开 GUI，也不能快捷安装升级或进行流体交互；
- 不再暴露能量、物品、流体 capability，外部管道无法继续读写；
- 从创造物品栏、配方显示与 XEI/JEI/EMI 展示入口隐藏；
- 仍保留扳手旋转与拆卸行为，方便回收。

### `[energyUnit]`

能量单元物品的通用配置：

| 配置键 | 默认值 | 范围 | 说明 |
|---|---|---|---|
| `maxEnergy` | `400000` | `1000` ~ `100000000` | 能量单元最大储能。 |
| `chargeRate` | `2000` | `1` ~ `100000` | 充能速率（FE/t）。 |
| `inputRate` | `2000` | `1` ~ `100000` | 输入速率（FE/t）。 |
| `outputRate` | `2000` | `1` ~ `100000` | 输出速率（FE/t）。 |
| `chargingDefault` | `false` | 布尔 | 新能量单元默认是否开启充电模式。 |

### `[farm]`

| 配置键 | 默认值 | 说明 |
|---|---|---|
| `bushCrops` | `["minecraft:sweet_berry_bush"]` | 农场管理器可采收的灌木作物方块 id 列表。 |

### `[compat]`

| 配置键 | 默认值 | 说明 |
|---|---|---|
| `disabledSources` | `[]` | 关闭的邻居兼容来源；关闭后其 compat 配方加载期消失、JEI 不显示，也不再参与共享材料归属。 |
| `providerPriority` | 见下 | 同一材料被多个模组提供时的兜底归属优先级，越靠前越优先。 |
| `preferAlmostUnified` | `true` | 安装 Almost Unified 时跟随其统一目标物品决定共享材料归属；目标不在候选组或来源被关闭时退回 `providerPriority`。 |

`disabledSources` 合法值：`enderio`、`enderio_evolution`、`mekanism`、`immersiveengineering`、`alltheores`、`allthemodium`、`neoecoae`、`ae2`、`ae2cs`、`extendedae`、`extendedae_plus`、`data_energistics`、`industrialforegoing`。

`providerPriority` 默认顺序：`kenergyengineering`、`neoecoae`、`enderio_evolution`、`enderio`、`mekanism`、`immersiveengineering`、`alltheores`、`allthemodium`、`minecraft`。

## `te4-client.toml`

| 配置键 | 默认值 | 范围 | 说明 |
|---|---|---|---|
| `client.showMachineHUD` | `true` | 布尔 | 是否显示机器 HUD 浮层。 |
| `client.showCableHUD` | `true` | 布尔 | 是否显示线缆 HUD 浮层。 |
| `panelAnimation.enabled` | `true` | 布尔 | 配置/升级展开面板是否启用动画；关闭为瞬间切换。 |
| `panelAnimation.speed` | `6` | `1` ~ `100` | 通用展开速度（px/tick），越大越快。 |
| `panelAnimation.upgradeSpeed` | `0` | `0` ~ `100` | 升级面板独立速度；`0` 表示使用通用速度。 |

## 数据包调参（按世界精确修改）

不想全局缩放、只想改某台机器或某个档位时，把示例包复制到存档 `datapacks/` 并启用：
- 机器数值 DataMap（`machine_stats.json`）改完后执行 `/reload` 即可热重载；
- 档位定义（`transmission_tier/*.json`、`channel_tier/*.json`、`coolant_tier/*.json`）属于数据包注册表，改完需退出世界重进或重启服务器后生效（`/reload` 不会刷新已加载的档位定义）。

- 机器基础数值：`data/kenergyengineering/data_maps/block/machine_stats.json`
- 线缆传输档位：`data/kenergyengineering/kenergyengineering/transmission_tier/*.json`，绑定在 `data_maps/block/transmission_tier.json`
- 频道共享存储档位：`data/kenergyengineering/kenergyengineering/channel_tier/*.json`，绑定在 `data_maps/block/channel_tier.json`
- 冷却剂档位：`data/kenergyengineering/kenergyengineering/coolant_tier/*.json`，物品绑定在 `data_maps/item/coolant_tier.json`

完整可加载示例见仓库 `examples/player-config-datapack/`：

- 覆盖 `kenergyengineering:machine_pulverizer` 的 `energy_capacity`、`energy_per_tick`、`max_batch`、`range_cap`
- 将内置 `kenergyengineering:glass` 线缆档位覆写为 `1200 / 250`
- 新增 `ker_addon_example:example_cable`、`example_channel`、`example_coolant` 三个档位，并演示 DataMap 绑定

### 校验与排错

M3 新增的数据（`machine_stats`、线缆/频道/冷却剂档位定义与绑定、升级通道引用）采用严格加载：

- 字段类型错误、能量容量 ≤ 0、`max_batch` 超出范围、`range_cap` 越界、未知升级通道等都会让本次数据包加载失败，并在日志中给出具体字段/条目；
- 修好数据包后重新加载（机器数值用 `/reload`，档位定义重进世界/重启服务器）即可恢复，不会静默跳过非法定义；
- M2 的 `machine_tuning`、`compat_source`、普通升级定义仍保持原有逐条容错行为。

常见问题：

- **改了数据包没生效**：确认数据包已启用（`/datapack list`）；机器数值执行 `/reload`，档位定义需退出世界重进或重启服务器。部分已有线缆/机器在下次 tick 或重新放置后刷新。
- **重载直接失败**：先在日志搜索 `Invalid machine_stats entry` 或 `must be`，按报错定位数据包条目。
- **机器右键无反应**：检查 `te4-config.toml` 的 `disabledMachines` 是否包含该机器，且配置值都带命名空间。