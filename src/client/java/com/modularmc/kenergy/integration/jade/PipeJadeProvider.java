package com.modularmc.kenergy.integration.jade;

import com.modularmc.kenergy.KER;
import com.modularmc.kenergy.common.blockentity.PipeBlockEntity;
import com.modularmc.kenergy.utils.ComponentHelper;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/**
 * Jade 管道状态 provider：对准管道方块时显示白/黑名单过滤模式。
 * PULL 面信息由 {@link PipePullProvider} 单独显示。
 */
public class PipeJadeProvider implements IBlockComponentProvider {

    @Override
    public ResourceLocation getUid() {
        return KER.id("pipe_status");
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        if (!(accessor.getBlockEntity() instanceof PipeBlockEntity pipe)) return;
        if (pipe.isFiltered()) {
            boolean whitelist = pipe.isWhitelist();
            String modeKey = whitelist ? "pipe.filter.whitelist" : "pipe.filter.blacklist";
            ChatFormatting color = whitelist ? ChatFormatting.GREEN : ChatFormatting.RED;
            tooltip.add(ComponentHelper.translated(ComponentHelper.getKey(modeKey)).withStyle(color));
        }
    }
}