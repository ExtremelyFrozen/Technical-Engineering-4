package com.modularmc.kenergy.common.item;

import com.modularmc.kenergy.common.block.machine.CableTier;
import com.modularmc.kenergy.utils.CompactNumber;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

/**
 * 线缆方块物品：在默认提示之后追加两行规格（传输速率、能量缓冲）。
 * <p>
 * 只对登记过 {@link CableTier} 的方块生效，管道复用同一个方块基类但不登记，因此不会显示能量行。
 */
public class CableBlockItem extends BlockItem {

    public CableBlockItem(Block block, Item.Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        CableTier.Tier tier = CableTier.of(getBlock());
        if (tier == null) {
            return;
        }
        lines.add(Component.translatable("kenergyengineering.cable.tooltip.rate", amount(tier.throughput())).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("kenergyengineering.cable.tooltip.buffer", amount(tier.capacity())).withStyle(ChatFormatting.GRAY));
    }

    /**
     * {@code Integer.MAX_VALUE} 是「无限」档（星辉线缆），显示成数字没有意义。
     * 其余统一走 {@link CompactNumber} 的 K / M / G 缩写，与界面里的能量数值同一口径。
     */
    private static Component amount(long value) {
        if (value == Integer.MAX_VALUE) {
            return Component.translatable("kenergyengineering.cable.tooltip.infinite");
        }
        return Component.literal(CompactNumber.format(value));
    }
}
