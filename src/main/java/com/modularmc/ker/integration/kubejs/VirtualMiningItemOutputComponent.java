package com.modularmc.ker.integration.kubejs;

import com.modularmc.ker.KER;
import com.modularmc.ker.api.recipe.VirtualMiningRecipe;
import com.modularmc.ker.api.recipe.VirtualMiningRecipeSerializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import dev.latvian.mods.kubejs.recipe.RecipeScriptContext;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponent;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponentType;
import dev.latvian.mods.kubejs.util.JsonUtils;
import dev.latvian.mods.rhino.type.TypeInfo;
import net.minecraft.resources.ResourceKey;

/**
 * 虚拟采掘的物品产出条目：直接复用
 * {@link VirtualMiningRecipeSerializer#ITEM_OUTPUT_CODEC}，JSON 形状
 * {@code {item, count, chance}} 与数据包完全一致。
 * <p>
 * 支持完整对象写法，也支持字符串简写：{@code 'minecraft:ice'}、{@code '2x #c:gems/diamond'}。
 */
public record VirtualMiningItemOutputComponent(ResourceKey<RecipeComponentType<?>> typeOverride)
        implements RecipeComponent<VirtualMiningRecipe.ItemOutput> {

    public static final ResourceKey<RecipeComponentType<?>> TYPE_KEY =
            RecipeComponentType.key(KER.id("virtual_mining_item_output"));

    public static final VirtualMiningItemOutputComponent INSTANCE = new VirtualMiningItemOutputComponent(TYPE_KEY);

    @Override
    public ResourceKey<RecipeComponentType<?>> type() {
        return typeOverride;
    }

    @Override
    public Codec<VirtualMiningRecipe.ItemOutput> codec() {
        return VirtualMiningRecipeSerializer.ITEM_OUTPUT_CODEC.codec();
    }

    @Override
    public TypeInfo typeInfo() {
        return TypeInfo.of(VirtualMiningRecipe.ItemOutput.class);
    }

    @Override
    public VirtualMiningRecipe.ItemOutput wrap(RecipeScriptContext cx, Object from) {
        if (from instanceof VirtualMiningRecipe.ItemOutput output) {
            return output;
        }
        if (from instanceof CharSequence text) {
            JsonObject json = parseShorthand(text.toString());
            return codec().parse(JsonOps.INSTANCE, json)
                    .getOrThrow(message -> new IllegalArgumentException(
                            "虚拟采掘物品产出无法解析：" + from + " —— " + message));
        }
        JsonElement json = JsonUtils.of(cx.cx(), from);
        return codec().parse(JsonOps.INSTANCE, json)
                .getOrThrow(message -> new IllegalArgumentException(
                        "虚拟采掘物品产出无法解析：" + from + " —— " + message));
    }

    private static JsonObject parseShorthand(String raw) {
        String text = raw.trim();
        int count = 1;
        int x = text.indexOf('x');
        if (x > 0) {
            try {
                count = Integer.parseInt(text.substring(0, x).trim());
                text = text.substring(x + 1).trim();
            } catch (NumberFormatException ignored) {
                // 前缀不是数字，按原样当作 item/tag id 处理
            }
        }
        JsonObject json = new JsonObject();
        json.addProperty("item", text);
        if (count != 1) {
            json.addProperty("count", count);
        }
        return json;
    }
}