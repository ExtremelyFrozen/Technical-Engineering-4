package com.modularmc.kenergy.utils;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

import java.util.StringJoiner;

public class DisplayHelper {

    /** 能量缓冲提示：两端都走字母计数法（1000 起 K/M/G…），避免 ×8 扩充后长串数字溢出浮窗。 */
    public static Component join(double e, double me) {
        if (e >= 0) {
            return ComponentHelper.make(ComponentHelper.RED, CompactNumber.format(e) + " FE / " + CompactNumber.format(me) + " FE");
        }
        return ComponentHelper.make("ERROR");
    }

    /** 流体容量提示，与能量同一口径。 */
    public static Component joinmB(double e, double me) {
        if (e >= 0) {
            return ComponentHelper.make(CompactNumber.format(e) + " mB / " + CompactNumber.format(me) + " mB");
        }
        return ComponentHelper.make("ERROR");
    }

    public static String toString(BlockPos b) {
        StringJoiner joiner = new StringJoiner(", ", "(", ")");
        b = b.offset(0, 0, 1);
        joiner.add(String.valueOf(b.getX()));
        joiner.add(String.valueOf(b.getY()));
        joiner.add(String.valueOf(b.getZ()));
        return joiner.toString();
    }
}
