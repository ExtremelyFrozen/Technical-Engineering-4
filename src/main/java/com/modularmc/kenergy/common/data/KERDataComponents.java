package com.modularmc.kenergy.common.data;

import com.modularmc.kenergy.KER;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;

import java.util.List;
import java.util.function.Supplier;

/**
 * 模组 DataComponent 注册中枢。
 * <p>
 * <ul>
 * <li>{@link #CHANNEL_CONFIG} — 频道连接器复制/应用的面配置载荷
 * （能量/物品/流体三组面状态 + 频道名 + 主动开关掩码）。</li>
 * </ul>
 */
public final class KERDataComponents {

    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, KER.MOD_ID);

    public static final Supplier<DataComponentType<ChannelConfigComponent>> CHANNEL_CONFIG = DATA_COMPONENTS.register("channel_config",
            () -> DataComponentType.<ChannelConfigComponent>builder()
                    .persistent(ChannelConfigComponent.CODEC)
                    .networkSynchronized(ChannelConfigComponent.STREAM_CODEC)
                    .build());

    /**
     * 频道连接器配置载荷：按 {@link net.minecraft.core.Direction#values()} 序
     * （DOWN/UP/NORTH/SOUTH/WEST/EAST，即 3D 数据值 0..5）排列的三组面状态
     * （每组固定 6 项，对应 {@code energyFaceMode/itemFaceMode/fluidFaceMode}
     * 的 {@code Map<Direction,Integer>} 扁平化，值为 4 状态编号），
     * 外加可空频道名（空串 = 未携带频道接入信息）与主动开关位掩码
     * （bit(type*2)=主动输入，bit(type*2+1)=主动输出）。
     * {@link #LEGACY_SWITCHES} 表示旧版组件（不带掩码字段，列表存旧 6 态编号）。
     */
    public record ChannelConfigComponent(List<Integer> energyFaces, List<Integer> itemFaces,
                                         List<Integer> fluidFaces, String channelId, int activeSwitches) {

        /** 旧版组件占位：没有 activeSwitches 字段，读取时按旧 6 态规则迁移。 */
        public static final int LEGACY_SWITCHES = -1;

        public static final Codec<ChannelConfigComponent> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.listOf().fieldOf("energyFaces").forGetter(ChannelConfigComponent::energyFaces),
                Codec.INT.listOf().fieldOf("itemFaces").forGetter(ChannelConfigComponent::itemFaces),
                Codec.INT.listOf().fieldOf("fluidFaces").forGetter(ChannelConfigComponent::fluidFaces),
                Codec.STRING.optionalFieldOf("channelId", "").forGetter(ChannelConfigComponent::channelId),
                Codec.INT.optionalFieldOf("activeSwitches", LEGACY_SWITCHES).forGetter(ChannelConfigComponent::activeSwitches)).apply(instance, ChannelConfigComponent::new));

        public static final StreamCodec<ByteBuf, ChannelConfigComponent> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.INT.apply(ByteBufCodecs.list()), ChannelConfigComponent::energyFaces,
                ByteBufCodecs.INT.apply(ByteBufCodecs.list()), ChannelConfigComponent::itemFaces,
                ByteBufCodecs.INT.apply(ByteBufCodecs.list()), ChannelConfigComponent::fluidFaces,
                ByteBufCodecs.STRING_UTF8, ChannelConfigComponent::channelId,
                ByteBufCodecs.INT, ChannelConfigComponent::activeSwitches,
                ChannelConfigComponent::new);
    }

    private KERDataComponents() {}
}
