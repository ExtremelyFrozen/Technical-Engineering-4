package com.modularmc.kenergy.common.data;

import com.modularmc.kenergy.KER;
import com.modularmc.kenergy.api.recipe.EngineFuelRecipe;
import com.modularmc.kenergy.api.recipe.EngineFuelRecipeSerializer;
import com.modularmc.kenergy.api.recipe.FormsCombinedRecipe;
import com.modularmc.kenergy.api.recipe.FormsCombinedRecipeSerializer;
import com.modularmc.kenergy.api.recipe.RecipeTypeCm;
import com.modularmc.kenergy.api.recipe.VirtualMiningRecipe;
import com.modularmc.kenergy.api.recipe.VirtualMiningRecipeSerializer;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class KERRecipeTypes {

    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, KER.MOD_ID);
    public static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, KER.MOD_ID);

    public static final DeferredHolder<RecipeSerializer<?>, FormsCombinedRecipeSerializer<FormsCombinedRecipe>> PULVERIZER_S;
    public static final DeferredHolder<RecipeSerializer<?>, FormsCombinedRecipeSerializer<FormsCombinedRecipe>> COMPRESSOR_S;
    public static final DeferredHolder<RecipeSerializer<?>, FormsCombinedRecipeSerializer<FormsCombinedRecipe>> PSIONICANT_S;
    public static final DeferredHolder<RecipeSerializer<?>, FormsCombinedRecipeSerializer<FormsCombinedRecipe>> INDUCTION_FURNACE_S;
    public static final DeferredHolder<RecipeSerializer<?>, FormsCombinedRecipeSerializer<FormsCombinedRecipe>> REFINER_S;

    public static final DeferredHolder<RecipeType<?>, RecipeType<FormsCombinedRecipe>> PULVERIZER_T;
    public static final DeferredHolder<RecipeType<?>, RecipeType<FormsCombinedRecipe>> COMPRESSOR_T;
    public static final DeferredHolder<RecipeType<?>, RecipeType<FormsCombinedRecipe>> PSIONICANT_T;
    public static final DeferredHolder<RecipeType<?>, RecipeType<FormsCombinedRecipe>> INDUCTION_FURNACE_T;
    public static final DeferredHolder<RecipeType<?>, RecipeType<FormsCombinedRecipe>> REFINER_T;

    public static final DeferredHolder<RecipeSerializer<?>, EngineFuelRecipeSerializer> ENGINE_FUEL_S;
    public static final DeferredHolder<RecipeType<?>, RecipeType<EngineFuelRecipe>> ENGINE_FUEL_T;
    public static final DeferredHolder<RecipeSerializer<?>, VirtualMiningRecipeSerializer> VIRTUAL_MINING_S;
    public static final DeferredHolder<RecipeType<?>, RecipeType<VirtualMiningRecipe>> VIRTUAL_MINING_T;

    static {
        PULVERIZER_T = TYPES.register("pulverizer", () -> new RecipeTypeCm<>("pulverizer"));
        COMPRESSOR_T = TYPES.register("compressor", () -> new RecipeTypeCm<>("compressor"));
        PSIONICANT_T = TYPES.register("psionicant", () -> new RecipeTypeCm<>("psionicant"));
        INDUCTION_FURNACE_T = TYPES.register("induction_furnace", () -> new RecipeTypeCm<>("induction_furnace"));
        REFINER_T = TYPES.register("refiner", () -> new RecipeTypeCm<>("refiner"));
        ENGINE_FUEL_T = TYPES.register("engine_fuel", () -> new RecipeTypeCm<>("engine_fuel"));
        VIRTUAL_MINING_T = TYPES.register("virtual_mining", () -> new RecipeTypeCm<>("virtual_mining"));

        PULVERIZER_S = SERIALIZERS.register("pulverizer", () -> new FormsCombinedRecipeSerializer<>(FormsCombinedRecipe::new, PULVERIZER_T::get, 1, 4));
        COMPRESSOR_S = SERIALIZERS.register("compressor", () -> new FormsCombinedRecipeSerializer<>(FormsCombinedRecipe::new, COMPRESSOR_T::get, 2, 1));
        PSIONICANT_S = SERIALIZERS.register("psionicant", () -> new FormsCombinedRecipeSerializer<>(FormsCombinedRecipe::new, PSIONICANT_T::get, 2, 1));
        INDUCTION_FURNACE_S = SERIALIZERS.register("induction_furnace", () -> new FormsCombinedRecipeSerializer<>(FormsCombinedRecipe::new, INDUCTION_FURNACE_T::get, 3, 1));
        REFINER_S = SERIALIZERS.register("refiner", () -> new FormsCombinedRecipeSerializer<>(FormsCombinedRecipe::new, REFINER_T::get, 2, 2));
        ENGINE_FUEL_S = SERIALIZERS.register("engine_fuel", EngineFuelRecipeSerializer::new);
        VIRTUAL_MINING_S = SERIALIZERS.register("virtual_mining", VirtualMiningRecipeSerializer::new);
    }

    public static void init() {}
}
