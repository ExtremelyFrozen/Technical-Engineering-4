package com.modularmc.kenergy.api.data;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompatSourceCodecTest {

    private static CompatSource parse(String json) {
        return CompatSource.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow();
    }

    @Test
    void optionalFieldsUseDefaults() {
        CompatSource source = parse("{\"id\":\"example\"}");
        assertEquals("example", source.id());
        assertEquals(1000, source.priority());
        assertTrue(source.enabled());
    }

    @Test
    void parsesExplicitValues() {
        CompatSource source = parse("{\"id\":\"example\",\"priority\":20,\"enabled\":false}");
        assertEquals(20, source.priority());
        assertFalse(source.enabled());
    }

    @Test
    void invalidIdOrPriorityRejected() {
        assertThrows(RuntimeException.class, () -> parse("{\"id\":\"\"}"));
        assertThrows(RuntimeException.class, () -> parse("{\"id\":\"example\",\"priority\":-1}"));
        assertThrows(IllegalArgumentException.class, () -> new CompatSource(" ", 0, true));
        assertThrows(IllegalArgumentException.class, () -> new CompatSource("example", -1, true));
    }
}
