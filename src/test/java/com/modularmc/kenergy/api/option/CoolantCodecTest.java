package com.modularmc.kenergy.api.option;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CoolantCodecTest {

    private static Coolant parse(String json) {
        return Coolant.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow();
    }

    @Test
    void parsesAllRequiredFields() {
        Coolant coolant = parse("{\"interval_seconds\":5,\"reduction_ticks\":80,\"uses\":64}");
        assertEquals(5, coolant.intervalSeconds());
        assertEquals(80, coolant.reductionTicks());
        assertEquals(64, coolant.uses());
    }

    @Test
    void missingOrNonPositiveFieldsAreRejected() {
        assertThrows(RuntimeException.class, () -> parse("{\"interval_seconds\":5,\"reduction_ticks\":80}"));
        assertThrows(IllegalArgumentException.class, () -> parse("{\"interval_seconds\":0,\"reduction_ticks\":80,\"uses\":64}"));
        assertThrows(IllegalArgumentException.class, () -> parse("{\"interval_seconds\":5,\"reduction_ticks\":-1,\"uses\":64}"));
        assertThrows(IllegalArgumentException.class, () -> parse("{\"interval_seconds\":5,\"reduction_ticks\":80,\"uses\":0}"));
    }

    @Test
    void roundTripsThroughCodec() {
        Coolant original = new Coolant(8, 40, 64);
        var encoded = Coolant.CODEC.encodeStart(JsonOps.INSTANCE, original).getOrThrow();
        Coolant decoded = Coolant.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();
        assertEquals(original, decoded);
    }
}
