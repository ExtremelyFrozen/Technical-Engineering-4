package com.modularmc.kenergy.common.item;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;

/**
 * 机器/引擎/能量单元方块物品。
 * <p>
 * 功能说明统一显示在机器界面的信息按钮（见 {@code KERMachineBlockUIFactory.ideaTooltips}），
 * 物品 tooltip 只保留物品名与其他组件提示，不再重复机器功能描述。
 */
public class KERBaseBlockItem extends BlockItem {

    public KERBaseBlockItem(Block b, Properties prp) {
        super(b, prp);
    }
}
