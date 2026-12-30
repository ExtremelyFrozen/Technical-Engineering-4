package com.modularmc.kenergy.api.machine;

import net.minecraft.resources.ResourceLocation;

import java.util.Objects;

/**
 * 机器类型定义：取代 {@code MachineType} 里散落的整数常量和分支表。
 * <p>
 * 内置机器与附属机器走同一注册入口；方块、方块实体、物品仍由各模组按 NeoForge
 * 常规方式注册，本定义只描述 KER 需要自动接入的元数据。
 */
public record MachineDefinition(
                                ResourceLocation id,
                                String legacyName,
                                int legacyType,
                                String category,
                                int minInputs,
                                int maxInputs,
                                int minOutputs,
                                int maxOutputs,
                                String translationKey,
                                ResourceLocation creativeSection,
                                ResourceLocation blockId,
                                boolean builtIn) {

    public MachineDefinition {
        Objects.requireNonNull(id, "id");
        legacyName = legacyName == null ? "" : legacyName;
        category = category == null ? "machine_process" : category;
        if (minInputs < 0 || maxInputs < minInputs || minOutputs < 0 || maxOutputs < minOutputs) {
            throw new IllegalArgumentException("Invalid recipe schema bounds for machine " + id);
        }
        translationKey = translationKey == null ? "" : translationKey;
        creativeSection = creativeSection == null ? ResourceLocation.fromNamespaceAndPath("kenergyengineering", "machines") : creativeSection;
    }
}
