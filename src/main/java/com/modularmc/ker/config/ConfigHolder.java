package com.modularmc.ker.config;

import com.modularmc.ker.api.option.MachineType;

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
     * 按机器类型读取 {@code machine.enable*} 开关。未配置独立开关的机器默认启用。
     * 供 {@link com.modularmc.ker.api.blockentity.CmMachineBlockEntity} 在服务端 tick 入口判定。
     */
    public static boolean enableMachine(int machineType) {
        var machine = KERConfig.MACHINE;
        return switch (machineType) {
            case MachineType.FURNACE -> machine.enableSmelter();
            case MachineType.PULVERIZER -> machine.enablePulverizer();
            case MachineType.COMPRESSOR -> machine.enableCompressor();
            case MachineType.REFINER -> machine.enableRefiner();
            case MachineType.INDUCTION_FURNACE -> machine.enableInductionFurnace();
            case MachineType.PSIONICANT -> machine.enablePsionicant();
            case MachineType.BEACON -> machine.enableBeacon();
            case MachineType.MOB_RIPPER -> machine.enableMobRipper();
            case MachineType.QUARRY -> machine.enableQuarry();
            case MachineType.ENCHANTMENT_FLUSHER -> machine.enableEnchantmentFlusher();
            case MachineType.MATTER_CONDENSER -> machine.enableCondenser();
            case MachineType.FARM -> machine.enableFarmManager();
            default -> true;
        };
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
