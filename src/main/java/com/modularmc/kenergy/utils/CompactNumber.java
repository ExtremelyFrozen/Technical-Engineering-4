package com.modularmc.kenergy.utils;

/**
 * 大数值的字母计数法显示：1000 起改用 K / M / G / T / P / E，且不保留小数位。
 *
 * <p>
 * 一律向下取整，避免把 1499 显示成 2K 这类「显示比实际多」的情形；
 * 1000 以下原样输出整数。用于能量缓冲、流体容量与超堆叠物品数量这类可能上亿的数字。
 */
public final class CompactNumber {

    private static final char[] UNITS = { ' ', 'K', 'M', 'G', 'T', 'P', 'E' };

    private CompactNumber() {}

    public static String format(long value) {
        long abs = Math.abs(value);
        if (abs < 1000) return Long.toString(value);
        int unit = 0;
        while (abs >= 1000 && unit < UNITS.length - 1) {
            abs /= 1000;
            unit++;
        }
        return (value < 0 ? "-" : "") + abs + UNITS[unit];
    }

    public static String format(double value) {
        return format((long) Math.floor(value));
    }
}
