package com.modularmc.kenergy.data;

import com.modularmc.kenergy.KER;
import com.modularmc.kenergy.api.option.ChannelTiers;
import com.modularmc.kenergy.api.option.CoolantTiers;
import com.modularmc.kenergy.api.transmission.TransmissionTiers;

import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * M3 数据生成：机器基础数值、线缆/频道/冷却剂档位定义与档位绑定、升级定义新格式（channels 映射）。
 * 默认定义统一输出到 {@code src/generated/resources}，数据包可按同名/同 id 覆盖。
 */
public final class KERM3DataGen implements DataProvider {

    private final PackOutput output;

    public KERM3DataGen(PackOutput output) {
        this.output = output;
    }

    private record MachineStatSpec(String blockId, int energyCapacity, Integer energyPerTick,
                                   Integer generationPerTick, Integer fluidCapacity, int rangeCap) {}

    private record BehaviorSpec(String type, String paramsJson) {}

    private record UpgradeSpec(String name, String category, String family, int tier, int maxPerMachine,
                               Map<String, Double> channels, List<String> onlyMachines, List<String> excludeMachines,
                               List<BehaviorSpec> behaviors) {}

    @Override
    public String getName() {
        return "KER M3 Data";
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        Path dataRoot = output.getOutputFolder().resolve("data/" + KER.MOD_ID);
        List<CompletableFuture<?>> futures = new ArrayList<>();

        // machine_stats data map
        JsonObject machineValues = new JsonObject();
        for (MachineStatSpec spec : machineSpecs()) {
            machineValues.add(spec.blockId(), machineStatsJson(spec));
        }
        futures.add(save(cache, dataRoot.resolve("data_maps/block/machine_stats.json"), dataMap(machineValues)));

        // transmission tiers: definitions + block bindings
        for (String tier : List.of("glass", "quartz", "azure", "star")) {
            var def = TransmissionTiers.get(KER.id(tier));
            JsonObject json = new JsonObject();
            json.addProperty("capacity", def.capacity());
            json.addProperty("throughput", def.throughput());
            futures.add(save(cache, dataRoot.resolve("kenergyengineering/transmission_tier/" + tier + ".json"), json));
        }
        JsonObject transmissionBindings = new JsonObject();
        transmissionBindings.addProperty("kenergyengineering:cable", "kenergyengineering:glass");
        transmissionBindings.addProperty("kenergyengineering:cable_quartz", "kenergyengineering:quartz");
        transmissionBindings.addProperty("kenergyengineering:cable_azure", "kenergyengineering:azure");
        transmissionBindings.addProperty("kenergyengineering:cable_star", "kenergyengineering:star");
        futures.add(save(cache, dataRoot.resolve("data_maps/block/transmission_tier.json"),
                dataMap(transmissionBindings)));

        // channel tier definition + bindings
        var channelTier = ChannelTiers.require(ChannelTiers.STANDARD);
        JsonObject channelJson = new JsonObject();
        channelJson.addProperty("item_stack_limit", channelTier.itemStackLimit());
        channelJson.addProperty("fluid_capacity", channelTier.fluidCapacity());
        channelJson.addProperty("energy_capacity", channelTier.energyCapacity());
        futures.add(save(cache, dataRoot.resolve("kenergyengineering/channel_tier/standard.json"), channelJson));
        JsonObject channelBindings = new JsonObject();
        channelBindings.addProperty("kenergyengineering:channel_item", "kenergyengineering:standard");
        channelBindings.addProperty("kenergyengineering:channel_fluid", "kenergyengineering:standard");
        channelBindings.addProperty("kenergyengineering:channel_energy", "kenergyengineering:standard");
        futures.add(save(cache, dataRoot.resolve("data_maps/block/channel_tier.json"), dataMap(channelBindings)));

        // coolant tier definitions
        for (String tier : List.of("basic", "standard", "premium")) {
            var coolant = CoolantTiers.get(KER.id(tier));
            JsonObject json = new JsonObject();
            json.addProperty("interval_seconds", coolant.intervalSeconds());
            json.addProperty("reduction_ticks", coolant.reductionTicks());
            json.addProperty("uses", coolant.uses());
            futures.add(save(cache, dataRoot.resolve("kenergyengineering/coolant_tier/" + tier + ".json"), json));
        }

        // upgrade definitions (new channels format) + item -> definition map
        JsonObject upgradeItemMap = new JsonObject();
        for (UpgradeSpec spec : upgradeSpecs()) {
            JsonObject json = upgradeJson(spec);
            futures.add(save(cache, dataRoot.resolve("kenergyengineering/upgrade/" + spec.name() + ".json"), json));
            String itemId = KER.MOD_ID + ":" + spec.name();
            upgradeItemMap.addProperty(itemId, itemId);
        }
        futures.add(save(cache, dataRoot.resolve("data_maps/item/upgrade.json"), dataMap(upgradeItemMap)));

        return CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new));
    }

    private static JsonObject dataMap(JsonObject values) {
        JsonObject root = new JsonObject();
        root.add("values", values);
        return root;
    }

    private JsonObject machineStatsJson(MachineStatSpec spec) {
        JsonObject json = new JsonObject();
        json.addProperty("energy_capacity", spec.energyCapacity());
        if (spec.energyPerTick() != null) json.addProperty("energy_per_tick", spec.energyPerTick());
        if (spec.generationPerTick() != null) json.addProperty("generation_per_tick", spec.generationPerTick());
        int rate = Math.max(spec.energyCapacity() / 200, 1);
        json.addProperty("energy_receive", rate);
        json.addProperty("energy_extract", rate);
        json.addProperty("item_receive", 8);
        json.addProperty("item_extract", 8);
        json.addProperty("fluid_receive", 100);
        json.addProperty("fluid_extract", 100);
        if (spec.fluidCapacity() != null) json.addProperty("fluid_capacity", spec.fluidCapacity());
        json.addProperty("max_batch", 19);
        json.addProperty("range_cap", spec.rangeCap());
        return json;
    }

    private static JsonObject upgradeJson(UpgradeSpec spec) {
        JsonObject root = new JsonObject();
        root.addProperty("enabled", true);
        root.addProperty("category", spec.category());
        root.addProperty("family", spec.family());
        root.addProperty("tier", spec.tier());
        root.addProperty("max_per_machine", spec.maxPerMachine());

        JsonObject effect = new JsonObject();
        if (!spec.channels().isEmpty()) {
            JsonObject channels = new JsonObject();
            for (Map.Entry<String, Double> entry : spec.channels().entrySet()) {
                channels.addProperty("kenergyengineering:" + entry.getKey(), entry.getValue());
            }
            effect.add("channels", channels);
        }
        root.add("effect", effect);

        JsonArray only = new JsonArray();
        spec.onlyMachines().forEach(only::add);
        root.add("only_machines", only);
        JsonArray exclude = new JsonArray();
        spec.excludeMachines().forEach(exclude::add);
        root.add("exclude_machines", exclude);

        JsonArray behaviors = new JsonArray();
        for (BehaviorSpec behavior : spec.behaviors()) {
            JsonObject b = new JsonObject();
            if (behavior.paramsJson() != null && !behavior.paramsJson().isBlank()) {
                b.add("params", JsonParser.parseString(behavior.paramsJson()));
            }
            b.addProperty("type", "kenergyengineering:" + behavior.type());
            behaviors.add(b);
        }
        root.add("behaviors", behaviors);
        return root;
    }

    private static CompletableFuture<?> save(CachedOutput cache, Path path, JsonElement json) {
        return DataProvider.saveStable(cache, json, path);
    }

    private static Map<String, Double> channels(Object... pairs) {
        Map<String, Double> out = new LinkedHashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            out.put((String) pairs[i], ((Number) pairs[i + 1]).doubleValue());
        }
        return out;
    }

    private static BehaviorSpec behavior(String type) {
        return new BehaviorSpec(type, null);
    }

    private static BehaviorSpec behavior(String type, String paramsJson) {
        return new BehaviorSpec(type, paramsJson);
    }

    private static List<String> list(String... values) {
        return List.of(values);
    }

    private static List<MachineStatSpec> machineSpecs() {
        return List.of(
                new MachineStatSpec("kenergyengineering:machine_beacon_simulator", 20_000, 300, null, null, 64),
                new MachineStatSpec("kenergyengineering:engine_biomass", 80_000, null, 80, null, 1),
                new MachineStatSpec("kenergyengineering:machine_block_breaker", 20_000, 10, null, null, 1),
                new MachineStatSpec("kenergyengineering:machine_block_former", 20_000, 10, null, null, 1),
                new MachineStatSpec("kenergyengineering:energy_cell", 1_000_000, 100, null, null, 1),
                new MachineStatSpec("kenergyengineering:machine_compressor", 20_000, 15, null, null, 1),
                new MachineStatSpec("kenergyengineering:machine_matter_condenser", 20_000, 30, null, 1_000, 1),
                new MachineStatSpec("kenergyengineering:machine_cooler", 20_000, 10, null, null, 1),
                new MachineStatSpec("kenergyengineering:creative_energy_cell", Integer.MAX_VALUE, null, null, null, 1),
                new MachineStatSpec("kenergyengineering:machine_enchantment_flusher", 20_000, 100, null, 4_000, 1),
                new MachineStatSpec("kenergyengineering:engine_extraction", 60_000, null, 30, null, 1),
                new MachineStatSpec("kenergyengineering:machine_farm_manager", 20_000, 10, null, null, 9),
                new MachineStatSpec("kenergyengineering:machine_smelter", 20_000, 15, null, 4_000, 1),
                new MachineStatSpec("kenergyengineering:machine_induction_furnace", 20_000, 15, null, null, 1),
                new MachineStatSpec("kenergyengineering:engine_metal", 80_000, null, 80, null, 1),
                new MachineStatSpec("kenergyengineering:machine_mob_ripper", 20_000, 15, null, null, 9),
                new MachineStatSpec("kenergyengineering:machine_psionicant", 20_000, 15, null, null, 1),
                new MachineStatSpec("kenergyengineering:machine_pulverizer", 20_000, 15, null, null, 1),
                new MachineStatSpec("kenergyengineering:machine_quarry", 20_000, 10, null, 4_000, 16),
                new MachineStatSpec("kenergyengineering:machine_refiner", 20_000, 15, null, 6_000, 1),
                new MachineStatSpec("kenergyengineering:engine_solar", 80_000, null, 10, null, 1));
    }

    private static List<UpgradeSpec> upgradeSpecs() {
        return List.of(
                new UpgradeSpec("speed_levelup", "modifier", "speed", 1, 6,
                        channels("speed", 1), List.of(), List.of(), List.of()),
                new UpgradeSpec("speed_levelup_2", "modifier", "speed", 2, 6,
                        channels("speed", 2), List.of(), List.of(), List.of()),
                new UpgradeSpec("speed_levelup_3", "modifier", "speed", 3, 6,
                        channels("speed", 3), List.of(), List.of(), List.of()),
                new UpgradeSpec("efficiency_levelup", "modifier", "efficiency", 1, 6,
                        channels("power", 0.9), List.of(), List.of(), List.of()),
                new UpgradeSpec("efficiency_levelup_2", "modifier", "efficiency", 2, 6,
                        channels("power", 0.8), List.of(), List.of(), List.of()),
                new UpgradeSpec("efficiency_levelup_3", "modifier", "efficiency", 3, 6,
                        channels("power", 0.75), List.of(), List.of(), List.of()),
                new UpgradeSpec("duration_levelup", "modifier", "duration", 1, 6,
                        channels("duration", 0.9), List.of(), List.of(), List.of()),
                new UpgradeSpec("duration_levelup_2", "modifier", "duration", 2, 6,
                        channels("duration", 0.8), List.of(), List.of(), List.of()),
                new UpgradeSpec("duration_levelup_3", "modifier", "duration", 3, 6,
                        channels("duration", 0.7), List.of(), List.of(), List.of()),
                new UpgradeSpec("parallel_levelup", "modifier", "parallel", 1, 6,
                        channels("batch", 1), List.of(), List.of(), List.of()),
                new UpgradeSpec("parallel_levelup_2", "modifier", "parallel", 2, 6,
                        channels("batch", 2), List.of(), List.of(), List.of()),
                new UpgradeSpec("parallel_levelup_3", "modifier", "parallel", 3, 6,
                        channels("batch", 3), List.of(), List.of(), List.of()),
                new UpgradeSpec("energy_expand_levelup", "modifier", "energy_expand", 1, 6,
                        channels("energy_capacity", 2), List.of(), List.of(), List.of()),
                new UpgradeSpec("energy_expand_levelup_2", "modifier", "energy_expand", 2, 6,
                        channels("energy_capacity", 4), List.of(), List.of(), List.of()),
                new UpgradeSpec("energy_expand_levelup_3", "modifier", "energy_expand", 3, 6,
                        channels("energy_capacity", 8), List.of(), List.of(), List.of()),
                new UpgradeSpec("fluid_expand_levelup", "modifier", "fluid_expand", 1, 6,
                        channels("fluid_capacity", 2), List.of(), List.of(), List.of()),
                new UpgradeSpec("fluid_expand_levelup_2", "modifier", "fluid_expand", 2, 6,
                        channels("fluid_capacity", 4), List.of(), List.of(), List.of()),
                new UpgradeSpec("fluid_expand_levelup_3", "modifier", "fluid_expand", 3, 6,
                        channels("fluid_capacity", 8), List.of(), List.of(), List.of()),
                new UpgradeSpec("augmented_levelup", "tier", "core", 1, 1,
                        channels("power", 2), List.of(), list("BEACON"), List.of()),
                new UpgradeSpec("powered_levelup", "tier", "core", 2, 1,
                        channels("power", 3), List.of(), list("BEACON"), List.of()),
                new UpgradeSpec("relic_levelup", "tier", "core", 3, 1,
                        channels("power", 4), List.of(), list("BEACON"), List.of()),
                new UpgradeSpec("photosyn_levelup", "modifier", "photosyn", 1, 1,
                        channels("power", 0.8), list("MACHINE_PROCESS", "MACHINE_EFFECT"), List.of(),
                        List.of(behavior("photosyn", "{\"fe\":10}"))),
                new UpgradeSpec("range_levelup", "modifier", "range", 1, 6,
                        Map.of(), List.of(), List.of(),
                        List.of(behavior("range_cap_multiplier", "{\"multiplier\":2}"))),
                new UpgradeSpec("stream_levelup", "modifier", "stream", 1, 6,
                        Map.of(), List.of(), List.of(), List.of(behavior("unlimited_energy_transfer"))),
                new UpgradeSpec("blast_levelup", "specialization", "blast", 1, 1,
                        Map.of(), list("FURNACE"), List.of(),
                        List.of(behavior("recipe_mode", "{\"mode\":1}"))),
                new UpgradeSpec("smoke_levelup", "specialization", "smoke", 1, 1,
                        Map.of(), list("FURNACE"), List.of(),
                        List.of(behavior("recipe_mode", "{\"mode\":2}"))),
                new UpgradeSpec("knowledge_levelup", "specialization", "knowledge", 1, 1,
                        Map.of(), list("FURNACE"), List.of(), List.of(behavior("knowledge"))),
                new UpgradeSpec("potion_levelup", "specialization", "potion", 1, 1,
                        Map.of(), list("BEACON"), List.of(),
                        List.of(behavior("potion_amplifier", "{\"amplifier\":1}"))),
                new UpgradeSpec("press_levelup", "specialization", "press", 1, 1,
                        Map.of(), List.of(), List.of(),
                        List.of(behavior("byproduct_press", "{\"chance\":0.5,\"count\":3}"))),
                new UpgradeSpec("filter_levelup", "specialization", "filter", 1, 1,
                        Map.of(), List.of(), List.of(),
                        List.of(behavior("byproduct_filter", "{\"chance\":2.0}"))),
                new UpgradeSpec("resprout_levelup", "specialization", "resprout", 1, 1,
                        Map.of(), List.of(), List.of(),
                        List.of(behavior("farm_reseed", "{\"chance\":0.25}"))),
                new UpgradeSpec("oddgrowth_levelup", "specialization", "oddgrowth", 1, 1,
                        Map.of(), List.of(), List.of(),
                        List.of(behavior("farm_odd_growth", "{\"age_steps\":1,\"targets\":1}"))),
                new UpgradeSpec("ice_levelup", "specialization", "ice", 1, 1,
                        Map.of(), list("QUARRY"), List.of(), List.of(behavior("quarry_ice"))),
                new UpgradeSpec("magma_levelup", "specialization", "magma", 1, 1,
                        Map.of(), list("QUARRY"), List.of(), List.of(behavior("quarry_magma"))),
                new UpgradeSpec("mineral_levelup", "specialization", "mineral", 1, 1,
                        Map.of(), list("QUARRY"), List.of(), List.of(behavior("quarry_mineral"))));
    }
}
