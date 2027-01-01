package com.modularmc.kenergy.api.machine;

import net.minecraft.resources.ResourceLocation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Optional;

/**
 * 数据包可覆盖的机器逻辑元数据（{@code data_maps/block/machine_metadata.json}）。
 * <p>
 * 只覆盖非结构性字段：类别、配方 schema 槽位范围、显示名、创造栏分区。
 * 方块/方块实体/UI 贴图与 XEI 类别注册仍由 Java 侧定义。
 */
public record MachineMetadata(
                              Optional<String> category,
                              Optional<Integer> minInputs,
                              Optional<Integer> maxInputs,
                              Optional<Integer> minOutputs,
                              Optional<Integer> maxOutputs,
                              Optional<String> displayName,
                              Optional<ResourceLocation> creativeSection) {

    public static final MachineMetadata EMPTY = new MachineMetadata(
            Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), Optional.empty(), Optional.empty());

    public static final Codec<MachineMetadata> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.optionalFieldOf("category").forGetter(MachineMetadata::category),
            Codec.INT.optionalFieldOf("min_inputs").forGetter(MachineMetadata::minInputs),
            Codec.INT.optionalFieldOf("max_inputs").forGetter(MachineMetadata::maxInputs),
            Codec.INT.optionalFieldOf("min_outputs").forGetter(MachineMetadata::minOutputs),
            Codec.INT.optionalFieldOf("max_outputs").forGetter(MachineMetadata::maxOutputs),
            Codec.STRING.optionalFieldOf("display_name").forGetter(MachineMetadata::displayName),
            ResourceLocation.CODEC.optionalFieldOf("creative_section").forGetter(MachineMetadata::creativeSection))
            .apply(instance, MachineMetadata::new));

    public MachineMetadata {
        if (minInputs.isPresent() && maxInputs.isPresent() && minInputs.get() > maxInputs.get()) {
            throw new IllegalArgumentException("min_inputs must be <= max_inputs");
        }
        if (minOutputs.isPresent() && maxOutputs.isPresent() && minOutputs.get() > maxOutputs.get()) {
            throw new IllegalArgumentException("min_outputs must be <= max_outputs");
        }
    }
}
