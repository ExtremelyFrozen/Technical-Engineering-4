package com.modularmc.ker.api.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;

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
public final class VirtualMiningRecipeSerializer {

    public static final MapCodec<VirtualMiningRecipe.ItemOutput> ITEM_OUTPUT_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC.fieldOf("item").forGetter(VirtualMiningRecipe.ItemOutput::ingredient),
            Codec.INT.optionalFieldOf("count", 1).forGetter(VirtualMiningRecipe.ItemOutput::count),
            Codec.DOUBLE.optionalFieldOf("chance", 1.0).forGetter(VirtualMiningRecipe.ItemOutput::chance))
            .apply(instance, VirtualMiningRecipe.ItemOutput::new));

    public static final MapCodec<VirtualMiningRecipe.FluidOutput> FLUID_OUTPUT_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Identifier.CODEC.fieldOf("fluid").forGetter(VirtualMiningRecipe.FluidOutput::fluid),
            Codec.INT.optionalFieldOf("amount", 1000).forGetter(VirtualMiningRecipe.FluidOutput::amount),
            Codec.DOUBLE.optionalFieldOf("chance", 1.0).forGetter(VirtualMiningRecipe.FluidOutput::chance))
            .apply(instance, VirtualMiningRecipe.FluidOutput::new));

    public static final MapCodec<VirtualMiningRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC.fieldOf("upgrade").forGetter(VirtualMiningRecipe::upgrade),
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
                    Identifier.parse(ByteBufCodecs.STRING_UTF8.decode(buf)),
                    buf.readVarInt(),
                    buf.readDouble()));

    public static final StreamCodec<RegistryFriendlyByteBuf, VirtualMiningRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, VirtualMiningRecipe::upgrade,
            ByteBufCodecs.collection(ArrayList::new, ITEM_OUTPUT_STREAM), VirtualMiningRecipe::itemOutputs,
            ByteBufCodecs.collection(ArrayList::new, FLUID_OUTPUT_STREAM), VirtualMiningRecipe::fluidOutputs,
            ByteBufCodecs.VAR_INT, VirtualMiningRecipe::priority,
            VirtualMiningRecipe::new);

    private VirtualMiningRecipeSerializer() {}
}