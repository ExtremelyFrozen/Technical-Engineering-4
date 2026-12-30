package com.modularmc.ker.config;

import com.modularmc.ker.api.machine.KERMachines;

import java.util.List;

/**
 * Facade for {@link KERConfig} — provides typed getter access to all configuration values.
 * <p>
 * All values are backed by NeoForge {@link net.neoforged.neoforge.common.ModConfigSpec}
 * with TOML persistence ({@code te4-config.toml} / {@code te4-client.toml}).
 * <p>
 * No mutable primitive fields — all values are loaded from the Spec at runtime.
 */
public final class ConfigHolder {

    private ConfigHolder() {
        // static access only
    }

    // ── Machine config ────────────────────────────────────────────────

    public static KERConfig.MachineConfig machine() {
        return KERConfig.MACHINE;
    }

    public static double energyMultiplier() {
        return KERConfig.MACHINE.energyMultiplier();
    }

    public static double generationMultiplier() {
        return KERConfig.MACHINE.generationMultiplier();
    }

    public static double baseEnergyCapacityMultiplier() {
        return KERConfig.MACHINE.baseEnergyCapacityMultiplier();
    }

    /**
     * 按旧机器整数类型读取禁用列表（兼容旧调用方）。未注册的旧类型默认启用。
     */
    public static boolean enableMachine(int machineType) {
        var def = com.modularmc.ker.api.machine.KERMachines.byLegacyType(machineType);
        if (def == null) return true;
        return enableMachine(def);
    }

    public static boolean enableMachine(com.modularmc.ker.api.machine.MachineDefinition def) {
        if (def == null) return true;
        if (!KERConfig.COMMON_SPEC.isLoaded()) return true;
        var disabled = KERConfig.MACHINE.disabledMachines();
        return !disabled.contains(def.id().toString())
                && (def.blockId() == null || !disabled.contains(def.blockId().toString()));
    }

    // ── Energy Unit config ────────────────────────────────────────────

    public static KERConfig.EnergyUnitConfig energyUnit() {
        return KERConfig.ENERGY_UNIT;
    }

    // ── Farm config ───────────────────────────────────────────────────

    public static KERConfig.FarmConfig farm() {
        return KERConfig.FARM;
    }

    public static List<String> bushCrops() {
        return KERConfig.FARM.bushCrops();
    }

    public static KERConfig.CompatConfig compat() {
        return KERConfig.COMPAT;
    }

    // ── Client config ─────────────────────────────────────────────────

    public static KERConfig.ClientConfig client() {
        return KERConfig.CLIENT;
    }
}
