package com.modularmc.kenergy.api.upgrade;

import com.modularmc.kenergy.common.item.upgrades.UpgradeEffect;

import net.minecraft.resources.ResourceLocation;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class UpgradeDefinitionChannelCodecTest {

    private static UpgradeDefinition parse(String json) {
        return UpgradeDefinition.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow();
    }

    @Test
    void legacyFlatEffectStillDecodes() {
        UpgradeDefinition def = parse("""
                {"effect":{"power":0.9,"speed":2,"duration":0.8,"batch":1,"energy_capacity":2,"fluid_capacity":4}}
                """);
        UpgradeEffect effect = def.effect();
        assertEquals(0.9, effect.channelValue(UpgradeChannels.POWER), 1e-9);
        assertEquals(2.0, effect.channelValue(UpgradeChannels.SPEED), 1e-9);
        assertEquals(0.8, effect.channelValue(UpgradeChannels.DURATION), 1e-9);
        assertEquals(1.0, effect.channelValue(UpgradeChannels.BATCH), 1e-9);
        assertEquals(2.0, effect.channelValue(UpgradeChannels.ENERGY_CAPACITY), 1e-9);
        assertEquals(4.0, effect.channelValue(UpgradeChannels.FLUID_CAPACITY), 1e-9);
    }

    @Test
    void newChannelsMapDecodesShortAndFullIds() {
        UpgradeDefinition def = parse("""
                {"effect":{"channels":{"power":0.9,"kenergyengineering:speed":2}}}
                """);
        assertEquals(0.9, def.effect().channelValue(UpgradeChannels.POWER), 1e-9);
        assertEquals(2.0, def.effect().channelValue(UpgradeChannels.SPEED), 1e-9);
    }

    @Test
    void mixedConflictOnSameChannelFailsLoadButDifferentChannelsMayMix() {
        var conflict = UpgradeDefinition.EFFECT_CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(
                "{\"power\":0.9,\"channels\":{\"power\":0.8}}"));
        assertTrue(conflict.isError(), "same channel declared twice must fail");

        var mixed = UpgradeDefinition.EFFECT_CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(
                "{\"power\":0.9,\"channels\":{\"duration\":0.8}}"));
        assertTrue(mixed.isSuccess());
        assertEquals(0.9, mixed.getOrThrow().channelValue(UpgradeChannels.POWER), 1e-9);
        assertEquals(0.8, mixed.getOrThrow().channelValue(UpgradeChannels.DURATION), 1e-9);
    }

    @Test
    void unknownChannelFailsDecode() {
        var result = UpgradeDefinition.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("""
                {"effect":{"channels":{"m3test:not_registered":1.0}}}
                """));
        assertTrue(result.isError());
    }

    @Test
    void encodingUsesChannelsMapOnly() {
        UpgradeDefinition def = new UpgradeDefinition(true,
                com.modularmc.kenergy.common.item.upgrades.UpgradeCategory.MODIFIER,
                "efficiency", 1, 6, UpgradeEffect.ofEfficiency(0.9),
                List.of(), List.of(), List.of(), java.util.Optional.empty(), List.of());
        var encoded = UpgradeDefinition.CODEC.encodeStart(JsonOps.INSTANCE, def).getOrThrow().getAsJsonObject();
        var effect = encoded.getAsJsonObject("effect");
        assertTrue(effect.has("channels"));
        assertFalse(effect.has("power"));
        assertEquals(0.9, effect.getAsJsonObject("channels")
                .get("kenergyengineering:power").getAsDouble(), 1e-9);
        UpgradeDefinition roundTrip = UpgradeDefinition.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();
        assertEquals(def.effect(), roundTrip.effect());
    }

    @Test
    void generatedUpgradeDataUsesChannelsAndAllDecode() throws IOException {
        Path dir = Path.of("src/generated/resources/data/kenergyengineering/kenergyengineering/upgrade");
        assertTrue(Files.isDirectory(dir), "generated upgrade directory should exist");
        List<Path> files;
        try (Stream<Path> stream = Files.list(dir)) {
            files = stream.filter(p -> p.toString().endsWith(".json")).sorted().toList();
        }
        assertEquals(35, files.size(), "expected 35 generated upgrade definitions");
        for (Path file : files) {
            String json = Files.readString(file);
            UpgradeDefinition def = UpgradeDefinition.CODEC.parse(JsonOps.INSTANCE,
                    JsonParser.parseString(json)).getOrThrow();
            for (ResourceLocation channel : def.effect().channels().keySet()) {
                assertTrue(UpgradeChannels.isRegistered(channel), file + " has registered channel " + channel);
            }
            if (!def.effect().isNone()) {
                var effectJson = JsonParser.parseString(json).getAsJsonObject().getAsJsonObject("effect");
                assertTrue(effectJson.has("channels"), file + " must use the new channels format");
            }
        }
    }
}
