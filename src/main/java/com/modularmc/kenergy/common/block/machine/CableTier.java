package com.modularmc.kenergy.common.block.machine;

import com.modularmc.kenergy.api.transmission.TransmissionTiers;

import net.minecraft.world.level.block.Block;

/**
 * 线缆规格兼容门面。实际数值来自 {@link TransmissionTiers}（代码默认 + 数据包覆写）。
 * 玻璃 1,000 缓冲 / 200 吞吐；石英 20,000 / 1,000；蔚蓝 50,000 / 4,000；
 * 星辉 Integer.MAX_VALUE / 200,000。
 */
public final class CableTier {

    public record Tier(long capacity, long throughput) {}

    private CableTier() {}

    /** @deprecated 使用 {@link TransmissionTiers#legacyTierFor(Block)}，保留此入口兼容旧附属。 */
    @Deprecated
    public static Tier of(Block block) {
        return TransmissionTiers.legacyTierFor(block);
    }

    public static long capacityFor(Block block) {
        return of(block).capacity();
    }

    public static long throughputFor(Block block) {
        return of(block).throughput();
    }
}
