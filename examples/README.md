# KER M4 示例包

本目录是 `Technical-Engineering-4-26.1.2` 的三链路示例，均按当前 26.1.2 / NeoForge 26.1.2.122 API 编写。

## 目录

| 目录 | 用途 | 使用方式 |
|---|---|---|
| `player-config-datapack/` | 玩家配置/整合包调参数据包示例 | 复制到存档 `datapacks/` 并启用；机器数值 `/reload` 即可，档位定义需退出重进世界/重启服务器（`/reload` 不刷新档位注册表） |
| `kubejs/` | KubeJS 轻度魔改示例 | 将 `startup_scripts/` 与 `server_scripts/` 复制到 `kubejs/` 对应目录 |
| `addon/` | 附属模组最小可编译示例工程 | 在仓库根执行 `./gradlew :examples:addon:compileJava` |

## 数据包示例内容

- `machine_stats.json`：覆写 `kenergyengineering:machine_pulverizer` 的能量容量、耗电、批次上限和范围上限。
- `transmission_tier/glass.json`：按同 id 覆写内置 `kenergyengineering:glass` 线缆档位为 1200/250。
- `transmission_tier/example_cable.json`、`channel_tier/example_channel.json`、`coolant_tier/example_coolant.json`：新增 `ker_addon_example` 命名空间的档位定义。
- 三份 DataMap（`transmission_tier.json`、`channel_tier.json`、`coolant_tier.json`）：把 `minecraft:glass`、`minecraft:chest`、`minecraft:ice` 临时绑定到上述新档位，便于在未安装示例附属时直接加载验证；`data/c/tags/item/coolants.json` 让 `minecraft:ice` 具备冷却剂准入标签。

## KubeJS 示例内容

- `startup_scripts/ker_examples_startup.js`：注册 `kubejs:ker_example_power_card`，使用 `.channel('power', 0.92)` 命名通道。
- `server_scripts/ker_examples_server.js`：进入世界后向日志打印一次 `KERData` 的 `machineStats`、`upgradeChannels`、`transmissionTiers`、`channelTiers`、`coolantTiers` 查询结果，前缀 `KER_EXAMPLE`。

## 附属示例工程

`addon/` 作为 Gradle 子工程纳入 `settings.gradle`，通过 `compileOnly` 引用主工程编译产物，不会打包进主模组 jar。示例包含：

- 自定义升级通道 `ker_addon_example:example_power` 与升级卡 `ker_addon_example:example_upgrade`
- 继承 `CmMachineBlockEntity` 的示例机器 `ker_addon_example:example_machine`，覆写三个 `MachineUpgradeHooks` 并使用 `MachineStateStore`
- 自定义线缆档位 `example_cable`、频道档位 `example_channel`、冷却剂档位 `example_coolant` 及对应方块/物品绑定
- 通过现有 `machine.disabledMachines` 配置列表禁用附属机器：填 `ker_addon_example:example_machine` 或对应方块 id 即可