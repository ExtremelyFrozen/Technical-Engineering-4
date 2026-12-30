package com.modularmc.kenergy.api.upgrade;

import com.modularmc.kenergy.KER;

import net.minecraft.resources.ResourceLocation;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.DoubleBinaryOperator;

/**
 * 命名的升级数值通道注册表。
 * <p>
 * 升级效果不再是一组固定字段，而是 {@code 通道 id -> 数值} 映射；内置六条通道
 * （power / speed / duration / batch / energy_capacity / fluid_capacity）同样通过本注册表解析。
 * 合并规则由注册时声明的 {@link MergeRule} 决定，默认提供 ADD / MULTIPLY / MAX，
 * 也可以注册自定义 reducer。
 * <p>
 * 通道 id 省略命名空间时补全为 {@code kenergyengineering}；第三方通道必须带自己的命名空间。
 */
public final class UpgradeChannels {

    /** 通道合并规则。{@code ADD} 按 {@code identity + Σ(value - identity)} 线性叠加。 */
    public enum MergeRule {
        ADD,
        MULTIPLY,
        MAX,
        CUSTOM
    }

    public record ChannelDefinition(
                                    ResourceLocation id,
                                    double identity,
                                    MergeRule mergeRule,
                                    @Nullable DoubleBinaryOperator reducer) {

        public ChannelDefinition {
            Objects.requireNonNull(id, "id");
            if (!Double.isFinite(identity)) {
                throw new IllegalArgumentException("Channel identity must be finite: " + id);
            }
            Objects.requireNonNull(mergeRule, "mergeRule");
            if (mergeRule == MergeRule.CUSTOM && reducer == null) {
                throw new IllegalArgumentException("CUSTOM channel requires a reducer: " + id);
            }
        }

        public double reduce(double current, double value) {
            if (!Double.isFinite(current) || !Double.isFinite(value)) {
                throw new IllegalArgumentException("Channel values must be finite: " + id);
            }
            return switch (mergeRule) {
                case ADD -> current + (value - identity);
                case MULTIPLY -> identity == 0.0 ? current * value : current * (value / identity);
                case MAX -> Math.max(current, value);
                case CUSTOM -> Objects.requireNonNull(reducer).applyAsDouble(current, value);
            };
        }
    }

    public static final ResourceLocation POWER = KER.id("power");
    public static final ResourceLocation SPEED = KER.id("speed");
    public static final ResourceLocation DURATION = KER.id("duration");
    public static final ResourceLocation BATCH = KER.id("batch");
    public static final ResourceLocation ENERGY_CAPACITY = KER.id("energy_capacity");
    public static final ResourceLocation FLUID_CAPACITY = KER.id("fluid_capacity");

    private static final Map<ResourceLocation, ChannelDefinition> REGISTRY = new LinkedHashMap<>();

    static {
        registerBuiltin(POWER, 1.0, MergeRule.ADD);
        registerBuiltin(SPEED, 0.0, MergeRule.ADD);
        registerBuiltin(DURATION, 1.0, MergeRule.ADD);
        registerBuiltin(BATCH, 0.0, MergeRule.ADD);
        // 容量通道沿用旧口径：只累加非 1.0 的有效倍率；identity=0 时空集合 aggregate 返回 0，
        // 由机器端 max(1.0, ...) 收回 1.0；显式 1.0 在 UpgradeEffect 构造时视作 no-op 丢弃。
        registerBuiltin(ENERGY_CAPACITY, 0.0, MergeRule.ADD);
        registerBuiltin(FLUID_CAPACITY, 0.0, MergeRule.ADD);
    }

    private UpgradeChannels() {}

    private static void registerBuiltin(ResourceLocation id, double identity, MergeRule rule) {
        REGISTRY.put(id, new ChannelDefinition(id, identity, rule, null));
    }

    /**
     * 把数据包/KubeJS 里写的通道名规范化为完整 id。没有冒号时补 {@code kenergyengineering:}。
     */
    public static ResourceLocation parseId(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Upgrade channel id must not be blank");
        }
        String trimmed = raw.trim();
        String full = trimmed.indexOf(':') >= 0 ? trimmed : KER.MOD_ID + ":" + trimmed;
        ResourceLocation id = ResourceLocation.tryParse(full);
        if (id == null) {
            throw new IllegalArgumentException("Invalid upgrade channel id: " + raw);
        }
        return id;
    }

    /** 注册一个使用内置合并规则的通道。重复注册同一 id 会直接报错。 */
    public static synchronized void register(ResourceLocation id, double identity, MergeRule rule) {
        Objects.requireNonNull(id, "id");
        if (rule == MergeRule.CUSTOM) {
            throw new IllegalArgumentException("CUSTOM merge rule requires register(..., DoubleBinaryOperator)");
        }
        put(id, new ChannelDefinition(id, identity, rule, null));
    }

    /** 注册一个使用自定义 reducer 的通道。 */
    public static synchronized void register(ResourceLocation id, double identity, DoubleBinaryOperator reducer) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(reducer, "reducer");
        put(id, new ChannelDefinition(id, identity, MergeRule.CUSTOM, reducer));
    }

    private static void put(ResourceLocation id, ChannelDefinition definition) {
        ChannelDefinition existing = REGISTRY.putIfAbsent(id, definition);
        if (existing != null) {
            throw new IllegalArgumentException("Upgrade channel already registered: " + id);
        }
    }

    @Nullable
    public static synchronized ChannelDefinition find(ResourceLocation id) {
        return id == null ? null : REGISTRY.get(id);
    }

    public static synchronized ChannelDefinition require(ResourceLocation id) {
        ChannelDefinition def = find(id);
        if (def == null) {
            throw new IllegalArgumentException("Unknown upgrade channel: " + id + " (register it via KERUpgrades.registerChannel before use)");
        }
        return def;
    }

    public static boolean isRegistered(ResourceLocation id) {
        return id != null && find(id) != null;
    }

    public static double identity(ResourceLocation id) {
        return require(id).identity();
    }

    /** 按通道合并规则把一组值折叠成最终值；空列表返回 identity。 */
    public static double aggregate(ResourceLocation id, Iterable<Double> values) {
        ChannelDefinition def = require(id);
        double result = def.identity();
        if (values != null) {
            for (Double value : values) {
                if (value != null) {
                    result = def.reduce(result, value);
                }
            }
        }
        return result;
    }

    public static double reduce(ResourceLocation id, double current, double value) {
        return require(id).reduce(current, value);
    }

    /** 合并两个通道表（按每个通道自己的合并规则），结果只保留偏离 identity 的项。 */
    public static Map<ResourceLocation, Double> merge(Map<ResourceLocation, Double> a, Map<ResourceLocation, Double> b) {
        Map<ResourceLocation, Double> result = new LinkedHashMap<>();
        if (a != null) {
            for (Map.Entry<ResourceLocation, Double> entry : a.entrySet()) {
                ChannelDefinition def = require(entry.getKey());
                double value = def.reduce(def.identity(), entry.getValue());
                if (!isIdentity(def, value)) {
                    result.put(entry.getKey(), value);
                }
            }
        }
        if (b != null) {
            for (Map.Entry<ResourceLocation, Double> entry : b.entrySet()) {
                ChannelDefinition def = require(entry.getKey());
                double current = result.getOrDefault(entry.getKey(), def.identity());
                double value = def.reduce(current, entry.getValue());
                if (isIdentity(def, value)) {
                    result.remove(entry.getKey());
                } else {
                    result.put(entry.getKey(), value);
                }
            }
        }
        return Collections.unmodifiableMap(result);
    }

    public static boolean isIdentity(ChannelDefinition def, double value) {
        return Math.abs(value - def.identity()) <= 1e-9;
    }

    public static synchronized Map<ResourceLocation, ChannelDefinition> definitions() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(REGISTRY));
    }

    /** 返回快照元数据，供 KubeJS/API 查询。 */
    public static List<ChannelSummary> summaries() {
        List<ChannelSummary> out = new ArrayList<>();
        for (ChannelDefinition def : definitions().values()) {
            out.add(new ChannelSummary(def.id(), def.identity(), def.mergeRule().name().toLowerCase(java.util.Locale.ROOT)));
        }
        return List.copyOf(out);
    }

    public record ChannelSummary(ResourceLocation id, double identity, String mergeRule) {}
}
