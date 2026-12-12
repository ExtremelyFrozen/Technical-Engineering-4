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

升级组件放进机器界面的升级槽。不同机器支持的升级不同，不支持的升级会被拒绝；
冲突的升级会在放入时直接被拦下（例如已经装了整合组件，再放第二张会被拒绝）。

组件本身可以按 64 一组存放，但每个升级槽只放一张：放进槽位时只会移入一个，
槽内也不会堆叠。

## 整合组件（全局倍率）

三档整合组件只提供一个全局倍率 k：运行速度 ×k、运行耗时 ÷k、并行运行数 ×k、FE/t 消耗与生产 ×k。
每份耗电保持不变，因此加速不省电。同一台机器只能装一张，换更高档要先取出旧卡。

* **升级：增强组件** `augmented_levelup`：全局倍率 ×2。
* **升级：充能组件** `powered_levelup`：全局倍率 ×3。
* **升级：潜影组件** `relic_levelup`：全局倍率 ×4。

## 增益组件（参数增量，可叠加）

四个系列各三级，同名系列的效果按 `1 + Σ(系数 − 1)` 汇总。每张卡只改一个通道，
没被改动的参数不会出现在卡面上：

* **升级：超频回路** `speed_levelup`：运行速度 +1 / +2 / +3，运行功率与配方长度都不变。
* **升级：工序精简** `duration_levelup`：运行耗时 -10% / -20% / -30%，速度与功率都不变。
* **升级：节能回路** `efficiency_levelup`：运行功率 -10% / -20% / -25%，速度与耗时都不动。
* **升级：并行处理核心** `parallel_levelup`：并行运行数 +1 / +2 / +3，功率与运行耗时都不动。
* **升级：光合供能抑制** `photosyn_levelup`：只压功率 -20%，并在露天、无雨、昼间时向本机注能；每机一张。
* **升级：作用范围扩展** `range_levelup`：扩大范围机器的作用半径，或把范围面板的可调上限翻倍。
* **升级：星辉能量传输** `stream_levelup`：当前无可观察效果，待重新定义。

## 容量扩充（仓库上限）

两族各三级，只抬仓库上限，不碰运行速度、耗时与耗电，因此不会让机器变快也不会更省电：

* **升级：储能扩充** `energy_expand_levelup`：储能 ×2 / ×4 / ×8。
* **升级：储液扩充** `fluid_expand_levelup`：流体容量 ×2 / ×4 / ×8。

按增益组件的老规矩可以叠加，每张只贡献增量：最终容量 =
`基准容量 × 并行份数 × 全局倍率 k × (1 + Σ(扩充倍率 − 1))`。
所以 1 张 III 档是 ×8，5 张 III 档是 1 + 5×7 = ×36，装满六槽是 ×43。
扩充卡还会被整合组件再放大一次：六槽塞满 III 档、再配 ×4 全域倍率，
总倍率就是 4 × 43 = ×172。没有流体罐的机器装不了储液扩充，会直接被拒绝；
整合组件与独特组件一样整机只认一张，第二张放不进去。

以方块能量单元为例：基础储能 1 MF，塞 5 张 III 档储能扩充、再配 1 张 ×4 整合组件，
最终就是 1 MF × 4 × 36 = **144 MF**。

**能量单元**（方块）与**便携式能量单元**（物品）只收这两族卡：整合组件给全局倍率，
储能扩充给容量倍率。便携式能量单元的界面用快捷键 P 打开，里面只有能量表；
升级槽在右缘的升级按钮里，点开才滑出 2×3 六槽面板，没有物品输入输出槽。
充能开关仍用 V 键切换。

运行速度只能是自然数（1、2、3……），所以提速卡给的是整数增量而不是百分比；
「配方本身有多长」则由工序精简的耗时倍率负责。两者是独立通道，装在一起各自生效：
实际耗时 = `配方耗时 × 耗时倍率 ÷ 速度`。

## 独特组件（整机唯一）

整机只能装一张；第二张在放入槽位时被拒绝。

* **副产物压榨** `press_levelup`：粉碎机副产概率 ×50%，副产物产出量 ×3；与副产物筛选互斥。
* **副产物筛选** `filter_levelup`：粉碎机副产概率 ×200%（单次上限 100%）；与副产物压榨互斥。
* **奇异催生** `oddgrowth_levelup`：收获时催生目标 周围8格随机1株作物，生长刻度 +1；与幼芽复种互斥。
* **幼芽复种** `resprout_levelup`：蔓延概率 +25%，蔓延目标 周围4格空耕地，种子消耗 无；与奇异催生互斥。
* **食物专业烟熏 / 矿物专业冶炼**：切换熔炼机的烟熏/高炉配方模式。
* **药水效能榨取**、**知识储备扩充**、**地下冻土开采**、**地幔深层钻井**、**矿物探测仪器**：对应机器的专用效果。

整合组件的倍率会同时改写速度、耗时与并行运行数，增益组件只动其中一维：功率只改每 tick 耗电，
速度只改每 tick 推进几格，耗时倍率只改配方本身多长。卡面上速度写成整数增量（`+2`），
其余倍率写成百分比（整数倍率仍写 ×2 / ×3 / ×4），
两者的具体数值关系见[运行模型](runtime.md)。
并行运行数仍受四维 B 锁定限制，详见[并行运行与停机](batches.md)。
