package com.modularmc.ker.m4;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.modularmc.ker.api.data.MachineStats;
import com.modularmc.ker.api.option.ChannelTierDefinition;
import com.modularmc.ker.api.option.Coolant;
import com.modularmc.ker.api.transmission.TransmissionTierDefinition;
import com.mojang.serialization.JsonOps;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** M4 数据包链路行为测试：直接解码 examples/player-config-datapack 的实际文件。 */
class M4DataPackChainBehaviorTest {

    private static final Path PACK = Path.of("examples/player-config-datapack");

    private static JsonObject readJson(Path path) throws IOException {
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    }

    private static JsonElement dataMapValue(String category, String mapName, String targetId) throws IOException {
        Path file = PACK.resolve("data/kenergyengineering/data_maps/" + category + "/" + mapName + ".json");
        JsonObject root = readJson(file);
        assertTrue(root.has("values"), file + " must contain values");
        JsonElement value = root.getAsJsonObject("values").get(targetId);
        assertNotNull(value, file + " must contain entry " + targetId);
        return value;
    }

    @Test
    void exampleMachineStatsDecodeToDocumentedOverride() throws IOException {
        JsonElement value = dataMapValue("block", "machine_stats", "kenergyengineering:machine_pulverizer");
        MachineStats stats = MachineStats.CODEC.parse(JsonOps.INSTANCE, value).getOrThrow();
        assertEquals(25000, stats.energyCapacityOr(-1));
        assertEquals(12, stats.energyPerTick().orElse(-1));
        assertEquals(8, stats.maxBatchOr(-1));
        assertEquals(2, stats.rangeCapOr(-1));
    }

    @Test
    void exampleTierDefinitionsAndBindingsDecode() throws IOException {
        Path glass = PACK.resolve(
                "data/kenergyengineering/kenergyengineering/transmission_tier/glass.json");
        TransmissionTierDefinition glassDef = TransmissionTierDefinition.CODEC
                .parse(JsonOps.INSTANCE, JsonParser.parseString(Files.readString(glass))).getOrThrow();
        assertEquals(1200L, glassDef.capacity());
        assertEquals(250L, glassDef.throughput());

        Path cable = PACK.resolve(
                "data/ker_addon_example/kenergyengineering/transmission_tier/example_cable.json");
        TransmissionTierDefinition cableDef = TransmissionTierDefinition.CODEC
                .parse(JsonOps.INSTANCE, JsonParser.parseString(Files.readString(cable))).getOrThrow();
        assertEquals(5000L, cableDef.capacity());
        assertEquals(500L, cableDef.throughput());

        Path channel = PACK.resolve(
                "data/ker_addon_example/kenergyengineering/channel_tier/example_channel.json");
        ChannelTierDefinition channelDef = ChannelTierDefinition.CODEC
                .parse(JsonOps.INSTANCE, JsonParser.parseString(Files.readString(channel))).getOrThrow();
        assertEquals(new ChannelTierDefinition(32, 1000, 5000), channelDef);

        Path coolant = PACK.resolve(
                "data/ker_addon_example/kenergyengineering/coolant_tier/example_coolant.json");
        Coolant coolantDef = Coolant.CODEC
                .parse(JsonOps.INSTANCE, JsonParser.parseString(Files.readString(coolant))).getOrThrow();
        assertEquals(new Coolant(7, 30, 32), coolantDef);

        assertEquals("ker_addon_example:example_cable",
                dataMapValue("block", "transmission_tier", "minecraft:glass").getAsString());
        assertEquals("ker_addon_example:example_channel",
                dataMapValue("block", "channel_tier", "minecraft:chest").getAsString());
        assertEquals("ker_addon_example:example_coolant",
                dataMapValue("item", "coolant_tier", "minecraft:ice").getAsString());
    }

    @Test
    void examplePackMetadataAndCoolantTagArePresent() throws IOException {
        JsonObject meta = readJson(PACK.resolve("pack.mcmeta"));
        assertEquals(81, meta.getAsJsonObject("pack").get("pack_format").getAsInt());
        assertTrue(meta.getAsJsonObject("pack").has("supported_formats"),
                "format-81 packs need supported_formats to avoid a pack metadata warning");
        JsonObject tag = readJson(PACK.resolve("data/c/tags/item/coolants.json"));
        boolean hasIce = false;
        for (JsonElement e : tag.getAsJsonArray("values")) {
            if ("minecraft:ice".equals(e.getAsString())) hasIce = true;
        }
        assertTrue(hasIce, "example coolant tag should admit minecraft:ice");
    }
}