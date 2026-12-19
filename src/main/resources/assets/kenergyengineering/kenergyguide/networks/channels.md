---
navigation:
  parent: index.md
  title: 频道系统
  icon: channel_item
  position: 1050
item_ids:
- kenergyengineering:channel_item
- kenergyengineering:channel_fluid
- kenergyengineering:channel_energy
- kenergyengineering:channel_connector
categories:
- networks
---

# 频道系统

<Row>
  <ItemImage id="channel_item" scale="4" />
  <ItemImage id="channel_fluid" scale="4" />
  <ItemImage id="channel_energy" scale="4" />
</Row>

频道就是一个名字下共用的一口仓：同一频道的所有方块往里放、往外取的都是同一份东西，你隔着一台机器、隔着一个世界都能用。
三种类型各管一摊，互不相通：

| 频道 | 你能存什么 |
|---|---|
| 物品频道 | 物品 |
| 流体频道 | 流体 |
| 能量频道 | FE |

## 怎么用

1. 你先在频道方块界面里开好频道（名称 + 类型），并设好各面的进出方式；
2. 拿频道连接器，**潜行右键**这个频道方块，把它的频道和面设置复制到连接器；
3. **潜行右键**你要连的方块（机器、管道或其他频道方块），把设置贴上去；
4. 潜行右键空气，清空连接器上的设置，重来一遍。

频道方块接上机器或管道后，你就像用普通容器一样往里放、往外取；频道界面里你能新建、加入、退出，空的频道才能删。

注意：名字一样但类型不同，就是两个频道。你悬停时 HUD 会显示方块当前接在哪个频道、有没有接上。

同一个频道里谁都能取放，适合你把远处的原料、中间的流体、边角的电集中到一处。
