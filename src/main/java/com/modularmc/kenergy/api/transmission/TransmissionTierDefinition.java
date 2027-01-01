package com.modularmc.kenergy.api.transmission;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * 线缆传输档位定义：网络缓冲容量与每 tick 吞吐上限（FE/t）。
 */
public record TransmissionTierDefinition(long capacity, long throughput) {

    public static final Codec<TransmissionTierDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.LONG.fieldOf("capacity").forGetter(TransmissionTierDefinition::capacity),
            Codec.LONG.fieldOf("throughput").forGetter(TransmissionTierDefinition::throughput))
            .apply(instance, TransmissionTierDefinition::new));

    public TransmissionTierDefinition {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be > 0, got " + capacity);
        }
        if (throughput <= 0) {
            throw new IllegalArgumentException("throughput must be > 0, got " + throughput);
        }
    }
}
