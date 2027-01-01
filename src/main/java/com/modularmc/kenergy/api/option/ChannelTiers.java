package com.modularmc.kenergy.api.option;

import com.modularmc.kenergy.KER;
import com.modularmc.kenergy.api.data.KERDataMaps;

import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 频道共享存储档位注册表。内置 {@code standard} 档；数据包可按同 id 覆写或新增档位，
 * 方块通过 DataMap {@code channel_tier.json} 或 {@link #bind} 绑定。
 */
public final class ChannelTiers {

    public static final ResourceKey<Registry<ChannelTierDefinition>> REGISTRY_KEY = ResourceKey.createRegistryKey(KER.id("channel_tier"));

    public static final ResourceLocation STANDARD = KER.id("standard");

    private static final Map<ResourceLocation, ChannelTierDefinition> CODE_DEFAULTS = new LinkedHashMap<>();
    private static final Map<Block, ResourceLocation> CODE_BINDINGS = new ConcurrentHashMap<>();
    private static volatile Map<ResourceLocation, ChannelTierDefinition> cache = Map.of();

    static {
        CODE_DEFAULTS.put(STANDARD, new ChannelTierDefinition(64, 2000, 10000));
        cache = Map.copyOf(CODE_DEFAULTS);
    }

    private ChannelTiers() {}

    public static void registerDataPackRegistry(DataPackRegistryEvent.NewRegistry event) {
        event.dataPackRegistry(REGISTRY_KEY, ChannelTierDefinition.CODEC, ChannelTierDefinition.CODEC);
    }

    public static synchronized void register(ResourceLocation id, ChannelTierDefinition definition) {
        if (id == null || definition == null) {
            throw new IllegalArgumentException("id and definition must not be null");
        }
        if (CODE_DEFAULTS.putIfAbsent(id, definition) != null) {
            throw new IllegalArgumentException("Channel tier already registered: " + id);
        }
        Map<ResourceLocation, ChannelTierDefinition> merged = new LinkedHashMap<>(cache);
        merged.putIfAbsent(id, definition);
        cache = Collections.unmodifiableMap(merged);
    }

    public static void bind(Block block, ResourceLocation tierId) {
        if (block == null || tierId == null) {
            throw new IllegalArgumentException("block and tierId must not be null");
        }
        CODE_BINDINGS.put(block, tierId);
    }

    public static void rebuild(RegistryAccess access) {
        Map<ResourceLocation, ChannelTierDefinition> next = new LinkedHashMap<>(CODE_DEFAULTS);
        if (access != null) {
            var lookup = access.lookup(REGISTRY_KEY);
            if (lookup.isPresent()) {
                lookup.get().listElementIds().forEach(key -> {
                    ResourceLocation id = key.location();
                    ChannelTierDefinition def = lookup.get().getOrThrow(key).value();
                    if (def == null) {
                        throw new IllegalArgumentException("Channel tier '" + id + "' must not be null");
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

    public static Map<ResourceLocation, ChannelTierDefinition> snapshot() {
        return cache;
    }

    public static ChannelTierDefinition get(ResourceLocation id) {
        if (id == null) return null;
        ChannelTierDefinition def = cache.get(id);
        return def != null ? def : CODE_DEFAULTS.get(id);
    }

    public static ChannelTierDefinition require(ResourceLocation id) {
        ChannelTierDefinition def = get(id);
        if (def == null) throw new IllegalArgumentException("Unknown channel tier: " + id);
        return def;
    }

    public static ChannelTierDefinition defaultTier() {
        ChannelTierDefinition def = get(STANDARD);
        return def != null ? def : new ChannelTierDefinition(64, 2000, 10000);
    }

    public static ChannelTierDefinition forBlock(Block block) {
        if (block == null) return defaultTier();
        ResourceLocation id = KERDataMaps.channelTierId(block);
        if (id == null) id = CODE_BINDINGS.get(block);
        if (id == null) id = STANDARD;
        ChannelTierDefinition def = get(id);
        if (def == null) {
            KER.LOGGER.error("Block '{}' references unknown channel tier '{}'; falling back to standard",
                    block, id);
            return defaultTier();
        }
        return def;
    }

    public static List<TierSummary> summaries() {
        List<TierSummary> out = new ArrayList<>();
        snapshot().forEach((id, def) -> out.add(new TierSummary(id, def.itemStackLimit(),
                def.fluidCapacity(), def.energyCapacity())));
        return List.copyOf(out);
    }

    public record TierSummary(ResourceLocation id, int itemStackLimit, int fluidCapacity, int energyCapacity) {}
}
