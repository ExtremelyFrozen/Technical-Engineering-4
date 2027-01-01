package com.modularmc.ker.api.capability.compat;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * 过渡兼容层：ResourceHandler&lt;ItemResource&gt; → 旧版 IItemHandler 适配器。
 * 移植自 NeoForge 26.1.2.122 ItemResourceHandlerAdapter，按 26.4.1 ResourceHandler 接口适配逐槽插入逻辑。
 */
final class ItemResourceHandlerAdapter implements IItemHandler {
    private final ResourceHandler<ItemResource> handler;

    ItemResourceHandlerAdapter(ResourceHandler<ItemResource> handler) {
        this.handler = handler;
    }

    @Override
    public int getSlots() {
        return handler.size();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return ItemUtil.getStack(handler, slot);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemResource resource = ItemResource.of(stack);
        if (!handler.isValid(slot, resource)) {
            return stack;
        }
        ItemResource existing = handler.getResource(slot);
        int limit = Math.min(handler.getCapacityAsInt(slot, resource), stack.getMaxStackSize());
        if (!existing.isEmpty()) {
            if (!existing.equals(resource)) {
                return stack;
            }
            limit -= handler.getAmountAsInt(slot);
        }
        if (limit <= 0) {
            return stack;
        }
        int toInsert = Math.min(stack.getCount(), limit);
        try (var tx = Transaction.openRoot()) {
            int inserted = handler.insert(slot, resource, toInsert, tx);
            if (!simulate) {
                tx.commit();
            }
            if (inserted <= 0) {
                return stack;
            }
            return inserted >= stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - inserted);
        }
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (amount <= 0) {
            return ItemStack.EMPTY;
        }
        var resource = handler.getResource(slot);
        int available = handler.getAmountAsInt(slot);
        if (resource.isEmpty() || available <= 0) {
            return ItemStack.EMPTY;
        }
        // 按 extractItem 契约限制到单件物品最大堆叠数
        int maxStack = resource.toStack(1).getMaxStackSize();
        amount = Math.min(Math.min(amount, maxStack), available);
        if (amount <= 0) {
            return ItemStack.EMPTY;
        }
        try (var tx = Transaction.openRoot()) {
            int extracted = handler.extract(slot, resource, amount, tx);
            if (!simulate) {
                tx.commit();
            }
            return extracted <= 0 ? ItemStack.EMPTY : resource.toStack(extracted);
        }
    }

    @Override
    public int getSlotLimit(int slot) {
        return handler.getCapacityAsInt(slot, ItemResource.EMPTY);
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return handler.isValid(slot, ItemResource.of(stack));
    }
}
