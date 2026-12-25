package com.modularmc.ker.api.capability;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * 支持超 99 堆叠的 ItemStack codec。
 * <p>
 * Minecraft 原生 {@link ItemStack#OPTIONAL_CODEC} 的 count 字段用
 * {@code ExtraCodecs.intRange(1, 99)} 硬限制，无法持久化超 99 的堆叠。
 * 本 codec 用 {@code ExtraCodecs.POSITIVE_INT} 替换 count 上限，
 * 使机器内部单槽可存储 {@code 64 × B} 的批量堆叠（突破 codec 99 上限）。
 * <p>
 * 借鉴 Mekanism 的 {@code OVERSIZED_ITEM_CODEC} 方案。仅用于模组自身容器
 * （机器物品槽）的持久化；跨系统流转（玩家背包/标准容器/管道）仍走原生
 * codec，超 99 部分由外部拆分逻辑处理。
 * <p>
 * 字段结构对齐原生 {@link ItemStack#MAP_CODEC}：{@code id}（item holder）、
 * {@code count}（正整数）、{@code components}（DataComponentPatch）。
 */
public final class OversizedItemStackCodec {

    private OversizedItemStackCodec() {}

    /**
     * 超 99 堆叠的 ItemStack codec（count 用 POSITIVE_INT，无 99 上限）。
     * <p>
     * 结构与原生 {@link ItemStack#OPTIONAL_CODEC} 一致：
     * {@code optionalEmptyMap(recordCodec).xmap(...)}。
     * 空栈编码为空 map、空 map 解码为 {@link ItemStack#EMPTY}，
     * 确保含空槽的列表可正确往返，并兼容旧档（旧 OPTIONAL_CODEC 存 inventory
     * 时空槽编码为空 map，本 codec 同样能解码）。
     */
    public static final Codec<ItemStack> CODEC = ExtraCodecs.optionalEmptyMap(
            RecordCodecBuilder.<ItemStack>create(instance -> instance.group(
                    Item.CODEC_WITH_BOUND_COMPONENTS.fieldOf("id").forGetter(ItemStack::typeHolder),
                    ExtraCodecs.POSITIVE_INT.fieldOf("count").orElse(1).forGetter(ItemStack::getCount),
                    DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY).forGetter(ItemStack::getComponentsPatch)
            ).apply(instance, (item, count, components) -> new ItemStack(item, count, components)))
    ).xmap(
            opt -> opt.orElse(ItemStack.EMPTY),
            stack -> stack.isEmpty() ? java.util.Optional.empty() : java.util.Optional.of(stack)
    );

    public static final Codec<java.util.List<ItemStack>> LIST_CODEC = Codec.list(CODEC);
}
