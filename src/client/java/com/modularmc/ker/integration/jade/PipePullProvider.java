// -*- coding: utf-8 -*-
package com.modularmc.ker.integration.jade;

import com.modularmc.ker.KER;
import com.modularmc.ker.common.blockentity.CableBlockEntity;
import com.modularmc.ker.common.blockentity.PipeBlockEntity;

import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

import java.util.ArrayList;
import java.util.List;

/**
 * Jade 管道/线缆输出面 provider。
 * <p>
 * 管道与线缆的连接面只有在扳手切到 PULL（输出：主动从容器抽取）后才会从模型上显出差异；
 * 本 provider 在 Jade tooltip 追加「输出面：南,东」，列出所有设定为 PULL 的面
 * （多面逗号分隔；无 PULL 面不显示该行）。挂在 {@code CableBased} 基类上，
 * 通过 instanceof 同时接受管道与线缆两种方块实体。
 */
public class PipePullProvider implements IBlockComponentProvider {

    public static final Identifier UID = KER.id("pipe_pull");

    @Override
    public Identifier getUid() {
        return UID;
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        if (!(accessor.getBlockEntity() instanceof CableBlockEntity cable)
                && !(accessor.getBlockEntity() instanceof PipeBlockEntity pipe)) {
            return;
        }
        byte mask = accessor.getBlockEntity() instanceof CableBlockEntity c
                ? c.pullFacesMask : ((PipeBlockEntity) accessor.getBlockEntity()).pullFacesMask;
        List<Component> pullSides = new ArrayList<>(3);
        for (Direction side : Direction.values()) {
            if ((mask & (1 << side.ordinal())) != 0) {
                pullSides.add(Component.translatable("kenergyengineering.dire." + side.getName()));
            }
        }
        if (pullSides.isEmpty()) {
            return;
        }
        tooltip.add(Component.translatable("kenergyengineering.jade.auto_extract",
                pullSides.stream().map(Component::getString).collect(java.util.stream.Collectors.joining(", "))));
    }
}