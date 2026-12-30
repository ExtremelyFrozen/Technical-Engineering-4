package com.modularmc.ker.config;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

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
        assertTrue(holder.contains("enableMachine(int machineType)"));
        for (String method : new String[]{
                "enableSmelter", "enablePulverizer", "enableCompressor", "enableRefiner",
                "enableInductionFurnace", "enablePsionicant", "enableBeacon", "enableMobRipper",
                "enableQuarry", "enableEnchantmentFlusher", "enableCondenser", "enableFarmManager"}) {
            assertTrue(holder.contains("machine." + method + "()"), "missing ConfigHolder mapping: " + method);
        }
    }

    @Test
    void machineConsumption_capacityAndGenerationConsumeConfigValues() throws Exception {
        String machine = read("api/blockentity/CmMachineBlockEntity.java");
        assertTrue(machine.contains("ConfigHolder.enableMachine(machineType())"),
                "serverTick must check machine.enable* toggles");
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
        String ker = read("KER.java");
        assertTrue(ker.contains("modBus.addListener(KERDataMaps::register)"));
        String machine = read("api/blockentity/CmMachineBlockEntity.java");
        assertTrue(machine.contains("KERDataMaps.tuning(getBlockState())"));
        assertTrue(machine.contains("machineTuning().capacityMultiplier()"));
        assertTrue(machine.contains("machineTuning().energyMultiplier()"));
        assertTrue(machine.contains("machineTuning().generationMultiplier()"));
        assertTrue(machine.contains("if (isGenerationMachine())"));
        assertTrue(Files.exists(Path.of("docs/examples/datapacks/machine_tuning_demo/data/kenergyengineering/data_maps/block/machine_tuning.json")));
    }
}