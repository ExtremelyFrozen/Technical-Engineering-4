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

这类机器不对着配方槽干活，而是对周围的世界动手。

| 机器 | 你能用它做什么 |
|---|---|
| 冷却器 | 给贴着它放的那台机器加速进度条，消耗冷却剂 |
| 信标模拟机 | 把槽里药水的效果给范围内的人，默认 49×49 |
| 生物啃噬者 | 清掉范围内的生物，并把掉落物收起来 |
| 采矿场 | 在你设的范围里挖矿，你手上工具、武器的附魔会算进去 |
| 农场管理机 | 管机器周围默认 9×9 的农田，先收成熟作物，范围你能在面板里调 |
| 方块破坏器 | 拆掉范围内的方块 |
| 方块成型器 | 在范围内放方块 |

你把冷却器贴着要加速的那台机器放，它只给正在运行的机器加进度：冰每 10 秒推 20 tick、浮冰 8 秒推 40 tick、蓝冰 5 秒推 80 tick，一份冷却剂能用 64 次；其他模组的冷却剂你也能接，档位见 JEI 冷却器页。

## 范围机器

采矿场、破坏器、成型器、信标模拟机、生物啃噬者都有作用范围，你能在界面里开关范围线框；采矿场与破坏器的范围面板可调 X/Z 跨度与偏移（采矿场 Y 轴自动接管）。
你装作用范围扩展能扩大可设的半径上限。采矿场与破坏器还能吃到你手上工具/武器的附魔效果。

这些机器没有配方槽：你喂的东西没了，进度就作废；只是停电、信号断开或输出满，进度会留着。

采矿场与破坏器的工具供能：普通耐久工具每次破块照常消耗 1 点耐久；FE 工具与 AE2 工具不扣自身耐久，机器会消耗自身 FE 为工具槽内的工具充能（1 AE = 2 FE）。工具没电且机器 FE 不足以充能时停机且不破块。
