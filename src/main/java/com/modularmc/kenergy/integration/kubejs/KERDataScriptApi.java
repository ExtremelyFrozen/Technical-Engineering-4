package com.modularmc.kenergy.integration.kubejs;

import com.modularmc.kenergy.api.machine.KERMachines;
import com.modularmc.kenergy.api.upgrade.UpgradeDefinition;
import com.modularmc.kenergy.api.upgrade.UpgradeDefinitions;
import com.modularmc.kenergy.config.ConfigHolder;

import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 绑定到 KubeJS 全局对象 {@code KERData} 的只读查询 API：
 * 脚本可在运行期查询数据包升级定义、机器启停与调优值，用于条件配方/提示生成。
 */
public final class KERDataScriptApi {

    /** 升级定义摘要（无对应定义时返回 null）。 */
    public UpgradeSummary upgrade(String upgradeId) {
        ResourceLocation id = ResourceLocation.tryParse(upgradeId);
        UpgradeDefinition def = id == null ? null : UpgradeDefinitions.get(id);
        return def == null ? null : UpgradeSummary.of(id, def);
    }

    public boolean machineEnabled(String machineId) {
        ResourceLocation id = ResourceLocation.tryParse(machineId);
        var def = id == null ? null : KERMachines.byId(id);
        return def != null && KERMachines.isMachineEnabled(def);
    }

    /** 机器数据包调优倍率；未配置返回 1.0。 */
    public double machineMultiplier(String machineId, String key) {
        ResourceLocation id = ResourceLocation.tryParse(machineId);
        var def = id == null ? null : KERMachines.byId(id);
        if (def == null || def.blockId() == null) return 1.0;
        var block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(def.blockId());
        if (block == null) return 1.0;
        var tuning = net.minecraft.core.registries.BuiltInRegistries.BLOCK
                .wrapAsHolder(block).getData(com.modularmc.kenergy.api.data.KERDataMaps.MACHINE_TUNING);
        if (tuning == null) return 1.0;
        return switch (key) {
            case "capacity_multiplier" -> tuning.capacityMultiplier();
            case "energy_multiplier" -> tuning.energyMultiplier();
            case "generation_multiplier" -> tuning.generationMultiplier();
            default -> 1.0;
        };
    }

    public double compatPriority(String source) {
        return com.modularmc.kenergy.api.data.CompatSources.priorityOf(source, 1000);
    }

    public boolean compatEnabled(String source) {
        return com.modularmc.kenergy.config.ConfigHolder.compat().enabled(source);
    }

    /**
     * 查询方块在 {@code machine_stats} 中的数据包覆盖字段；只返回显式声明的字段，
     * 未覆盖字段由机器代码默认值兜底，因此这里不会补全代码默认。
     */
    public Map<String, Object> machineStats(String machineId) {
        ResourceLocation id = ResourceLocation.tryParse(machineId);
        net.minecraft.world.level.block.Block block = id == null ? null : net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(id);
        if (block == null) return Map.of();
        var stats = com.modularmc.kenergy.api.data.KERDataMaps.machineStats(block);
        Map<String, Object> out = new LinkedHashMap<>();
        stats.energyCapacity().ifPresent(v -> out.put("energy_capacity", v));
        stats.energyPerTick().ifPresent(v -> out.put("energy_per_tick", v));
        stats.generationPerTick().ifPresent(v -> out.put("generation_per_tick", v));
        stats.energyReceive().ifPresent(v -> out.put("energy_receive", v));
        stats.energyExtract().ifPresent(v -> out.put("energy_extract", v));
        stats.itemReceive().ifPresent(v -> out.put("item_receive", v));
        stats.itemExtract().ifPresent(v -> out.put("item_extract", v));
        stats.fluidReceive().ifPresent(v -> out.put("fluid_receive", v));
        stats.fluidExtract().ifPresent(v -> out.put("fluid_extract", v));
        stats.fluidCapacity().ifPresent(v -> out.put("fluid_capacity", v));
        stats.maxBatch().ifPresent(v -> out.put("max_batch", v));
        stats.rangeCap().ifPresent(v -> out.put("range_cap", v));
        return out;
    }

    /** 已注册的线缆传输档位列表（id / 容量 / 吞吐）。 */
    public List<Map<String, Object>> transmissionTiers() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (var summary : com.modularmc.kenergy.api.transmission.TransmissionTiers.summaries()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", summary.id().toString());
            row.put("capacity", summary.capacity());
            row.put("throughput", summary.throughput());
            out.add(row);
        }
        return out;
    }

    /** 已注册的频道共享存储档位列表。 */
    public List<Map<String, Object>> channelTiers() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (var summary : com.modularmc.kenergy.api.option.ChannelTiers.summaries()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", summary.id().toString());
            row.put("item_stack_limit", summary.itemStackLimit());
            row.put("fluid_capacity", summary.fluidCapacity());
            row.put("energy_capacity", summary.energyCapacity());
            out.add(row);
        }
        return out;
    }

    /** 已注册的冷却剂档位列表。 */
    public List<Map<String, Object>> coolantTiers() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (var summary : com.modularmc.kenergy.api.option.CoolantTiers.summaries()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", summary.id().toString());
            row.put("interval_seconds", summary.intervalSeconds());
            row.put("reduction_ticks", summary.reductionTicks());
            row.put("uses", summary.uses());
            out.add(row);
        }
        return out;
    }

    /** 已注册的升级通道列表（id / identity / 合并规则）。 */
    public List<Map<String, Object>> upgradeChannels() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (var summary : com.modularmc.kenergy.api.upgrade.UpgradeChannels.summaries()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", summary.id().toString());
            row.put("identity", summary.identity());
            row.put("merge_rule", summary.mergeRule());
            out.add(row);
        }
        return out;
    }

    public record UpgradeSummary(String id, String category, String family, int tier, int maxPerMachine,
                                 boolean enabled, boolean specialization, Map<String, Double> channels) {

        static UpgradeSummary of(ResourceLocation id, UpgradeDefinition def) {
            Map<String, Double> channels = new LinkedHashMap<>();
            def.effect().channels().forEach((key, value) -> channels.put(key.toString(), value));
            return new UpgradeSummary(id.toString(), def.category().name(), def.family(), def.tier(),
                    def.maxPerMachine(), def.enabled(),
                    def.category() == com.modularmc.kenergy.common.item.upgrades.UpgradeCategory.SPECIALIZATION,
                    channels);
        }
    }
}
