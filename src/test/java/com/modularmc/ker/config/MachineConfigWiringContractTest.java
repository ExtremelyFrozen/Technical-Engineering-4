package com.modularmc.ker.config;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 配置项接线契约：machine.* 不能再次退化成只定义不消费的配置。
 */
class MachineConfigWiringContractTest {

    private static String read(String relative) throws Exception {
        return Files.readString(Path.of("src/main/java/com/modularmc/ker/" + relative));
    }

    @Test
    void machineEnableToggles_areMappedForAllConfiguredTypes() throws Exception {
        String holder = read("config/ConfigHolder.java");
        assertTrue(holder.contains("enableMachine(com.modularmc.ker.api.machine.MachineDefinition def)"),
                "ConfigHolder must map machine definitions to disabledMachines");
        assertTrue(holder.contains("disabledMachines()"), "ConfigHolder must consume machine.disabledMachines");
        String config = read("config/KERConfig.java");
        for (String oldKey : new String[]{
                "enableSmelter", "enablePulverizer", "enableCompressor", "enableRefiner",
                "enableInductionFurnace", "enablePsionicant", "enableBeacon", "enableMobRipper",
                "enableQuarry", "enableEnchantmentFlusher", "enableCondenser", "enableFarmManager"}) {
            assertFalse(config.contains("public final ModConfigSpec.BooleanValue " + oldKey),
                    "legacy individual machine toggle must be removed: " + oldKey);
        }
        assertTrue(config.contains("disabledMachines"), "Config must define disabledMachines list");
    }

    @Test
    void machineConsumption_capacityAndGenerationConsumeConfigValues() throws Exception {
        String machine = read("api/blockentity/CmMachineBlockEntity.java");
        assertTrue(machine.contains("MachineAvailability.isEnabled(getBlockState())"),
                "serverTick must check unified machine availability (config + data pack)");
        String availability = read("api/data/MachineAvailability.java");
        assertTrue(availability.contains("ConfigHolder.enableMachine(def)"),
                "MachineAvailability must consume machine.disabledMachines via machine definitions");
        assertTrue(availability.contains("KERDataMaps.tuning(state).enabled()"),
                "MachineAvailability must consume data pack enabled flag");
        assertTrue(machine.contains("ConfigHolder.energyMultiplier()"),
                "effectiveEnergyMultiplier must consume machine.energyMultiplier");
        assertTrue(machine.contains("ConfigHolder.generationMultiplier()"),
                "effectiveGenerationMultiplier must consume machine.generationMultiplier");
        assertTrue(machine.contains("ConfigHolder.baseEnergyCapacityMultiplier()"),
                "capacity recalculation must consume machine.baseEnergyCapacityMultiplier");
        String engine = read("api/blockentity/EngineBlockEntity.java");
        assertTrue(engine.contains("effectiveGenerationMultiplier()"),
                "engine output and fuel budget must consume generation multiplier");
    }

    @Test
    void machineTuningDataMap_isRegisteredAndConsumedByMachine() throws Exception {
        String dataMaps = read("api/data/KERDataMaps.java");
        assertTrue(dataMaps.contains("DataMapType")
                && dataMaps.contains(".<MachineTuning, Block>builder(KER.id(\"machine_tuning\")"));
        assertTrue(dataMaps.contains("BuiltInRegistries.BLOCK.wrapAsHolder(state.getBlock()).getData(MACHINE_TUNING)"));
        assertTrue(dataMaps.contains(".synced(MachineTuning.CODEC, false)"),
                "machine_tuning data map must sync to client for creative/XEI visibility");
        String tuning = read("api/data/MachineTuning.java");
        assertTrue(tuning.contains("optionalFieldOf(\"enabled\", true)"),
                "MachineTuning must expose data pack enabled flag defaulting to true");
        String ker = read("KER.java");
        assertTrue(ker.contains("modBus.addListener(KERDataMaps::register)"));
        assertTrue(ker.contains("ConfigMigration.migrateLegacyBaseEnergyCapacityKey("),
                "KER must migrate legacy baseEnergyCapacity before config specs load");
        String machine = read("api/blockentity/CmMachineBlockEntity.java");
        assertTrue(machine.contains("KERDataMaps.tuning(getBlockState())"));
        assertTrue(machine.contains("machineTuning().capacityMultiplier()"));
        assertTrue(machine.contains("machineTuning().energyMultiplier()"));
        assertTrue(machine.contains("machineTuning().generationMultiplier()"));
        assertTrue(machine.contains("if (isGenerationMachine())"));
        assertTrue(Files.exists(Path.of("docs/examples/datapacks/machine_tuning_demo/data/kenergyengineering/data_maps/block/machine_tuning.json")));
        assertTrue(Files.exists(Path.of("src/generated/resources/data/kenergyengineering/data_maps/block/machine_tuning.json")),
                "jar must ship a default machine_tuning data map sample");
    }
}