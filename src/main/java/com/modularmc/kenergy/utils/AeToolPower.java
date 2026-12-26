package com.modularmc.kenergy.utils;

import net.minecraft.world.item.ItemStack;

import appeng.api.implementations.items.IAEItemPowerStorage;

/** AE2 工具能量接口的隔离引用类；仅当 AE2 在场时由 {@link MachineToolEnergy} 加载。 */
final class AeToolPower {

    private AeToolPower() {}

    static boolean isAePowered(ItemStack stack) {
        return stack.getItem() instanceof IAEItemPowerStorage;
    }

    private static IAEItemPowerStorage storage(ItemStack stack) {
        return (IAEItemPowerStorage) stack.getItem();
    }

    static double maxAe(ItemStack stack) {
        return storage(stack).getAEMaxPower(stack);
    }

    static double currentAe(ItemStack stack) {
        return storage(stack).getAECurrentPower(stack);
    }

    static boolean canReceiveAe(ItemStack stack) {
        return storage(stack).getPowerFlow(stack).isAllowInsertion();
    }

    static double chargeRateAe(ItemStack stack) {
        return Math.max(1.0D, storage(stack).getChargeRate(stack));
    }

    static double injectAe(ItemStack stack, double amount, boolean simulate) {
        if (amount <= 0.0D) {
            return 0.0D;
        }
        return storage(stack).injectAEPower(stack, amount,
                simulate ? appeng.api.config.Actionable.SIMULATE : appeng.api.config.Actionable.MODULATE);
    }
}
