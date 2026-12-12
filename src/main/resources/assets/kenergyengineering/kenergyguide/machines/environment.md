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

这类机器不对着配方槽干活，而是对你周围的世界做点什么。

| 机器 | 你能用它做什么 |
|---|---|
| 冷却器 | 给贴着它放的那台机器加速进度条，消耗你给的冷却剂 |
| 信标模拟机 | 把你槽里的药水变成范围里生效的药水效果，默认 49×49 |
| 生物啃噬者 | 清理你范围里的生物并收集掉落 |
| 采矿场 | 在你设的范围里挖矿，可按你手上工具/武器的附魔结算 |
| 农场管理机 | 管理你周围默认 9×9 的农田，优先收成熟作物，范围你可以在面板里调 |
| 方块破坏器 | 拆掉你范围里的方块 |
| 方块成型器 | 在你范围里放置方块 |

你把冷却器贴着要加速的那台机器放，它只给正在运行的机器加进度：冰每 10 秒推 20 tick、浮冰 8 秒推 40 tick、蓝冰 5 秒推 80 tick，一份冷却剂能用 64 次；其他模组的冷却剂你也能接，档位见 JEI 冷却器页。

## 范围机器

采矿场、破坏器、成型器、信标模拟机、生物啃噬者都有作用范围，你能在界面里开关范围线框。
你装作用范围扩展能扩大可设的半径上限。采矿场与破坏器还能吃到你手上工具/武器的附魔效果。

这些机器没有配方槽：你给的供给物没了，进度作废；只是停电、信号断开或输出满，进度会留着。
