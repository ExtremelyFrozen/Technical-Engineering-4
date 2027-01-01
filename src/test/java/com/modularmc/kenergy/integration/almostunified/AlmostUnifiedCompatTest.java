package com.modularmc.kenergy.integration.almostunified;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.modularmc.kenergy.api.recipe.ProviderPriorityCondition;

import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AlmostUnifiedCompatTest {

    @Test
    void matchTarget_selectsCandidateOwningTargetItem() {
        var candidates = List.of("kenergyengineering", "mekanism", "immersiveengineering");
        var outputs = List.of("kenergyengineering:copper_dust", "mekanism:dust_copper",
                "immersiveengineering:dust_copper");
        assertEquals("immersiveengineering",
                AlmostUnifiedCompat.matchTarget(candidates, outputs, "immersiveengineering:dust_copper"));
        assertNull(AlmostUnifiedCompat.matchTarget(candidates, outputs, "thermal:copper_dust"));
        assertNull(AlmostUnifiedCompat.matchTarget(candidates, List.of("mekanism:dust_copper"),
                "mekanism:dust_copper"));
    }

    @Test
    void conditionCodec_acceptsLegacyWithoutOutputsAndCurrentWithOutputs() {
        var legacy = ProviderPriorityCondition.CODEC.codec().parse(JsonOps.INSTANCE, JsonParser.parseString("""
                {"mod":"mekanism","candidates":["kenergyengineering","mekanism"]}
                """)).getOrThrow();
        assertEquals(List.of(), legacy.outputs());

        var current = ProviderPriorityCondition.CODEC.codec().parse(JsonOps.INSTANCE, JsonParser.parseString("""
                {"mod":"mekanism","candidates":["kenergyengineering","mekanism"],
                 "outputs":["kenergyengineering:copper_dust","mekanism:dust_copper"]}
                """)).getOrThrow();
        assertEquals("mekanism", current.mod());
        assertEquals(List.of("kenergyengineering:copper_dust", "mekanism:dust_copper"), current.outputs());
    }

    @Test
    void generatedVariants_allCarryAlignedOutputs() throws Exception {
        Path recipeRoot = Path.of("src/generated/resources/data/kenergyengineering/recipe");
        int variants = 0;
        try (Stream<Path> files = Files.walk(recipeRoot)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".json")).toList()) {
                String text = Files.readString(file);
                if (!text.contains("provider_priority")) continue;
                variants++;
                var json = JsonParser.parseString(text).getAsJsonObject();
                JsonObject condition = null;
                for (var element : json.getAsJsonArray("neoforge:conditions")) {
                    var object = element.getAsJsonObject();
                    if ("kenergyengineering:provider_priority".equals(object.get("type").getAsString())) {
                        condition = object;
                        break;
                    }
                }
                assertTrue(condition != null, "missing provider_priority condition in " + file);
                var candidates = condition.getAsJsonArray("candidates");
                var outputs = condition.getAsJsonArray("outputs");
                assertEquals(candidates.size(), outputs.size(), "candidate/output size mismatch in " + file);
                String owner = condition.get("mod").getAsString();
                String recipeOutput = json.getAsJsonArray("outputs").get(0).getAsJsonObject().get("key").getAsString();
                boolean ownerSeen = false;
                for (int i = 0; i < candidates.size(); i++) {
                    String candidate = candidates.get(i).getAsString();
                    String output = outputs.get(i).getAsString();
                    assertEquals(candidate, output.substring(0, output.indexOf(':')),
                            "output namespace must match candidate in " + file);
                    if (candidate.equals(owner)) {
                        assertEquals(output, recipeOutput, "variant output must match condition map in " + file);
                        ownerSeen = true;
                    }
                }
                assertTrue(ownerSeen, "condition owner not in candidates in " + file);
            }
        }
        assertTrue(variants >= 100, "expected generated provider variants, got " + variants);
    }
}
