// -*- coding: utf-8 -*-
package com.modularmc.ten.client;

import com.modularmc.ten.TEN;
import com.modularmc.ten.client.renderer.RangeDisplayBER;
import com.modularmc.ten.common.data.TENBlockEntities;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

/**
 * Client setup handler that initializes client-only subsystems.
 * <p>
 * Must be in the {@code client} source set so it can reference client-only
 * classes without classloading issues on dedicated servers.
 * <p>
 * Uses {@code value = Dist.CLIENT} to restrict registration to the
 * physical client side. In NeoForge 26.1, {@code @EventBusSubscriber}
 * with a distribution value registers for both mod bus and game bus
 * events on that side.
 */
@EventBusSubscriber(modid = TEN.MOD_ID, value = Dist.CLIENT)
public class TENClientSetup {

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        // Initialize the client recipe cache that receives RecipesReceivedEvent
        // from the NeoForge game bus. This cache provides TEN machine recipes
        // to the JEI plugin without requiring an integrated server.
        TENClientRecipeCache.init();

        // 注册范围显示（Range Display）客户端渲染器到所有有工作生效范围的机器
        registerRangeDisplayRenderers();

        // 指南书客户端注册：GuideME 缺席时不加载相关类
        if (net.neoforged.fml.ModList.get().isLoaded("guideme")) {
            com.modularmc.ten.client.guide.TENGuideMeClient.init();
        }
    }

    /**
     * 为 7 台有工作生效范围的机器注册客户端 BlockEntityRenderer（RangeDisplayBER），
     * 开启范围显示后用线框渲染工作范围（参考 just-dire-things）。
     */
    private static void registerRangeDisplayRenderers() {
        var rendererProvider = new RangeDisplayBER();
        BlockEntityRenderers.register(TENBlockEntities.BEACON.get(), c -> rendererProvider);
        BlockEntityRenderers.register(TENBlockEntities.MOB_RIP.get(), c -> rendererProvider);
        BlockEntityRenderers.register(TENBlockEntities.FARM.get(), c -> rendererProvider);
        BlockEntityRenderers.register(TENBlockEntities.QUARRY.get(), c -> rendererProvider);
        BlockEntityRenderers.register(TENBlockEntities.BLOCK_BREAKER.get(), c -> rendererProvider);
        BlockEntityRenderers.register(TENBlockEntities.BLOCK_FORMER.get(), c -> rendererProvider);
        BlockEntityRenderers.register(TENBlockEntities.COOLER.get(), c -> rendererProvider);
    }
}
