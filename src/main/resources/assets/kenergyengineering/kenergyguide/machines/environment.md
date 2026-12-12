---
navigation:
  parent: index.md
  title: 环境与作业机器
  icon: machine_quarry
  position: 1030
item_ids:
- kenergyengineering:machine_cooler
- kenergyengineering:machine_beacon_simulator
- kenergyengineering:machine_mob_ripper
- kenergyengineering:machine_quarry
- kenergyengineering:machine_farm_manager
- kenergyengineering:machine_block_breaker
- kenergyengineering:machine_block_former
categories:
- machines
---

# 环境与作业机器

<Row>
  <ItemImage id="machine_cooler" scale="4" />
  <ItemImage id="machine_quarry" scale="4" />
  <ItemImage id="machine_farm_manager" scale="4" />
</Row>

这类机器不对着配方槽干活，而是对周围的世界做点什么。

| 机器 | 做什么 |
|---|---|
| 冷却器 | 给正面那台机器的进度条加速，消耗冷却剂 |
| 信标模拟机 | 把槽里的药水变成范围内所有玩家的效果，默认 49×49 |
| 生物啃噬者 | 清理范围内的生物并收集掉落 |
| 采矿场 | 在范围内挖矿，可按附魔结算 |
| 农场管理机 | 管理周围默认 9×9 的农田，优先收成熟作物，范围可在面板里调 |
| 方块破坏器 | 拆掉范围内的方块 |
| 方块成型器 | 在范围内放置方块 |

## 冷却器

它不启动机器，只能给「正在运行」邻机加进度：把它贴着目标机器放，用冷却剂给它供电。

| 冷却剂 | 多久推进一次 | 每次推进 | 一份能用 |
|---|---|---|---|
| 冰 | 10 秒 | 20 tick | 64 次 |
| 浮冰 | 8 秒 | 40 tick | 64 次 |
| 蓝冰 | 5 秒 | 80 tick | 64 次 |

其他模组的冷却剂也可以接进来，JEI 的冷却器页能看到每种物品属于哪一档、能推多少。

## 范围机器

采矿场、破坏器、成型器、信标模拟机、生物啃噬者都有作用范围，界面里可以开关范围线框。
装作用范围扩展能扩大可设的半径上限。采矿场与破坏器还能吃到工具/武器的附魔效果。

这些机器没有配方槽：给它的东西没了，进度作废；只是停电、信号断开或输出满，进度会留着。
