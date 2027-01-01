package com.modularmc.ker.client.fluid;

import com.modularmc.ker.KER;
import com.modularmc.ker.common.data.KERFluids;

import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.minecraft.client.color.block.BlockTintSource;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Registers client-side FluidModel instances for all KER fluids.
 * Maps each fluid to its texture at block/fluid/<name> and block/fluid/<name>_flowing.
 * <p>
 * 26.4.1：流体静态/流动状态合并为单 Fluid 实例，注册事件也改为每个 Fluid 注册一次模型。
 */
@EventBusSubscriber(modid = KER.MOD_ID, value = Dist.CLIENT)
public class FluidModelRenderer {

    private static final BlockTintSource NO_TINT = state -> -1;

    @SubscribeEvent
    public static void onRegisterFluidModels(RegisterFluidModelsEvent event) {
        registerFluid(event, KERFluids.LIQUID_ROYAL_JELLY, "liquid_royal_jelly");
        registerFluid(event, KERFluids.LIQUID_SPICY_JELLY, "liquid_spicy_jelly");
        registerFluid(event, KERFluids.LIQUID_HONEY, "liquid_honey");
        registerFluid(event, KERFluids.LIQUID_XP, "liquid_xp");
        registerFluid(event, KERFluids.LIQUID_BIZARRERIE, "liquid_bizarrerie");
    }

    private static void registerFluid(RegisterFluidModelsEvent event,
                                      DeferredHolder<Fluid, ?> fluid,
                                      String baseName) {
        Material still = new Material(KER.id("block/fluid/" + baseName));
        Material flowingMat = new Material(KER.id("block/fluid/" + baseName + "_flowing"));
        var unbaked = new FluidModel.Unbaked(still, flowingMat, still, NO_TINT);
        event.register(fluid, unbaked);
    }
}
