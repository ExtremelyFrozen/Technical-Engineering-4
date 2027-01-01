package com.modularmc.kenergy.api.machine;

import net.minecraft.resources.ResourceLocation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 机器挂载的受限自定义状态存储，供附属机器在钩子中保存少量持久化状态。
 * <p>
 * 键必须带命名空间；值限定为 int / double / boolean / String 四类可序列化标量，
 * 统一以字符串落盘（{@code custom_state}）。不暴露任意 NBT，避免附属写入不可控结构。
 */
public final class MachineStateStore {

    private final Map<ResourceLocation, String> values = new LinkedHashMap<>();
    private Runnable dirtyListener = () -> {};

    public MachineStateStore() {}

    public void setDirtyListener(Runnable dirtyListener) {
        this.dirtyListener = dirtyListener != null ? dirtyListener : () -> {};
    }

    private static ResourceLocation requireNamespaced(ResourceLocation key) {
        if (key == null || key.getNamespace().isBlank() || key.getPath().isBlank()) {
            throw new IllegalArgumentException("Custom machine state key must be a namespaced id");
        }
        return key;
    }

    public void putInt(ResourceLocation key, int value) {
        putRaw(requireNamespaced(key), Integer.toString(value));
    }

    public int getInt(ResourceLocation key, int fallback) {
        String raw = values.get(requireNamespaced(key));
        if (raw == null) return fallback;
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public void putDouble(ResourceLocation key, double value) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("Custom machine state double must be finite");
        }
        putRaw(requireNamespaced(key), Double.toString(value));
    }

    public double getDouble(ResourceLocation key, double fallback) {
        String raw = values.get(requireNamespaced(key));
        if (raw == null) return fallback;
        try {
            double value = Double.parseDouble(raw);
            return Double.isFinite(value) ? value : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public void putBoolean(ResourceLocation key, boolean value) {
        putRaw(requireNamespaced(key), Boolean.toString(value));
    }

    public boolean getBoolean(ResourceLocation key, boolean fallback) {
        String raw = values.get(requireNamespaced(key));
        return raw == null ? fallback : Boolean.parseBoolean(raw);
    }

    public void putString(ResourceLocation key, String value) {
        if (value == null) throw new IllegalArgumentException("Custom machine state string must not be null");
        putRaw(requireNamespaced(key), value);
    }

    public String getString(ResourceLocation key, String fallback) {
        String raw = values.get(requireNamespaced(key));
        return raw == null ? fallback : raw;
    }

    public boolean contains(ResourceLocation key) {
        return values.containsKey(requireNamespaced(key));
    }

    public void remove(ResourceLocation key) {
        if (values.remove(requireNamespaced(key)) != null) {
            dirtyListener.run();
        }
    }

    public void clear() {
        if (!values.isEmpty()) {
            values.clear();
            dirtyListener.run();
        }
    }

    private void putRaw(ResourceLocation key, String raw) {
        String previous = values.put(key, raw);
        if (!raw.equals(previous)) {
            dirtyListener.run();
        }
    }

    /** 序列化视图（只读），用于写盘与调试。 */
    public Map<String, String> snapshotForSave() {
        Map<String, String> out = new LinkedHashMap<>();
        values.forEach((id, value) -> out.put(id.toString(), value));
        return Collections.unmodifiableMap(out);
    }

    /** 从存档恢复；非法键直接跳过，避免坏档阻断机器加载。 */
    public void loadFromSave(Map<String, String> raw) {
        values.clear();
        if (raw == null) return;
        for (Map.Entry<String, String> entry : raw.entrySet()) {
            ResourceLocation key = ResourceLocation.tryParse(entry.getKey());
            if (key != null && entry.getValue() != null) {
                values.put(key, entry.getValue());
            }
        }
    }
}
