package com.modularmc.kenergy.common.item.upgrades;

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
                                int rangeCapMultiplier) {

    public CustomUpgradeSpec {
        category = category == null ? UpgradeCategory.MODIFIER : category;
        family = family == null ? "kubejs" : family;
        tier = Math.max(1, tier);
        effect = effect == null ? UpgradeEffect.NONE : effect;
        onlyMachines = onlyMachines == null ? Set.of() : Set.copyOf(onlyMachines);
        excludeMachines = excludeMachines == null ? Set.of() : Set.copyOf(excludeMachines);
    }
}
