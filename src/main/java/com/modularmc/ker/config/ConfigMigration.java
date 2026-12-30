package com.modularmc.ker.config;

import com.modularmc.ker.KER;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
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

    private ConfigMigration() {}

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
                updated = original.substring(0, existingNew.start(2))
                        + formatted
                        + original.substring(existingNew.end(2));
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