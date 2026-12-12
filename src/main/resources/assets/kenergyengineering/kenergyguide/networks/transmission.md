---
navigation:
  parent: index.md
  title: 线缆与管道
  icon: cable_quartz
  position: 1060
item_ids:
- kenergyengineering:cable
- kenergyengineering:cable_quartz
- kenergyengineering:cable_azure
- kenergyengineering:cable_star
- kenergyengineering:pipe
- kenergyengineering:pipe_white
- kenergyengineering:pipe_black
categories:
- networks
---

# 线缆与管道

<Row>
  <ItemImage id="cable" scale="4" />
  <ItemImage id="cable_quartz" scale="4" />
  <ItemImage id="pipe" scale="4" />
</Row>

## 能量线缆

| 线缆 | 传输上限 | 自带缓冲 |
|---|---|---|
| 玻璃能量线缆 | 1 kFE/t | 1 kFE |
| 石英能量线缆 | 1 MFE/t | 20 kFE |
| 蔚蓝能量线缆 | 4 MFE/t | 50 kFE |
| 星辉能量线缆 | 200 MFE/t | 不限 |

线缆会和相邻的线缆、机器自动连上，可以泡在水里放。缓冲满了不会把电丢掉，只是暂时送不出去。

## 物品管道

| 管道 | 用途 |
|---|---|
| 物品管道 | 普通搬运，什么都能过 |
| 限定物品管道 | 只过白名单里的东西，界面上可以放 27 格样板 |
| 排除物品管道 | 黑名单，名单里的东西过不去 |

用扳手切换每一段的连接模式：

| 模式 | 含义 |
|---|---|
| 断开 | 这一段不跟对面相连 |
| 连接 | 只连上，谁都不动手 |
| 仅输出 | 自己把东西往外推 |
| 输出 | 自己从对面抽走 |

刚放下的管道是连接模式，不会自己搬东西；要从某个容器抽料，就把贴着它的那一段设成输出。

## 面配置

线缆和管道也看面配置：面设成禁用就不过东西，设成被动才等对方来取放。
