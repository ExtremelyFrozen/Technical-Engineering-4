package com.modularmc.ker.api.capability.compat;

import net.minecraft.world.item.ItemStack;

/**
 * 过渡兼容层：移植自 NeoForge 26.1.2.122 {@code net.neoforged.neoforge.items.IItemHandlerModifiable}
 * （LGPL-2.1-only, Forge Development LLC and contributors）。
 */
public interface IItemHandlerModifiable extends IItemHandler {
    void setStackInSlot(int slot, ItemStack stack);
}
