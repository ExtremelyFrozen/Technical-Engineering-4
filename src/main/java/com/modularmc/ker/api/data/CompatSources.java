package com.modularmc.ker.api.data;

import com.modularmc.ker.KER;

import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 数据包兼容来源注册表快照；与升级定义一样在服务端 reload 与客户端同步时刷新。
 */
public final class CompatSources {

    public static final ResourceKey<Registry<CompatSource>> REGISTRY_KEY =
            ResourceKey.createRegistryKey(KER.id("compat_source"));

    private static volatile Map<String, CompatSource> cache = Map.of();

    private CompatSources() {}

    public static void registerDataPackRegistry(DataPackRegistryEvent.NewRegistry event) {
        event.dataPackRegistry(REGISTRY_KEY, CompatSource.CODEC, CompatSource.CODEC);
    }

    public static void rebuild(RegistryAccess access) {
        Map<String, CompatSource> next = new LinkedHashMap<>();
        if (access != null) {
            var lookup = access.lookupOrThrow(REGISTRY_KEY);
            lookup.listElementIds().forEach(key -> {
                CompatSource source = lookup.getOrThrow(key).value();
                next.put(source.id(), source);
            });
        }
        cache = Map.copyOf(next);
    }

    public static void clearCache() {
        cache = Map.of();
    }

    public static CompatSource get(String id) {
        return cache.get(id);
    }

    public static boolean isEnabled(String id) {
        CompatSource source = cache.get(id);
        return source == null || source.enabled();
    }

    public static List<String> sortedIds() {
        return cache.values().stream()
                .sorted(Comparator.comparingInt(CompatSource::priority).thenComparing(CompatSource::id))
                .map(CompatSource::id)
                .toList();
    }

    public static int priorityOf(String id, int fallback) {
        CompatSource source = cache.get(id);
        return source == null ? fallback : source.priority();
    }
}