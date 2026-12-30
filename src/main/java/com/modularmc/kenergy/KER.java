package com.modularmc.kenergy;

import com.modularmc.kenergy.api.data.KERDataMaps;
import com.modularmc.kenergy.common.CommonProxy;
import com.modularmc.kenergy.config.ConfigMigration;
import com.modularmc.kenergy.config.ConfigValidator;
import com.modularmc.kenergy.config.KERConfig;
import com.modularmc.kenergy.network.ToggleEnergyUnitPayload;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.javafmlmod.FMLModContainer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.ApiStatus;

@Mod(KER.MOD_ID)
public class KER {

    public static final String MOD_ID = "kenergyengineering";
    public static final String MOD_NAME = "科能工程:再技术化";
    public static final Logger LOGGER = LogManager.getLogger(MOD_NAME);

    /**
     * 按键分类与按键名的翻译键，原样交给 {@code KeyMapping} 与语言文件，不加 {@code MOD_ID} 前缀。
     * <p>
     * 放在这里而不是 {@code client.KERKeybinds}：datagen 的 {@code KERLangHandler} 要拿它们做校验，
     * 而 {@code KERLangHandler} 在服务端也会被方法引用加载，不能从那里引用带 {@code KeyMapping} 的客户端类。
     */
    public static final String KEY_CATEGORY = "key.categories." + MOD_ID;
    public static final String KEY_TOGGLE_CHARGE = "key." + MOD_ID + ".toggle_charge";
    /** 打开便携式设备配置界面（便携式能量单元）。 */
    public static final String KEY_OPEN_UNIT = "key." + MOD_ID + ".open_unit";

    @ApiStatus.Internal
    public static IEventBus kerModBus;

    public KER(IEventBus modBus, FMLModContainer container) {
        KER.kerModBus = modBus;

        // NeoForge ModConfigSpec：COMMON 与 CLIENT 分别注册到对应配置文件。
        java.nio.file.Path configFile = net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get().resolve("te4-config.toml");
        ConfigMigration.migrateLegacyBaseEnergyCapacityKey(configFile);
        ConfigMigration.migrateLegacyMachineEnableKeys(configFile);
        container.registerConfig(ModConfig.Type.COMMON, KERConfig.COMMON_SPEC, "te4-config.toml");
        container.registerConfig(ModConfig.Type.CLIENT, KERConfig.CLIENT_SPEC, "te4-client.toml");

        modBus.addListener(KER::onCommonSetup);
        modBus.addListener(KERDataMaps::register);
        modBus.addListener(com.modularmc.kenergy.api.upgrade.UpgradeDefinitions::registerDataPackRegistry);
        modBus.addListener(com.modularmc.kenergy.api.data.CompatSources::registerDataPackRegistry);
        modBus.addListener(com.modularmc.kenergy.api.transmission.TransmissionTiers::registerDataPackRegistry);
        modBus.addListener(com.modularmc.kenergy.api.option.ChannelTiers::registerDataPackRegistry);
        modBus.addListener(com.modularmc.kenergy.api.option.CoolantTiers::registerDataPackRegistry);
        com.modularmc.kenergy.common.data.M3StrictDataGate.init();

        CommonProxy.init(modBus);

        modBus.addListener(KER::registerPayloads);
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        ConfigValidator.validate();
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(KER.MOD_ID);
        ToggleEnergyUnitPayload.register(registrar);
        com.modularmc.kenergy.network.OpenEnergyUnitPayload.register(registrar);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
