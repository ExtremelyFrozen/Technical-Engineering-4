package com.modularmc.ker.integration.jei;

import com.modularmc.ker.data.lang.KERLangHandler;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * P9 parity contracts: vanilla/EMI keybind + category keys use bare keys,
 * matter condenser info pages match 1.21.1, and JEI engine fuel pages display
 * actual rate / rating / multiplier from {@code EngineFuelDisplay}.
 */
class P9LanguageAndJeiParityContractTest {

    private static final List<String> BARE_KEYS = List.of(
            "key.categories.kenergyengineering",
            "key.kenergyengineering.toggle_charge",
            "key.kenergyengineering.open_unit",
            "emi.category.kenergyengineering.pulverizer",
            "emi.category.kenergyengineering.compressor",
            "emi.category.kenergyengineering.refiner",
            "emi.category.kenergyengineering.induction_furnace",
            "emi.category.kenergyengineering.psionicant"
    );

    private static final String JEI_CATEGORY_SRC =
            "src/client/java/com/modularmc/ker/integration/jei/EngineFuelCategory.java";
    private static final String JEI_PLUGIN_SRC =
            "src/client/java/com/modularmc/ker/integration/jei/KERJeiPlugin.java";

    private static String read(String path) throws Exception {
        return Files.readString(Path.of(path));
    }

    @Test
    void langHandlerRegistersBareKeysInsteadOfPrefixedKeys() {
        Map<String, String> en = KERLangHandler.EN_ENTRIES;
        Map<String, String> zh = KERLangHandler.ZH_ENTRIES;
        for (String key : BARE_KEYS) {
            assertTrue(en.containsKey(key), "EN missing bare key: " + key);
            assertTrue(zh.containsKey(key), "ZH missing bare key: " + key);
        }
        assertFalse(en.keySet().stream().anyMatch(k -> k.startsWith("kenergyengineering.key.categories.")),
                "keybind category entry must not carry a mod-id prefix");
        assertFalse(en.keySet().stream().anyMatch(k -> k.startsWith("kenergyengineering.key.kenergyengineering.")),
                "keybind entries must not carry a duplicated mod-id prefix");
        assertFalse(en.keySet().stream().anyMatch(k -> k.startsWith("kenergyengineering.emi.category.")),
                "EMI category entries must not carry a mod-id prefix");
    }

    @Test
    void matterCondenserHasAllFiveInfoLines() {
        for (int i = 0; i < 5; i++) {
            String key = "kenergyengineering.info.matter_condenser." + i;
            assertTrue(KERLangHandler.EN_ENTRIES.containsKey(key), "EN missing " + key);
            assertTrue(KERLangHandler.ZH_ENTRIES.containsKey(key), "ZH missing " + key);
        }
        assertTrue(KERLangHandler.ZH_ENTRIES.get("kenergyengineering.info.matter_condenser.1").contains("消耗"),
                "condenser line 1 must describe catalyst consumption");
        assertTrue(KERLangHandler.ZH_ENTRIES.get("kenergyengineering.info.matter_condenser.3").contains("精炼机"),
                "condenser line 3 must describe refining the fluid");
    }

    @Test
    void generatedLangFilesContainBareKeysAndFullEngineTooltipKeys() throws Exception {
        for (String locale : List.of("en_us", "zh_cn", "en_ud")) {
            String json = read("src/generated/resources/assets/kenergyengineering/lang/" + locale + ".json");
            for (String key : BARE_KEYS) {
                assertTrue(json.contains("\"" + key + "\""), locale + " missing " + key);
            }
            assertFalse(json.contains("\"kenergyengineering.key.categories."),
                    locale + " must not contain prefixed keybind category key");
            assertFalse(json.contains("\"kenergyengineering.key.kenergyengineering."),
                    locale + " must not contain prefixed keybind keys");
            assertFalse(json.contains("\"kenergyengineering.emi.category."),
                    locale + " must not contain prefixed EMI category keys");
            assertTrue(json.contains("\"kenergyengineering.info.matter_condenser.3\""),
                    locale + " missing condenser info line 3");
            assertTrue(json.contains("\"kenergyengineering.info.matter_condenser.4\""),
                    locale + " missing condenser info line 4");
            assertTrue(json.contains("\"kenergyengineering.jei.engine_rate\""),
                    locale + " missing JEI engine rating key");
            assertTrue(json.contains("\"kenergyengineering.jei.rate_multiplier\""),
                    locale + " missing JEI rate multiplier key");
            assertFalse(json.contains("\"kenergyengineering.jei.base_output\""),
                    locale + " must not keep obsolete base_output key");
        }
    }

    @Test
    void jeiEngineFuelPagesUseDisplayModelAndShowMultiplier() throws Exception {
        String category = read(JEI_CATEGORY_SRC);
        assertTrue(category.contains("IRecipeCategory<EngineFuelDisplay>"),
                "JEI engine category must use EngineFuelDisplay");
        assertTrue(category.contains("recipe.rate()"),
                "tooltip/draw must show the actual FE/t rate");
        assertTrue(category.contains("recipe.baseRate()"),
                "tooltip must show the engine rating");
        assertTrue(category.contains("recipe.rateMultiplier()"),
                "tooltip must show the rate multiplier");
        assertTrue(category.contains("kenergyengineering.jei.rate_multiplier"),
                "tooltip must use the rate_multiplier lang key");
        assertFalse(category.contains("base_output"),
                "obsolete base_output tooltip key must not return");

        String plugin = read(JEI_PLUGIN_SRC);
        assertTrue(plugin.contains("RecipeType<EngineFuelDisplay>"),
                "JEI fuel recipe types must use EngineFuelDisplay");
        assertTrue(plugin.contains("new EngineFuelDisplay(stack, extractor, extractorRate)"),
                "JEI recipe collection must build display records");
        assertTrue(plugin.contains("registerCondenserInfo(registration)"),
                "JEI must register matter condenser info pages");
        assertTrue(plugin.contains("KERFluids.LIQUID_BIZARRERIE_SOURCE"),
                "JEI condenser info must target the bizarrerie source fluid");
        assertFalse(Files.exists(Path.of("src/main/java/com/modularmc/ker/common/blockentity/EngineFuelRecipe.java")),
                "legacy JEI-only EngineFuelRecipe model must be removed");
    }
}