package com.modularmc.ker.common.item.upgrades;

import java.util.Set;

/**
 * KubeJS 自定义升级的参数快照：把现有升级系统的全部通道与限制
 * （全局倍率 / 速度 / 耗时 / 节能 / 并行 / 储液 / 储能、类别与档位、整机上限、
 * 机型白/黑名单、光合注能、无限传输、熔炉模式与范围上限倍率）集中传给物品实例。
 */
public record CustomUpgradeSpec(
        UpgradeCategory category,
        String family,
        int tier,
        int maxPerMachine,
        UpgradeEffect effect,
        Set<String> onlyMachines,
        Set<String> excludeMachines,
        boolean photosyn,
        boolean unlimitedEnergyTransfer,
        int recipeMode,
        int rangeCapMultiplier
) {
    public CustomUpgradeSpec {
        category = category == null ? UpgradeCategory.MODIFIER : category;
        family = family == null ? "kubejs" : family;
        tier = Math.max(1, tier);
        effect = effect == null ? UpgradeEffect.NONE : effect;
        if (category == UpgradeCategory.SPECIALIZATION) {
            if (!isNoneEffect(effect)) {
                throw new IllegalArgumentException(
                        "SPECIALIZATION upgrades cannot declare numerical effect channels; use MODIFIER/TIER instead");
            }
            if (maxPerMachine > 1) {
                throw new IllegalArgumentException("SPECIALIZATION upgrades are unique per machine; maxPerMachine must be 0 or 1");
            }
            maxPerMachine = 1;
        } else if (maxPerMachine < 0) {
            throw new IllegalArgumentException("maxPerMachine must be >= 0 (0 = category default), got " + maxPerMachine);
        }
        onlyMachines = onlyMachines == null ? Set.of() : Set.copyOf(onlyMachines);
        excludeMachines = excludeMachines == null ? Set.of() : Set.copyOf(excludeMachines);
    }

    private static boolean isNoneEffect(UpgradeEffect effect) {
        return effect.power() == 1.0
                && effect.speed() == 0
                && effect.duration() == 1.0
                && effect.batch() == 0
                && effect.energyCapacity() == 1.0
                && effect.fluidCapacity() == 1.0;
    }
}