package com.modularmc.ker.api.transmission;

import com.modularmc.ker.KER;
import com.modularmc.ker.api.data.KERDataMaps;
import com.modularmc.ker.common.block.machine.CableTier;

import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 线缆传输档位统一注册表。
 * <p>
 * 内置四档与附属档位走同一入口：代码侧 {@link #register} 提供默认/兜底定义，
 * 数据包注册表 {@code kenergyengineering:transmission_tier} 可按同一 id 覆写容量与吞吐，
 * 也可新增档位。方块通过 DataMap {@code transmission_tier.json} 或
 * {@link #bind(Block, Identifier)} 绑定到档位 id。
 */
public final class TransmissionTiers {

    public static final ResourceKey<Registry<TransmissionTierDefinition>> REGISTRY_KEY =
            ResourceKey.createRegistryKey(KER.id("transmission_tier"));

    public static final Identifier GLASS = KER.id("glass");
    public static final Identifier QUARTZ = KER.id("quartz");
    public static final Identifier AZURE = KER.id("azure");
    public static final Identifier STAR = KER.id("star");

    private static final Map<Identifier, TransmissionTierDefinition> CODE_DEFAULTS = new LinkedHashMap<>();
    private static final Map<Block, Identifier> CODE_BINDINGS = new ConcurrentHashMap<>();
    private static volatile Map<Identifier, TransmissionTierDefinition> cache = Map.of();

    static {
        registerBuiltin(GLASS, 1_000L, 200L);
        registerBuiltin(QUARTZ, 20_000L, 1_000L);
        registerBuiltin(AZURE, 50_000L, 4_000L);
        registerBuiltin(STAR, Integer.MAX_VALUE, 200_000L);
        cache = Map.copyOf(CODE_DEFAULTS);
    }

    private TransmissionTiers() {}

    private static void registerBuiltin(Identifier id, long capacity, long throughput) {
        CODE_DEFAULTS.put(id, new TransmissionTierDefinition(capacity, throughput));
    }

    public static void registerDataPackRegistry(DataPackRegistryEvent.NewRegistry event) {
        event.dataPackRegistry(REGISTRY_KEY, TransmissionTierDefinition.CODEC, TransmissionTierDefinition.CODEC);
    }

    /** 代码侧注册档位默认值；重复 id 直接报错。数据包可用同 id 覆写。 */
    public static synchronized void register(Identifier id, long capacity, long throughput) {
        if (id == null) throw new IllegalArgumentException("tier id must not be null");
        TransmissionTierDefinition def = new TransmissionTierDefinition(capacity, throughput);
        if (CODE_DEFAULTS.putIfAbsent(id, def) != null) {
            throw new IllegalArgumentException("Transmission tier already registered: " + id);
        }
        Map<Identifier, TransmissionTierDefinition> merged = new LinkedHashMap<>(cache);
        merged.putIfAbsent(id, def);
        cache = Collections.unmodifiableMap(merged);
    }

    /** 把方块绑定到档位 id；DataMap 同方块条目优先级更高。 */
    public static void bind(Block block, Identifier tierId) {
        if (block == null || tierId == null) {
            throw new IllegalArgumentException("block and tierId must not be null");
        }
        CODE_BINDINGS.put(block, tierId);
    }

    /** 用当前数据包注册表重建快照；数据包定义覆盖代码默认值。 */
    public static void rebuild(RegistryAccess access) {
        Map<Identifier, TransmissionTierDefinition> next = new LinkedHashMap<>(CODE_DEFAULTS);
        if (access != null) {
            var lookup = access.lookup(REGISTRY_KEY);
            if (lookup.isPresent()) {
                lookup.get().listElementIds().forEach(key -> {
                    Identifier id = key.identifier();
                    TransmissionTierDefinition def = lookup.get().getOrThrow(key).value();
                    if (def == null) {
                        throw new IllegalArgumentException("Transmission tier '" + id + "' must not be null");
                    }
                    next.put(id, def);
                });
            }
        }
        cache = Collections.unmodifiableMap(next);
    }

    public static void clearCache() {
        cache = Map.copyOf(CODE_DEFAULTS);
    }

    public static Map<Identifier, TransmissionTierDefinition> snapshot() {
        return cache;
    }

    public static TransmissionTierDefinition get(Identifier id) {
        if (id == null) return null;
        TransmissionTierDefinition def = cache.get(id);
        return def != null ? def : CODE_DEFAULTS.get(id);
    }

    public static TransmissionTierDefinition require(Identifier id) {
        TransmissionTierDefinition def = get(id);
        if (def == null) {
            throw new IllegalArgumentException("Unknown transmission tier: " + id);
        }
        return def;
    }

    /** 查询方块绑定的档位；优先 DataMap 精确/标签条目，其次代码绑定。 */
    public static TransmissionTierDefinition forBlock(Block block) {
        if (block == null) return null;
        Identifier id = KERDataMaps.transmissionTierId(block);
        if (id == null) {
            id = CODE_BINDINGS.get(block);
        }
        if (id == null) return null;
        TransmissionTierDefinition def = get(id);
        if (def == null) {
            KER.LOGGER.error("Block '{}' references unknown transmission tier '{}'; falling back to glass",
                    block, id);
            return CODE_DEFAULTS.get(GLASS);
        }
        return def;
    }

    public static CableTier.Tier legacyTierFor(Block block) {
        TransmissionTierDefinition def = forBlock(block);
        if (def == null) {
            def = CODE_DEFAULTS.get(GLASS);
        }
        return new CableTier.Tier(def.capacity(), def.throughput());
    }

    public static List<TierSummary> summaries() {
        List<TierSummary> out = new ArrayList<>();
        snapshot().forEach((id, def) -> out.add(new TierSummary(id, def.capacity(), def.throughput())));
        return List.copyOf(out);
    }

    public record TierSummary(Identifier id, long capacity, long throughput) {}
}