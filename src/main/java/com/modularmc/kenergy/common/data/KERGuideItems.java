package com.modularmc.kenergy.common.data;

import com.modularmc.kenergy.KER;

import net.mcexpanded.fancytabsections.FancyTabSections;
import net.mcexpanded.fancytabsections.Section.Section;
import net.neoforged.bus.api.IEventBus;

import guideme.Guides;

public final class KERGuideItems {

    private KERGuideItems() {}

    public static void init(IEventBus modBus) {
        // Fancy Tab Sections 接管创造标签页后，指南书直接加入“工具”分节，
        // 避免通过 BuildCreativeModeTabContentsEvent 落入底部的 Other 分节。
        Section<?> tools = FancyTabSections.getSection(KERCreativeModeTabs.TOOLS_SECTION);
        if (tools != null) {
            tools.add(() -> Guides.createGuideItem(KER.id("guide")));
        }
    }
}
