package com.modularmc.kenergy.client;

import com.modularmc.kenergy.KER;
import com.modularmc.kenergy.network.ToggleEnergyUnitPayload;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = KER.MOD_ID, value = Dist.CLIENT)
public class KERKeyHandler {

    @SubscribeEvent
    public static void onKeyInput(InputEvent.Key event) {
        if (KERKeybinds.TOGGLE_CHARGE.get().consumeClick()) {
            PacketDistributor.sendToServer(new ToggleEnergyUnitPayload());
        }
        if (KERKeybinds.OPEN_UNIT.get().consumeClick()) {
            PacketDistributor.sendToServer(new com.modularmc.kenergy.network.OpenEnergyUnitPayload());
        }
    }
}
