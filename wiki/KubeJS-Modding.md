# KubeJS 轻度魔改

原则：**默认内容以数据包/DataMap 为准，KubeJS 只做轻度魔改和只读查询**。能在数据包改的数值，优先改数据包；KJS 用来做条件逻辑、自定义升级卡和读取当前数据。

## 能做什么、不能做什么

- 可以：注册使用升级构建器的物品（包括 `.channel(id, value)` 命名通道）、通过 `KERData` 只读查询机器数值/档位/通道/升级定义、按查询结果生成配方或提示。
- 不可以：在 KJS 里注册新的升级通道、线缆档位、频道档位或冷却剂档位；这些必须由 Java 附属模组注册，再由数据包或 KJS 引用。
- 通道 id 省略命名空间时自动补 `kenergyengineering`；第三方通道必须写完整 `mymod:channel`。

## `KERData` 只读查询

服务端脚本中通过全局对象 `KERData` 调用：

| 方法 | 返回 | 说明 |
|---|---|---|
| `KERData.upgrade(upgradeId)` | 升级摘要或 `null` | 升级定义 id、分类、家族、档位、每机器上限、通道表等。 |
| `KERData.machineEnabled(machineId)` | 布尔 | 机器 id 是否已知且未被配置/数据包禁用。 |
| `KERData.machineMultiplier(machineId, key)` | 数值 | M2 机器调优倍率，`key` 为 `capacity_multiplier` / `energy_multiplier` / `generation_multiplier`，未配置返回 `1.0`。 |
| `KERData.compatPriority(source)` | 整数 | 兼容来源优先级。 |
| `KERData.compatEnabled(source)` | 布尔 | 兼容来源是否启用。 |
| `KERData.machineStats(machineId)` | 映射 | 只列出 `machine_stats` 中显式声明的字段（不会补全代码默认）。 |
| `KERData.transmissionTiers()` | 列表 | 每项 `id` / `capacity` / `throughput`。 |
| `KERData.channelTiers()` | 列表 | 每项 `id` / `item_stack_limit` / `fluid_capacity` / `energy_capacity`。 |
| `KERData.coolantTiers()` | 列表 | 每项 `id` / `interval_seconds` / `reduction_ticks` / `uses`。 |
| `KERData.upgradeChannels()` | 列表 | 每项 `id` / `identity` / `merge_rule`。 |

示例（进入世界后只打印一次）：

```js
let logged = false
ServerEvents.tick(event => {
  if (logged) return
  logged = true
  console.info('stats=' + String(KERData.machineStats('kenergyengineering:machine_pulverizer')))
  console.info('channels=' + String(KERData.upgradeChannels()))
  console.info('tiers=' + String(KERData.transmissionTiers()))
})
```

> KubeJS 里对 Java `Map`/`List` 直接用 `JSON.stringify` 会打印反射方法表，调试时请用 `String(...)` 或自行转为 JS 对象。

## 升级卡与命名通道

启动脚本注册升级卡（`kubejs/startup_scripts/`，需要重启游戏）：

```js
StartupEvents.registry('item', event => {
  event.create('ker_example_power_card', 'kenergyengineering:upgrade')
    .displayName('KER Example Power Card')
    .texture('kenergyengineering:item/upgrade/efficiency_levelup')
    .category('modifier')
    .family('kubejs')
    .tier(1)
    .maxPerMachine(2)
    .channel('power', 0.92) // 自动补 kenergyengineering:power
})
```

- `.channel(id, value)` 可以多次调用，也可和 `.efficiency()`、`.speed()` 等旧方法混用；
- 旧扁平方法（`power` / `speed` / `duration` / `batch` / `energyCapacity` / `fluidCapacity`）仍然可用，但最终都映射到内置命名通道；
- 内置通道的约束在构建期校验，非法数值直接抛错。

## 内置升级通道

| 通道 id（省略前缀） | 完整 id | identity | 合并规则 | 合法值 |
|---|---|---|---|---|
| `power` | `kenergyengineering:power` | `1.0` | `ADD`（线性叠加） | `> 0` |
| `speed` | `kenergyengineering:speed` | `0.0` | `ADD` | 非负整数 |
| `duration` | `kenergyengineering:duration` | `1.0` | `ADD` | `> 0` |
| `batch` | `kenergyengineering:batch` | `0.0` | `ADD` | 非负整数 |
| `energy_capacity` | `kenergyengineering:energy_capacity` | `0.0` | `ADD`（只累加非 1.0 的有效倍率） | `> 0` |
| `fluid_capacity` | `kenergyengineering:fluid_capacity` | `0.0` | `ADD`（同上） | `> 0` |

`ADD` 的真实语义是按 `identity + Σ(value - identity)` 结算，因此 `power=0.9` 叠两张得到 `0.8`，`speed=1` 与 `speed=2` 叠加得到 `3`。

## 数据包优先与优先级规则

- 默认升级、配方机器、`virtual_mining` 等都优先读数据包；数据包 `upgrade` 定义里的 `effect.channels` 支持自定义通道。
- 旧扁平升级 JSON 仍可加载，并自动映射到内置通道；同一条里旧字段与 `channels` 对同一通道混写且值冲突时，加载期报错。
- `virtual_mining` 候选匹配优先级：`priority` 数值越大越先匹配；同优先级下精确物品优先于标签；再相同保持数据包顺序。
- 升级定义引用未注册通道、非法数值等属于严格加载错误，会在 `/reload` 时直接失败并打印升级 id/通道；修好数据包后重新 `/reload`。

### 虚拟采掘配方示例

```js
ServerEvents.recipes(event => {
  event.custom({
    type: 'kenergyengineering:virtual_mining',
    upgrade: 'kenergyengineering:ice_levelup', // 也可写 { item: '...' }、{ tag: '...' } 或数组
    outputs: [
      { item: 'minecraft:ice', count: 2, chance: 0.5 },
      { item: '#c:gems/diamond', count: 1, chance: 0.0625 }
    ],
    fluids: [
      { fluid: 'minecraft:water', amount: 250, chance: 0.25 }
    ],
    priority: 10
  }).id('ker_example:virtual_ice')
})
```

`outputs` 最多 9 条、`fluids` 最多 2 条，所有 `chance` 之和不能超过 1；`priority` 越大越先匹配。

完整可加载示例见仓库：

- `examples/kubejs/startup_scripts/ker_examples_startup.js`
- `examples/kubejs/server_scripts/ker_examples_server.js`
- `src/generated/resources/data/kenergyengineering/kenergyengineering/upgrade/`（内置升级的 `effect.channels` 新格式，可复制修改成数据包自定义升级）