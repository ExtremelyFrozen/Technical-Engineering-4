// -*- coding: utf-8 -*-
package com.modularmc.ker.common.item.upgrades;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 26.1.2 升级堆叠模型契约（三类别，对应 1.21.1 线 63eb951 的升级体系）：
 * <ul>
 * <li>{@link UpgradeCategory#TIER} 整合组件：整机只生效一张（取最高档），全局倍率 k ∈ {2, 3, 4}；
 * 速度 ×k、功率 ×k、并行 ×k，配方本身耗时不变（耗时按速度折算）。</li>
 * <li>{@link UpgradeCategory#MODIFIER} 增益组件：可叠加，各通道按 {@code 1 + Σ(v − 1)} 线性汇总，
 * 不再乘性累积；容量通道按卡面倍率直接相加。</li>
 * <li>{@link UpgradeCategory#SPECIALIZATION} 独特组件：整机只生效第一张。</li>
 * </ul>
 *
 * <p>本文件用纯函数镜像 {@code CmMachineBlockEntity#applyUpgradeEffects} 的结算口径，
 * 并附带源码基线断言（常量接线不得漂移）。
 */
class UpgradeMultiplicativeStackTest {

    // ════════════════════════════════════════════════════════════
    // 结算口径的纯函数镜像（与 CmMachineBlockEntity#applyUpgradeEffects 同式）
    // ════════════════════════════════════════════════════════════

    /** 功率通道：1 + Σ(power − 1)，下限 0.1。 */
    static double stackPower(double... powers) {
        double p = 1.0;
        for (double v : powers) p += v - 1.0;
        return Math.max(0.1, p);
    }

    /** 耗时通道：1 + Σ(duration − 1)，下限 0.05。 */
    static double stackDuration(double... durations) {
        double d = 1.0;
        for (double v : durations) d += v - 1.0;
        return Math.max(0.05, d);
    }

    /** 运行速度：round((1 + Σspeed) × k)，下限 1。 */
    static int runSpeed(int speedAddSum, double tierK) {
        return (int) Math.max(1, Math.round((1.0 + speedAddSum) * tierK));
    }

    /** 理论并行数：round((1 + Σbatch) × k)，钳到 [1, 19]。 */
    static int batchSize(int batchAddSum, double tierK) {
        int scaled = (int) Math.round((1 + batchAddSum) * tierK);
        return Math.max(1, Math.min(scaled, 19));
    }

    /** 锁定耗时：max(1, round(base × duration))。 */
    static int scaledDuration(int baseTicks, double durationMul) {
        if (baseTicks <= 0) return 1;
        return Math.max(1, (int) Math.round(baseTicks * durationMul));
    }

    /** 容量扩充倍率：Σ卡面倍率（≠1 的才计），装卡时为各卡之和，空槽回落 1。 */
    static double stackExpansion(double... expansions) {
        double sum = 0.0;
        for (double v : expansions) {
            if (v != 1.0) sum += v;
        }
        return Math.max(1.0, sum);
    }

    // 档位常量（镜像 UpgradeConstants 的卡面数值）
    static final double[] TIER_MULTIPLY = UpgradeConstants.TIER_MULTIPLY;
    static final int[] SPEED_ADD = UpgradeConstants.SPEED_ADD;
    static final double[] DURATION_MULTIPLY = UpgradeConstants.DURATION_MULTIPLY;
    static final double[] EFFICIENCY_POWER = UpgradeConstants.EFFICIENCY_POWER;
    static final int[] PARALLEL_BATCH = UpgradeConstants.PARALLEL_BATCH;
    static final double[] ENERGY_CAPACITY_MULTIPLY = UpgradeConstants.ENERGY_CAPACITY_MULTIPLY;

    // ════════════════════════════════════════════════════════════
    // A. 档位数值本身
    // ════════════════════════════════════════════════════════════

    @Nested
    class TierValues {

        @Test
        void tierMultiply_is2_3_4() {
            assertArrayEquals(new double[] { 2.0, 3.0, 4.0 }, TIER_MULTIPLY, 1e-12);
        }

        @Test
        void speedAdd_is1_2_3() {
            assertArrayEquals(new int[] { 1, 2, 3 }, SPEED_ADD);
        }

        @Test
        void durationMultiply_is090_080_070() {
            assertArrayEquals(new double[] { 0.90, 0.80, 0.70 }, DURATION_MULTIPLY, 1e-12);
        }

        @Test
        void efficiencyPower_is090_080_075() {
            assertArrayEquals(new double[] { 0.90, 0.80, 0.75 }, EFFICIENCY_POWER, 1e-12);
        }

        @Test
        void parallelBatch_is1_2_3() {
            assertArrayEquals(new int[] { 1, 2, 3 }, PARALLEL_BATCH);
        }

        @Test
        void energyCapacityMultiply_is2_4_8() {
            assertArrayEquals(new double[] { 2.0, 4.0, 8.0 }, ENERGY_CAPACITY_MULTIPLY, 1e-12);
            assertArrayEquals(ENERGY_CAPACITY_MULTIPLY, UpgradeConstants.FLUID_CAPACITY_MULTIPLY, 1e-12);
        }
    }

    // ════════════════════════════════════════════════════════════
    // B. 整合组件（TIER）：整机取最高档，k 同时作用速度 / 功率 / 并行
    // ════════════════════════════════════════════════════════════

    @Nested
    class TierStacking {

        @Test
        void singleTier_scalesSpeedPowerBatchByK() {
            double k = TIER_MULTIPLY[0]; // ×2
            assertEquals(2.0, stackPower(k), 1e-12, "TIER I: power ×2");
            assertEquals(2, runSpeed(0, k), "TIER I: 基准速度 1 × 2 = 2");
            assertEquals(2, batchSize(0, k), "TIER I: 并行 1 × 2 = 2");
        }

        @Test
        void tier_doesNotChangeRecipeDuration() {
            // UpgradeEffect.global(k) 的 duration 恒 1.0：耗时只靠速度折算，不单独缩放
            UpgradeEffect g = UpgradeEffect.global(TIER_MULTIPLY[2]);
            assertEquals(1.0, g.duration(), 1e-12);
            assertEquals(0, g.speed(), "速度不写进卡面声明，由机器端乘 k");
        }

        @Test
        void highestTierWins() {
            // 旧存档残留多张整合组件时取 tier 最高的一张（Shulker ×4）
            double effectiveK = Math.max(TIER_MULTIPLY[0], Math.max(TIER_MULTIPLY[1], TIER_MULTIPLY[2]));
            assertEquals(4.0, effectiveK, 1e-12);
            assertEquals(4, runSpeed(0, effectiveK));
        }

        @Test
        void tierPlusSpeedCard_multipliesTogether() {
            // Speed I (+1) + TIER II (×3)：N = (1 + 1) × 3 = 6
            assertEquals(6, runSpeed(SPEED_ADD[0], TIER_MULTIPLY[1]));
        }

        @Test
        void tierPlusParallelCard_multipliesTogether() {
            // Parallel II (+2) + TIER II (×3)：B = (1 + 2) × 3 = 9
            assertEquals(9, batchSize(PARALLEL_BATCH[1], TIER_MULTIPLY[1]));
        }
    }

    // ════════════════════════════════════════════════════════════
    // C. 增益组件（MODIFIER）：线性叠加，不是乘性叠加
    // ════════════════════════════════════════════════════════════

    @Nested
    class ModifierLinearStacking {

        @Test
        void threeDurationI_is070_notCube() {
            double d = stackDuration(DURATION_MULTIPLY[0], DURATION_MULTIPLY[0], DURATION_MULTIPLY[0]);
            // 1 + 3 × (-0.10) = 0.70；旧的乘性口径会得到 0.729
            assertEquals(0.70, d, 1e-12);
        }

        @Test
        void threeEfficiencyI_is070() {
            double p = stackPower(EFFICIENCY_POWER[0], EFFICIENCY_POWER[0], EFFICIENCY_POWER[0]);
            // 1 + 3 × (-0.10) = 0.70；乘性口径会得到 0.729
            assertEquals(0.70, p, 1e-12);
        }

        @Test
        void speedCards_addUp() {
            // Speed I + Speed II = +1 + 2 = +3 → 基准速度 4
            assertEquals(4, runSpeed(SPEED_ADD[0] + SPEED_ADD[1], 1.0));
        }

        @Test
        void parallelCards_addUp() {
            // Parallel I + III = 1 + 3 → B = 5
            assertEquals(5, batchSize(PARALLEL_BATCH[0] + PARALLEL_BATCH[2], 1.0));
        }

        @Test
        void powerClampsAtPositiveFloor() {
            // 极端叠加不归零/不取负
            assertEquals(0.1, stackPower(0.5, 0.5, 0.5), 1e-12);
            assertEquals(0.05, stackDuration(0.5, 0.5, 0.5), 1e-12);
        }

        @Test
        void mixedChannels_areIndependent() {
            // Speed I (+1) + Efficiency III (×0.75)：速度 = 2，功率 = 0.75，互不推导
            assertEquals(2, runSpeed(SPEED_ADD[0], 1.0));
            assertEquals(0.75, stackPower(EFFICIENCY_POWER[2]), 1e-12);
        }
    }

    // ════════════════════════════════════════════════════════════
    // D. 耗时与并行边界
    // ════════════════════════════════════════════════════════════

    @Nested
    class DurationAndBatchBounds {

        @Test
        void durationI_on200Ticks_is180() {
            assertEquals(180, scaledDuration(200, DURATION_MULTIPLY[0]));
        }

        @Test
        void durationIII_on200Ticks_is140() {
            assertEquals(140, scaledDuration(200, DURATION_MULTIPLY[2]));
        }

        @Test
        void durationStack_threeI_on200Ticks_is140() {
            double d = stackDuration(DURATION_MULTIPLY[0], DURATION_MULTIPLY[0], DURATION_MULTIPLY[0]);
            assertEquals(140, scaledDuration(200, d));
        }

        @Test
        void durationFloorAt1Tick() {
            assertEquals(1, scaledDuration(1, 0.001));
            assertEquals(1, scaledDuration(0, 1.0));
        }

        @Test
        void batchCappedAt19() {
            // 6× Parallel III = +18 → 19；再乘 TIER 仍封顶 19
            assertEquals(19, batchSize(6 * PARALLEL_BATCH[2], 1.0));
            assertEquals(19, batchSize(6 * PARALLEL_BATCH[2], TIER_MULTIPLY[2]));
            // Parallel III (+3) + TIER III (×4)：B = 4 × 4 = 16，未触顶
            assertEquals(16, batchSize(PARALLEL_BATCH[2], TIER_MULTIPLY[2]));
        }

        @Test
        void noCards_batchIs1() {
            assertEquals(1, batchSize(0, 1.0));
        }
    }

    // ════════════════════════════════════════════════════════════
    // E. 容量通道：扩充卡倍率直接相加
    // ════════════════════════════════════════════════════════════

    @Nested
    class CapacityChannel {

        @Test
        void noCards_expansionFallsBackTo1() {
            assertEquals(1.0, stackExpansion(), 1e-12);
        }

        @Test
        void twoExpandIII_is16() {
            assertEquals(16.0, stackExpansion(ENERGY_CAPACITY_MULTIPLY[2], ENERGY_CAPACITY_MULTIPLY[2]), 1e-12);
        }

        @Test
        void sixExpandIII_is48() {
            double[] six = new double[6];
            java.util.Arrays.fill(six, ENERGY_CAPACITY_MULTIPLY[2]);
            assertEquals(48.0, stackExpansion(six), 1e-12);
        }

        @Test
        void capacity_matchesMachineFormula() {
            // 方块端口径：base × 并行数 × 扩充倍率；支持并行时并行数已含 k
            long storage = 100_000L;
            int parallel = batchSize(PARALLEL_BATCH[0], TIER_MULTIPLY[0]); // (1+1)×2 = 4
            double expansion = stackExpansion(ENERGY_CAPACITY_MULTIPLY[0]); // ×2
            assertEquals(4 * 2 * 100_000L, storage * parallel * (long) expansion);
        }
    }

    // ════════════════════════════════════════════════════════════
    // F. 源码基线：卡类常量接线 + 机器基类结算实现
    // ════════════════════════════════════════════════════════════

    @Nested
    class SourceBaseline {

        private String read(String rel) throws Exception {
            var f = new File("src/main/java/com/modularmc/ker/" + rel);
            assertTrue(f.exists(), rel + " must exist");
            return Files.readString(f.toPath());
        }

        @Test
        void tierCards_referenceTierMultiplyByIndex() throws Exception {
            assertTrue(read("common/item/upgrades/LevelupAug.java").contains("UpgradeConstants.TIER_MULTIPLY[0]"));
            assertTrue(read("common/item/upgrades/LevelupPower.java").contains("UpgradeConstants.TIER_MULTIPLY[1]"));
            assertTrue(read("common/item/upgrades/LevelupShulker.java").contains("UpgradeConstants.TIER_MULTIPLY[2]"));
        }

        @Test
        void modifierCards_referenceTheirChannelArrays() throws Exception {
            assertTrue(read("common/item/upgrades/LevelupSpeed.java").contains("UpgradeConstants.SPEED_ADD"));
            assertTrue(read("common/item/upgrades/LevelupDuration.java").contains("UpgradeConstants.DURATION_MULTIPLY"));
            assertTrue(read("common/item/upgrades/LevelupEfficiency.java").contains("UpgradeConstants.EFFICIENCY_POWER"));
            assertTrue(read("common/item/upgrades/LevelupParallel.java").contains("UpgradeConstants.PARALLEL_BATCH"));
            assertTrue(read("common/item/upgrades/LevelupEnergyStorage.java").contains("UpgradeConstants.ENERGY_CAPACITY_MULTIPLY"));
            assertTrue(read("common/item/upgrades/LevelupFluidStorage.java").contains("UpgradeConstants.FLUID_CAPACITY_MULTIPLY"));
        }

        @Test
        void cmMachine_threeCategorySettlement() throws Exception {
            String cm = read("api/blockentity/CmMachineBlockEntity.java");
            assertTrue(cm.contains("case TIER ->"), "applyUpgradeEffects switches on TIER");
            assertTrue(cm.contains("case MODIFIER ->"), "applyUpgradeEffects switches on MODIFIER");
            assertTrue(cm.contains("case SPECIALIZATION ->"), "applyUpgradeEffects switches on SPECIALIZATION");
            assertTrue(cm.contains("activeSpecialization = specialization;"),
                    "first SPECIALIZATION wins and is recorded");
            assertTrue(cm.contains("batchMultiplier = tierK;"), "global multiplier k feeds batchMultiplier");
            assertTrue(cm.contains("public boolean acceptsUpgrade(UpgradeItem item)"), "device whitelist hook exists");
        }

        @Test
        void cmMachine_linearAggregation() throws Exception {
            String cm = read("api/blockentity/CmMachineBlockEntity.java");
            assertTrue(cm.contains("UpgradeChannels.aggregate(channel, entry.getValue())"),
                    "channels aggregate through registered merge rules");
            assertTrue(cm.contains("collectEffectChannels("),
                    "effect channels feed the per-channel aggregation buckets");
            assertTrue(cm.contains("applyBatchIncrease(batchAdd)"), "batch stacks linearly into applyBatchIncrease");
            assertTrue(cm.contains("aggregated.getOrDefault(UpgradeChannels.POWER, 1.0)"),
                    "power reads from aggregated named channel map");
            assertTrue(cm.contains("aggregated.getOrDefault(UpgradeChannels.DURATION, 1.0)"),
                    "duration reads from aggregated named channel map");
        }

        @Test
        void cmMachine_upgradeUniquenessRules() throws Exception {
            String cm = read("api/blockentity/CmMachineBlockEntity.java");
            assertTrue(cm.contains("def.category() == UpgradeCategory.TIER && tiers > 0")
                    || cm.contains("installed.category() == UpgradeCategory.TIER"),
                    "second TIER card is rejected");
            assertTrue(cm.contains("def.category() == UpgradeCategory.SPECIALIZATION && specializations > 0")
                    || cm.contains("installed.category() == UpgradeCategory.SPECIALIZATION"),
                    "second SPECIALIZATION card is rejected");
            assertTrue(cm.contains("sameKind >= def.maxPerMachine()"),
                    "per-card machine limit is honoured");
        }

        @Test
        void cmMachine_progressAndCapacityHelpers() throws Exception {
            String cm = read("api/blockentity/CmMachineBlockEntity.java");
            assertTrue(cm.contains("protected int advanceProgressBySpeed()"), "speed-aware progress helper");
            assertTrue(cm.contains("protected int scaledDuration(int baseTicks)"), "duration scaling helper");
            assertTrue(cm.contains("protected int scaledCapacity(int base, double expansion)"), "capacity scaling helper");
            assertTrue(cm.contains("runSpeed = (int) Math.max(1, Math.round((1.0 + speedAdd) * tierK));"),
                    "run speed = (1 + Σspeed) × k");
        }

        @Test
        void cmMachine_resetsAllNewFields() throws Exception {
            String cm = read("api/blockentity/CmMachineBlockEntity.java");
            assertTrue(cm.contains("runSpeed = 1;"), "reset restores runSpeed");
            assertTrue(cm.contains("batchMultiplier = 1.0;"), "reset restores batchMultiplier");
            assertTrue(cm.contains("energyCapacityMultiplier = 1.0;"), "reset restores energyCapacityMultiplier");
            assertTrue(cm.contains("fluidCapacityMultiplier = 1.0;"), "reset restores fluidCapacityMultiplier");
            assertTrue(cm.contains("activeSpecialization = null;"), "reset clears activeSpecialization");
        }
    }
}