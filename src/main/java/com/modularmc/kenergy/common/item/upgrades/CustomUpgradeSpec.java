package com.modularmc.kenergy.common.item.upgrades;

import com.modularmc.kenergy.api.upgrade.UpgradeBehaviorInstance;
import com.modularmc.kenergy.api.upgrade.UpgradeBehaviors;

import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * KubeJS / 代码自定义升级的参数快照。
 * <p>
 * 数值通道放在 {@code effect}，特殊行为放在 {@code behaviors}。
 * 旧的 {@code photosyn} / {@code unlimitedEnergyTransfer} / {@code recipeMode} /
 * {@code rangeCapMultiplier} 字段仅为源码兼容保留，构造时统一折叠进 {@code behaviors}。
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
                                int rangeCapMultiplier,
                                List<UpgradeBehaviorInstance> behaviors) {

    public static final int RECIPE_MODE_SMELTING = 0;
    public static final int RECIPE_MODE_BLASTING = 1;
    public static final int RECIPE_MODE_SMOKING = 2;

    /** 旧 11 参构造：保留旧源码编译，并把旧特殊字段折算成行为列表。 */
    public CustomUpgradeSpec(UpgradeCategory category, String family, int tier, int maxPerMachine,
                             UpgradeEffect effect, Set<String> onlyMachines, Set<String> excludeMachines,
                             boolean photosyn, boolean unlimitedEnergyTransfer, int recipeMode, int rangeCapMultiplier) {
        this(category, family, tier, maxPerMachine, effect, onlyMachines, excludeMachines,
                photosyn, unlimitedEnergyTransfer, recipeMode, rangeCapMultiplier,
                legacyBehaviors(photosyn, unlimitedEnergyTransfer, recipeMode, rangeCapMultiplier));
    }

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
        List<UpgradeBehaviorInstance> normalized = new ArrayList<>();
        if (behaviors != null) {
            for (UpgradeBehaviorInstance behavior : behaviors) {
                if (behavior != null && !normalized.contains(behavior)) normalized.add(behavior);
            }
        }
        for (UpgradeBehaviorInstance legacy : legacyBehaviors(photosyn, unlimitedEnergyTransfer, recipeMode, rangeCapMultiplier)) {
            if (!normalized.contains(legacy)) normalized.add(legacy);
        }
        behaviors = List.copyOf(normalized);
    }

    @Deprecated
    public boolean photosyn() {
        return behaviors.stream().anyMatch(b -> b.type().equals(com.modularmc.kenergy.KER.id(UpgradeBehaviors.PHOTOSYN)));
    }

    @Deprecated
    public boolean unlimitedEnergyTransfer() {
        return behaviors.stream().anyMatch(b -> b.type().equals(com.modularmc.kenergy.KER.id(UpgradeBehaviors.UNLIMITED_ENERGY_TRANSFER)));
    }

    @Deprecated
    public int recipeMode() {
        return behaviors.stream().filter(b -> b.type().equals(com.modularmc.kenergy.KER.id(UpgradeBehaviors.RECIPE_MODE)))
                .mapToInt(b -> UpgradeBehaviors.readInt(b.params(), "mode", RECIPE_MODE_BLASTING))
                .findFirst().orElse(-1);
    }

    @Deprecated
    public int rangeCapMultiplier() {
        return behaviors.stream().filter(b -> b.type().equals(com.modularmc.kenergy.KER.id(UpgradeBehaviors.RANGE_CAP_MULTIPLIER)))
                .mapToInt(b -> UpgradeBehaviors.readInt(b.params(), "multiplier", 2))
                .findFirst().orElse(0);
    }

    private static List<UpgradeBehaviorInstance> legacyBehaviors(boolean photosyn, boolean unlimited, int recipeMode, int rangeCap) {
        List<UpgradeBehaviorInstance> list = new ArrayList<>();
        if (photosyn) list.add(UpgradeBehaviorInstance.of(UpgradeBehaviors.PHOTOSYN));
        if (unlimited) list.add(UpgradeBehaviorInstance.of(UpgradeBehaviors.UNLIMITED_ENERGY_TRANSFER));
        if (recipeMode >= 0) list.add(UpgradeBehaviorInstance.of(UpgradeBehaviors.RECIPE_MODE, numberParam("mode", recipeMode)));
        if (rangeCap > 0) list.add(UpgradeBehaviorInstance.of(UpgradeBehaviors.RANGE_CAP_MULTIPLIER, numberParam("multiplier", rangeCap)));
        return list;
    }

    private static JsonObject numberParam(String key, int value) {
        JsonObject object = new JsonObject();
        object.addProperty(key, value);
        return object;
    }

    private static boolean isNoneEffect(UpgradeEffect effect) {
        return effect.power() == 1.0 && effect.speed() == 0 && effect.duration() == 1.0 && effect.batch() == 0 && effect.energyCapacity() == 1.0 && effect.fluidCapacity() == 1.0;
    }
}
