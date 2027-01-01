package com.modularmc.kenergy.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigMigrationTest {

    @TempDir
    Path dir;

    @Test
    void legacyKeyIsConvertedBackedUpAndRemoved() throws Exception {
        Path config = dir.resolve("te4-config.toml");
        String original = """
                [machine]
                # keep this comment
                baseEnergyCapacity = 20000 # old setting
                enablePulverizer = false
                """;
        Files.writeString(config, original);

        assertTrue(ConfigMigration.migrateLegacyBaseEnergyCapacityKey(config));

        String migrated = Files.readString(config);
        assertTrue(migrated.contains("baseEnergyCapacityMultiplier = 2.0"), migrated);
        assertFalse(migrated.matches("(?s).*^\\s*baseEnergyCapacity\\s*=.*"), migrated);
        assertTrue(migrated.contains("# keep this comment"), migrated);
        assertTrue(migrated.contains("enablePulverizer = false"), migrated);
        Path backup = dir.resolve("te4-config.toml.bak");
        assertTrue(Files.exists(backup));
        assertEquals(original, Files.readString(backup));
    }

    @Test
    void existingNewKeyIsUpdatedWithoutDuplicate() throws Exception {
        Path config = dir.resolve("te4-config.toml");
        Files.writeString(config, """
                [machine]
                baseEnergyCapacityMultiplier = 3.0
                baseEnergyCapacity = 5000
                """);

        assertTrue(ConfigMigration.migrateLegacyBaseEnergyCapacityKey(config));

        String migrated = Files.readString(config);
        assertEquals(1, migrated.split("baseEnergyCapacityMultiplier", -1).length - 1, migrated);
        assertTrue(migrated.contains("baseEnergyCapacityMultiplier = 0.5"), migrated);
        assertFalse(migrated.contains("baseEnergyCapacity ="), migrated);
    }

    @Test
    void legacyEnableKeysMergeIntoExistingDisabledList() throws Exception {
        Path config = dir.resolve("te4-config.toml");
        String original = "[machine]\n" + "\tdisabledMachines = [\"existing:machine\"]\n" + "\tenergyMultiplier = 1.0\n" + "\tenableRefiner = false\n" + "\tenablePulverizer = true\n" + "\tenableCompressor = false\n";
        Files.writeString(config, original);

        assertTrue(ConfigMigration.migrateLegacyMachineEnableKeys(config));

        String migrated = Files.readString(config);
        assertTrue(migrated.contains(
                "\tdisabledMachines = [\"existing:machine\", \"kenergyengineering:machine_refiner\", \"kenergyengineering:machine_compressor\"]"),
                migrated);
        assertFalse(migrated.contains("enableRefiner"), migrated);
        assertFalse(migrated.contains("enablePulverizer"), migrated);
        assertFalse(migrated.contains("enableCompressor"), migrated);
        assertEquals(original, Files.readString(dir.resolve("te4-config.toml.bak")));

        String stable = Files.readString(config);
        assertFalse(ConfigMigration.migrateLegacyMachineEnableKeys(config));
        assertEquals(stable, Files.readString(config));
    }

    @Test
    void legacyEnableKeysInsertDisabledListWhenAbsent() throws Exception {
        Path config = dir.resolve("te4-config.toml");
        Files.writeString(config, "[machine]\n" + "\tenablePulverizer = false\n" + "\tenergyMultiplier = 1.0\n");

        assertTrue(ConfigMigration.migrateLegacyMachineEnableKeys(config));

        String migrated = Files.readString(config);
        assertTrue(migrated.contains(
                "\tdisabledMachines = [\"kenergyengineering:machine_pulverizer\"]\n" + "\tenergyMultiplier = 1.0\n"),
                migrated);
        assertFalse(migrated.contains("enablePulverizer"), migrated);
        assertFalse(ConfigMigration.migrateLegacyMachineEnableKeys(config));
    }

    @Test
    void conversionClampsToNewRangeAndFormatsWithDecimal() throws Exception {
        Path config = dir.resolve("te4-config.toml");
        Files.writeString(config, "[machine]\nbaseEnergyCapacity = 1_000_000_000\n");
        assertTrue(ConfigMigration.migrateLegacyBaseEnergyCapacityKey(config));
        assertTrue(Files.readString(config).contains("baseEnergyCapacityMultiplier = 100.0"));

        Files.writeString(config, "[machine]\nbaseEnergyCapacity = 10000\n");
        assertTrue(ConfigMigration.migrateLegacyBaseEnergyCapacityKey(config));
        assertTrue(Files.readString(config).contains("baseEnergyCapacityMultiplier = 1.0"));
    }

    @Test
    void noLegacyKeyLeavesFileUntouchedAndIsIdempotent() throws Exception {
        Path config = dir.resolve("te4-config.toml");
        String content = "[machine]\nbaseEnergyCapacityMultiplier = 1.5\n";
        Files.writeString(config, content);

        assertFalse(ConfigMigration.migrateLegacyBaseEnergyCapacityKey(config));
        assertEquals(content, Files.readString(config));
        assertFalse(Files.exists(dir.resolve("te4-config.toml.bak")));

        Files.writeString(config, "[machine]\nbaseEnergyCapacity = 20000\n");
        assertTrue(ConfigMigration.migrateLegacyBaseEnergyCapacityKey(config));
        assertFalse(ConfigMigration.migrateLegacyBaseEnergyCapacityKey(config));
    }
}
