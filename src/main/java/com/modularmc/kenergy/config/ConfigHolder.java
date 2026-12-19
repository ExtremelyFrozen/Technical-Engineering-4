package com.modularmc.kenergy.config;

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

    public static void init() {
        // ModConfigSpec 由 KER 构造器 registerConfig 注册，此处无初始化动作（保留兼容入口）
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

    public static boolean enableMachine(int machineType) {
        var m = KERConfig.MACHINE;
        return switch (machineType) {
            case com.modularmc.kenergy.api.option.MachineType.FURNACE -> m.enableSmelter();
            case com.modularmc.kenergy.api.option.MachineType.PULVERIZER -> m.enablePulverizer();
            case com.modularmc.kenergy.api.option.MachineType.COMPRESSOR -> m.enableCompressor();
            case com.modularmc.kenergy.api.option.MachineType.REFINER -> m.enableRefiner();
            case com.modularmc.kenergy.api.option.MachineType.INDUCTION_FURNACE -> m.enableInductionFurnace();
            case com.modularmc.kenergy.api.option.MachineType.PSIONICANT -> m.enablePsionicant();
            case com.modularmc.kenergy.api.option.MachineType.BEACON -> m.enableBeacon();
            case com.modularmc.kenergy.api.option.MachineType.MOB_RIPPER -> m.enableMobRipper();
            case com.modularmc.kenergy.api.option.MachineType.QUARRY -> m.enableQuarry();
            case com.modularmc.kenergy.api.option.MachineType.ENCHANTMENT_FLUSHER -> m.enableEnchantmentFlusher();
            case com.modularmc.kenergy.api.option.MachineType.MATTER_CONDENSER -> m.enableCondenser();
            case com.modularmc.kenergy.api.option.MachineType.FARM -> m.enableFarmManager();
            default -> true;
        };
    }

    // ── Energy Module config ────────────────────────────────────────────

    public static KERConfig.EnergyUnitConfig energyUnit() {
        return KERConfig.ENERGY_UNIT;
    }

    public static int maxEnergy() {
        return KERConfig.ENERGY_UNIT.maxEnergy();
    }

    public static int chargeRate() {
        return KERConfig.ENERGY_UNIT.chargeRate();
    }

    public static int inputRate() {
        return KERConfig.ENERGY_UNIT.inputRate();
    }

    public static int outputRate() {
        return KERConfig.ENERGY_UNIT.outputRate();
    }

    public static boolean chargingDefault() {
        return KERConfig.ENERGY_UNIT.chargingDefault();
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
