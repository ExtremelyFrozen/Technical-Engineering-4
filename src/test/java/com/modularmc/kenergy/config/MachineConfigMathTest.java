package com.modularmc.kenergy.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MachineConfigMathTest {

    @Test
    void defaultCapacityMultiplier_preservesExistingMachineValues() {
        assertEquals(20000, MachineConfigMath.scaleCapacity(20000, 1.0));
        assertEquals(1000000, MachineConfigMath.scaleCapacity(1000000, 1.0));
        assertEquals(100, MachineConfigMath.scaleRate(100, 1.0));
    }

    @Test
    void capacityMultiplier_scalesCapacityAndDerivedRatesTogether() {
        assertEquals(40000, MachineConfigMath.scaleCapacity(20000, 2.0));
        assertEquals(200, MachineConfigMath.scaleRate(100, 2.0));
        assertEquals(10000, MachineConfigMath.scaleCapacity(20000, 0.5));
        assertEquals(50, MachineConfigMath.scaleRate(100, 0.5));
        assertEquals(Integer.MAX_VALUE, MachineConfigMath.scaleCapacity(Integer.MAX_VALUE, 100.0));
    }

    @Test
    void consumptionMultiplier_scalesFePerTickWithFloorOne() {
        assertEquals(15, MachineConfigMath.scaleConsumption(15, 1.0));
        assertEquals(23, MachineConfigMath.scaleConsumption(15, 1.5));
        assertEquals(30, MachineConfigMath.scaleConsumption(15, 2.0));
        assertEquals(1, MachineConfigMath.scaleConsumption(1, 0.01));
        assertEquals(Integer.MAX_VALUE, MachineConfigMath.scaleConsumption(Integer.MAX_VALUE, 100.0));
    }

    @Test
    void generationMultiplier_scalesOutputAndBudgetWithFloorOne() {
        assertEquals(30, MachineConfigMath.scaleGeneration(30, 1.0));
        assertEquals(45, MachineConfigMath.scaleGeneration(30, 1.5));
        assertEquals(1, MachineConfigMath.scaleGeneration(1, 0.01));
        assertEquals(Integer.MAX_VALUE, MachineConfigMath.scaleGeneration(Integer.MAX_VALUE, 100.0));
    }

    @Test
    void invalidMultiplierFallsBackToOne() {
        assertEquals(15, MachineConfigMath.scaleConsumption(15, Double.NaN));
        assertEquals(15, MachineConfigMath.scaleConsumption(15, 0.0));
        assertEquals(15, MachineConfigMath.scaleConsumption(15, -2.0));
        assertEquals(15, MachineConfigMath.scaleConsumption(15, Double.POSITIVE_INFINITY));
        assertEquals(15, MachineConfigMath.scaleGeneration(15, Double.NaN));
        assertEquals(20000, MachineConfigMath.scaleCapacity(20000, 0.0));
    }

    @Test
    void effectiveMultiplier_combinesGlobalAndDataPackValues() {
        assertEquals(1.8, MachineConfigMath.effectiveMultiplier(1.5, 1.2), 1e-9);
        assertEquals(1.5, MachineConfigMath.effectiveMultiplier(1.5, 1.0), 1e-9);
        assertEquals(1.2, MachineConfigMath.effectiveMultiplier(1.0, 1.2), 1e-9);
        assertEquals(1.2, MachineConfigMath.effectiveMultiplier(Double.NaN, 1.2), 1e-9);
        assertEquals(1.0, MachineConfigMath.effectiveMultiplier(-1.0, 0.0), 1e-9);
    }
}
