package com.modularmc.ker.api.upgrade;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.modularmc.ker.common.item.upgrades.UpgradeCategory;
import com.modularmc.ker.common.item.upgrades.UpgradeEffect;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;

import java.util.List;
import java.util.Optional;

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

    public static final Codec<UpgradeEffect> EFFECT_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.DOUBLE.optionalFieldOf("power", 1.0).forGetter(UpgradeEffect::power),
            Codec.INT.optionalFieldOf("speed", 0).forGetter(UpgradeEffect::speed),
            Codec.DOUBLE.optionalFieldOf("duration", 1.0).forGetter(UpgradeEffect::duration),
            Codec.INT.optionalFieldOf("batch", 0).forGetter(UpgradeEffect::batch),
            Codec.DOUBLE.optionalFieldOf("energy_capacity", 1.0).forGetter(UpgradeEffect::energyCapacity),
            Codec.DOUBLE.optionalFieldOf("fluid_capacity", 1.0).forGetter(UpgradeEffect::fluidCapacity))
            .apply(instance, UpgradeEffect::new));

    private static final Codec<UpgradeCategory> CATEGORY_CODEC = Codec.STRING.comapFlatMap(name -> {
        try {
            return com.mojang.serialization.DataResult.success(
                    UpgradeCategory.valueOf(name.trim().toUpperCase(java.util.Locale.ROOT)));
        } catch (IllegalArgumentException e) {
            return com.mojang.serialization.DataResult.error(() ->
                    "Unknown upgrade category '" + name + "' (expected tier / modifier / specialization)");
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
                maxPerMachine = com.modularmc.ker.api.blockentity.CmMachineBlockEntity.MAX_UPGRADE_SLOTS;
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
        return effect.power() == 1.0 && effect.speed() == 0 && effect.duration() == 1.0
                && effect.batch() == 0 && effect.energyCapacity() == 1.0 && effect.fluidCapacity() == 1.0;
    }
}