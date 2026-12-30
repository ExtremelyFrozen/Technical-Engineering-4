package com.modularmc.ker.common.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.modularmc.ker.KER;
import com.modularmc.ker.api.data.MachineStats;

import com.mojang.serialization.JsonOps;

import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;

import java.io.Reader;
import java.util.List;
import java.util.Map;

/**
 * M3 新数据严格门禁：机器基础数值与档位绑定 DataMap 在加载期严格校验，
 * 单条非法直接抛错中断本次数据包重载（不静默跳过）。
 * <p>
 * 只覆盖 M3 新增数据；M2 的 machine_tuning / upgrade / compat_source 仍保留原有逐条容错。
 */
public final class M3StrictDataGate extends SimplePreparableReloadListener<Void> {

    public static final M3StrictDataGate INSTANCE = new M3StrictDataGate();

    private M3StrictDataGate() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(M3StrictDataGate::onRegisterReloadListeners);
    }

    private static void onRegisterReloadListeners(AddServerReloadListenersEvent event) {
        event.addListener(KER.id("m3_strict_data_gate"), INSTANCE);
    }

    @Override
    protected Void prepare(ResourceManager manager, ProfilerFiller profiler) {
        validateMachineStats(manager);
        validateIdentifierMap(manager, "data_maps/block", "transmission_tier");
        validateIdentifierMap(manager, "data_maps/block", "channel_tier");
        validateIdentifierMap(manager, "data_maps/item", "coolant_tier");
        return null;
    }

    private static void validateMachineStats(ResourceManager manager) {
        FileToIdConverter converter = FileToIdConverter.json("data_maps/block");
        for (Resource resource : resourcesFor(manager, converter, "machine_stats")) {
            JsonObject root = readObject(resource, "machine_stats");
            JsonElement values = root.get("values");
            if (values == null || !values.isJsonObject()) {
                throw new IllegalStateException("machine_stats data map must contain an object 'values': "
                        + resource.sourcePackId());
            }
            for (Map.Entry<String, JsonElement> entry : values.getAsJsonObject().entrySet()) {
                MachineStats.CODEC.parse(JsonOps.INSTANCE, entry.getValue())
                        .getOrThrow(message -> new IllegalStateException("Invalid machine_stats entry '"
                                + entry.getKey() + "' in pack " + resource.sourcePackId() + ": " + message));
            }
        }
    }

    private static void validateIdentifierMap(ResourceManager manager, String directory, String fileId) {
        FileToIdConverter converter = FileToIdConverter.json(directory);
        for (Resource resource : resourcesFor(manager, converter, fileId)) {
            JsonObject root = readObject(resource, fileId);
            JsonElement values = root.get("values");
            if (values == null || !values.isJsonObject()) {
                throw new IllegalStateException(fileId + " data map must contain an object 'values': "
                        + resource.sourcePackId());
            }
            for (Map.Entry<String, JsonElement> entry : values.getAsJsonObject().entrySet()) {
                String raw = entry.getValue().isJsonPrimitive() ? entry.getValue().getAsString() : null;
                if (raw == null || Identifier.tryParse(raw) == null) {
                    throw new IllegalStateException("Invalid " + fileId + " tier id for '" + entry.getKey()
                            + "' in pack " + resource.sourcePackId() + ": " + entry.getValue());
                }
            }
        }
    }

    private static JsonObject readObject(Resource resource, String label) {
        try (Reader reader = resource.openAsReader()) {
            JsonElement parsed = JsonParser.parseReader(reader);
            if (!parsed.isJsonObject()) {
                throw new IllegalStateException(label + " file root must be a JSON object: "
                        + resource.sourcePackId());
            }
            return parsed.getAsJsonObject();
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to parse " + label + " from pack " + resource.sourcePackId(), e);
        }
    }

    private static List<Resource> resourcesFor(ResourceManager manager, FileToIdConverter converter, String fileId) {
        Identifier targetId = KER.id(fileId);
        List<Resource> out = new java.util.ArrayList<>();
        Map<Identifier, List<Resource>> files = converter.listMatchingResourceStacks(manager);
        for (Map.Entry<Identifier, List<Resource>> entry : files.entrySet()) {
            if (targetId.equals(converter.fileToId(entry.getKey()))) {
                out.addAll(entry.getValue());
            }
        }
        return out;
    }

    @Override
    protected void apply(Void unused, ResourceManager manager, ProfilerFiller profiler) {
        // validation only
    }
}