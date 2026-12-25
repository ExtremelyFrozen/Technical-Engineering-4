package com.modularmc.ker.common.blockentity.machine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 采矿场一轮扫描收尾决策的纯逻辑契约（1.21.1 {@code QuarryScanDecision} 移植）。
 */
class QuarryScanDecisionTest {

    @Test
    void notAtFloor_continuesScanning() {
        assertEquals(QuarryScanDecision.ScanOutcome.CONTINUE,
                QuarryScanDecision.decide(false, false, false));
        assertEquals(QuarryScanDecision.ScanOutcome.CONTINUE,
                QuarryScanDecision.decide(false, true, true));
    }

    @Test
    void floorWithMinedBlocks_rescansFromStart() {
        assertEquals(QuarryScanDecision.ScanOutcome.RESCAN_FROM_START,
                QuarryScanDecision.decide(true, true, false));
        assertEquals(QuarryScanDecision.ScanOutcome.RESCAN_FROM_START,
                QuarryScanDecision.decide(true, true, true));
    }

    @Test
    void floorEmptyHandAndBlockedByTool_awaitsTool() {
        assertEquals(QuarryScanDecision.ScanOutcome.AWAIT_TOOL,
                QuarryScanDecision.decide(true, false, true));
    }

    @Test
    void floorEmptyHandNotBlocked_trulyExhausted() {
        assertEquals(QuarryScanDecision.ScanOutcome.EXHAUSTED_STOP,
                QuarryScanDecision.decide(true, false, false));
    }
}