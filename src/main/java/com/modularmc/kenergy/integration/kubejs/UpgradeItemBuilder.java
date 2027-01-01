package com.modularmc.kenergy.integration.kubejs;

import com.modularmc.kenergy.api.upgrade.UpgradeBuilder;
import com.modularmc.kenergy.common.item.upgrades.CustomUpgradeItem;
import com.modularmc.kenergy.common.item.upgrades.UpgradeCategory;
import com.modularmc.kenergy.common.item.upgrades.UpgradeEffect;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import com.google.gson.JsonObject;
import dev.latvian.mods.kubejs.item.ItemBuilder;

/**
 * KubeJS 自定义升级物品构建器（类型 {@code kenergyengineering:upgrade}）。
 * 参数与校验全部委托给纯 Java 的 {@link UpgradeBuilder}，与代码侧 API 保持同一套语义。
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

    private final UpgradeBuilder delegate = new UpgradeBuilder().family("kubejs");

    public UpgradeItemBuilder(ResourceLocation id) {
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
        delegate.category(categoryName);
        return this;
    }

    public UpgradeItemBuilder category(UpgradeCategory category) {
        delegate.category(category);
        return this;
    }

    public UpgradeItemBuilder family(String family) {
        delegate.family(family);
        return this;
    }

    public UpgradeItemBuilder tier(int tier) {
        delegate.tier(tier);
        return this;
    }

    public UpgradeItemBuilder maxPerMachine(int max) {
        delegate.maxPerMachine(max);
        return this;
    }

    public UpgradeItemBuilder limit(int max) {
        delegate.limit(max);
        return this;
    }

    /** 直接塞入一条已组装好的效果（可用 KERUpgrades.global/batch 等函数组合）。 */
    public UpgradeItemBuilder effect(UpgradeEffect effect) {
        delegate.effect(effect);
        return this;
    }

    /** 声明任意命名通道；通道必须已在 Java 侧注册，省略命名空间时补 kenergyengineering。 */
    public UpgradeItemBuilder channel(String channelId, double value) {
        delegate.channel(channelId, value);
        return this;
    }

    // ── 全部升级通道参数 ─────────────────────────────────────────────

    /** 全局倍率 k（整合组件）：速度 ×k、功率 ×k、并行 ×k。 */
    public UpgradeItemBuilder global(double k) {
        delegate.global(k);
        return this;
    }

    /** 运行功率倍率（FE/t）：1.0 不变，0.8 = 节能 20%，可 >1 增加功率。 */
    public UpgradeItemBuilder power(double multiplier) {
        delegate.power(multiplier);
        return this;
    }

    public UpgradeItemBuilder powerMultiplier(double multiplier) {
        delegate.powerMultiplier(multiplier);
        return this;
    }

    public UpgradeItemBuilder efficiency(double multiplier) {
        delegate.efficiency(multiplier);
        return this;
    }

    /** 运行速度增量（自然数）：每 tick 推进格数 +N。 */
    public UpgradeItemBuilder speed(int add) {
        delegate.speed(add);
        return this;
    }

    /** 运行耗时倍率：0.8 = 配方总刻度 -20%。 */
    public UpgradeItemBuilder duration(double multiplier) {
        delegate.duration(multiplier);
        return this;
    }

    public UpgradeItemBuilder durationMultiplier(double multiplier) {
        delegate.durationMultiplier(multiplier);
        return this;
    }

    /** 并行运行增量 +N。 */
    public UpgradeItemBuilder batch(int add) {
        delegate.batch(add);
        return this;
    }

    public UpgradeItemBuilder batchAdd(int add) {
        delegate.batchAdd(add);
        return this;
    }

    /** 储能容量倍率。 */
    public UpgradeItemBuilder energyCapacity(double multiplier) {
        delegate.energyCapacity(multiplier);
        return this;
    }

    /** 储液容量倍率。 */
    public UpgradeItemBuilder fluidCapacity(double multiplier) {
        delegate.fluidCapacity(multiplier);
        return this;
    }

    // ── 机型限制与特殊效果 ───────────────────────────────────────────

    public UpgradeItemBuilder onlyMachine(String machineType) {
        delegate.onlyMachine(machineType);
        return this;
    }

    public UpgradeItemBuilder onlyMachines(String... machineTypes) {
        delegate.onlyMachines(machineTypes);
        return this;
    }

    public UpgradeItemBuilder excludeMachine(String machineType) {
        delegate.excludeMachine(machineType);
        return this;
    }

    public UpgradeItemBuilder excludeMachines(String... machineTypes) {
        delegate.excludeMachines(machineTypes);
        return this;
    }

    public UpgradeItemBuilder behavior(String behaviorId, JsonObject params) {
        delegate.behavior(behaviorId, params);
        return this;
    }

    public UpgradeItemBuilder behavior(String behaviorId) {
        delegate.behavior(behaviorId);
        return this;
    }

    public UpgradeItemBuilder photosyn() {
        delegate.photosyn();
        return this;
    }

    public UpgradeItemBuilder photosyn(boolean enabled) {
        delegate.photosyn(enabled);
        return this;
    }

    public UpgradeItemBuilder unlimitedEnergyTransfer() {
        delegate.unlimitedEnergyTransfer();
        return this;
    }

    public UpgradeItemBuilder unlimitedEnergyTransfer(boolean enabled) {
        delegate.unlimitedEnergyTransfer(enabled);
        return this;
    }

    /** 熔炉模式 0=熔炼 1=高炉 2=烟熏；默认不设置（-1）。 */
    public UpgradeItemBuilder recipeMode(int mode) {
        delegate.recipeMode(mode);
        return this;
    }

    /** 范围调节面板上限倍率（仅 supportsRangeAdjust 机型生效）。 */
    public UpgradeItemBuilder rangeCapMultiplier(int factor) {
        delegate.rangeCapMultiplier(factor);
        return this;
    }

    @Override
    public CustomUpgradeItem createObject() {
        Component title = displayName != null ? displayName : Component.translatable(translationKey != null ? translationKey : getBuilderTranslationKey());
        return delegate.build(createItemProperties(), title);
    }
}
