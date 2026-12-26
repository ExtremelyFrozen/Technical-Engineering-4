package com.modularmc.ker.common.data;

import com.modularmc.ker.KER;

import guideme.Guides;
import net.mcexpanded.fancytabsections.FancyTabSections;
import net.mcexpanded.fancytabsections.Section.Section;
import net.neoforged.bus.api.IEventBus;

/**
 * 指南书物品注册（GuideME 动态物品）：不占常规物品注册表，由 GuideME 在创造标签页里
 * 以 {@code kenergyengineering:guide} 动态注入；GuideME 缺席时本类不会被加载。
 */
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