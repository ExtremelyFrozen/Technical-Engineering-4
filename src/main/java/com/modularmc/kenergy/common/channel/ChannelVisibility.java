package com.modularmc.kenergy.common.channel;

import com.mojang.serialization.Codec;

import java.util.Locale;

/**
 * 频道可见性：公开频道对所有玩家出现在目录中；私有频道仅所有者（后续可扩展到 FTB 团队）可见。
 * <p>
 * 持久化使用小写字符串（{@code "public"} / {@code "private"}），与目录 RPC 中的 1/0 编码分离。
 */
public enum ChannelVisibility {

    PUBLIC,
    PRIVATE;

    public static final Codec<ChannelVisibility> CODEC = Codec.STRING.xmap(
            ChannelVisibility::fromName,
            visibility -> visibility == PUBLIC ? "public" : "private");

    public static ChannelVisibility fromName(String raw) {
        return raw != null && "public".equals(raw.toLowerCase(Locale.ROOT)) ? PUBLIC : PRIVATE;
    }

    public boolean isPublic() {
        return this == PUBLIC;
    }

    /** 目录同步协议：1=公开，0=私有。 */
    public int wireValue() {
        return this == PUBLIC ? 1 : 0;
    }

    public static ChannelVisibility fromWire(int value) {
        return value != 0 ? PUBLIC : PRIVATE;
    }
}
