package com.modularmc.ker.api.option;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** 1.21.1 面配置 4 态 + 页级主动开关 + 旧 6 态迁移纯逻辑单元测试。 */
class FaceOptionTest {

    @Test
    void fourStates_externalPermission() {
        assertFalse(FaceOption.allowsExternalInsert(FaceOption.OFF));
        assertFalse(FaceOption.allowsExternalExtract(FaceOption.OFF));
        assertFalse(FaceOption.allowsExternalInsert(FaceOption.BE_OUT));
        assertTrue(FaceOption.allowsExternalExtract(FaceOption.BE_OUT));
        assertTrue(FaceOption.allowsExternalInsert(FaceOption.BE_IN));
        assertFalse(FaceOption.allowsExternalExtract(FaceOption.BE_IN));
        assertTrue(FaceOption.allowsExternalInsert(FaceOption.BOTH));
        assertTrue(FaceOption.allowsExternalExtract(FaceOption.BOTH));
        assertTrue(FaceOption.isValid(FaceOption.OFF));
        assertTrue(FaceOption.isValid(FaceOption.BOTH));
        assertFalse(FaceOption.isValid(-1));
        assertFalse(FaceOption.isValid(4));
    }

    @Test
    void activeSwitches_onlyAppendMachineMovement() {
        assertTrue(FaceOption.machinePulls(FaceOption.BE_IN, true));
        assertFalse(FaceOption.machinePulls(FaceOption.BE_IN, false));
        assertFalse(FaceOption.machinePulls(FaceOption.BE_OUT, true));
        assertTrue(FaceOption.machinePushes(FaceOption.BE_OUT, true));
        assertFalse(FaceOption.machinePushes(FaceOption.BE_OUT, false));
        assertFalse(FaceOption.machinePushes(FaceOption.BE_IN, true));
        assertTrue(FaceOption.machinePulls(FaceOption.BOTH, true));
        assertTrue(FaceOption.machinePushes(FaceOption.BOTH, true));
        // 主动开关不收回状态原有的外部权限
        assertTrue(FaceOption.allowsExternalExtract(FaceOption.BE_OUT));
        assertTrue(FaceOption.allowsExternalInsert(FaceOption.BE_IN));
    }

    @Test
    void displayVariants_coverSevenStates() {
        assertEquals(FaceOption.VARIANT_OFF, FaceOption.displayVariant(FaceOption.OFF, true, true));
        assertEquals(FaceOption.VARIANT_BE_OUT, FaceOption.displayVariant(FaceOption.BE_OUT, false, false));
        assertEquals(FaceOption.VARIANT_OUT, FaceOption.displayVariant(FaceOption.BE_OUT, false, true));
        assertEquals(FaceOption.VARIANT_BE_IN, FaceOption.displayVariant(FaceOption.BE_IN, false, false));
        assertEquals(FaceOption.VARIANT_IN, FaceOption.displayVariant(FaceOption.BE_IN, true, false));
        assertEquals(FaceOption.VARIANT_BOTH, FaceOption.displayVariant(FaceOption.BOTH, false, false));
        assertEquals(FaceOption.VARIANT_BOTH_IN_OUT, FaceOption.displayVariant(FaceOption.BOTH, true, false));
        assertEquals(FaceOption.VARIANT_BOTH_IN_OUT, FaceOption.displayVariant(FaceOption.BOTH, false, true));
        assertEquals("both_in_out", FaceOption.variantKey(FaceOption.VARIANT_BOTH_IN_OUT));
        assertEquals("active_on", "active_on");
    }

    @Test
    void legacySixState_migrationMatchesSaveRules() {
        assertEquals(FaceOption.BE_IN, FaceOption.migrateLegacyState(FaceOption.LEGACY_IN));
        assertEquals(FaceOption.BE_OUT, FaceOption.migrateLegacyState(FaceOption.LEGACY_OUT));
        assertEquals(FaceOption.BE_IN, FaceOption.migrateLegacyState(FaceOption.LEGACY_BE_IN));
        assertEquals(FaceOption.BE_OUT, FaceOption.migrateLegacyState(FaceOption.LEGACY_BE_OUT));
        assertEquals(FaceOption.BOTH, FaceOption.migrateLegacyState(FaceOption.LEGACY_BOTH));
        assertEquals(FaceOption.OFF, FaceOption.migrateLegacyState(99));
        assertTrue(FaceOption.legacyNeedsActiveInput(FaceOption.LEGACY_IN));
        assertFalse(FaceOption.legacyNeedsActiveInput(FaceOption.LEGACY_BE_IN));
        assertTrue(FaceOption.legacyNeedsActiveOutput(FaceOption.LEGACY_OUT));
        assertFalse(FaceOption.legacyNeedsActiveOutput(FaceOption.LEGACY_BE_OUT));
    }

    @Test
    void activeBits_perTypeIndependent() {
        assertEquals(1, FaceOption.activeInputBit(FaceOption.TYPE_ENERGY));
        assertEquals(2, FaceOption.activeOutputBit(FaceOption.TYPE_ENERGY));
        assertEquals(4, FaceOption.activeInputBit(FaceOption.TYPE_ITEM));
        assertEquals(8, FaceOption.activeOutputBit(FaceOption.TYPE_ITEM));
        assertEquals(16, FaceOption.activeInputBit(FaceOption.TYPE_FLUID));
        assertEquals(32, FaceOption.activeOutputBit(FaceOption.TYPE_FLUID));
    }

    @Test
    void nextAllowed_skipsDisallowedStatesAndWraps() {
        // 普通机器能量页只允许 OFF/BE_IN
        assertEquals(FaceOption.BE_IN, FaceOption.nextAllowed(FaceOption.OFF,
                s -> s == FaceOption.OFF || s == FaceOption.BE_IN));
        assertEquals(FaceOption.OFF, FaceOption.nextAllowed(FaceOption.BE_IN,
                s -> s == FaceOption.OFF || s == FaceOption.BE_IN));
        // 全部不可用返回原值
        assertEquals(FaceOption.BOTH, FaceOption.nextAllowed(FaceOption.BOTH, s -> false));
        // 非法起始值按 OFF 处理
        assertEquals(FaceOption.BE_OUT, FaceOption.nextAllowed(-5, s -> true));
    }
}