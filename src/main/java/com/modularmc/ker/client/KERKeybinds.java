package com.modularmc.ker.client;

import com.modularmc.ker.KER;

import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.util.Lazy;

import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = KER.MOD_ID, value = Dist.CLIENT)
public class KERKeybinds {

    public static final String KEY_CATEGORY = "key.categories." + KER.MOD_ID;
    public static final String KEY_TOGGLE_CHARGE = "key." + KER.MOD_ID + ".toggle_charge";
    public static final String KEY_OPEN_UNIT = "key." + KER.MOD_ID + ".open_unit";

    public static final KeyMapping.Category CATEGORY = new KeyMapping.Category(net.minecraft.resources.Identifier.parse(KEY_CATEGORY));

    public static final Lazy<KeyMapping> TOGGLE_CHARGE = Lazy.of(() -> new KeyMapping(
            KEY_TOGGLE_CHARGE,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V,
            CATEGORY));

    /** 打开手持便携式能量单元的配置界面；默认 P，避开 G（GuideME / Curios 已占）。 */
    public static final Lazy<KeyMapping> OPEN_UNIT = Lazy.of(() -> new KeyMapping(
            KEY_OPEN_UNIT,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_P,
            CATEGORY));

    @SubscribeEvent
    public static void registerBindings(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE_CHARGE.get());
        event.register(OPEN_UNIT.get());
    }
}
