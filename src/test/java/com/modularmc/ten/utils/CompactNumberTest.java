// -*- coding: utf-8 -*-
package com.modularmc.ten.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 大数显示 {@link CompactNumber} 的单元测试：1000 以下原样整数，1000 起按 K/M/G/T/P/E 向下取整缩写。
 */
class CompactNumberTest {

    @Test
    void belowThousand_printsAsInteger() {
        assertEquals("0", CompactNumber.format(0L));
        assertEquals("7", CompactNumber.format(7L));
        assertEquals("999", CompactNumber.format(999L));
    }

    @Test
    void thousand_isOneK() {
        assertEquals("1K", CompactNumber.format(1000L));
    }

    @Test
    void floorsInsteadOfRounding() {
        assertEquals("1K", CompactNumber.format(1499L));
        assertEquals("1K", CompactNumber.format(1999L));
        assertEquals("4K", CompactNumber.format(4550L));
    }

    @Test
    void stepsThroughAllUnits() {
        assertEquals("999K", CompactNumber.format(999_999L));
        assertEquals("1M", CompactNumber.format(1_000_000L));
        assertEquals("999M", CompactNumber.format(999_999_999L));
        assertEquals("1G", CompactNumber.format(1_000_000_000L));
        assertEquals("2T", CompactNumber.format(2_500_000_000_000L));
        assertEquals("3P", CompactNumber.format(3_000_000_000_000_000L));
        assertEquals("1E", CompactNumber.format(1_000_000_000_000_000_000L));
    }

    @Test
    void saturatesAtExa() {
        // long 量级封顶在 E，不再继续进位
        assertEquals("9E", CompactNumber.format(Long.MAX_VALUE));
    }

    @Test
    void negativeValuesKeepSign() {
        assertEquals("-999", CompactNumber.format(-999L));
        assertEquals("-1K", CompactNumber.format(-1500L));
    }

    @Test
    void doubleOverloadFloorsFirst() {
        assertEquals("1K", CompactNumber.format(1499.9d));
        assertEquals("5", CompactNumber.format(5.7d));
        assertEquals("2M", CompactNumber.format(2_500_000.0d));
    }
}