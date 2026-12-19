package com.modularmc.kenergy.common.data;

import com.modularmc.kenergy.KER;

import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

import guideme.Guides;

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
