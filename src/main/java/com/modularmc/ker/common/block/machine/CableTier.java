package com.modularmc.ker.common.block.machine;

import com.modularmc.ker.utils.SafeOperationHelper;

import net.minecraft.world.level.block.Block;

/**
 * 线缆规格表（与 1.21.1 对齐）：
 * 玻璃 1,000 缓冲 / 200 吞吐；石英 20,000 / 1,000；蔚蓝 50,000 / 4,000；
 * 星辉 Integer.MAX_VALUE / 200,000。
 * 全网吞吐取成员最小值，网络容量为成员容量之和。
 */
public final class CableTier {

    public record Tier(long capacity, long throughput) {}

    private static final Tier GLASS = new Tier(1_000, 200);
    private static final Tier QUARTZ = new Tier(20_000, 1_000);
    private static final Tier AZURE = new Tier(50_000, 4_000);
    private static final Tier STAR = new Tier(Integer.MAX_VALUE, 200_000);

    private CableTier() {}

    public static Tier of(Block block) {
        String name = SafeOperationHelper.regNameOf(block);
        if ("cable_star".equals(name)) {
            return STAR;
        }
        if ("cable_azure".equals(name)) {
            return AZURE;
        }
        if ("cable_quartz".equals(name)) {
            return QUARTZ;
        }
        return GLASS;
    }

    public static long capacityFor(Block block) {
        return of(block).capacity();
    }

    public static long throughputFor(Block block) {
        return of(block).throughput();
    }
}