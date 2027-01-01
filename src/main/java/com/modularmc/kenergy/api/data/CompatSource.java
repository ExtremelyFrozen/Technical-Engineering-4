package com.modularmc.kenergy.api.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * 数据包兼容来源定义（注册表 {@code kenergyengineering:compat_source}）。
 * <p>
 * 优先级数值越小越优先；{@code enabled} 是数据包默认开关，
 * 配置项 {@code compat.disabledSources} 仍可全局关闭某个来源。
 */
public record CompatSource(String id, int priority, boolean enabled) {

    public static final Codec<CompatSource> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("id").forGetter(CompatSource::id),
            Codec.INT.optionalFieldOf("priority", 1000).forGetter(CompatSource::priority),
            Codec.BOOL.optionalFieldOf("enabled", true).forGetter(CompatSource::enabled))
            .apply(instance, CompatSource::new));

    public CompatSource {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("compat source id must not be blank");
        if (priority < 0) throw new IllegalArgumentException("compat source priority must be >= 0");
    }
}
