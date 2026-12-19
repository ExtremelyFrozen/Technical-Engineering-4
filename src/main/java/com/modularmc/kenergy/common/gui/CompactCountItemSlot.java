package com.modularmc.kenergy.common.gui;

import com.modularmc.kenergy.utils.CompactNumber;

import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import com.lowdragmc.lowdraglib2.gui.ui.elements.ItemSlot;
import com.lowdragmc.lowdraglib2.gui.ui.rendering.GUIContext;
import com.lowdragmc.lowdraglib2.gui.util.DrawerHelper;

/**
 * 槽位物品数量改用字母计数法：数量超过 999 时不再画原生长串数字，改画 {@code 1K / 12M}。
 *
 * <p>
 * 实现方式是先按 count=1 画图标（原生装饰不再画数量，耐久条等仍按真实栈绘制），
 * 再用 {@link DrawerHelper#drawStringFixedCorner} 在右下角补一个缩小的数量文字。
 * 999 以内仍交回原实现，保证与既有界面的排版完全一致。
 */
public class CompactCountItemSlot extends ItemSlot {

    private static final int PLAIN_LIMIT = 999;
    private static final float COUNT_SCALE = 0.75f;

    public CompactCountItemSlot(Slot slot) {
        super(slot);
    }

    @Override
    protected void drawItemStack(GUIContext context, ItemStack stack) {
        int count = stack.getCount();
        if (count <= PLAIN_LIMIT) {
            super.drawItemStack(context, stack);
            return;
        }
        super.drawItemStack(context, stack.copyWithCount(1));
        DrawerHelper.drawStringFixedCorner(context.graphics, CompactNumber.format(count), 16, 16, 0xFFFFFF, true, COUNT_SCALE);
    }
}
