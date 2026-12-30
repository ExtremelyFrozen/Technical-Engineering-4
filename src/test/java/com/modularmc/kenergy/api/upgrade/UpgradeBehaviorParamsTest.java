package com.modularmc.kenergy.api.upgrade;

import com.modularmc.kenergy.KER;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 行为参数解析与内置行为校验的细粒度测试，覆盖 JSON primitive 读写与边界值。
 */
class UpgradeBehaviorParamsTest {

    private static JsonObject json(String text) {
        return JsonParser.parseString(text).getAsJsonObject();
    }

    @Test
    void readInt_acceptsNumbersAndRejectsWrongTypes() {
        JsonObject params = json("{\"n\": 7, \"s\": \"7\", \"b\": true, \"z\": null}");
        assertEquals(7, UpgradeBehaviors.readInt(params, "n", -1));
        assertEquals(-1, UpgradeBehaviors.readInt(params, "missing", -1));
        assertEquals(-1, UpgradeBehaviors.readInt(params, "z", -1));
        assertThrows(IllegalArgumentException.class, () -> UpgradeBehaviors.readInt(params, "s", -1));
        assertThrows(IllegalArgumentException.class, () -> UpgradeBehaviors.readInt(params, "b", -1));
    }

    @Test
    void readDouble_acceptsNumbersAndRejectsWrongTypes() {
        JsonObject params = json("{\"d\": 1.25, \"i\": 3, \"s\": \"1.25\"}");
        assertEquals(1.25, UpgradeBehaviors.readDouble(params, "d", 0), 1e-9);
        assertEquals(3.0, UpgradeBehaviors.readDouble(params, "i", 0), 1e-9);
        assertEquals(0.5, UpgradeBehaviors.readDouble(params, "missing", 0.5), 1e-9);
        assertThrows(IllegalArgumentException.class, () -> UpgradeBehaviors.readDouble(params, "s", 0));
    }

    @Test
    void recipeMode_rejectsOutOfRangeAndNonNumeric() {
        UpgradeBehaviorHandler handler = UpgradeBehaviors.require(KER.id("recipe_mode"));
        assertThrows(IllegalArgumentException.class, () -> handler.validate(json("{}")));
        assertThrows(IllegalArgumentException.class, () -> handler.validate(json("{\"mode\": 0}")));
        assertThrows(IllegalArgumentException.class, () -> handler.validate(json("{\"mode\": 3}")));
        assertThrows(IllegalArgumentException.class, () -> handler.validate(json("{\"mode\": \"1\"}")));
        handler.validate(json("{\"mode\": 1}"));
        handler.validate(json("{\"mode\": 2}"));
    }

    @Test
    void rangeCapMultiplier_mustBePositive() {
        UpgradeBehaviorHandler handler = UpgradeBehaviors.require(KER.id("range_cap_multiplier"));
        assertThrows(IllegalArgumentException.class, () -> handler.validate(json("{\"multiplier\": 0}")));
        assertThrows(IllegalArgumentException.class, () -> handler.validate(json("{\"multiplier\": -2}")));
        handler.validate(json("{\"multiplier\": 1}"));
        handler.validate(json("{}"));
    }

    @Test
    void byproductAndFarmBehaviors_rejectNonPositiveValues() {
        UpgradeBehaviorHandler press = UpgradeBehaviors.require(KER.id("byproduct_press"));
        assertThrows(IllegalArgumentException.class, () -> press.validate(json("{\"chance\": 0, \"count\": 1}")));
        assertThrows(IllegalArgumentException.class, () -> press.validate(json("{\"chance\": 0.5, \"count\": 0}")));
        press.validate(json("{\"chance\": 0.5, \"count\": 1}"));

        UpgradeBehaviorHandler odd = UpgradeBehaviors.require(KER.id("farm_odd_growth"));
        assertThrows(IllegalArgumentException.class, () -> odd.validate(json("{\"targets\": 0, \"age_steps\": 1}")));
        assertThrows(IllegalArgumentException.class, () -> odd.validate(json("{\"targets\": 1, \"age_steps\": 0}")));
        odd.validate(json("{\"targets\": 1, \"age_steps\": 1}"));

        UpgradeBehaviorHandler reseed = UpgradeBehaviors.require(KER.id("farm_reseed"));
        assertThrows(IllegalArgumentException.class, () -> reseed.validate(json("{\"chance\": 0}")));
        reseed.validate(json("{\"chance\": 0.25}"));
    }

    @Test
    void photosynBehavior_acceptsDefaultAndValidatesExplicitNumber() {
        UpgradeBehaviorHandler handler = UpgradeBehaviors.require(KER.id("photosyn"));
        handler.validate(json("{}"));
        handler.validate(json("{\"fe\": 10}"));
        assertThrows(IllegalArgumentException.class, () -> handler.validate(json("{\"fe\": \"10\"}")));
    }

    @Test
    void builtinBehaviorIdsAreRegisteredWithHandlers() {
        for (String id : new String[] {
                UpgradeBehaviors.PHOTOSYN, UpgradeBehaviors.UNLIMITED_ENERGY_TRANSFER,
                UpgradeBehaviors.RECIPE_MODE, UpgradeBehaviors.RANGE_CAP_MULTIPLIER,
                UpgradeBehaviors.BYPRODUCT_PRESS, UpgradeBehaviors.BYPRODUCT_FILTER,
                UpgradeBehaviors.QUARRY_ICE, UpgradeBehaviors.QUARRY_MAGMA, UpgradeBehaviors.QUARRY_MINERAL,
                UpgradeBehaviors.FARM_ODD_GROWTH, UpgradeBehaviors.FARM_RESEED,
                UpgradeBehaviors.POTION_AMPLIFIER, UpgradeBehaviors.KNOWLEDGE }) {
            assertTrue(UpgradeBehaviors.isRegistered(KER.id(id)), "missing builtin behavior " + id);
        }
    }
}
