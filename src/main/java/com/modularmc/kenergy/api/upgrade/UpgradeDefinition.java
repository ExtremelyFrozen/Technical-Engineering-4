package com.modularmc.kenergy.api.upgrade;

import com.modularmc.kenergy.common.item.upgrades.UpgradeCategory;
import com.modularmc.kenergy.common.item.upgrades.UpgradeEffect;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.ResourceLocation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * 数据包可定义的升级卡规格。
 * <p>
 * 数值通道放在 {@code effect}，特殊效果放在 {@code behaviors}；
 * {@code onlyMachines} / {@code excludeMachines} 同时接受机器类型 id 与 {@code #tag}。
 */
public record UpgradeDefinition(
                                boolean enabled,
                                UpgradeCategory category,
                                String family,
                                int tier,
                                int maxPerMachine,
                                UpgradeEffect effect,
                                List<String> onlyMachines,
                                List<String> excludeMachines,
                                List<UpgradeBehaviorInstance> behaviors,
                                Optional<Component> title,
                                List<Component> tooltip) {

    private record RawEffect(
                             Optional<Double> power,
                             Optional<Integer> speed,
                             Optional<Double> duration,
                             Optional<Integer> batch,
                             Optional<Double> energyCapacity,
                             Optional<Double> fluidCapacity,
                             Optional<Map<String, Double>> channels) {}

    private static final Codec<RawEffect> RAW_EFFECT_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.DOUBLE.optionalFieldOf("power").forGetter(RawEffect::power),
            Codec.INT.optionalFieldOf("speed").forGetter(RawEffect::speed),
            Codec.DOUBLE.optionalFieldOf("duration").forGetter(RawEffect::duration),
            Codec.INT.optionalFieldOf("batch").forGetter(RawEffect::batch),
            Codec.DOUBLE.optionalFieldOf("energy_capacity").forGetter(RawEffect::energyCapacity),
            Codec.DOUBLE.optionalFieldOf("fluid_capacity").forGetter(RawEffect::fluidCapacity),
            Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).optionalFieldOf("channels").forGetter(RawEffect::channels))
            .apply(instance, RawEffect::new));

    /** 升级效果 JSON：同时接受旧扁平字段与新 {@code channels} 映射；同一通道混写冲突时报错。 */
    public static final Codec<UpgradeEffect> EFFECT_CODEC = RAW_EFFECT_CODEC.flatXmap(
            UpgradeDefinition::decodeEffect,
            UpgradeDefinition::encodeEffect);

    private static DataResult<UpgradeEffect> decodeEffect(RawEffect raw) {
        Map<ResourceLocation, Double> result = new LinkedHashMap<>();
        try {
            addLegacy(result, UpgradeChannels.POWER, raw.power());
            addLegacy(result, UpgradeChannels.SPEED, raw.speed().map(Integer::doubleValue));
            addLegacy(result, UpgradeChannels.DURATION, raw.duration());
            addLegacy(result, UpgradeChannels.BATCH, raw.batch().map(Integer::doubleValue));
            addLegacy(result, UpgradeChannels.ENERGY_CAPACITY, raw.energyCapacity());
            addLegacy(result, UpgradeChannels.FLUID_CAPACITY, raw.fluidCapacity());
            if (raw.channels().isPresent()) {
                for (Map.Entry<String, Double> entry : raw.channels().get().entrySet()) {
                    ResourceLocation id = UpgradeChannels.parseId(entry.getKey());
                    if (result.containsKey(id)) {
                        return DataResult.error(() -> "Upgrade effect channel '" + id + "' is declared both as a legacy field and in 'channels'");
                    }
                    result.put(id, entry.getValue());
                }
            }
            return DataResult.success(result.isEmpty() ? UpgradeEffect.NONE : new UpgradeEffect(result));
        } catch (RuntimeException e) {
            return DataResult.error(() -> "Invalid upgrade effect: " + e.getMessage());
        }
    }

    private static void addLegacy(Map<ResourceLocation, Double> result, ResourceLocation id, Optional<? extends Number> value) {
        if (value.isPresent()) {
            result.put(id, value.get().doubleValue());
        }
    }

    private static DataResult<RawEffect> encodeEffect(UpgradeEffect effect) {
        Map<String, Double> channels = new TreeMap<>();
        for (Map.Entry<ResourceLocation, Double> entry : effect.channels().entrySet()) {
            channels.put(entry.getKey().toString(), entry.getValue());
        }
        return DataResult.success(new RawEffect(Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.empty(), Optional.empty(), Optional.of(channels)));
    }

    private static final Codec<UpgradeCategory> CATEGORY_CODEC = Codec.STRING.comapFlatMap(name -> {
        try {
            return com.mojang.serialization.DataResult.success(
                    UpgradeCategory.valueOf(name.trim().toUpperCase(java.util.Locale.ROOT)));
        } catch (IllegalArgumentException e) {
            return com.mojang.serialization.DataResult.error(() -> "Unknown upgrade category '" + name + "' (expected tier / modifier / specialization)");
        }
    }, category -> category.name().toLowerCase(java.util.Locale.ROOT));

    public static final Codec<UpgradeDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("enabled", true).forGetter(UpgradeDefinition::enabled),
            CATEGORY_CODEC.optionalFieldOf("category", UpgradeCategory.MODIFIER).forGetter(UpgradeDefinition::category),
            Codec.STRING.optionalFieldOf("family", "custom").forGetter(UpgradeDefinition::family),
            Codec.INT.optionalFieldOf("tier", 1).forGetter(UpgradeDefinition::tier),
            Codec.INT.optionalFieldOf("max_per_machine", 0).forGetter(UpgradeDefinition::maxPerMachine),
            EFFECT_CODEC.optionalFieldOf("effect", UpgradeEffect.NONE).forGetter(UpgradeDefinition::effect),
            Codec.STRING.listOf().optionalFieldOf("only_machines", List.of()).forGetter(UpgradeDefinition::onlyMachines),
            Codec.STRING.listOf().optionalFieldOf("exclude_machines", List.of()).forGetter(UpgradeDefinition::excludeMachines),
            UpgradeBehaviorInstance.CODEC.listOf().optionalFieldOf("behaviors", List.of()).forGetter(UpgradeDefinition::behaviors),
            ComponentSerialization.CODEC.optionalFieldOf("title").forGetter(UpgradeDefinition::title),
            ComponentSerialization.CODEC.listOf().optionalFieldOf("tooltip", List.of()).forGetter(UpgradeDefinition::tooltip))
            .apply(instance, UpgradeDefinition::new));

    public UpgradeDefinition {
        category = category == null ? UpgradeCategory.MODIFIER : category;
        family = family == null ? "custom" : family;
        tier = Math.max(1, tier);
        effect = effect == null ? UpgradeEffect.NONE : effect;
        if (category == UpgradeCategory.SPECIALIZATION) {
            if (!isNoneEffect(effect)) {
                throw new IllegalArgumentException(
                        "SPECIALIZATION upgrades cannot declare numerical effect channels; use MODIFIER/TIER");
            }
            if (maxPerMachine > 1) {
                throw new IllegalArgumentException("SPECIALIZATION upgrades are unique per machine; maxPerMachine must be 0 or 1");
            }
            maxPerMachine = 1;
        } else {
            if (maxPerMachine < 0) {
                throw new IllegalArgumentException("max_per_machine must be >= 0, got " + maxPerMachine);
            }
            if (maxPerMachine == 0) {
                maxPerMachine = com.modularmc.kenergy.api.blockentity.CmMachineBlockEntity.MAX_UPGRADE_SLOTS;
            }
        }
        onlyMachines = onlyMachines == null ? List.of() : List.copyOf(onlyMachines);
        excludeMachines = excludeMachines == null ? List.of() : List.copyOf(excludeMachines);
        behaviors = behaviors == null ? List.of() : List.copyOf(behaviors);
        tooltip = tooltip == null ? List.of() : List.copyOf(tooltip);
    }

    public boolean hasBehavior(String path) {
        String full = path.contains(":") ? path : "kenergyengineering:" + path;
        return behaviors.stream().anyMatch(b -> b.type().toString().equals(full));
    }

    public List<UpgradeBehaviorInstance> behaviorsOf(String path) {
        String full = path.contains(":") ? path : "kenergyengineering:" + path;
        return behaviors.stream().filter(b -> b.type().toString().equals(full)).toList();
    }

    public String stackingKey() {
        return category.name() + ":" + family;
    }

    public static boolean isNoneEffect(UpgradeEffect effect) {
        return effect == null || effect.isNone();
    }
}
