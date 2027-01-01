package com.modularmc.kenergy.api.data;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MachineTuningTest {

    private static MachineTuning parse(String json) {
        return MachineTuning.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow();
    }

    @Test
    void omittedFieldsDefaultToEnabledIdentity() {
        MachineTuning tuning = parse("{}");
        assertTrue(tuning.enabled());
        assertEquals(1.0, tuning.capacityMultiplier());
        assertEquals(1.0, tuning.energyMultiplier());
        assertEquals(1.0, tuning.generationMultiplier());
    }

    @Test
    void parsesPartialOverrides() {
        MachineTuning tuning = parse("{\"enabled\":false,\"energy_multiplier\":0.5,\"generation_multiplier\":2.0}");
        assertFalse(tuning.enabled());
        assertEquals(1.0, tuning.capacityMultiplier());
        assertEquals(0.5, tuning.energyMultiplier());
        assertEquals(2.0, tuning.generationMultiplier());
    }

    @Test
    void invalidValuesAreRejectedAtLoadTime() {
        assertThrows(IllegalArgumentException.class, () -> parse("{\"energy_multiplier\":0}"));
        assertThrows(IllegalArgumentException.class, () -> parse("{\"capacity_multiplier\":-1.0}"));
        assertThrows(IllegalArgumentException.class, () -> new MachineTuning(true, 1.0, Double.NaN, 1.0));
    }
}
