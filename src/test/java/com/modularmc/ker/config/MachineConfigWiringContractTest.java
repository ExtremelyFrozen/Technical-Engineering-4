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
    void machineBase_consumesConfigValues() throws Exception {
        String machine = read("api/blockentity/CmMachineBlockEntity.java");
        assertTrue(machine.contains("ConfigHolder.enableMachine(machineType())"),
                "serverTick must check machine.enable* toggles");
        assertTrue(machine.contains("ConfigHolder.energyMultiplier()"),
                "getActualEfficiency must consume machine.energyMultiplier");
        assertTrue(machine.contains("ConfigHolder.baseEnergyCapacity()"),
                "capacity recalculation must consume machine.baseEnergyCapacity");
    }
}