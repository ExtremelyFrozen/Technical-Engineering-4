package com.modularmc.kenergy.api.recipe;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.List;

/**
 * {@link VirtualMiningRecipe} 的编解码器。JSON 形状：
 *
 * <pre>{@code
 * {
 *   "type": "kenergyengineering:virtual_mining",
 *   "upgrade": "kenergyengineering:ice_levelup",
 *   "outputs": [
 *     {"item": "minecraft:ice", "count": 1, "chance": 0.75},
 *     {"item": "minecraft:packed_ice", "chance": 0.1875},
 *     {"item": "minecraft:blue_ice", "chance": 0.0625}
 *   ],
 *   "fluids": [
 *     {"fluid": "minecraft:water", "amount": 1000, "chance": 1.0}
 *   ]
 * }
 * }</pre>
 */
public final class VirtualMiningRecipeSerializer implements RecipeSerializer<VirtualMiningRecipe> {

    /**
     * 1.21.1 的 Ingredient.CODEC 只接受对象/数组；这里同时接受与 26.1.2 相同的字符串写法，
     * 并允许 {@code "#namespace:path"} 形式的物品标签字符串。
     */
    public static final Codec<Ingredient> FLEXIBLE_INGREDIENT = Codec.either(Codec.STRING, Ingredient.CODEC)
            .xmap(either -> either.map(
                    VirtualMiningRecipeSerializer::parseIngredientString,
                    ingredient -> ingredient),
                    Either::right);

    private static Ingredient parseIngredientString(String raw) {
        String text = raw.trim();
        if (text.startsWith("#")) {
            ResourceLocation tagId = ResourceLocation.tryParse(text.substring(1));
            return tagId == null ? Ingredient.EMPTY : Ingredient.of(TagKey.create(Registries.ITEM, tagId));
        }
        ResourceLocation id = ResourceLocation.tryParse(text);
        return id == null ? Ingredient.EMPTY : BuiltInRegistries.ITEM.getOptional(id).map(Ingredient::of).orElse(Ingredient.EMPTY);
    }

    public static final MapCodec<VirtualMiningRecipe.ItemOutput> ITEM_OUTPUT_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            FLEXIBLE_INGREDIENT.fieldOf("item").forGetter(VirtualMiningRecipe.ItemOutput::ingredient),
            Codec.INT.optionalFieldOf("count", 1).forGetter(VirtualMiningRecipe.ItemOutput::count),
            Codec.DOUBLE.optionalFieldOf("chance", 1.0).forGetter(VirtualMiningRecipe.ItemOutput::chance))
            .apply(instance, VirtualMiningRecipe.ItemOutput::new));

    public static final MapCodec<VirtualMiningRecipe.FluidOutput> FLUID_OUTPUT_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("fluid").forGetter(VirtualMiningRecipe.FluidOutput::fluid),
            Codec.INT.optionalFieldOf("amount", 1000).forGetter(VirtualMiningRecipe.FluidOutput::amount),
            Codec.DOUBLE.optionalFieldOf("chance", 1.0).forGetter(VirtualMiningRecipe.FluidOutput::chance))
            .apply(instance, VirtualMiningRecipe.FluidOutput::new));

    public static final MapCodec<VirtualMiningRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            FLEXIBLE_INGREDIENT.fieldOf("upgrade").forGetter(VirtualMiningRecipe::upgrade),
            ITEM_OUTPUT_CODEC.codec().listOf().optionalFieldOf("outputs", List.of()).forGetter(VirtualMiningRecipe::itemOutputs),
            FLUID_OUTPUT_CODEC.codec().listOf().optionalFieldOf("fluids", List.of()).forGetter(VirtualMiningRecipe::fluidOutputs),
            Codec.INT.optionalFieldOf("priority", 0).forGetter(VirtualMiningRecipe::priority))
            .apply(instance, VirtualMiningRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, VirtualMiningRecipe.ItemOutput> ITEM_OUTPUT_STREAM = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, VirtualMiningRecipe.ItemOutput::ingredient,
            ByteBufCodecs.VAR_INT, VirtualMiningRecipe.ItemOutput::count,
            ByteBufCodecs.DOUBLE, VirtualMiningRecipe.ItemOutput::chance,
            VirtualMiningRecipe.ItemOutput::new);

    public static final StreamCodec<RegistryFriendlyByteBuf, VirtualMiningRecipe.FluidOutput> FLUID_OUTPUT_STREAM = StreamCodec.of(
            (buf, output) -> {
                ByteBufCodecs.STRING_UTF8.encode(buf, output.fluid().toString());
                buf.writeVarInt(output.amount());
                buf.writeDouble(output.chance());
            },
            buf -> new VirtualMiningRecipe.FluidOutput(
                    ResourceLocation.parse(ByteBufCodecs.STRING_UTF8.decode(buf)),
                    buf.readVarInt(),
                    buf.readDouble()));

    public static final StreamCodec<RegistryFriendlyByteBuf, VirtualMiningRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, VirtualMiningRecipe::upgrade,
            ByteBufCodecs.collection(ArrayList::new, ITEM_OUTPUT_STREAM), VirtualMiningRecipe::itemOutputs,
            ByteBufCodecs.collection(ArrayList::new, FLUID_OUTPUT_STREAM), VirtualMiningRecipe::fluidOutputs,
            ByteBufCodecs.VAR_INT, VirtualMiningRecipe::priority,
            VirtualMiningRecipe::new);

    @Override
    public MapCodec<VirtualMiningRecipe> codec() {
        return CODEC;
    }

    @Override
    public StreamCodec<RegistryFriendlyByteBuf, VirtualMiningRecipe> streamCodec() {
        return STREAM_CODEC;
    }
}
