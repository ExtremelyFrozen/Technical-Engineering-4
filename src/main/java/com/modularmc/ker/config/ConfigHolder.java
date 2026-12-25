package com.modularmc.ker.config;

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

    public static int baseEnergyCapacity() {
        return KERConfig.MACHINE.baseEnergyCapacity();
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

    // ── Client config ─────────────────────────────────────────────────

    public static KERConfig.ClientConfig client() {
        return KERConfig.CLIENT;
    }
}
