package com.modularmc.kenergy.api.option;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * 频道共享存储档位：单成员标准容量（物品每槽堆叠上限、每罐流体容量、能量单元容量）。
 */
public record ChannelTierDefinition(int itemStackLimit, int fluidCapacity, int energyCapacity) {

    public static final Codec<ChannelTierDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("item_stack_limit").forGetter(ChannelTierDefinition::itemStackLimit),
            Codec.INT.fieldOf("fluid_capacity").forGetter(ChannelTierDefinition::fluidCapacity),
            Codec.INT.fieldOf("energy_capacity").forGetter(ChannelTierDefinition::energyCapacity))
            .apply(instance, ChannelTierDefinition::new));

    public ChannelTierDefinition {
        if (itemStackLimit <= 0) throw new IllegalArgumentException("item_stack_limit must be > 0");
        if (fluidCapacity <= 0) throw new IllegalArgumentException("fluid_capacity must be > 0");
        if (energyCapacity <= 0) throw new IllegalArgumentException("energy_capacity must be > 0");
    }
}
