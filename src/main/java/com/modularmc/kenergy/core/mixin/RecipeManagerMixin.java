package com.modularmc.kenergy.core.mixin;

import com.modularmc.kenergy.common.data.MachineRecipeFilter;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.crafting.RecipeManager;

import com.google.gson.JsonElement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

/**
 * NeoForge 1.21.1 没有 {@code ModifyRecipeJsonsEvent}，在 RecipeManager 解析配方 JSON 前
 * 移除产出已禁用机器的配方，行为和 26.1.2 的加载期过滤一致。
 */
@Mixin(RecipeManager.class)
public abstract class RecipeManagerMixin {

    @Inject(method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
            at = @At("HEAD"))
    private void kenergyengineering$filterDisabledMachineRecipes(Map<ResourceLocation, JsonElement> recipeJsons,
                                                                 ResourceManager resourceManager, ProfilerFiller profiler, CallbackInfo ci) {
        MachineRecipeFilter.filterRecipeJsons(recipeJsons);
    }
}
