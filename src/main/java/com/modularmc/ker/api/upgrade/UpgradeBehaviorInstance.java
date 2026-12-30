package com.modularmc.ker.api.upgrade;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;

import java.util.Objects;

/**
 * 数据包升级定义中的一条特殊行为：行为类型 id + 参数对象。
 * <p>
 * 参数保持为 JSON 对象，由具体 {@link UpgradeBehaviorHandler} 在加载校验阶段解析，
 * 这样新增行为类型不需要改动核心 codec。
 */
public record UpgradeBehaviorInstance(Identifier type, JsonObject params) {

    private static final Codec<JsonObject> JSON_OBJECT = ExtraCodecs.JSON.flatXmap(
            element -> element.isJsonObject()
                    ? DataResult.success(element.getAsJsonObject())
                    : DataResult.error(() -> "Upgrade behavior params must be a JSON object"),
            DataResult::success);

    public static final Codec<UpgradeBehaviorInstance> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.fieldOf("type").forGetter(UpgradeBehaviorInstance::type),
            JSON_OBJECT.optionalFieldOf("params", new JsonObject()).forGetter(UpgradeBehaviorInstance::params))
            .apply(instance, UpgradeBehaviorInstance::new));

    public UpgradeBehaviorInstance {
        Objects.requireNonNull(type, "type");
        if (params == null) {
            params = new JsonObject();
        }
        if (!params.isJsonObject()) {
            throw new IllegalArgumentException("Upgrade behavior params must be a JSON object");
        }
        params = params.deepCopy();
    }

    public static UpgradeBehaviorInstance of(String type) {
        return new UpgradeBehaviorInstance(Identifier.parse(type), new JsonObject());
    }

    public static UpgradeBehaviorInstance of(String type, JsonObject params) {
        return new UpgradeBehaviorInstance(Identifier.parse(type), params);
    }
}