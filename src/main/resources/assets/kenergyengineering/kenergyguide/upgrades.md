---
navigation:
  parent: index.md
  title: 升级
  icon: powered_levelup
  position: 1070
item_ids:
- kenergyengineering:augmented_levelup
- kenergyengineering:powered_levelup
- kenergyengineering:relic_levelup
- kenergyengineering:photosyn_levelup
- kenergyengineering:range_levelup
- kenergyengineering:smoke_levelup
- kenergyengineering:blast_levelup
- kenergyengineering:potion_levelup
- kenergyengineering:stream_levelup
- kenergyengineering:knowledge_levelup
- kenergyengineering:ice_levelup
- kenergyengineering:magma_levelup
- kenergyengineering:mineral_levelup
- kenergyengineering:press_levelup
- kenergyengineering:filter_levelup
- kenergyengineering:oddgrowth_levelup
- kenergyengineering:resprout_levelup
- kenergyengineering:efficiency_levelup
- kenergyengineering:efficiency_levelup_2
- kenergyengineering:efficiency_levelup_3
- kenergyengineering:parallel_levelup
- kenergyengineering:parallel_levelup_2
- kenergyengineering:parallel_levelup_3
- kenergyengineering:duration_levelup
- kenergyengineering:duration_levelup_2
- kenergyengineering:duration_levelup_3
- kenergyengineering:speed_levelup
- kenergyengineering:speed_levelup_2
- kenergyengineering:speed_levelup_3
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

你把升级卡插进机器的升级槽：在机器界面右缘点升级按钮，才会出现 2×3 的槽位面板。
卡片你在背包里能堆叠到 64 张，但每个槽只认一张。机器只收它用得上的卡，你插不进去就是这台机器不支持。

## 三类卡，规矩不同

| 类别 | 你一台机器能装 | 你多张一起装会怎样 |
|---|---|---|
| 整合组件 | 1 张 | 只认倍率最高的那张，你插第二张会被拒绝 |
| 增益组件 | 同系列最多 6 张 | 张数越多效果越强 |
| 独特组件 | 1 张 | 只能有一张起作用，和它冲突的卡你插不进去 |

## 整合组件：整体加速

| 组件 | 倍率 |
|---|---|
| 升级：增强组件 | ×2 |
| 升级：充能组件 | ×3 |
| 升级：潜影组件 | ×4 |

一张卡同时做三件事：机器更快、一轮做更多份、耗电更高。每份材料的电费不变，所以你换来的是「更快但更耗电」。

## 增益组件：各管一样

| 系列 | 作用 | I | II | III |
|---|---|---|---|---|
| 升级：超频回路 | 每次多推进几格 | +1 | +2 | +3 |
| 升级：工序精简 | 配方变短 | −10% | −20% | −30% |
| 升级：节能回路 | 每 tick 少耗电 | −10% | −20% | −25% |
| 升级：并行处理核心 | 一轮多做几份 | +1 | +2 | +3 |
| 升级：储能扩充 | 储电上限 | ×2 | ×4 | ×8 |
| 升级：储液扩充 | 储液上限 | ×2 | ×4 | ×8 |
| 升级：作用范围扩展 | 范围机器的可设半径上限 | ×2 | — | — |
| 升级：光合供能抑制 | 耗电 −20%；露天、不下雨、白天时自己补电 | 单档 | — | — |
| 升级：星辉能量传输 | 目前还没有可见效果 | 单档 | — | — |

同类卡装多张时，效果按卡面数值相加：你装三张升级：超频回路 III 就是 +9，两张升级：储能扩充 III 就是 ×16，不是 ×64。
升级：储能扩充只抬储电上限，升级：储液扩充只抬储液上限，都不影响耗电与速度；没有流体罐的机器装不了升级：储液扩充。

**能量单元与便携式能量单元**你只能给它插整合组件与升级：储能扩充这两类卡。
便携式能量单元你按 P 键打开，里面只有能量表和同样的升级按钮，没有物品输入输出槽；充能开关仍是 V 键。

## 独特组件

一台机器只能有一张起作用，你装第二张会被拒绝。

| 组件 | 作用 | 与谁冲突 |
|---|---|---|
| 升级：副产物压榨 | 你装进粉碎机后：副产概率减半，产出量 ×3 | 升级：副产物筛选 |
| 升级：副产物筛选 | 你装进粉碎机后：副产概率 ×2（不会超过 100%） | 升级：副产物压榨 |
| 升级：奇异催生 | 你装进农场管理机后：收获时让周围 8 格里随机 1 株作物多长 1 格 | 升级：幼芽复种 |
| 升级：幼芽复种 | 你装进农场管理机后：收获时 25% 概率把作物种到周围 4 格空耕地，不耗种子 | 升级：奇异催生 |
| 升级：食物专业烟熏 | 你把熔炼机切到烟熏配方 | 升级：矿物专业冶炼 |
| 升级：矿物专业冶炼 | 你把熔炼机切到高炉配方 | 升级：食物专业烟熏 |
| 升级：药水效能榨取 | 你把信标类机器的药水效果 +1 级 | — |
| 升级：知识储备扩充 | 你装进熔炼机后：多出一个经验槽，处理配方时额外出液态经验，每 10 tick 出 1 mB | — |
| 升级：地下冻土开采 | 你把采矿场切到冻土模式 | 另外两种开采模式 |
| 升级：地幔深层钻井 | 你把采矿场切到岩浆模式 | 另外两种开采模式 |
| 升级：矿物探测仪器 | 你把采矿场切到矿物模式 | 另外两种开采模式 |

更细的速度、耗电与并行关系见[运行与产出](runtime.md)。
