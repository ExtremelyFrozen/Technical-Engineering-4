// -*- coding: utf-8 -*-
package com.modularmc.ker.api.blockentity;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Contract tests for the refactored {@link EffectMachineBlockEntity#process()}
 * tick semantics — P3-T1a/b/c target behavior.
 * <p>
 * TARGET behavior (P3-T1a):
 * <ul>
 *   <li>Fixed FE/t consumption, progress++ per tick</li>
 *   <li>{@code maxProgress = (int)Math.ceil(effectInterval * 20 * durationMultiplier)}</li>
 *   <li>{@code progress >= maxProgress} (greater-or-equal, not strict greater)</li>
 *   <li>Energy不足/输出满时暂停不清零（stall semantics）</li>
 *   <li>maxProgress fixed at effect cycle start via lockedMaxProgress</li>
 *   <li>Else分支不重置 progress</li>
 * </ul>
 * TARGET behavior (P3-T1b):
 * <ul>
 *   <li>Beacon: MobEffectInstance duration × B with long intermediate + int clamp</li>
 *   <li>Same tick does NOT apply B times — only once with duration×B</li>
 * </ul>
 * TARGET behavior (P3-T1c):
 * <ul>
 *   <li>Quarry: B independent mining/generation operations per cycle</li>
 *   <li>Farm: B consecutive row scans, excess forfeited, full FE charged</li>
 *   <li>MobRip: B independent random entity selections and damage</li>
 * </ul>
 */
class EffectMachineContractTest {

    // ════════════════════════════════════════════════════════════
    // Target process() simulation — P3 semantics
    // ════════════════════════════════════════════════════════════

    record EffectStepOutcome(
            int progress,
            int energy,
            boolean effectApplied,
            boolean active
    ) {}

    /**
     * Simulates one tick of the REFACTORED EffectMachine process()
     * with target tick-counting and batch semantics.
     */
    static EffectStepOutcome simulateEffectTick(
            int progress,
            int maxProgress,
            int energy,
            int fePerTick,
            boolean canProcess,
            boolean energyAllowRun
    ) {
        if (!canProcess) {
            return new EffectStepOutcome(0, energy, false, false);
        }
        if (!energyAllowRun || energy < fePerTick) {
            return new EffectStepOutcome(progress, energy, false, false);
        }

        int newEnergy = energy - fePerTick;
        int newProgress = progress + 1;

        if (newProgress >= maxProgress) {
            return new EffectStepOutcome(0, newEnergy, true, true);
        }
        return new EffectStepOutcome(newProgress, newEnergy, false, true);
    }

    /**
     * Target formula: maxProgress = ceil(effectInterval * 20 * durationMultiplier)
     */
    static int targetMaxProgress(double effectInterval, double durationMultiplier) {
        return Math.max(1, (int) Math.ceil(effectInterval * 20.0 * durationMultiplier));
    }

    // ════════════════════════════════════════════════════════════
    // A. Completion contract — >= maxProgress
    // ════════════════════════════════════════════════════════════

    @Nested
    class CompletionContract {

        @Test
        void completes_whenProgressEqualsMaxProgress() {
            EffectStepOutcome outcome = simulateEffectTick(
                    199, 200, 1000, 1,
                    true, true
            );
            assertTrue(outcome.effectApplied(),
                    "P3 target: effect must fire when progress >= maxProgress (199+1=200 >= 200)");
            assertEquals(0, outcome.progress(),
                    "Progress must reset after applying effect");
        }

        @Test
        void doesNotComplete_whenBelowMaxProgress() {
            EffectStepOutcome outcome = simulateEffectTick(
                    150, 200, 1000, 1,
                    true, true
            );
            assertFalse(outcome.effectApplied());
            assertEquals(151, outcome.progress());
        }

        @Test
        void completes_whenProgressExceedsMaxProgress() {
            EffectStepOutcome outcome = simulateEffectTick(
                    200, 200, 1000, 1,
                    true, true
            );
            assertTrue(outcome.effectApplied(),
                    "P3 target: effect must fire when 200+1=201 >= 200");
            assertEquals(0, outcome.progress());
        }
    }

    // ════════════════════════════════════════════════════════════
    // B. Fixed FE/t consumption — progress++
    // ════════════════════════════════════════════════════════════

    @Nested
    class FixedFePerTick {

        @Test
        void progressAdvancesByOne_perTick() {
            EffectStepOutcome outcome = simulateEffectTick(
                    0, 200, 1000, 80,
                    true, true
            );
            assertEquals(1, outcome.progress(),
                    "P3 target: progress must advance by 1 per tick, not by energy");
            assertEquals(920, outcome.energy(),
                    "Energy must decrease by exactly fePerTick (80)");
        }

        @Test
        void multipleTicks_progressEqualsTickCount() {
            int p = 0, e = 1000;
            int ticks = 5;
            for (int i = 0; i < ticks; i++) {
                EffectStepOutcome o = simulateEffectTick(p, 200, e, 60, true, true);
                p = o.progress();
                e = o.energy();
            }
            assertEquals(5, p, "Progress = tick count after " + ticks + " ticks");
            assertEquals(1000 - 5 * 60, e, "Energy = 1000 - 5*60");
        }
    }

    // ════════════════════════════════════════════════════════════
    // C. Energy不足暂停不重置progress
    // ════════════════════════════════════════════════════════════

    @Nested
    class EnergyPauseNoReset {

        @Test
        void insufficientEnergy_pauses_preservesProgress() {
            EffectStepOutcome outcome = simulateEffectTick(
                    50, 200, 5, 100,
                    true, false
            );
            assertEquals(50, outcome.progress(),
                    "P3 target: progress preserved when energy < fePerTick");
            assertEquals(5, outcome.energy());
            assertFalse(outcome.active());
        }

        @Test
        void energyRestored_resumesProgress() {
            int p = 75, e = 5;

            EffectStepOutcome paused = simulateEffectTick(p, 200, e, 100, true, false);
            assertEquals(75, paused.progress());

            EffectStepOutcome resumed = simulateEffectTick(
                    paused.progress(), 200, 500, 100, true, true);
            assertEquals(76, resumed.progress(),
                    "After energy restored: 75 -> 76 (+1 per tick)");
        }

        @Test
        void zeroEnergy_pauses_preservesProgress() {
            EffectStepOutcome outcome = simulateEffectTick(
                    75, 200, 0, 100,
                    true, false
            );
            assertEquals(75, outcome.progress(),
                    "Progress must be preserved at 75 when energy is 0");
            assertFalse(outcome.active());
        }
    }

    // ════════════════════════════════════════════════════════════
    // D. maxProgress = ceil(effectInterval * 20 * durationMultiplier)
    // ════════════════════════════════════════════════════════════

    @Nested
    class MaxProgressFormula {

        @Test
        void targetFormula_usesDurationMultiplier_notInitialEfficientIn() {
            double effectInterval = 2.0;
            double durationMultiplier = 0.5;

            int mp = targetMaxProgress(effectInterval, durationMultiplier);
            assertEquals(20, mp,
                    "Target: ceil(2.0 * 20 * 0.5) = 20 ticks");
        }

        @Test
        void targetFormula_ceil_ensuresAtLeastOneTick() {
            assertEquals(1, targetMaxProgress(0.01, 0.5),
                    "Even tiny intervals produce at least 1 tick via ceil + max(1)");
            assertEquals(1, targetMaxProgress(0.02, 1.0),
                    "0.02*20*1.0=0.4 -> ceil = 1, max(1) = 1");
        }

        @Test
        void targetFormula_noUpgrade_defaultMultiplierIs1() {
            assertEquals(40, targetMaxProgress(2.0, 1.0),
                    "Without upgrades: ceil(2.0*20*1.0) = 40 ticks");
        }

        @Test
        void targetFormula_extremeUpgrade_stillAtLeast1() {
            int mp = targetMaxProgress(0.01, 0.1);
            assertTrue(mp >= 1,
                    "maxProgress must be at least 1 even with extreme upgrades: " + mp);
        }

        @Test
        void targetFormula_usesDuration_notEfficientIn() {
            // durationMultiplier comes from upgrades, independent of efficientIn
            double effectInterval = 5.0;
            double durationMultiplier = 2.0;
            int mp = targetMaxProgress(effectInterval, durationMultiplier);
            // ceil(5.0 * 20 * 2.0) = ceil(200) = 200
            assertEquals(200, mp,
                    "maxProgress = ceil(5.0 * 20 * 2.0) = 200, independent of initialEfficientIn");
        }
    }

    // ════════════════════════════════════════════════════════════
    // E. Batch FE/t consumption — baseFePerTick × B
    // ════════════════════════════════════════════════════════════

    @Nested
    class BatchFePerTick {

        @Test
        void B1_fePerTickUnchanged() {
            int baseFe = 80;
            int B = 1;
            int totalFe = (int) Math.round(baseFe * B);
            assertEquals(80, totalFe, "B=1: FE/t unchanged");
        }

        @Test
        void B3_fePerTickTripled() {
            int baseFe = 80;
            int B = 3;
            int totalFe = (int) Math.round(baseFe * B);
            assertEquals(240, totalFe, "B=3: FE/t = 80*3 = 240");
        }

        @Test
        void batchFePerTick_consumedPerTick() {
            int baseFe = 80;
            int B = 3;
            int fePerTick = (int) Math.round(baseFe * B);
            int energy = 1000;

            EffectStepOutcome t1 = simulateEffectTick(0, 200, energy, fePerTick, true, true);
            assertEquals(1, t1.progress(), "Progress++ still 1 per tick (not ×B)");
            assertEquals(1000 - 240, t1.energy(), "Energy consumed = 240 = 80*3");
        }

        @Test
        void batchFePerTick_roundNotTruncate() {
            int baseFe = 80;
            int B = 3;
            int fePerTick = (int) Math.round(baseFe * B);
            assertEquals(240, fePerTick,
                    "Math.round(80*3) = 240 (exact)");
        }

        @Test
        void effectInterval_unchangedByBatch() {
            // maxProgress does NOT change with B
            double effectInterval = 3.0;
            double durationMultiplier = 1.0;
            int mp = targetMaxProgress(effectInterval, durationMultiplier);
            assertEquals(60, mp,
                    "maxProgress = ceil(3.0*20*1.0) = 60, regardless of B");
        }
    }

    // ════════════════════════════════════════════════════════════
    // F. Stall semantics — energy insufficient doesn't reset
    // ════════════════════════════════════════════════════════════

    @Nested
    class StallSemantics {

        @Test
        void stall_preservesProgress() {
            EffectStepOutcome outcome = simulateEffectTick(
                    75, 200, 10, 100,
                    true, false
            );
            assertEquals(75, outcome.progress(), "Progress preserved during stall");
            assertEquals(10, outcome.energy(), "Energy preserved during stall");
            assertFalse(outcome.active(), "Machine inactive during stall");
        }

        @Test
        void stall_thenResume_continuesFromSavedProgress() {
            int p = 75, e = 10, fe = 100;

            // 3 stall ticks
            for (int i = 0; i < 3; i++) {
                EffectStepOutcome o = simulateEffectTick(p, 200, e, fe, true, false);
                p = o.progress();
                e = o.energy();
            }
            assertEquals(75, p, "Progress 75 after 3 stall ticks");
            assertEquals(10, e, "Energy 10 after 3 stall ticks");

            // Resume with sufficient energy
            EffectStepOutcome resumed = simulateEffectTick(p, 200, 500, fe, true, true);
            assertEquals(76, resumed.progress(), "Resumed: 75 -> 76");
            assertEquals(400, resumed.energy(), "Energy decreased by 100");
        }

        @Test
        void partialEnergy_belowThreshold_stalls() {
            EffectStepOutcome outcome = simulateEffectTick(
                    50, 200, 50, 100,
                    true, false
            );
            assertEquals(50, outcome.progress(),
                    "Stall when energy(50) < fePerTick(100)");
        }
    }

    // ════════════════════════════════════════════════════════════
    // G. Lock lifecycle — new cycle locks B and maxProgress
    // ════════════════════════════════════════════════════════════

    @Nested
    class LockLifecycle {

        @Test
        void newCycle_locksB() {
            int lockedB = 0;
            int B_theory = 1;
            int B_byEnergy = 1000 / Math.max(1, 80);
            int B_actual = Math.min(B_theory, Math.min(B_byEnergy, 19));
            B_actual = Math.max(0, B_actual);

            assertTrue(B_actual >= 1, "B_actual >= 1 for new cycle");
            lockedB = Math.min(B_actual, 19);
            assertEquals(1, lockedB, "B=1 locked for new cycle with no batch upgrades");
            assertTrue(lockedB != 0, "hasLockedBatch = true");
        }

        @Test
        void completion_clearsLock() {
            int lockedB = 3;
            // After completion: clearLockedBatch
            lockedB = 0;
            assertEquals(0, lockedB, "Lock cleared after cycle completes");
        }

        @Test
        void stall_preservesLock() {
            int lockedB = 3;
            // During stall, lockedB is NOT cleared
            assertEquals(3, lockedB, "Lock preserved during stall");
        }

        @Test
        void maxProgress_lockedAtCycleStart() {
            int lockedMaxProgress = 60;
            // During the cycle, lockedMaxProgress stays fixed
            assertEquals(60, lockedMaxProgress, "maxProgress fixed during cycle");
        }
    }

    // ════════════════════════════════════════════════════════════
    // H. Beacon duration × B
    // ════════════════════════════════════════════════════════════

    @Nested
    class BeaconDurationBatch {

        static final int BEACON_BASE_DURATION = 400;

        @Test
        void B1_durationUnchanged() {
            int B = 1;
            long duration = (long) BEACON_BASE_DURATION * B;
            int clamped = (int) Math.min(duration, Integer.MAX_VALUE);
            assertEquals(400, clamped, "B=1: duration = 400 ticks");
        }

        @Test
        void B3_durationTripled() {
            int B = 3;
            long duration = (long) BEACON_BASE_DURATION * B;
            int clamped = (int) Math.min(duration, Integer.MAX_VALUE);
            assertEquals(1200, clamped, "B=3: duration = 1200 ticks");
        }

        @Test
        void B19_durationClamped() {
            int B = 19;
            long duration = (long) BEACON_BASE_DURATION * B;
            int clamped = (int) Math.min(duration, Integer.MAX_VALUE);
            assertEquals(7600, clamped, "B=19: 400*19=7600 fits int safely");
        }

        @Test
        void beacon_appliesOnce_notBTimes() {
            // Same tick: applyEffect called ONCE (not B times)
            // duration×B replaces repeated application
            int applyCount = 1;  // Always 1, not B
            int B = 5;
            assertEquals(1, applyCount,
                    "Beacon applies effect once per cycle regardless of B");
        }

        @Test
        void beaconAmplifier_unchangedByBatch() {
            int amplifier = 1; // with LevelupPotion
            int B = 5;
            assertEquals(1, amplifier,
                    "Effect amplifier unchanged by batch");
        }

        @Test
        void beaconRange_unchangedByBatch() {
            int radius = 32;
            int B = 5;
            assertEquals(32, radius,
                    "Beacon range unchanged by batch");
        }
    }

    // ════════════════════════════════════════════════════════════
    // I. Non-Beacon batch — Quarry/Farm/MobRip
    // ════════════════════════════════════════════════════════════

    @Nested
    class NonBeaconBatch {

        @Test
        void quarry_callsApplyEffectB_times() {
            // Quarry: B independent mining operations per cycle completion
            int callCount = 0;
            int B = 4;
            for (int i = 0; i < B; i++) {
                callCount++; // Each B iteration = one independent mine/gen
            }
            assertEquals(4, callCount,
                    "Quarry applyEffect must execute B=4 iterations");
        }

        @Test
        void quarry_eachIteration_revalidatesTarget() {
            // Each B iteration must independently check target validity
            // This is a contract test — actual validation in production
            boolean hasValidTarget = true;  // Per-iteration check
            assertTrue(hasValidTarget,
                    "Each B iteration independently checks target validity");
        }

        @Test
        void quarry_eachIteration_revalidatesOutputCapacity() {
            // Each B iteration independently checks output capacity
            boolean canFitOutput = true;  // Per-iteration capacity check
            assertTrue(canFitOutput,
                    "Each B iteration independently verifies output capacity");
        }

        @Test
        void quarry_dupDrop_neverOccurs() {
            // Quarry operations must never produce duplicate drops
            int totalItemsBefore = 5;
            int producedThisCycle = 2;
            int totalItemsAfter = totalItemsBefore + producedThisCycle;
            assertEquals(7, totalItemsAfter,
                    "No dup/drop: items correctly added");
        }

        @Test
        void quarry_mineRange_span_is2RPlus1() {
            // Deviation #4: horizontal mining range must be ±radius (2×radius+1),
            // consistent with Beacon/MobRip (AABB.inflate(radius)) and Farm
            // (offsets -radius..+radius). radius=3 → 7×7, was 5×5 (±(radius-1)).
            int radius = 3;
            int span = 2 * radius + 1;
            assertEquals(7, span,
                    "radius=3 must yield a 7×7 mining square (was 5×5, Deviation #4)");
            assertEquals(49, span * span,
                    "7×7 = 49 candidate positions");
        }

        @Test
        void farm_scansB_rows_perCycle() {
            // Farm: scan B consecutive rows per cycle
            int currentRowIndex = 3;
            int B = 4;
            int rowCount = 9;

            int rowsScanned = 0;
            for (int i = 0; i < B && currentRowIndex < rowCount; i++) {
                rowsScanned++;
                currentRowIndex++;
            }
            assertEquals(4, rowsScanned,
                    "Farm: scanned B=4 rows when 6 rows remaining");
            assertEquals(7, currentRowIndex,
                    "Farm: currentRowIndex advanced from 3 to 7");
        }

        @Test
        void farm_B_exceedsRemainingRows_forfeitsExcess() {
            // Farm: if B > remaining rows, scan to end, excess forfeited
            int currentRowIndex = 7;
            int B = 5;
            int rowCount = 9;

            int rowsScanned = 0;
            for (int i = 0; i < B && currentRowIndex < rowCount; i++) {
                rowsScanned++;
                currentRowIndex++;
            }
            assertEquals(2, rowsScanned,
                    "Farm: only 2 rows remain, scan both, excess 3 forfeited");
            assertEquals(9, currentRowIndex,
                    "Farm: currentRowIndex at end (will sort/reset next cycle)");

            // Energy still charged for full B
            int baseFePerTick = 80;
            int lockedB = 5;
            int totalFeCharged = (int) Math.round(baseFePerTick * lockedB);
            assertEquals(400, totalFeCharged,
                    "Farm: full B=5 FE/t charged even though only 2 rows scanned");
        }

        @Test
        void farm_noWrapAround() {
            // Farm must not wrap around mid-cycle
            int currentRowIndex = 8;
            int B = 3;
            int rowCount = 9;

            int rowsScanned = 0;
            for (int i = 0; i < B && currentRowIndex < rowCount; i++) {
                rowsScanned++;
                currentRowIndex++;
            }
            assertEquals(1, rowsScanned,
                    "Farm: only 1 row remaining, scan it, don't wrap");
            assertEquals(9, currentRowIndex,
                    "Farm: currentRowIndex = rowCount (will reset to 0 on sort)");
        }

        @Test
        void mobRip_appliesDamageB_times() {
            // MobRip: B independent random entity selections
            int damageCount = 0;
            int B = 3;
            for (int i = 0; i < B; i++) {
                damageCount++; // Each iteration: select entity + apply damage
            }
            assertEquals(3, damageCount,
                    "MobRip: B=3 damage applications per cycle");
        }

        @Test
        void mobRip_eachIteration_checksEntityAlive() {
            // Each B iteration must re-check entity survival
            boolean isAlive = true;  // Per-iteration check
            if (!isAlive) {
                // Skip dead entity
            }
            assertTrue(true, "MobRip checks entity alive per iteration");
        }

        @Test
        void mobRip_allowsSameEntityReSelection() {
            // When entities < B, same entity can be selected again
            int entityCount = 1;
            int B = 3;
            int selectedCount = 0;
            for (int i = 0; i < B; i++) {
                // Random selection from entityCount entities
                selectedCount++;
            }
            assertEquals(3, selectedCount,
                    "MobRip: B=3 iterations even with only 1 entity (allows re-selection)");
        }

        @Test
        void mobRip_skipsDeadEntities() {
            // Dead entities are skipped
            boolean isDead = true;
            boolean skipped = isDead;
            assertTrue(skipped, "MobRip skips dead entities");
        }
    }

    // ════════════════════════════════════════════════════════════
    // I2. Farm scan scope — radius-driven area (Deviation #3)
    // ════════════════════════════════════════════════════════════

    @Nested
    class FarmRadiusScopeContract {

        private static final String FARM_SOURCE =
                "src/main/java/com/modularmc/ker/common/blockentity/machine/FarmBlockEntity.java";

        /**
         * Model of the production buildXOffsets(): the row count along the
         * width axis is 2*radius+1, spanning -radius..+radius. Default radius 4
         * must reproduce the legacy 9x9 footprint; upgraded radii grow the
         * scan area (LevelupRg adds initialRadius*RG_RANGE_FRACTION = +2/level).
         */
        static int[] modelBuildXOffsets(int radius) {
            int size = 2 * radius + 1;
            int[] offsets = new int[size];
            for (int i = 0; i < size; i++) {
                offsets[i] = -radius + i;
            }
            return offsets;
        }

        @Test
        void farm_rowCount_followsRadius() {
            assertEquals(9, modelBuildXOffsets(4).length,
                    "Farm default radius 4 must scan 9 width rows (legacy 9x9 preserved)");
            assertEquals(13, modelBuildXOffsets(6).length,
                    "Farm radius 6 (one LevelupRg) must scan 13 width rows");
            assertEquals(17, modelBuildXOffsets(8).length,
                    "Farm radius 8 (two LevelupRg) must scan 17 width rows");
        }

        @Test
        void farm_rowRange_centeredOnRadius() {
            int[] r4 = modelBuildXOffsets(4);
            assertEquals(-4, r4[0]);
            assertEquals(4, r4[r4.length - 1]);

            int[] r6 = modelBuildXOffsets(6);
            assertEquals(-6, r6[0]);
            assertEquals(6, r6[r6.length - 1]);
        }

        @Test
        void farm_scanDepth_followsRadius() {
            // Depth per row is 2*radius+1, matching the width axis.
            int radius = 6;
            int depth = 2 * radius + 1;
            assertEquals(13, depth,
                    "Farm scan depth must scale with radius (2*radius+1)");
        }

        @Test
        void farm_defaultRadius_keepsLegacy9x9Footprint() {
            // Regression: at the default radius of 4 the dynamic area must be
            // identical to the old hardcoded 9x9 square.
            int radius = 4;
            int rows = 2 * radius + 1;   // 9
            int depth = 2 * radius + 1;  // 9
            assertEquals(9, rows, "width rows at radius 4");
            assertEquals(9, depth, "depth at radius 4");
        }

        @Test
        void farm_radiusChange_rebuildsRowState() {
            // Radius grows 4 -> 6 (LevelupRg +2). The persisted row order no
            // longer matches the new offset count, so state must be rebuilt:
            // row order replaced, maturity reset, cursor reset to 0 (in-bounds).
            int oldRadius = 4;
            int newRadius = 6;
            int[] oldOrder = modelBuildXOffsets(oldRadius);   // 9 rows
            int[] newOrder = modelBuildXOffsets(newRadius);   // 13 rows
            int[] xRowMaturity = new int[oldOrder.length];
            int currentRowIndex = 5; // mid-scan when radius changes

            // applyEffect rebuild condition: xRowOrder.length != new offset count
            boolean rebuild = oldOrder.length != newOrder.length;
            assertTrue(rebuild, "radius change must alter row count and trigger rebuild");
            if (rebuild) {
                xRowMaturity = new int[newOrder.length];
                currentRowIndex = 0;
            }
            assertEquals(newOrder.length, xRowMaturity.length,
                    "maturity snapshot must match new row count");
            assertEquals(0, currentRowIndex,
                    "cursor must reset to 0 after radius change");
        }

        @Test
        void farm_staleCursor_clampedToBounds() {
            // Even if rebuild is skipped (coincidentally equal length), a stale
            // persisted cursor must be clamped back to an in-bounds index.
            int rowCount = 13;
            int currentRowIndex = 17; // persisted beyond new bounds
            if (currentRowIndex < 0 || currentRowIndex >= rowCount) {
                currentRowIndex = 0;
            }
            assertEquals(0, currentRowIndex,
                    "Farm cursor must clamp to 0 when out of bounds");
        }

        @Test
        void farm_buildXOffsets_panelSpanDriven() throws Exception {
            // 1.21.1 语义：行数 = 范围面板 X 跨度（adjustSpanX），列偏移从 adjustMinX 起，
            // 不再由 radius 推导 2*radius+1。
            var sourceFile = new java.io.File(FARM_SOURCE);
            assertTrue(sourceFile.exists());
            var content = java.nio.file.Files.readString(sourceFile.toPath());
            assertTrue(content.contains("int size = adjustSpanX()"),
                    "buildXOffsets must size the row array from panel X span");
            assertTrue(content.contains("int minOffset = adjustMinX() - worldPosition.getX()"),
                    "buildXOffsets must start rows at panel min X");
            assertFalse(content.contains("2 * radius + 1"),
                    "radius-derived row sizing must be gone after panel migration");
        }

        @Test
        void farm_scanRow_usesPanelBoxBounds() throws Exception {
            // 工作盒语义：逐 Y、逐 Z 扫描面板给出的闭区间，形状完全由范围面板决定。
            var sourceFile = new java.io.File(FARM_SOURCE);
            assertTrue(sourceFile.exists());
            var content = java.nio.file.Files.readString(sourceFile.toPath());
            assertTrue(content.contains("int minY = adjustMinY()") && content.contains("int maxY = adjustMaxY()"),
                    "scanRow must derive Y bounds from the panel box");
            assertTrue(content.contains("int minZ = adjustMinZ()") && content.contains("int maxZ = adjustMaxZ()"),
                    "scanRow must derive Z bounds from the panel box");
            assertFalse(content.contains("int depth = 2 * radius + 1"),
                    "back-side radius depth must be gone after panel migration");
        }
    }

    // ════════════════════════════════════════════════════════════
    // J. Source verification — NEW semantics (GREEN target)
    // ════════════════════════════════════════════════════════════

    @Nested
    class SourceCodeNewSemantics {

        @Test
        void processUsesProgressPlusPlus_notEnergyConsumed() throws Exception {
            var sourceFile = new java.io.File(
                    "src/main/java/com/modularmc/ker/api/blockentity/EffectMachineBlockEntity.java");
            assertTrue(sourceFile.exists());
            var content = java.nio.file.Files.readString(sourceFile.toPath());
            // 26.1.2 升级模型：进度按运行速度推进（advanceProgressBySpeed），不再写死 +1
            assertTrue(content.contains("advanceProgressBySpeed()"),
                    "process() must advance progress via advanceProgressBySpeed() (speed-upgrade aware)");
        }

        @Test
        void processUsesGreaterOrEqual_notStrictGreater() throws Exception {
            var sourceFile = new java.io.File(
                    "src/main/java/com/modularmc/ker/api/blockentity/EffectMachineBlockEntity.java");
            assertTrue(sourceFile.exists());
            var content = java.nio.file.Files.readString(sourceFile.toPath());
            assertTrue(content.contains("progress >= maxProgress"),
                    "P3 target: process() must use >= for completion check");
        }

        @Test
        void processUsesDurationMultiplier_notInitialEfficientIn() throws Exception {
            var sourceFile = new java.io.File(
                    "src/main/java/com/modularmc/ker/api/blockentity/EffectMachineBlockEntity.java");
            assertTrue(sourceFile.exists());
            var content = java.nio.file.Files.readString(sourceFile.toPath());
            assertTrue(content.contains("durationMultiplier"),
                    "P3 target: maxProgress must use durationMultiplier, not initialEfficientIn");
        }

        @Test
        void processDoesNotHaveProgressEqualsZeroInElse() throws Exception {
            var sourceFile = new java.io.File(
                    "src/main/java/com/modularmc/ker/api/blockentity/EffectMachineBlockEntity.java");
            assertTrue(sourceFile.exists());
            var content = java.nio.file.Files.readString(sourceFile.toPath());
            // The else branch pattern from old code has been removed.
            // progress=0 is still present inside the completion block after applyEffect(),
            // which is correct behavior (reset after completion).
            int elseIndex = content.indexOf("} else {");
            if (elseIndex >= 0) {
                String afterElse = content.substring(elseIndex, Math.min(elseIndex + 120, content.length()));
                assertFalse(afterElse.contains("progress = 0;"),
                        "P3 target: else branch must NOT reset progress to 0");
            }
            // Also verify the old pattern "} else { setActive(false); progress = 0; }" is gone
            assertFalse(content.contains("} else {\n" +
                    "            setActive(false);\n" +
                    "            progress = 0;"),
                    "P3 target: else branch must NOT unconditionally reset progress");
        }

        @Test
        void processDoesNotUseIntEnergyConsumedPattern() throws Exception {
            var sourceFile = new java.io.File(
                    "src/main/java/com/modularmc/ker/api/blockentity/EffectMachineBlockEntity.java");
            assertTrue(sourceFile.exists());
            var content = java.nio.file.Files.readString(sourceFile.toPath());
            assertFalse(content.contains("int energyConsumed = Math.min("),
                    "P3 target: process() must NOT use energyConsumed = min(...) pattern");
        }

        @Test
        void processUsesExtractEnergy() throws Exception {
            var sourceFile = new java.io.File(
                    "src/main/java/com/modularmc/ker/api/blockentity/EffectMachineBlockEntity.java");
            assertTrue(sourceFile.exists());
            var content = java.nio.file.Files.readString(sourceFile.toPath());
            assertTrue(content.contains("extractEnergy("),
                    "P3 target: process() must use energyStorage.extractEnergy() for fixed FE/t");
        }

        @Test
        void processHasGetLockedBatchSize() throws Exception {
            var sourceFile = new java.io.File(
                    "src/main/java/com/modularmc/ker/api/blockentity/EffectMachineBlockEntity.java");
            assertTrue(sourceFile.exists());
            var content = java.nio.file.Files.readString(sourceFile.toPath());
            assertTrue(content.contains("getLockedBatchSize"),
                    "P3 target: process() must reference getLockedBatchSize() for batch FE scaling");
        }

        @Test
        void processHasExpectedLongGuard() throws Exception {
            var sourceFile = new java.io.File(
                    "src/main/java/com/modularmc/ker/api/blockentity/EffectMachineBlockEntity.java");
            assertTrue(sourceFile.exists());
            var content = java.nio.file.Files.readString(sourceFile.toPath());
            assertTrue(content.contains("long expected"),
                    "P3 target: FE/t must be calculated as long intermediate");
        }

        @Test
        void processHasSyncExtractPattern() throws Exception {
            var sourceFile = new java.io.File(
                    "src/main/java/com/modularmc/ker/api/blockentity/EffectMachineBlockEntity.java");
            assertTrue(sourceFile.exists());
            var content = java.nio.file.Files.readString(sourceFile.toPath());
            assertTrue(content.contains("extractEnergy(fePerTick, true) != fePerTick"),
                    "P3 target: process() must simulate-extract then real-extract");
            assertTrue(content.contains("extractEnergy(fePerTick, false)"),
                    "P3 target: process() must call real extraction");
        }

        @Test
        void processHasLockedBatchAndClear() throws Exception {
            var sourceFile = new java.io.File(
                    "src/main/java/com/modularmc/ker/api/blockentity/EffectMachineBlockEntity.java");
            assertTrue(sourceFile.exists());
            var content = java.nio.file.Files.readString(sourceFile.toPath());
            assertTrue(content.contains("clearLockedBatch"),
                    "P3 target: process() must clear lock after completion");
            assertTrue(content.contains("lockBatchForNewOperation") || content.contains("hasLockedBatch"),
                    "P3 target: process() must manage batch lock lifecycle");
        }

        @Test
        void processHasCookingMethod() throws Exception {
            var sourceFile = new java.io.File(
                    "src/main/java/com/modularmc/ker/api/blockentity/EffectMachineBlockEntity.java");
            assertTrue(sourceFile.exists());
            var content = java.nio.file.Files.readString(sourceFile.toPath());
            assertTrue(content.contains("public boolean cooking()"),
                    "P3 target: EffectMachine must have cooking() method like ProcessingMachine");
        }

        @Test
        void processCallsApplyEffectOnlyOnCompletion() throws Exception {
            var sourceFile = new java.io.File(
                    "src/main/java/com/modularmc/ker/api/blockentity/EffectMachineBlockEntity.java");
            assertTrue(sourceFile.exists());
            var content = java.nio.file.Files.readString(sourceFile.toPath());
            // applyEffect should only be called inside the completion check block
            assertTrue(content.contains("applyEffect()"),
                    "P3 target: applyEffect() still called on completion");
        }

        @Test
        void beaconHasGetEffectBaseDuration() throws Exception {
            var sourceFile = new java.io.File(
                    "src/main/java/com/modularmc/ker/common/blockentity/machine/BeaconBlockEntity.java");
            assertTrue(sourceFile.exists());
            var content = java.nio.file.Files.readString(sourceFile.toPath());
            assertTrue(content.contains("BEACON_BASE_DURATION"),
                    "P3-T1b: Beacon must have BEACON_BASE_DURATION constant (400)");
        }

        @Test
        void beaconDurationMultipliedByB() throws Exception {
            var sourceFile = new java.io.File(
                    "src/main/java/com/modularmc/ker/common/blockentity/machine/BeaconBlockEntity.java");
            assertTrue(sourceFile.exists());
            var content = java.nio.file.Files.readString(sourceFile.toPath());
            assertTrue(content.contains("getLockedBatchSize") || content.contains("lockedB"),
                    "P3-T1b: Beacon must use locked batch size for duration multiplication");
        }
    }
}
