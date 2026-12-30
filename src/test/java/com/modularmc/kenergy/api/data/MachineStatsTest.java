package com.modularmc.kenergy.api.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MachineStatsTest {

    private static MachineStats parse(String json) {
        return MachineStats.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow();
    }

    @Test
    void allFieldsParseAndFallbackHelpersWork() {
        MachineStats stats = parse("""
                {"energy_capacity":20000,"energy_per_tick":15,"generation_per_tick":80,
                "energy_receive":100,"energy_extract":200,"item_receive":8,"item_extract":16,
                "fluid_receive":100,"fluid_extract":200,"fluid_capacity":4000,"max_batch":6,"range_cap":16}
                """);
        assertEquals(20000, stats.energyCapacityOr(-1));
        assertEquals(100, stats.energyReceiveOr(-1));
        assertEquals(200, stats.energyExtractOr(-1));
        assertEquals(8, stats.itemReceiveOr(-1));
        assertEquals(16, stats.itemExtractOr(-1));
        assertEquals(100, stats.fluidReceiveOr(-1));
        assertEquals(200, stats.fluidExtractOr(-1));
        assertEquals(4000, stats.fluidCapacityOr(-1));
        assertEquals(6, stats.maxBatchOr(-1));
        assertEquals(16, stats.rangeCapOr(-1));
        assertFalse(stats.isEmpty());

        MachineStats empty = parse("{}");
        assertTrue(empty.isEmpty());
        assertEquals(19, empty.maxBatchOr(19));
        assertEquals(64, empty.rangeCapOr(64));
    }

    @Test
    void outOfRangeAndNonPositiveValuesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> parse("{\"energy_capacity\":0}"));
        assertThrows(IllegalArgumentException.class, () -> parse("{\"energy_per_tick\":-1}"));
        assertThrows(IllegalArgumentException.class, () -> parse("{\"max_batch\":0}"));
        assertThrows(IllegalArgumentException.class, () -> parse("{\"max_batch\":20}"));
        assertThrows(IllegalArgumentException.class, () -> parse("{\"range_cap\":0}"));
        assertThrows(IllegalArgumentException.class, () -> parse("{\"range_cap\":65}"));
    }

    @Test
    void generatedMachineStatsCoversAllBuiltInMachinesAndParsesStrictly() throws IOException {
        Path file = Path.of("src/generated/resources/data/kenergyengineering/data_maps/block/machine_stats.json");
        assertTrue(Files.isRegularFile(file));
        JsonElement root = JsonParser.parseString(Files.readString(file));
        var valuesObj = root.getAsJsonObject().getAsJsonObject("values");
        assertNotNull(valuesObj);
        assertEquals(21, valuesObj.size());
        for (Map.Entry<String, JsonElement> entry : valuesObj.entrySet()) {
            assertTrue(entry.getKey().startsWith("kenergyengineering:"), entry.getKey());
            MachineStats stats = MachineStats.CODEC.parse(JsonOps.INSTANCE, entry.getValue()).getOrThrow();
            assertFalse(stats.isEmpty(), entry.getKey());
        }
    }
}
