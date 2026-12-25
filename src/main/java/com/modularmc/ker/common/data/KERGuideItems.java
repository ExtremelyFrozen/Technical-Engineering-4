package com.modularmc.ker.common.data;

import com.modularmc.ker.KER;

import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

import guideme.Guides;

/**
 * 指南书物品注册（GuideME 动态物品）：不占常规物品注册表，由 GuideME 在创造标签页里
 * 以 {@code kenergyengineering:guide} 动态注入；GuideME 缺席时本类不会被加载。
 */
public final class KERGuideItems {

    private KERGuideItems() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(KERGuideItems::onBuildCreativeTab);
    }

    private static void onBuildCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTab() == KERCreativeModeTabs.TOOL_TAB.get()) {
            event.accept(Guides.createGuideItem(KER.id("guide")), CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
        }
    }
}