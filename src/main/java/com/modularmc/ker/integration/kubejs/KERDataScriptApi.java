package com.modularmc.ker.integration.kubejs;

import com.modularmc.ker.api.machine.KERMachines;
import com.modularmc.ker.api.upgrade.UpgradeDefinition;
import com.modularmc.ker.api.upgrade.UpgradeDefinitions;
import com.modularmc.ker.config.ConfigHolder;

import net.minecraft.resources.Identifier;

/**
 * 绑定到 KubeJS 全局对象 {@code KERData} 的只读查询 API：
 * 脚本可在运行期查询数据包升级定义、机器启停与调优值，用于条件配方/提示生成。
 */
public final class KERDataScriptApi {

    /** 升级定义摘要（无对应定义时返回 null）。 */
    public UpgradeSummary upgrade(String upgradeId) {
        Identifier id = Identifier.tryParse(upgradeId);
        UpgradeDefinition def = id == null ? null : UpgradeDefinitions.get(id);
        return def == null ? null : UpgradeSummary.of(id, def);
    }

    public boolean machineEnabled(String machineId) {
        Identifier id = Identifier.tryParse(machineId);
        var def = id == null ? null : KERMachines.byId(id);
        return def != null && KERMachines.isMachineEnabled(def);
    }

    /** 机器数据包调优倍率；未配置返回 1.0。 */
    public double machineMultiplier(String machineId, String key) {
        Identifier id = Identifier.tryParse(machineId);
        var def = id == null ? null : KERMachines.byId(id);
        if (def == null || def.blockId() == null) return 1.0;
        var block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(def.blockId());
        if (block == null) return 1.0;
        var tuning = net.minecraft.core.registries.BuiltInRegistries.BLOCK
                .wrapAsHolder(block).getData(com.modularmc.ker.api.data.KERDataMaps.MACHINE_TUNING);
        if (tuning == null) return 1.0;
        return switch (key) {
            case "capacity_multiplier" -> tuning.capacityMultiplier();
            case "energy_multiplier" -> tuning.energyMultiplier();
            case "generation_multiplier" -> tuning.generationMultiplier();
            default -> 1.0;
        };
    }

    public double compatPriority(String source) {
        return com.modularmc.ker.api.data.CompatSources.priorityOf(source, 1000);
    }

    public boolean compatEnabled(String source) {
        return com.modularmc.ker.config.ConfigHolder.compat().enabled(source);
    }

    public record UpgradeSummary(String id, String category, String family, int tier, int maxPerMachine,
            boolean enabled, boolean specialization) {
        static UpgradeSummary of(Identifier id, UpgradeDefinition def) {
            return new UpgradeSummary(id.toString(), def.category().name(), def.family(), def.tier(),
                    def.maxPerMachine(), def.enabled(),
                    def.category() == com.modularmc.ker.common.item.upgrades.UpgradeCategory.SPECIALIZATION);
        }
    }
}