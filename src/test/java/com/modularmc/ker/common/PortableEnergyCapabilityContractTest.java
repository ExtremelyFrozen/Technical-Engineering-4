package com.modularmc.ker.common;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * P11 contract: portable energy unit item capability must report and enforce
 * the upgrade-scaled capacity ({@code EnergyUnitData.of(stack).capacity()}),
 * not the base config capacity.
 */
class PortableEnergyCapabilityContractTest {

    private static final String COMMON_PROXY = "src/main/java/com/modularmc/ker/common/CommonProxy.java";

    @Test
    void itemEnergyCapabilityUsesDynamicUpgradeScaledCapacity() throws Exception {
        String source = Files.readString(Path.of(COMMON_PROXY));
        assertTrue(source.contains("private int capacity()"),
                "portable energy capability must compute capacity dynamically");
        assertTrue(source.contains("com.modularmc.ker.component.EnergyUnitData.of(stack).capacity()"),
                "dynamic capacity must come from the stack's upgrade-aware EnergyUnitData");
        assertFalse(source.contains("EnergyUnitItem.maxEnergy()"),
                "item capability must not use the base config capacity");
    }
}