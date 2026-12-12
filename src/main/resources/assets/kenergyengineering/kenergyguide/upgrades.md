---
navigation:
  parent: index.md
  title: 升级
  icon: powered_levelup
  position: 1070
item_ids:
- kenergyengineering:powered_levelup
- kenergyengineering:range_levelup
- kenergyengineering:augmented_levelup
- kenergyengineering:relic_levelup
- kenergyengineering:energy_expand_levelup
- kenergyengineering:energy_expand_levelup_2
- kenergyengineering:energy_expand_levelup_3
- kenergyengineering:fluid_expand_levelup
- kenergyengineering:fluid_expand_levelup_2
- kenergyengineering:fluid_expand_levelup_3
categories:
- basics
---

# 升级

<Row>
  <ItemImage id="powered_levelup" scale="4" />
  <ItemImage id="range_levelup" scale="4" />
  <ItemImage id="augmented_levelup" scale="4" />
</Row>

升级组件放进升级槽：机器界面的槽位在右缘的升级按钮里，点开才滑出 2×3 面板。
组件在背包里可堆 64，但每个槽只放一张（放进槽位时只移入一个，槽内不叠）。
不同机器支持的升级不同，不支持的卡在放入时直接被拒绝。

## 类别与叠加规则

| 类别 | 每机上限 | 叠加方式 |
|---|---|---|
| 整合组件 TIER | 1 张 | 取最高档，只能给一个全局倍率 k |
| 增益组件 MODIFIER | 每个系列 6 张 | 功率 / 耗时 / 速度 / 并行 = `1 + Σ(系数 − 1)`；容量 = `Σ(倍率)` |
| 独特组件 SPECIALIZATION | 1 张 | 同一时间只有一个生效，互斥卡直接被拦 |

## 整合组件（全局倍率）

| 组件 | id | 全局倍率 k |
|---|---|---|
| 升级：增强组件 | `augmented_levelup` | ×2 |
| 升级：充能组件 | `powered_levelup` | ×3 |
| 升级：潜影组件 | `relic_levelup` | ×4 |

k 一次改四个通道：运行速度 ×k、运行耗时 ÷k、并行运行数 ×k、FE/t 消耗与生产 ×k。
每份耗电保持不变，所以加速不省电；换更高档要先取出旧卡。

## 增益组件

每张只改一个通道，没被改动的参数不会出现在卡面上。

| 系列 | id 前缀 | 通道 | I | II | III |
|---|---|---|---|---|---|
| 超频回路 | `speed_levelup` | 运行速度（每 tick 推进格数） | +1 | +2 | +3 |
| 工序精简 | `duration_levelup` | 运行耗时倍率 | 0.90 | 0.80 | 0.70 |
| 节能回路 | `efficiency_levelup` | 运行功率倍率 | 0.90 | 0.80 | 0.75 |
| 并行处理核心 | `parallel_levelup` | 并行运行数 | +1 | +2 | +3 |
| 储能扩充 | `energy_expand_levelup` | 储能倍率 | ×2 | ×4 | ×8 |
| 储液扩充 | `fluid_expand_levelup` | 流体容量倍率 | ×2 | ×4 | ×8 |
| 作用范围扩展 | `range_levelup` | 范围上限（每张） | ×2 | — | — |
| 光合供能抑制 | `photosyn_levelup` | 功率 −20%，露天昼间注能 10 FE/t | 单档 | — | — |
| 星辉能量传输 | `stream_levelup` | 当前无可观察效果，待重新定义 | 单档 | — | — |

II / III 档的 id 在原名后加 `_2` / `_3`（如 `speed_levelup_3`）。

## 容量扩充

倍率按卡面数值直接相加，再乘全局倍率 k：

\[
\text{容量} = \text{基准容量} \times \text{并行份数} \times k \times \sum(\text{扩充倍率})
\]

| 装的储能扩充 | 扩充倍率 | 再配 ×4 整合组件 | 能量单元（基础 1 MF） |
|---|---|---|---|
| 1 张 ×8 | ×8 | ×32 | 32 MF |
| 2 张 ×8 | ×16 | ×64 | 64 MF |
| 5 张 ×8 | ×40 | ×160 | 160 MF |
| 6 张 ×8（满槽） | ×48 | ×192 | 192 MF |

每张都按自己标的数值算，不会出现「×8 装多了每张只算 ×7」。
储液扩充同一套口径；没有流体罐的机器装不了它，会被直接拒绝。
结算用长整型算完再钳到 int 上限，×48 再叠 k 也不会溢出成负数。

**能量单元**（方块）与**便携式能量单元**（物品）只收整合组件与储能扩充两族。
便携式能量单元用 P 键打开配置界面，里面只有能量表，升级槽同样在右缘按钮里，
没有物品输入输出槽；充能开关仍用 V 键切换。

## 独特组件

| 组件 | id | 效果 | 互斥 |
|---|---|---|---|
| 副产物压榨 | `press_levelup` | 粉碎机副产概率 ×50%，产出量 ×3 | 与副产物筛选互斥 |
| 副产物筛选 | `filter_levelup` | 粉碎机副产概率 ×200%（单次上限 100%） | 与副产物压榨互斥 |
| 奇异催生 | `oddgrowth_levelup` | 收获时周围 8 格随机 1 株作物，生长刻度 +1 | 与幼芽复种互斥 |
| 幼芽复种 | `resprout_levelup` | 蔓延概率 +25%，目标周围 4 格空耕地，种子消耗 无 | 与奇异催生互斥 |
| 食物专业烟熏 | `smoke_levelup` | 切换熔炼机的烟熏配方模式 | 与矿物专业冶炼互斥 |
| 矿物专业冶炼 | `blast_levelup` | 切换熔炼机的高炉配方模式 | 与食物专业烟熏互斥 |
| 药水效能榨取 | `potion_levelup` | 信标类机器：药水效果等级 +1 | — |
| 知识储备扩充 | `knowledge_levelup` | 熔炉：增加经验槽与经验产出 | — |
| 地下冻土开采 | `ice_levelup` | 采掘机切到冻土模式 | 模式互斥，同时装只生效一个 |
| 地幔深层钻井 | `magma_levelup` | 采掘机切到岩浆模式 | 模式互斥，同时装只生效一个 |
| 矿物探测仪器 | `mineral_levelup` | 采掘机切到矿物模式 | 模式互斥，同时装只生效一个 |

## 两条口径

运行速度只能是自然数（1、2、3……），所以提速卡给的是整数增量而不是百分比；
「配方本身有多长」由工序精简的耗时倍率负责。两者是独立通道，装在一起各自生效：

\[
\text{实际耗时} = \frac{\text{配方耗时} \times \text{耗时倍率}}{\text{速度}}
\]

并行运行数仍受四维 B 锁定限制，详见[并行运行与停机](batches.md)；
k、速度与耗时的完整推导见[运行模型](runtime.md)。
