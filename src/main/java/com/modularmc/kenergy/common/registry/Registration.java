package com.modularmc.kenergy.common.registry;

import com.modularmc.kenergy.KER;
import com.modularmc.kenergy.api.registry.registrate.KERRegistrate;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;

public class Registration {

    public static final KERRegistrate REGISTRATE = KERRegistrate.create(KER.MOD_ID, false);

    static {
        Registration.REGISTRATE.defaultCreativeTab((ResourceKey<CreativeModeTab>) null);
    }

    private Registration() {}
}
