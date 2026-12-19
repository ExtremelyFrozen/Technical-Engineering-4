package com.modularmc.kenergy.integration.jade;

import com.modularmc.kenergy.KER;
import com.modularmc.kenergy.common.block.machine.CableBased;
import com.modularmc.kenergy.common.block.machine.ChannelBlock;

import net.minecraft.resources.ResourceLocation;

import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

/**
 * Jade (WAILA) 集成入口：注册频道接入状态、管道过滤模式与管道自动抽取面 provider。
 * <p>
 * 纯客户端集成：@WailaPlugin 注解由 Jade 运行时按类路径自动扫描发现。
 * 频道方块（能量/物品/流体）均为 ChannelBlock 实例，按父类注册一次；
 * 管道（pipe/pipe_white/pipe_black）共用 CableBased 基类（与线缆同基类），
 * 线缆经 provider 内 instanceof 守卫过滤；
 * 自动抽取面 provider 同样挂在 CableBased 上（读取 transmitter 的 PULL 面集合）。
 */
@WailaPlugin(KER.MOD_ID)
public class KERJadePlugin implements IWailaPlugin {

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        // 注意：勿手动 addConfig(PipePullProvider.UID, ...)——registerBlockComponent 会
        // 为 provider UID 自动注册同名开关，手动再注册即 Duplicate config key 崩资源重载。
        // 开关翻译键 config.jade.plugin_kenergyengineering.pipe_pull 由 KERLangHandler 提供。
        registration.registerBlockComponent(new ChannelJadeProvider(), ChannelBlock.class);
        registration.registerBlockComponent(new PipeJadeProvider(), CableBased.class);
        registration.registerBlockComponent(new PipePullProvider(), CableBased.class);
    }
}
