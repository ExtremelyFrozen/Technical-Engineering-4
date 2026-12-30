package com.modularmc.kenergy.api.option;

import com.modularmc.kenergy.KER;
import com.modularmc.kenergy.api.data.KERDataMaps;

import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 冷却剂档位定义注册表。
 * <p>
 * 档位数值来自数据包注册表 {@code kenergyengineering:coolant_tier}（内置 basic / standard / premium）。
 * 物品归属优先级：代码显式覆盖 -> 物品 {@code coolant} DataMap 数值覆盖 -> 物品 {@code coolant_tier}
 * DataMap 指定档位 -> 旧 {@code c:coolants/<tier>} 标签兼容 -> basic 兜底。
 * 新档位只需定义 JSON + 用 {@code coolant_tier} DataMap 绑定物品，不必新建标签。
 */
public final class CoolantTiers {

    public static final ResourceKey<Registry<Coolant>> REGISTRY_KEY = ResourceKey.createRegistryKey(KER.id("coolant_tier"));

    public static final ResourceLocation BASIC = KER.id("basic");
    public static final ResourceLocation STANDARD = KER.id("standard");
    public static final ResourceLocation PREMIUM = KER.id("premium");

    private static final Map<ResourceLocation, Coolant> CODE_DEFAULTS = new LinkedHashMap<>();
    private static volatile Map<ResourceLocation, Coolant> cache = Map.of();

    static {
        CODE_DEFAULTS.put(BASIC, new Coolant(10, 20, 64));
        CODE_DEFAULTS.put(STANDARD, new Coolant(8, 40, 64));
        CODE_DEFAULTS.put(PREMIUM, new Coolant(5, 80, 64));
        cache = Map.copyOf(CODE_DEFAULTS);
    }

    private CoolantTiers() {}

    public static void registerDataPackRegistry(DataPackRegistryEvent.NewRegistry event) {
        event.dataPackRegistry(REGISTRY_KEY, Coolant.CODEC, Coolant.CODEC);
    }

    public static synchronized void register(ResourceLocation id, Coolant coolant) {
        if (id == null || coolant == null) {
            throw new IllegalArgumentException("id and coolant must not be null");
        }
        if (CODE_DEFAULTS.putIfAbsent(id, coolant) != null) {
            throw new IllegalArgumentException("Coolant tier already registered: " + id);
        }
        Map<ResourceLocation, Coolant> merged = new LinkedHashMap<>(cache);
        merged.putIfAbsent(id, coolant);
        cache = Collections.unmodifiableMap(merged);
    }

    public static void rebuild(RegistryAccess access) {
        Map<ResourceLocation, Coolant> next = new LinkedHashMap<>(CODE_DEFAULTS);
        if (access != null) {
            var lookup = access.lookup(REGISTRY_KEY);
            if (lookup.isPresent()) {
                lookup.get().listElementIds().forEach(key -> {
                    ResourceLocation id = key.location();
                    Coolant coolant = lookup.get().getOrThrow(key).value();
                    if (coolant == null) {
                        throw new IllegalArgumentException("Coolant tier '" + id + "' must not be null");
                    }
                    next.put(id, coolant);
                });
            }
        }
        cache = Collections.unmodifiableMap(next);
    }

    public static void clearCache() {
        cache = Map.copyOf(CODE_DEFAULTS);
    }

    public static Map<ResourceLocation, Coolant> snapshot() {
        return cache;
    }

    public static Coolant get(ResourceLocation id) {
        if (id == null) return null;
        Coolant coolant = cache.get(id);
        return coolant != null ? coolant : CODE_DEFAULTS.get(id);
    }

    public static Coolant basic() {
        Coolant coolant = get(BASIC);
        return coolant != null ? coolant : new Coolant(10, 20, 64);
    }

    /** 解析物品使用的档位定义；未绑定任何档位时返回 null。 */
    public static Coolant resolve(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        ResourceLocation tierId = KERDataMaps.coolantTierId(stack.getItem());
        if (tierId != null) {
            return get(tierId);
        }
        // 旧标签兼容：c:coolants/basic|standard|premium 直接映射同名档位 id。
        for (ResourceLocation candidate : List.of(PREMIUM, STANDARD, BASIC)) {
            if (stack.is(Coolants.tagForTier(candidate))) {
                return get(candidate);
            }
        }
        return null;
    }

    public static List<TierSummary> summaries() {
        List<TierSummary> out = new ArrayList<>();
        snapshot().forEach((id, coolant) -> out.add(new TierSummary(id,
                coolant.intervalSeconds(), coolant.reductionTicks(), coolant.uses())));
        return List.copyOf(out);
    }

    public record TierSummary(ResourceLocation id, int intervalSeconds, int reductionTicks, int uses) {}
}
