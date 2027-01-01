package com.modularmc.ker.api.capability.compat;

import java.util.Objects;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

/**
 * 过渡兼容层：移植自 NeoForge 26.1.2.122 {@code net.neoforged.neoforge.items.IItemHandler}
 * （LGPL-2.1-only, Forge Development LLC and contributors）。
 */
public interface IItemHandler {
    static IItemHandler of(ResourceHandler<ItemResource> handler) {
        Objects.requireNonNull(handler, "handler");
        return new ItemResourceHandlerAdapter(handler);
    }

    int getSlots();

    ItemStack getStackInSlot(int slot);

    ItemStack insertItem(int slot, ItemStack stack, boolean simulate);

    ItemStack extractItem(int slot, int amount, boolean simulate);

    int getSlotLimit(int slot);

    boolean isItemValid(int slot, ItemStack stack);
}
