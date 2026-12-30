package com.modularmc.ker.api.upgrade;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.modularmc.ker.common.item.upgrades.UpgradeCategory;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UpgradeDefinitionCodecTest {

    private static UpgradeDefinition parse(String json) {
        return UpgradeDefinition.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow();
    }

    @Test
    void defaultsProduceSafeModifierDefinition() {
        UpgradeDefinition def = parse("{}");
        assertTrue(def.enabled());
        assertEquals(UpgradeCategory.MODIFIER, def.category());
        assertEquals("custom", def.family());
        assertEquals(1, def.tier());
        assertEquals(6, def.maxPerMachine(), "default max_per_machine should expand to machine slot cap");
        assertEquals(1.0, def.effect().power(), 1e-9);
        assertTrue(def.onlyMachines().isEmpty());
        assertTrue(def.excludeMachines().isEmpty());
        assertTrue(def.behaviors().isEmpty());
    }

    @Test
    void parsesEffectAndBehaviorsAndQueryHelpers() {
        UpgradeDefinition def = parse("""
                {
                  "category": "tier",
                  "family": "core",
                  "tier": 2,
                  "max_per_machine": 1,
                  "effect": {"power": 4.0, "speed": 2, "duration": 0.5, "batch": 3},
                  "only_machines": ["#kenergyengineering:machines/processors"],
                  "behaviors": [
                    {"type": "kenergyengineering:recipe_mode", "mode": 1}
                  ]
                }
                """);
        assertEquals(UpgradeCategory.TIER, def.category());
        assertEquals(2, def.tier());
        assertEquals(4.0, def.effect().power(), 1e-9);
        assertEquals(2, def.effect().speed());
        assertEquals(0.5, def.effect().duration(), 1e-9);
        assertEquals(3, def.effect().batch());
        assertEquals("TIER:core", def.stackingKey());
        assertTrue(def.hasBehavior("recipe_mode"));
        assertTrue(def.hasBehavior("kenergyengineering:recipe_mode"));
        assertEquals(1, def.behaviorsOf("recipe_mode").size());
        assertEquals(0, def.behaviorsOf("photosyn").size());
    }

    @Test
    void specializationRejectsNumericalEffectAndExtraCopies() {
        assertThrows(RuntimeException.class, () -> parse("""
                {"category": "specialization", "effect": {"speed": 1}}
                """));
        assertThrows(RuntimeException.class, () -> parse("""
                {"category": "specialization", "max_per_machine": 2}
                """));
        UpgradeDefinition def = parse("""
                {"category": "specialization"}
                """);
        assertEquals(1, def.maxPerMachine());
    }

    @Test
    void invalidNegativeOrUnknownValuesRejected() {
        assertThrows(RuntimeException.class, () -> parse("""
                {"max_per_machine": -1}
                """));
        assertThrows(RuntimeException.class, () -> parse("""
                {"category": "not_a_category"}
                """));
    }
}