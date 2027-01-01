package com.modularmc.ker.client;

import com.modularmc.ker.KER;
import com.modularmc.ker.client.model.TransmitterBlockStateModel;
import com.modularmc.ker.client.renderer.RangeDisplayBER;
import com.modularmc.ker.common.data.KERBlockEntities;
import com.mojang.serialization.MapCodec;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.model.block.CustomUnbakedBlockStateModel;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.client.registries.NeoForgeClientRegistries;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 客户端侧 {@code @Mod} 入口：只负责把客户端专属注册表挂到模组事件总线。
 * <p>
 * 26.4.1 起自定义 blockstate 模型类型通过 {@link NeoForgeClientRegistries.Keys#BLOCK_STATE_MODEL_TYPE}
 * 注册（原 {@code RegisterBlockStateModels} 事件已移除），blockstate JSON 仍以
 * {@code "type": "kenergyengineering:transmitter"} 引用。
 * <p>
 * 方块实体渲染器也从静态 {@code BlockEntityRenderers.register} 改为客户端注册表
 * {@code ClientRegistries.BLOCK_ENTITY_RENDERER}（条目名必须与 BlockEntityType 同名）。
 */
@Mod(value = KER.MOD_ID, dist = Dist.CLIENT)
public class KERClient {

    private static final DeferredRegister<MapCodec<? extends CustomUnbakedBlockStateModel>> BLOCK_STATE_MODEL_TYPES =
            DeferredRegister.create(NeoForgeClientRegistries.Keys.BLOCK_STATE_MODEL_TYPE, KER.MOD_ID);

    private static final DependentDeferredRegister.BlockEntityRenderers BLOCK_ENTITY_RENDERERS =
            DependentDeferredRegister.createBlockEntityRenderers(KER.MOD_ID);

    public KERClient(IEventBus modBus) {
        BLOCK_STATE_MODEL_TYPES.register(modBus);
        BLOCK_STATE_MODEL_TYPES.register("transmitter", () -> TransmitterBlockStateModel.Unbaked.MAP_CODEC);

        BLOCK_ENTITY_RENDERERS.register(modBus);
        registerRangeDisplayRenderers();
    }

    /**
     * 为 7 台有工作生效范围的机器注册客户端 BlockEntityRenderer（RangeDisplayBER），
     * 开启范围显示后用线框渲染工作范围（参考 just-dire-things）。
     */
    private static void registerRangeDisplayRenderers() {
        var rangeRenderer = new RangeDisplayBER();
        BLOCK_ENTITY_RENDERERS.registerRenderer(KERBlockEntities.BEACON, c -> rangeRenderer);
        BLOCK_ENTITY_RENDERERS.registerRenderer(KERBlockEntities.MOB_RIP, c -> rangeRenderer);
        BLOCK_ENTITY_RENDERERS.registerRenderer(KERBlockEntities.FARM, c -> rangeRenderer);
        BLOCK_ENTITY_RENDERERS.registerRenderer(KERBlockEntities.QUARRY, c -> rangeRenderer);
        BLOCK_ENTITY_RENDERERS.registerRenderer(KERBlockEntities.BLOCK_BREAKER, c -> rangeRenderer);
        BLOCK_ENTITY_RENDERERS.registerRenderer(KERBlockEntities.BLOCK_FORMER, c -> rangeRenderer);
        BLOCK_ENTITY_RENDERERS.registerRenderer(KERBlockEntities.COOLER, c -> rangeRenderer);
    }
}
