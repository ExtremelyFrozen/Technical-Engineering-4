package com.modularmc.kenergy.client;

import com.modularmc.kenergy.KER;
import com.modularmc.kenergy.api.blockentity.CmMachineBlockEntity;
import com.modularmc.kenergy.api.transmission.CableRenderState;
import com.modularmc.kenergy.client.guide.KERGuideMeClient;
import com.modularmc.kenergy.client.model.CableBakedModel;
import com.modularmc.kenergy.client.model.CableModelParts;
import com.modularmc.kenergy.client.renderer.RangeDisplayBER;
import com.modularmc.kenergy.common.data.KERBlockEntities;

import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

import java.util.Map;

/**
 * Client setup handler that initializes client-only subsystems.
 * <p>
 * Must be in the {@code client} source set so it can reference client-only
 * classes without classloading issues on dedicated servers.
 */
@EventBusSubscriber(modid = KER.MOD_ID, value = Dist.CLIENT)
public class KERClientSetup {

    /**
     * 在客户端首次资源重载开始前注册 GuideME 指南。
     * <p>
     * FMLClientSetupEvent 由首次资源重载中的模组加载阶段并行触发，晚于 GuideME 重载监听的 prepare，
     * 会导致指南的页面表为空；这里在 Minecraft 构造期间的模组事件总线上提前注册。
     */
    @SubscribeEvent
    public static void onRegisterClientReloadListeners(RegisterClientReloadListenersEvent event) {
        if (ModList.get().isLoaded("guideme")) {
            KERGuideMeClient.init();
        }
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        // 初始化客户端配方缓存，经 NeoForge 事件总线接收服务端同步的机器配方，供 JEI 在无集成服务器时使用。
        KERClientRecipeCache.init();
        // 配方歧义扫描也在客户端配方同步完成后运行。
        KERRecipeAudit.init();

        // 配置界面入口：NeoForge 自带的 ConfigurationScreen 靠 IConfigScreenFactory 扩展点被发现，
        // 不注册则 FML 的 Mods 界面与 Mod Menu 都不显示 Config 按钮（两者读同一扩展点）。
        // 注册留在客户端源集，专用服务器不会加载这些客户端类型。
        ModList.get().getModContainerById(KER.MOD_ID).ifPresent(container -> container
                .registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new));

        // 范围显示：为范围机器注册统一 BER；rangeVisible 开启且 getRangeBoxes() 非空时绘制，否则不绘制。
        // BlockEntityEntry extends DeferredHolder：get() 返回 BlockEntityType<T>
        event.enqueueWork(() -> {
            BlockEntityRendererProvider<CmMachineBlockEntity> provider = RangeDisplayBER::new;
            BlockEntityRenderers.register(KERBlockEntities.BEACON.get(), provider);
            BlockEntityRenderers.register(KERBlockEntities.MOB_RIP.get(), provider);
            BlockEntityRenderers.register(KERBlockEntities.FARM.get(), provider);
            BlockEntityRenderers.register(KERBlockEntities.QUARRY.get(), provider);
            BlockEntityRenderers.register(KERBlockEntities.BLOCK_BREAKER.get(), provider);
            BlockEntityRenderers.register(KERBlockEntities.BLOCK_FORMER.get(), provider);
            BlockEntityRenderers.register(KERBlockEntities.COOLER.get(), provider);
        });
    }

    @SubscribeEvent
    public static void onRegisterAdditionalModels(ModelEvent.RegisterAdditional event) {
        // GuideME 的 dispatch 不会自动登记各册 itemSettings 中的 itemModel，
        // 需通过 RegisterAdditional 显式注册，否则只能得到 missing 模型。
        if (ModList.get().isLoaded("guideme")) {
            event.register(new ModelResourceLocation(KERGuideMeClient.GUIDE_ITEM_MODEL, "standalone"));
        }
        // 线缆/管道的连接零件以 standalone 模型登记，动态 BakedModel 按 ModelData 拼装。
        CableModelParts.register(event);
    }

    @SubscribeEvent
    public static void onModifyBakingResult(ModelEvent.ModifyBakingResult event) {
        Map<ModelResourceLocation, BakedModel> models = event.getModels();
        for (String name : CableRenderState.VARIANTS) {
            CableModelParts parts = CableModelParts.build(models, name);
            if (parts == null) {
                continue;
            }
            Block block = BuiltInRegistries.BLOCK.getOptional(KER.id(name)).orElse(null);
            if (block == null) {
                continue;
            }
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                ModelResourceLocation key = BlockModelShaper.stateToModelLocation(state);
                BakedModel original = models.get(key);
                if (original == null || original instanceof CableBakedModel) {
                    continue;
                }
                models.put(key, new CableBakedModel(original, parts));
            }
        }
    }
}
