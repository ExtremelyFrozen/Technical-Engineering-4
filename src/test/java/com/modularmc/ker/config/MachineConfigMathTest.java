package com.modularmc.ker.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MachineConfigMathTest {

    @Test
    void defaultBaseCapacity_preservesExistingMachineValues() {
        assertEquals(20000, MachineConfigMath.scaleCapacityFromBase(20000, 10000));
        assertEquals(1000000, MachineConfigMath.scaleCapacityFromBase(1000000, 10000));
        assertEquals(100, MachineConfigMath.scaleRateFromBase(100, 10000));
    }

    @Test
    void baseCapacity_scalesCapacityAndDerivedRatesTogether() {
        assertEquals(40000, MachineConfigMath.scaleCapacityFromBase(20000, 20000));
        assertEquals(200, MachineConfigMath.scaleRateFromBase(100, 20000));
        assertEquals(10000, MachineConfigMath.scaleCapacityFromBase(20000, 5000));
        assertEquals(50, MachineConfigMath.scaleRateFromBase(100, 5000));
        assertEquals(Integer.MAX_VALUE, MachineConfigMath.scaleCapacityFromBase(Integer.MAX_VALUE, 1_000_000));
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
    void consumptionMultiplier_invalidValueFallsBackToOne() {
        assertEquals(15, MachineConfigMath.scaleConsumption(15, Double.NaN));
        assertEquals(15, MachineConfigMath.scaleConsumption(15, 0.0));
        assertEquals(15, MachineConfigMath.scaleConsumption(15, -2.0));
        assertEquals(15, MachineConfigMath.scaleConsumption(15, Double.POSITIVE_INFINITY));
    }
}