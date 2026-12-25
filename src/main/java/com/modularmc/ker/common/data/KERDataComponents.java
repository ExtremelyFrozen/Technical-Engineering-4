package com.modularmc.ker.common.data;

import com.modularmc.ker.KER;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;

import java.util.ArrayList;
import java.util.List;

/**
 * 模组 DataComponent 注册中枢（NeoForge 26.1.2 标准模式）。
 * <p>
 * 26.1.2 迁移规范：物品栈数据必须走 DataComponent 系统，禁止注册过时
 * NBT/CompoundTag 物品栈存储。此处集中注册自定义 {@link DataComponentType}。
 *
 * <ul>
 * <li>{@link #CHANNEL_CONFIG} — 频道连接器复制/应用的面配置载荷
 * （能量/物品/流体三组面模式 + 频道名）。</li>
 * <li>{@link #ENERGY_UNIT} — 便携式能量单元状态（存量、充能开关、6 个升级槽）。</li>
 * </ul>
 */
public final class KERDataComponents {

    public static final DeferredRegister.DataComponents DATA_COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, KER.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ChannelConfigComponent>> CHANNEL_CONFIG = DATA_COMPONENTS.registerComponentType("channel_config",
            builder -> builder.persistent(ChannelConfigComponent.CODEC)
                    .networkSynchronized(ChannelConfigComponent.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<EnergyUnitComponent>> ENERGY_UNIT = DATA_COMPONENTS.registerComponentType("energy_unit",
            builder -> builder.persistent(EnergyUnitComponent.CODEC)
                    .networkSynchronized(EnergyUnitComponent.STREAM_CODEC));

    /**
     * 便携式能量单元状态载荷：存量、充能开关与 6 个升级槽（定长，空槽为 {@link ItemStack#EMPTY}，槽内数量恒为 1）。
     * <p>
     * 旧版的 {@code CUSTOM_DATA}（energy/charging 键）只作读档迁移来源，见
     * {@code EnergyUnitData#of(ItemStack)}。
     */
    public record EnergyUnitComponent(int energy, boolean charging, List<ItemStack> upgrades) {

        /** 升级槽数，与 {@code EnergyUnitData.UPGRADE_SLOTS} 对齐。 */
        public static final int UPGRADE_SLOTS = 6;

        public EnergyUnitComponent {
            List<ItemStack> normalized = new ArrayList<>(UPGRADE_SLOTS);
            for (int i = 0; i < UPGRADE_SLOTS; i++) {
                ItemStack stack = upgrades != null && i < upgrades.size() ? upgrades.get(i) : ItemStack.EMPTY;
                normalized.add(stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1));
            }
            upgrades = List.copyOf(normalized);
        }

        public static final Codec<EnergyUnitComponent> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.optionalFieldOf("energy", 0).forGetter(EnergyUnitComponent::energy),
                Codec.BOOL.optionalFieldOf("charging", true).forGetter(EnergyUnitComponent::charging),
                ItemStack.OPTIONAL_CODEC.listOf().optionalFieldOf("upgrades", List.of()).forGetter(EnergyUnitComponent::upgrades)).apply(instance, EnergyUnitComponent::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, EnergyUnitComponent> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, EnergyUnitComponent::energy,
                ByteBufCodecs.BOOL, EnergyUnitComponent::charging,
                ItemStack.OPTIONAL_LIST_STREAM_CODEC, EnergyUnitComponent::upgrades,
                EnergyUnitComponent::new);
    }

    /**
     * 频道连接器配置载荷：按 {@link net.minecraft.core.Direction#values()} 序
     * （DOWN/UP/NORTH/SOUTH/WEST/EAST，即 3D 数据值 0..5）排列的三组面配置
     * （每组固定 6 项，对应 {@code energyFaceMode/itemFaceMode/fluidFaceMode}
     * 的 {@code Map<Direction,Integer>} 扁平化），外加可空频道名
     * （空串 = 未携带频道接入信息）。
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
