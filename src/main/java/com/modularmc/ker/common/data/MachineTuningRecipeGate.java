package com.modularmc.ker.common.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.modularmc.ker.KER;

import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import java.io.Reader;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 在配方 JSON 解码之前读取 {@code machine_tuning} 数据包文件，缓存被数据包设为
 * {@code enabled=false} 的方块 id。
 * <p>
 * {@code ModifyRecipeJsonsEvent} 发生在 DataMap 正式 apply 之前，此时无法直接查询
 * {@code KERDataMaps}，因此用这个前置监听器给机器物品配方过滤器提供同一份启停状态。
 * 监听器通过依赖边排在原版 {@code RecipeManager} 之前执行。
 */
public final class MachineTuningRecipeGate extends SimplePreparableReloadListener<Set<Identifier>> {

    public static final MachineTuningRecipeGate INSTANCE = new MachineTuningRecipeGate();
    private static volatile Set<Identifier> disabledBlockIds = Set.of();

    private MachineTuningRecipeGate() {}

    public static boolean isDisabled(Identifier blockId) {
        return blockId != null && disabledBlockIds.contains(blockId);
    }

    public static void reset() {
        disabledBlockIds = Set.of();
    }

    @Override
    protected Set<Identifier> prepare(ResourceManager manager, ProfilerFiller profiler) {
        FileToIdConverter converter = FileToIdConverter.json("data_maps/block");
        Identifier targetMapId = KER.id("machine_tuning");
        Set<Identifier> disabled = new HashSet<>();
        Map<Identifier, List<Resource>> files = converter.listMatchingResourceStacks(manager);
        for (Map.Entry<Identifier, List<Resource>> entry : files.entrySet()) {
            if (!targetMapId.equals(converter.fileToId(entry.getKey()))) continue;
            for (Resource resource : entry.getValue()) {
                try (Reader reader = resource.openAsReader()) {
                    JsonElement parsed = JsonParser.parseReader(reader);
                    if (!parsed.isJsonObject()) continue;
                    JsonObject root = parsed.getAsJsonObject();
                    if (root.has("replace") && root.get("replace").getAsJsonPrimitive().isBoolean()
                            && root.get("replace").getAsBoolean()) {
                        disabled.clear();
                    }
                    JsonElement values = root.get("values");
                    if (values == null || !values.isJsonObject()) continue;
                    for (Map.Entry<String, JsonElement> valueEntry : values.getAsJsonObject().entrySet()) {
                        String blockKey = valueEntry.getKey();
                        if (blockKey.startsWith("#")) continue;
                        Identifier blockId = Identifier.tryParse(blockKey);
                        if (blockId == null) continue;
                        boolean enabled = true;
                        JsonElement value = valueEntry.getValue();
                        if (value.isJsonObject()) {
                            JsonElement enabledElement = value.getAsJsonObject().get("enabled");
                            if (enabledElement != null && enabledElement.isJsonPrimitive()
                                    && enabledElement.getAsJsonPrimitive().isBoolean()) {
                                enabled = enabledElement.getAsBoolean();
                            }
                        }
                        if (enabled) {
                            disabled.remove(blockId);
                        } else {
                            disabled.add(blockId);
                        }
                    }
                } catch (Exception e) {
                    KER.LOGGER.warn("Failed to read machine_tuning data map gate from {}", resource.sourcePackId(), e);
                }
            }
        }
        return Set.copyOf(disabled);
    }

    @Override
    protected void apply(Set<Identifier> preparations, ResourceManager manager, ProfilerFiller profiler) {
        disabledBlockIds = preparations == null ? Set.of() : Set.copyOf(preparations);
    }
}