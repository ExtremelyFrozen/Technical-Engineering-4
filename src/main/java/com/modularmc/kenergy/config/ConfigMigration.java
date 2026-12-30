package com.modularmc.kenergy.config;

import com.modularmc.kenergy.KER;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 旧配置键的一次性迁移：把旧整数语义 {@code machine.baseEnergyCapacity}（10000 = 1.0 倍）
 * 换算为 {@code machine.baseEnergyCapacityMultiplier}，并在写回前备份原文件。
 */
public final class ConfigMigration {

    private static final String LEGACY_KEY = "baseEnergyCapacity";
    private static final String NEW_KEY = "baseEnergyCapacityMultiplier";
    private static final double LEGACY_BASELINE = 10000.0;
    private static final double MIN_MULTIPLIER = 0.01;
    private static final double MAX_MULTIPLIER = 100.0;

    private static final Pattern LEGACY_LINE = Pattern.compile(
            "(?m)^(\\s*)" + LEGACY_KEY + "\\s*=\\s*([0-9][0-9_]*)\\s*(?:#.*)?$");
    private static final Pattern NEW_LINE = Pattern.compile(
            "(?m)^(\\s*" + NEW_KEY + "\\s*=\\s*)([^\\r\\n#]+?)(\\s*(?:#.*)?)$");
    private static final Pattern ANY_LEGACY_LINE = Pattern.compile(
            "(?m)^\\s*" + LEGACY_KEY + "\\s*=\\s*[^\\r\\n]*(?:\\r?\\n)?");

    private static final Map<String, String> LEGACY_MACHINE_ENABLE_KEYS = Map.ofEntries(
            Map.entry("enableSmelter", "kenergyengineering:machine_smelter"),
            Map.entry("enablePulverizer", "kenergyengineering:machine_pulverizer"),
            Map.entry("enableCompressor", "kenergyengineering:machine_compressor"),
            Map.entry("enableRefiner", "kenergyengineering:machine_refiner"),
            Map.entry("enableInductionFurnace", "kenergyengineering:machine_induction_furnace"),
            Map.entry("enablePsionicant", "kenergyengineering:machine_psionicant"),
            Map.entry("enableBeacon", "kenergyengineering:machine_beacon_simulator"),
            Map.entry("enableMobRipper", "kenergyengineering:machine_mob_ripper"),
            Map.entry("enableQuarry", "kenergyengineering:machine_quarry"),
            Map.entry("enableEnchantmentFlusher", "kenergyengineering:machine_enchantment_flusher"),
            Map.entry("enableCondenser", "kenergyengineering:machine_matter_condenser"),
            Map.entry("enableFarmManager", "kenergyengineering:machine_farm_manager"));

    private ConfigMigration() {}

    /**
     * 旧 {@code machine.enableXxx} 布尔开关迁移为统一 {@code machine.disabledMachines} 列表。
     * false 的机器写入列表；所有旧键从文件中删除；写回前备份原文件。
     */
    public static boolean migrateLegacyMachineEnableKeys(Path configFile) {
        if (configFile == null || !Files.isRegularFile(configFile)) return false;
        try {
            String original = Files.readString(configFile);
            List<String> lines = new ArrayList<>(List.of(original.split("\\R", -1)));
            List<String> output = new ArrayList<>();
            Set<String> disabled = new LinkedHashSet<>();
            boolean inMachine = false;
            boolean sawLegacy = false;
            int insertAt = -1;
            int existingDisabledAt = -1;
            String machineIndent = "";
            for (String line : lines) {
                String trimmed = line.trim();
                if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
                    inMachine = "[machine]".equals(trimmed);
                    output.add(line);
                    if (inMachine) insertAt = output.size();
                    continue;
                }
                if (inMachine) {
                    Matcher m = Pattern.compile("^(\\s*)(enable[A-Za-z]+)\\s*=\\s*(true|false)\\s*(?:#.*)?$").matcher(line);
                    if (m.matches() && LEGACY_MACHINE_ENABLE_KEYS.containsKey(m.group(2))) {
                        sawLegacy = true;
                        machineIndent = m.group(1);
                        if ("false".equals(m.group(3))) {
                            disabled.add(LEGACY_MACHINE_ENABLE_KEYS.get(m.group(2)));
                        }
                        continue;
                    }
                    Matcher existing = Pattern.compile("^(\\s*)disabledMachines\\s*=\\s*\\[(.*?)]\\s*(?:#.*)?$").matcher(line);
                    if (existing.matches()) {
                        machineIndent = existing.group(1);
                        Matcher value = Pattern.compile("\"([^\"]+)\"").matcher(existing.group(2));
                        while (value.find()) disabled.add(value.group(1));
                        existingDisabledAt = output.size();
                        output.add(line);
                        continue;
                    }
                }
                output.add(line);
            }
            if (!sawLegacy) return false;
            String disabledLine = machineIndent + "disabledMachines = " + formatStringList(disabled);
            if (existingDisabledAt >= 0) {
                output.set(existingDisabledAt, disabledLine);
            } else if (insertAt >= 0) {
                output.add(insertAt, disabledLine);
            }
            String updated = String.join("\n", output);
            Path backup = backupPath(configFile);
            Files.copy(configFile, backup, StandardCopyOption.REPLACE_EXISTING);
            Files.writeString(configFile, updated);
            KER.LOGGER.info("Migrated legacy machine.enable* keys to machine.disabledMachines {}; backup: {}", disabled, backup);
            return true;
        } catch (Exception e) {
            KER.LOGGER.warn("Failed to migrate legacy machine.enable* keys in {}", configFile, e);
            return false;
        }
    }

    private static String formatStringList(Set<String> values) {
        if (values.isEmpty()) return "[]";
        return "[" + String.join(", ", values.stream().map(v -> "\"" + v + "\"").toList()) + "]";
    }

    /**
     * 检测并迁移旧键。返回 {@code true} 表示执行了写回。
     */
    public static boolean migrateLegacyBaseEnergyCapacityKey(Path configFile) {
        if (configFile == null || !Files.isRegularFile(configFile)) return false;
        try {
            String original = Files.readString(configFile);
            Matcher legacy = LEGACY_LINE.matcher(original);
            if (!legacy.find()) return false;

            long legacyValue = parseLegacyValue(legacy.group(2));
            if (legacyValue < 0) return false;
            double rawMultiplier = legacyValue / LEGACY_BASELINE;
            double multiplier = Math.max(MIN_MULTIPLIER, Math.min(MAX_MULTIPLIER, rawMultiplier));
            String formatted = formatMultiplier(multiplier);

            String updated;
            Matcher existingNew = NEW_LINE.matcher(original);
            if (existingNew.find()) {
                // 已有新键：只更新其数值，避免同文件出现重复键；旧键行随后移除。
                updated = original.substring(0, existingNew.start(2)) + formatted + original.substring(existingNew.end(2));
            } else {
                String replacement = legacy.group(1) + NEW_KEY + " = " + formatted;
                updated = original.substring(0, legacy.start()) + replacement + original.substring(legacy.end());
            }
            updated = ANY_LEGACY_LINE.matcher(updated).replaceAll("");
            // 移除旧键行可能留下连续空行；保留其它注释与排版不动，只收拢这一处双空行。
            updated = updated.replace("\n\n\n", "\n\n");

            Path backup = backupPath(configFile);
            Files.copy(configFile, backup, StandardCopyOption.REPLACE_EXISTING);
            Files.writeString(configFile, updated);

            KER.LOGGER.info(
                    "Migrated legacy config key 'machine.{}' -> 'machine.{} = {}' (old value {}, baseline {}); backup: {}",
                    LEGACY_KEY, NEW_KEY, formatted, legacyValue, (long) LEGACY_BASELINE, backup);
            if (rawMultiplier != multiplier) {
                KER.LOGGER.warn(
                        "Legacy '{}' value {} converts to multiplier {} outside [{}..{}], clamped to {}",
                        LEGACY_KEY, legacyValue, rawMultiplier, MIN_MULTIPLIER, MAX_MULTIPLIER, formatted);
            }
            return true;
        } catch (Exception e) {
            KER.LOGGER.warn("Failed to migrate legacy config key 'machine.{}' in {}", LEGACY_KEY, configFile, e);
            return false;
        }
    }

    private static long parseLegacyValue(String raw) {
        try {
            return Long.parseLong(raw.replace("_", ""));
        } catch (NumberFormatException e) {
            KER.LOGGER.warn("Could not parse legacy '{}' value '{}'; leaving config untouched", LEGACY_KEY, raw);
            return -1;
        }
    }

    private static String formatMultiplier(double value) {
        String text = BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
        return text.indexOf('.') >= 0 ? text : text + ".0";
    }

    private static Path backupPath(Path configFile) throws IOException {
        Path preferred = configFile.resolveSibling(configFile.getFileName() + ".bak");
        if (!Files.exists(preferred)) return preferred;
        return configFile.resolveSibling(configFile.getFileName() + ".bak." + Instant.now().toEpochMilli());
    }
}
