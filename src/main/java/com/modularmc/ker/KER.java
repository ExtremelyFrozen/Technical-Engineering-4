package com.modularmc.ker;

import com.modularmc.ker.api.data.KERDataMaps;
import com.modularmc.ker.common.CommonProxy;
import com.modularmc.ker.config.ConfigMigration;
import com.modularmc.ker.config.ConfigValidator;
import com.modularmc.ker.config.KERConfig;
import com.modularmc.ker.network.OpenEnergyUnitPayload;
import com.modularmc.ker.network.ToggleEnergyUnitPayload;

import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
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
    public static final String MOD_NAME = "Kenergy Engineering: Retechnicalized";
    public static final Logger LOGGER = LogManager.getLogger(MOD_NAME);

    @ApiStatus.Internal
    public static IEventBus kerModBus;

    public KER(IEventBus modBus, FMLModContainer container) {
        KER.kerModBus = modBus;

        // Register COMMON and CLIENT config specs with TOML persistence.
        // COMMON: te4-config.toml (machine, energyUnit, farm blocks)
        // CLIENT: te4-client.toml (client block)
        // 旧键 baseEnergyCapacity 在配置规格读取前一次性换算并备份，避免旧值被当作倍率直接应用。
        ConfigMigration.migrateLegacyBaseEnergyCapacityKey(
                net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get().resolve("te4-config.toml"));
        ConfigMigration.migrateLegacyMachineEnableKeys(
                net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get().resolve("te4-config.toml"));
        container.registerConfig(ModConfig.Type.COMMON, KERConfig.COMMON_SPEC, "te4-config.toml");
        container.registerConfig(ModConfig.Type.CLIENT, KERConfig.CLIENT_SPEC, "te4-client.toml");

        // Validate loaded config values at common setup
        modBus.addListener(KER::onCommonSetup);
        modBus.addListener(KER::onClientSetup);
        modBus.addListener(KERDataMaps::register);
        modBus.addListener(com.modularmc.ker.api.upgrade.UpgradeDefinitions::registerDataPackRegistry);
        modBus.addListener(com.modularmc.ker.api.data.CompatSources::registerDataPackRegistry);
        modBus.addListener(com.modularmc.ker.api.transmission.TransmissionTiers::registerDataPackRegistry);
        modBus.addListener(com.modularmc.ker.api.option.ChannelTiers::registerDataPackRegistry);
        modBus.addListener(com.modularmc.ker.api.option.CoolantTiers::registerDataPackRegistry);
        com.modularmc.ker.common.data.M3StrictDataGate.init();

        CommonProxy.init(modBus);

        modBus.addListener(KER::registerPayloads);

        // GameTest 服务端（gradle adapterTestServer，TEST=true）启用测试框架收集注解测试
        if ("true".equals(System.getenv("TEST"))) {
            com.modularmc.ker.dev.KERDevTestBootstrap.init(modBus, container);
        }
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        ConfigValidator.validate();
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        // CLIENT config is auto-loaded by NeoForge; no additional setup needed.
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(KER.MOD_ID);
        ToggleEnergyUnitPayload.register(registrar);
        OpenEnergyUnitPayload.register(registrar);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    public static class Mods {

        private static boolean isModLoaded(String modId) {
            return ModList.get().isLoaded(modId);
        }

        public static boolean isAnyRecipeViewerLoaded() {
            return isEMILoaded() || isModLoaded("jei");
        }

        public static boolean isJEILoaded() {
            return !isEMILoaded() && isModLoaded("jei");
        }

        public static boolean isEMILoaded() {
            return isModLoaded("emi");
        }
    }
}
