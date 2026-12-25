package com.modularmc.ker.client.guide;

import com.modularmc.ker.KER;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import guideme.Guide;
import guideme.GuideItemSettings;

import java.util.List;
import java.util.Optional;

/**
 * 科能工程指南（GuideME 客户端注册）：内容根 {@code assets/<ns>/kenergyguide/**.md}，
 * 不指定起始页，缺省读 {@code kenergyengineering:index.md}。
 */
public final class KERGuideMeClient {

    /** 本书的书物品模型。 */
    public static final Identifier GUIDE_ITEM_MODEL = KER.id("item/pedia");

    private KERGuideMeClient() {}

    public static void init() {
        Guide.builder(KER.id("guide"))
                .folder("kenergyguide")
                .register(true)
                .itemSettings(new GuideItemSettings(
                        Optional.of(Component.translatable("item.kenergyengineering.guide")),
                        List.of(Component.translatable("item.kenergyengineering.guide.tooltip")),
                        Optional.of(GUIDE_ITEM_MODEL)))
                .build();
    }
}