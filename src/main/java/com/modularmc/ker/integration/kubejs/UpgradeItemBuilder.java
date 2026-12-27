package com.modularmc.ker.integration.kubejs;

import com.modularmc.ker.common.item.upgrades.CustomUpgradeItem;
import com.modularmc.ker.common.item.upgrades.CustomUpgradeSpec;
import com.modularmc.ker.common.item.upgrades.UpgradeCategory;
import com.modularmc.ker.common.item.upgrades.UpgradeEffect;

import dev.latvian.mods.kubejs.item.ItemBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/**
 * KubeJS 自定义升级物品构建器（类型 {@code kenergyengineering:upgrade}）。
 *
 * <pre>{@code
 * StartupEvents.registry('item', event => {
 *   event.create('my_upgrade', 'kenergyengineering:upgrade')
 *     .displayName('Global x9 + Batch +9')
 *     .texture('kenergyengineering:item/upgrade/augmented_levelup')
 *     .category('tier')
 *     .tier(9)
 *     .global(9)
 *     .batch(9)
 * });
 * }</pre>
 */
public class UpgradeItemBuilder extends ItemBuilder {

    private UpgradeCategory category = UpgradeCategory.MODIFIER;
    private String family = "kubejs";
    private int tier = 1;
    private int maxPerMachine = 0;
    private UpgradeEffect effect = UpgradeEffect.NONE;
    private final Set<String> onlyMachines = new LinkedHashSet<>();
    private final Set<String> excludeMachines = new LinkedHashSet<>();
    private boolean photosyn = false;
    private boolean unlimitedEnergyTransfer = false;
    private int recipeMode = -1;
    private int rangeCapMultiplier = 0;

    public UpgradeItemBuilder(Identifier id) {
        super(id);
    }

    @Override
    public UpgradeItemBuilder displayName(Component name) {
        super.displayName(name);
        return this;
    }

    @Override
    public UpgradeItemBuilder texture(String texture) {
        super.texture(texture);
        return this;
    }

    public UpgradeItemBuilder category(String categoryName) {
        if (categoryName != null) {
            String normalized = categoryName.trim().toLowerCase(Locale.ROOT);
            switch (normalized) {
                case "tier", "global" -> this.category = UpgradeCategory.TIER;
                case "modifier", "buff" -> this.category = UpgradeCategory.MODIFIER;
                case "specialization", "special", "unique" -> this.category = UpgradeCategory.SPECIALIZATION;
                default -> throw new IllegalArgumentException(
                        "Unknown upgrade category '" + categoryName + "' (expected tier / modifier / specialization)");
            }
        }
        return this;
    }

    public UpgradeItemBuilder family(String family) {
        if (family != null && !family.isBlank()) this.family = family;
        return this;
    }

    public UpgradeItemBuilder tier(int tier) {
        this.tier = Math.max(1, tier);
        return this;
    }

    public UpgradeItemBuilder maxPerMachine(int max) {
        this.maxPerMachine = Math.max(1, max);
        return this;
    }

    public UpgradeItemBuilder limit(int max) {
        return maxPerMachine(max);
    }

    /** 直接塞入一条已组装好的效果（可用 KERUpgrades.global/batch 等函数组合）。 */
    public UpgradeItemBuilder effect(UpgradeEffect effect) {
        if (effect != null) {
            this.effect = UpgradeEffect.combine(this.effect, effect);
        }
        return this;
    }

    // ── 全部升级通道参数 ─────────────────────────────────────────────

    /** 全局倍率 k（整合组件）：速度 ×k、功率 ×k、并行 ×k。 */
    public UpgradeItemBuilder global(double k) {
        return effect(UpgradeEffect.global(k));
    }

    /** 运行功率倍率（FE/t）：1.0 不变，0.8 = 节能 20%，可 >1 增加功率。 */
    public UpgradeItemBuilder power(double multiplier) {
        return effect(UpgradeEffect.ofEfficiency(multiplier));
    }

    public UpgradeItemBuilder powerMultiplier(double multiplier) {
        return power(multiplier);
    }

    public UpgradeItemBuilder efficiency(double multiplier) {
        return power(multiplier);
    }

    /** 运行速度增量（自然数）：每 tick 推进格数 +N。 */
    public UpgradeItemBuilder speed(int add) {
        return effect(UpgradeEffect.ofSpeed(add));
    }

    /** 运行耗时倍率：0.8 = 配方总刻度 -20%。 */
    public UpgradeItemBuilder duration(double multiplier) {
        return effect(UpgradeEffect.ofDuration(multiplier));
    }

    public UpgradeItemBuilder durationMultiplier(double multiplier) {
        return duration(multiplier);
    }

    /** 并行运行增量 +N。 */
    public UpgradeItemBuilder batch(int add) {
        return effect(UpgradeEffect.ofBatch(add));
    }

    public UpgradeItemBuilder batchAdd(int add) {
        return batch(add);
    }

    /** 储能容量倍率。 */
    public UpgradeItemBuilder energyCapacity(double multiplier) {
        return effect(UpgradeEffect.ofEnergyCapacity(multiplier));
    }

    /** 储液容量倍率。 */
    public UpgradeItemBuilder fluidCapacity(double multiplier) {
        return effect(UpgradeEffect.ofFluidCapacity(multiplier));
    }

    // ── 机型限制与特殊效果 ───────────────────────────────────────────

    public UpgradeItemBuilder onlyMachine(String machineType) {
        if (machineType != null && !machineType.isBlank()) onlyMachines.add(machineType);
        return this;
    }

    public UpgradeItemBuilder onlyMachines(String... machineTypes) {
        if (machineTypes != null) {
            for (String type : machineTypes) onlyMachine(type);
        }
        return this;
    }

    public UpgradeItemBuilder excludeMachine(String machineType) {
        if (machineType != null && !machineType.isBlank()) excludeMachines.add(machineType);
        return this;
    }

    public UpgradeItemBuilder excludeMachines(String... machineTypes) {
        if (machineTypes != null) {
            for (String type : machineTypes) excludeMachine(type);
        }
        return this;
    }

    public UpgradeItemBuilder photosyn() {
        this.photosyn = true;
        return this;
    }

    public UpgradeItemBuilder photosyn(boolean enabled) {
        this.photosyn = enabled;
        return this;
    }

    public UpgradeItemBuilder unlimitedEnergyTransfer() {
        this.unlimitedEnergyTransfer = true;
        return this;
    }

    public UpgradeItemBuilder unlimitedEnergyTransfer(boolean enabled) {
        this.unlimitedEnergyTransfer = enabled;
        return this;
    }

    /** 熔炉模式 0=熔炼 1=高炉 2=烟熏；默认不设置（-1）。 */
    public UpgradeItemBuilder recipeMode(int mode) {
        this.recipeMode = mode;
        return this;
    }

    /** 范围调节面板上限倍率（仅 supportsRangeAdjust 机型生效）。 */
    public UpgradeItemBuilder rangeCapMultiplier(int factor) {
        this.rangeCapMultiplier = Math.max(0, factor);
        return this;
    }

    @Override
    public CustomUpgradeItem createObject() {
        Component title = displayName != null
                ? displayName
                : Component.translatable(translationKey != null ? translationKey : getBuilderTranslationKey());
        CustomUpgradeSpec spec = new CustomUpgradeSpec(
                category,
                family,
                tier,
                maxPerMachine,
                effect,
                onlyMachines,
                excludeMachines,
                photosyn,
                unlimitedEnergyTransfer,
                recipeMode,
                rangeCapMultiplier);
        return new CustomUpgradeItem(createItemProperties(), spec, title);
    }
}