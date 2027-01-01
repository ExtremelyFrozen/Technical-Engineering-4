package com.modularmc.kenergy.api.data;

import com.modularmc.kenergy.api.upgrade.UpgradeBehaviorHandler;
import com.modularmc.kenergy.api.upgrade.UpgradeBehaviorInstance;
import com.modularmc.kenergy.api.upgrade.UpgradeBehaviors;
import com.modularmc.kenergy.api.upgrade.UpgradeDefinition;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 对 jar 自带数据包文件做逐项解析与交叉引用检查，避免只靠源码字符串契约漏掉坏 JSON。
 */
class M2DataPackDefinitionsTest {

    private static final Path DATA_ROOT = Path.of("src/generated/resources/data/kenergyengineering");
    private static final Path UPGRADE_DIR = DATA_ROOT.resolve("kenergyengineering/upgrade");
    private static final Path COMPAT_DIR = DATA_ROOT.resolve("kenergyengineering/compat_source");

    private static JsonObject readJson(Path path) throws Exception {
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    }

    private static JsonObject readJsonUnchecked(Path path) {
        try {
            return readJson(path);
        } catch (Exception e) {
            throw new IllegalStateException("failed to read " + path, e);
        }
    }

    private static Map<String, UpgradeDefinition> loadUpgrades() throws Exception {
        try (var stream = Files.list(UPGRADE_DIR)) {
            return stream.filter(p -> p.toString().endsWith(".json"))
                    .collect(Collectors.toMap(
                            p -> p.getFileName().toString().replace(".json", ""),
                            p -> UpgradeDefinition.CODEC.parse(JsonOps.INSTANCE, readJsonUnchecked(p))
                                    .getOrThrow(msg -> new IllegalArgumentException(p + ": " + msg))));
        }
    }

    @Test
    void builtinUpgradeDefinitions_parseAndValidateBehaviors() throws Exception {
        Map<String, UpgradeDefinition> upgrades = loadUpgrades();
        assertEquals(35, upgrades.size(), "builtin upgrade definition count");
        assertTrue(upgrades.containsKey("augmented_levelup"));

        for (var entry : upgrades.entrySet()) {
            UpgradeDefinition def = entry.getValue();
            for (UpgradeBehaviorInstance behavior : def.behaviors()) {
                UpgradeBehaviorHandler handler = UpgradeBehaviors.require(behavior.type());
                handler.validate(behavior.params());
            }
            for (String ref : def.onlyMachines()) {
                assertFalse(ref.isBlank(), entry.getKey() + " only_machines has blank ref");
            }
            for (String ref : def.excludeMachines()) {
                assertFalse(ref.isBlank(), entry.getKey() + " exclude_machines has blank ref");
            }
        }
        assertEquals(2.0, upgrades.get("augmented_levelup").effect().power(), 1e-9);
        assertEquals(1, upgrades.get("augmented_levelup").tier());
        assertTrue(upgrades.get("augmented_levelup").excludeMachines().contains("BEACON"));
    }

    @Test
    void upgradeDataMapReferencesExistingDefinitions() throws Exception {
        Path mapPath = DATA_ROOT.resolve("data_maps/item/upgrade.json");
        JsonObject values = readJson(mapPath).getAsJsonObject("values");
        Set<String> defined = loadUpgrades().keySet();
        assertFalse(values.size() == 0, "upgrade data map must not be empty");
        Set<String> mappedPaths = new HashSet<>();
        for (var entry : values.entrySet()) {
            String upgradeId = entry.getValue().getAsString();
            assertTrue(upgradeId.contains(":"), "data map value must be namespaced id: " + upgradeId);
            String path = upgradeId.substring(upgradeId.indexOf(':') + 1);
            assertTrue(defined.contains(path), entry.getKey() + " points to missing upgrade " + upgradeId);
            mappedPaths.add(path);
        }
        assertEquals(defined, mappedPaths, "builtin upgrades and item data map entries should match 1:1");
    }

    @Test
    void compatSourceDefaults_parseAndHaveUniquePriorityOrder() throws Exception {
        try (var stream = Files.list(COMPAT_DIR)) {
            List<CompatSource> sources = stream.filter(p -> p.toString().endsWith(".json"))
                    .map(p -> CompatSource.CODEC.parse(JsonOps.INSTANCE, readJsonUnchecked(p))
                            .getOrThrow(msg -> new IllegalArgumentException(p + ": " + msg)))
                    .toList();
            assertEquals(15, sources.size(), "builtin compat source count");
            Set<String> ids = new HashSet<>();
            for (CompatSource source : sources) {
                assertTrue(ids.add(source.id()), "duplicate compat source id " + source.id());
                assertFalse(source.id().isBlank());
            }
            CompatSource ker = sources.stream().filter(s -> "kenergyengineering".equals(s.id())).findFirst().orElseThrow();
            assertEquals(0, ker.priority());
            assertTrue(ker.enabled());
            long distinctPriorities = sources.stream().mapToInt(CompatSource::priority).distinct().count();
            assertEquals(sources.size(), distinctPriorities, "default priorities should be distinct");
        }
    }

    @Test
    void quarryAtmOreTag_isOptionalForAllTheModiumAbsence() throws Exception {
        JsonObject tag = readJson(DATA_ROOT.resolve("tags/block/quarry/atm_ores.json"));
        var values = tag.getAsJsonArray("values");
        assertEquals(5, values.size());
        for (var entry : values) {
            assertTrue(entry.isJsonObject(), "ATM ore tag entries must use optional entry objects");
            JsonObject object = entry.getAsJsonObject();
            assertTrue(object.has("id"));
            assertTrue(object.has("required"));
            assertFalse(object.get("required").getAsBoolean(), "ATM ore tag entry must be optional");
            assertTrue(object.get("id").getAsString().startsWith("allthemodium:"));
        }
    }

    @Test
    void farmBushCropTag_containsVanillaDefault() throws Exception {
        JsonObject tag = readJson(DATA_ROOT.resolve("tags/block/farm/bush_crops.json"));
        boolean hasSweetBerry = false;
        for (var entry : tag.getAsJsonArray("values")) {
            if (entry.isJsonPrimitive() && "minecraft:sweet_berry_bush".equals(entry.getAsString())) {
                hasSweetBerry = true;
            }
        }
        assertTrue(hasSweetBerry, "farm/bush_crops must include minecraft:sweet_berry_bush");
    }
}
