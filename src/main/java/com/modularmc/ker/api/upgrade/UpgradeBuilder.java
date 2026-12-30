package com.modularmc.ker.api.upgrade;

import com.google.gson.JsonObject;
import com.modularmc.ker.common.item.upgrades.CustomUpgradeItem;
import com.modularmc.ker.common.item.upgrades.CustomUpgradeSpec;
import com.modularmc.ker.common.item.upgrades.UpgradeCategory;
import com.modularmc.ker.common.item.upgrades.UpgradeEffect;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * 代码侧自定义升级构建器，是 KubeJS {@code kenergyengineering:upgrade} 构建器的纯 Java 对应物。
 * <p>
 * 用法（附属模组在自己的物品注册表里注册）：
 *
 * <pre>{@code
 * public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("mymod");
 *
 * public static final DeferredHolder<Item, CustomUpgradeItem> MY_UPGRADE =
 *     KERUpgrades.register(ITEMS, "mymod", "my_upgrade",
 *         Component.translatable("item.mymod.my_upgrade"),
 *         b -> b.category(UpgradeCategory.MODIFIER).speed(2).power(0.8));
 * }</pre>
 *
 * <p>构建出的 {@link CustomUpgradeItem} 与 KubeJS 自定义升级共享同一套
 * {@link CustomUpgradeSpec} 结算链路，不需要 KubeJS 在场。
 * 需要超出通道参数与内置特殊标记的新效果时，仍然可以继承
 * {@link com.modularmc.ker.common.item.upgrades.UpgradeItem} 自行注册。
 */
public final class UpgradeBuilder {

    private UpgradeCategory category = UpgradeCategory.MODIFIER;
    private String family = "custom";
    private int tier = 1;
    private int maxPerMachine = 0;
    private UpgradeEffect effect = UpgradeEffect.NONE;
    private final Set<String> onlyMachines = new LinkedHashSet<>();
    private final Set<String> excludeMachines = new LinkedHashSet<>();
    private final List<UpgradeBehaviorInstance> behaviors = new ArrayList<>();

    public UpgradeBuilder() {}

    public UpgradeBuilder category(String categoryName) {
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

    public UpgradeBuilder category(UpgradeCategory category) {
        if (category != null) this.category = category;
        return this;
    }

    public UpgradeBuilder family(String family) {
        if (family != null && !family.isBlank()) this.family = family;
        return this;
    }

    public UpgradeBuilder tier(int tier) {
        this.tier = Math.max(1, tier);
        return this;
    }

    /**
     * 每台机器最多可安装张数。{@code 0} 表示沿用类别默认值
     * （普通/整合组件为机器升级槽总数 6，独特组件为 1）；负数非法。
     */
    public UpgradeBuilder maxPerMachine(int max) {
        if (max < 0) {
            throw new IllegalArgumentException("maxPerMachine must be >= 0 (0 = category default), got " + max);
        }
        this.maxPerMachine = max;
        return this;
    }

    public UpgradeBuilder limit(int max) {
        return maxPerMachine(max);
    }

    /** 直接塞入一条已组装好的效果（多通道按各自注册的合并规则累加）。 */
    public UpgradeBuilder effect(UpgradeEffect effect) {
        if (effect != null) {
            this.effect = UpgradeEffect.combine(this.effect, effect);
        }
        return this;
    }

    /**
     * 声明任意命名通道的值。通道必须已通过 {@link KERUpgrades#registerChannel} 或
     * {@link UpgradeChannels#register} 注册；省略命名空间时补 {@code kenergyengineering}。
     */
    public UpgradeBuilder channel(String channelId, double value) {
        Identifier id = UpgradeChannels.parseId(channelId);
        UpgradeChannels.require(id);
        return effect(UpgradeEffect.ofChannel(id, value));
    }

    // ── 全部升级通道参数 ─────────────────────────────────────────────

    /** 全局倍率 k（整合组件）：速度 ×k、功率 ×k、并行 ×k。 */
    public UpgradeBuilder global(double k) {
        return effect(UpgradeEffect.global(k));
    }

    /** 运行功率倍率（FE/t）：1.0 不变，0.8 = 节能 20%，可 >1 增加功率。 */
    public UpgradeBuilder power(double multiplier) {
        return effect(UpgradeEffect.ofEfficiency(multiplier));
    }

    public UpgradeBuilder powerMultiplier(double multiplier) {
        return power(multiplier);
    }

    public UpgradeBuilder efficiency(double multiplier) {
        return power(multiplier);
    }

    /** 运行速度增量（自然数）：每 tick 推进格数 +N。 */
    public UpgradeBuilder speed(int add) {
        return effect(UpgradeEffect.ofSpeed(add));
    }

    /** 运行耗时倍率：0.8 = 配方总刻度 -20%。 */
    public UpgradeBuilder duration(double multiplier) {
        return effect(UpgradeEffect.ofDuration(multiplier));
    }

    public UpgradeBuilder durationMultiplier(double multiplier) {
        return duration(multiplier);
    }

    /** 并行运行增量 +N。 */
    public UpgradeBuilder batch(int add) {
        return effect(UpgradeEffect.ofBatch(add));
    }

    public UpgradeBuilder batchAdd(int add) {
        return batch(add);
    }

    /** 储能容量倍率。 */
    public UpgradeBuilder energyCapacity(double multiplier) {
        return effect(UpgradeEffect.ofEnergyCapacity(multiplier));
    }

    /** 储液容量倍率。 */
    public UpgradeBuilder fluidCapacity(double multiplier) {
        return effect(UpgradeEffect.ofFluidCapacity(multiplier));
    }

    // ── 机型限制与特殊效果 ───────────────────────────────────────────

    public UpgradeBuilder onlyMachine(String machineType) {
        if (machineType != null && !machineType.isBlank()) onlyMachines.add(machineType);
        return this;
    }

    public UpgradeBuilder onlyMachines(String... machineTypes) {
        if (machineTypes != null) {
            for (String type : machineTypes) onlyMachine(type);
        }
        return this;
    }

    public UpgradeBuilder excludeMachine(String machineType) {
        if (machineType != null && !machineType.isBlank()) excludeMachines.add(machineType);
        return this;
    }

    public UpgradeBuilder excludeMachines(String... machineTypes) {
        if (machineTypes != null) {
            for (String type : machineTypes) excludeMachine(type);
        }
        return this;
    }

    /** 追加一条已注册行为（id 可以是完整资源位置或 kenergyengineering 短路径）。 */
    public UpgradeBuilder behavior(String behaviorId, JsonObject params) {
        if (behaviorId != null && !behaviorId.isBlank()) {
            String full = behaviorId.contains(":") ? behaviorId : "kenergyengineering:" + behaviorId;
            Identifier id = Identifier.tryParse(full);
            if (id == null) throw new IllegalArgumentException("Invalid upgrade behavior id: " + behaviorId);
            UpgradeBehaviorHandler handler = UpgradeBehaviors.require(id);
            handler.validate(params == null ? new JsonObject() : params);
            behaviors.add(new UpgradeBehaviorInstance(id, params == null ? new JsonObject() : params));
        }
        return this;
    }

    public UpgradeBuilder behavior(String behaviorId) {
        return behavior(behaviorId, new JsonObject());
    }

    public UpgradeBuilder photosyn() {
        return photosyn(true);
    }

    public UpgradeBuilder photosyn(boolean enabled) {
        return setSingleBehavior(UpgradeBehaviors.PHOTOSYN, enabled, null);
    }

    public UpgradeBuilder unlimitedEnergyTransfer() {
        return unlimitedEnergyTransfer(true);
    }

    public UpgradeBuilder unlimitedEnergyTransfer(boolean enabled) {
        return setSingleBehavior(UpgradeBehaviors.UNLIMITED_ENERGY_TRANSFER, enabled, null);
    }

    /** 熔炉模式 1=高炉 2=烟熏；旧 0=熔炼 视为移除行为。 */
    public UpgradeBuilder recipeMode(int mode) {
        if (mode <= 0) {
            behaviors.removeIf(b -> b.type().equals(KER_ID(UpgradeBehaviors.RECIPE_MODE)));
            return this;
        }
        JsonObject params = new JsonObject();
        params.addProperty("mode", mode);
        behaviors.removeIf(b -> b.type().equals(KER_ID(UpgradeBehaviors.RECIPE_MODE)));
        return behavior(UpgradeBehaviors.RECIPE_MODE, params);
    }

    /** 范围调节面板上限倍率（仅 supportsRangeAdjust 机型生效）。 */
    public UpgradeBuilder rangeCapMultiplier(int factor) {
        behaviors.removeIf(b -> b.type().equals(KER_ID(UpgradeBehaviors.RANGE_CAP_MULTIPLIER)));
        if (factor <= 0) return this;
        JsonObject params = new JsonObject();
        params.addProperty("multiplier", factor);
        return behavior(UpgradeBehaviors.RANGE_CAP_MULTIPLIER, params);
    }

    private UpgradeBuilder setSingleBehavior(String path, boolean enabled, JsonObject params) {
        Identifier id = KER_ID(path);
        behaviors.removeIf(b -> b.type().equals(id));
        if (enabled) {
            behaviors.add(new UpgradeBehaviorInstance(id, params == null ? new JsonObject() : params));
        }
        return this;
    }

    private static Identifier KER_ID(String path) {
        return Identifier.fromNamespaceAndPath("kenergyengineering", path);
    }

    /** 生成当前参数快照；结果不可变。独特组件声明数值通道会直接报错，不再静默忽略。 */
    public CustomUpgradeSpec buildSpec() {
        if (category == UpgradeCategory.SPECIALIZATION && !isNoneEffect(effect)) {
            throw new IllegalArgumentException(
                    "SPECIALIZATION upgrades cannot declare numerical effect channels; use MODIFIER/TIER for power/speed/duration/batch/capacity");
        }
        if (category == UpgradeCategory.SPECIALIZATION && maxPerMachine > 1) {
            throw new IllegalArgumentException(
                    "SPECIALIZATION upgrades are unique per machine; maxPerMachine must be 0 or 1");
        }
        return new CustomUpgradeSpec(
                category,
                family,
                tier,
                maxPerMachine,
                effect,
                onlyMachines,
                excludeMachines,
                false,
                false,
                -1,
                0,
                List.copyOf(behaviors));
    }

    private static boolean isNoneEffect(UpgradeEffect effect) {
        return effect == null || effect.isNone();
    }

    /**
     * 使用调用方已准备好 id 的 {@link Item.Properties} 构建自定义升级物品。
     */
    public CustomUpgradeItem build(Item.Properties properties, Component title) {
        Objects.requireNonNull(properties, "properties");
        Objects.requireNonNull(title, "title");
        return new CustomUpgradeItem(properties, buildSpec(), title);
    }

    /**
     * 按注册 id 构建物品属性并生成自定义升级物品（自动 {@code setId}）。
     */
    public CustomUpgradeItem build(Identifier itemId, Component title) {
        Objects.requireNonNull(itemId, "itemId");
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, itemId);
        Item.Properties properties = new Item.Properties().setId(key);
        return build(properties, title);
    }

    /**
     * 按注册 id 构建，显示标题使用默认物品翻译键 {@code item.<namespace>.<path>}。
     */
    public CustomUpgradeItem build(Identifier itemId) {
        Objects.requireNonNull(itemId, "itemId");
        Component defaultTitle = Component.translatable("item." + itemId.getNamespace() + "." + itemId.getPath());
        return build(itemId, defaultTitle);
    }
}