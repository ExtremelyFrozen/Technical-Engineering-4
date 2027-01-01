// -*- coding: utf-8 -*-
package com.modularmc.ker.client;

import com.modularmc.ker.KER;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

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
@EventBusSubscriber(modid = KER.MOD_ID, value = Dist.CLIENT)
public class KERClientSetup {

    // 26.4.1：线缆/管道动态模型类型改由客户端注册表 NeoForgeClientRegistries.BLOCK_STATE_MODEL_TYPE 登记，
    // 见 KERClient（@Mod(dist = Dist.CLIENT)）。

    /**
     * 在客户端首次资源重载开始前注册 GuideME 指南。
     * <p>
     * FMLClientSetupEvent 由首次资源重载中的模组加载阶段并行触发，晚于 GuideME 重载监听的 prepare，
     * 会导致指南的页面表为空；这里在 Minecraft 构造期间的模组事件总线上提前注册。
     */
    @SubscribeEvent
    public static void onRegisterClientReloadListeners(AddClientReloadListenersEvent event) {
        if (ModList.get().isLoaded("guideme")) {
            com.modularmc.ker.client.guide.KERGuideMeClient.init();
        }
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        // Initialize the client recipe cache that receives RecipesReceivedEvent
        // from the NeoForge game bus. This cache provides KER machine recipes
        // to the JEI plugin without requiring an integrated server.
        KERClientRecipeCache.init();
        // 配方歧义扫描也在客户端配方同步完成后运行。
        KERRecipeAudit.init();

        // 配置界面入口：NeoForge 自带的 ConfigurationScreen 靠 IConfigScreenFactory 扩展点被发现，
        // 不注册则 Mods 界面不显示 Config 按钮；注册留在客户端源集，专用服务器不会加载这些类型。
        ModList.get().getModContainerById(KER.MOD_ID).ifPresent(container -> container
                .registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new));
    }
}
