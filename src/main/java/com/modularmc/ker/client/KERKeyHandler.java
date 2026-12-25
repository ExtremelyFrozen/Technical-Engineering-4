package com.modularmc.ker.client;

import com.modularmc.ker.KER;
import com.modularmc.ker.network.OpenEnergyUnitPayload;
import com.modularmc.ker.network.ToggleEnergyUnitPayload;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;

@EventBusSubscriber(modid = KER.MOD_ID, value = Dist.CLIENT)
public class KERKeyHandler {

    @SubscribeEvent
    public static void onKeyInput(InputEvent.Key event) {
        if (KERKeybinds.TOGGLE_CHARGE.get().consumeClick()) {
            var connection = Minecraft.getInstance().getConnection();
            if (connection != null) {
                connection.send(new ToggleEnergyUnitPayload().toVanillaServerbound());
            }
        }
        if (KERKeybinds.OPEN_UNIT.get().consumeClick()) {
            var connection = Minecraft.getInstance().getConnection();
            if (connection != null) {
                connection.send(new OpenEnergyUnitPayload().toVanillaServerbound());
            }
        }
    }
}