package com.modularmc.ten.data;

import com.google.gson.JsonParser;
import com.modularmc.ten.TEN;
import com.modularmc.ten.common.data.TENBlocks;
import com.modularmc.ten.common.data.TENCreativeModeTabs;
import com.modularmc.ten.common.data.TENFluids;
import com.modularmc.ten.common.data.TENItems;
import com.modularmc.ten.data.lang.TENLangHandler;
import com.modularmc.ten.data.lang.TENTagLangGen;

import net.minecraft.core.HolderLookup;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.data.DatapackBuiltinEntriesProvider;
import net.neoforged.neoforge.common.data.LanguageProvider;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import java.util.Set;
import java.util.concurrent.CompletableFuture;

@EventBusSubscriber(modid = TEN.MOD_ID, value = Dist.CLIENT)
public class DataGenerators {

    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {
        var generator = event.getGenerator();
        var output = generator.getPackOutput();

        // Registrate handles block/item models, blockstates, and English lang entries automatically.

        // Chinese localization — reads from all ZH_NAMES/ZH_ENTRIES maps
        generator.addProvider(event.includeClient(), new LanguageProvider(output, TEN.MOD_ID, "zh_cn") {

            @Override
            protected void addTranslations() {
                // 1. From 4 static maps (blocks, items, fluids, lang entries)
                TENBlocks.ZH_NAMES.forEach((id, cn) -> add("block." + TEN.MOD_ID + "." + id, cn));
                TENItems.ZH_NAMES.forEach((id, cn) -> add("item." + TEN.MOD_ID + "." + id, cn));
                TENFluids.ZH_NAMES.forEach((id, cn) -> add("block." + TEN.MOD_ID + "." + id, cn));
                TENLangHandler.ZH_ENTRIES.forEach(this::add);

                // Creative tabs
                TENCreativeModeTabs.ZH_NAMES.forEach(this::add);

                // 2a. Auto-generate standalone keys from item and block registrations
                TENItems.ZH_NAMES.forEach((id, cn) -> add(TEN.MOD_ID + "." + id, cn));
                TENBlocks.ZH_NAMES.forEach((id, cn) -> add(TEN.MOD_ID + "." + id, cn));
                TENFluids.ZH_FLUID_KEYS.forEach(this::add);

                // 2b. Tag translations → 已迁至独立文件 TENTagLangGen（含 JEI/NeoForge 标准键 + 双语）
                TENTagLangGen.ZH_ENTRIES.forEach(this::add);

                // 2b5. 流体桶物品名；裸键已清理，避免中文侧出现英文缺失的孤儿键
                add("item.kenergyengineering.liquid_bizarrerie_bucket", "奇异物质桶");
                add("item.kenergyengineering.liquid_honey_bucket", "蜂蜜桶");
                add("item.kenergyengineering.liquid_royal_jelly_bucket", "蜂王浆桶");
                add("item.kenergyengineering.liquid_spicy_jelly_bucket", "香辣蜂王浆桶");
                add("item.kenergyengineering.liquid_xp_bucket", "液态经验桶");

                // 2c. Supplement from hand-written zh_cn.json
                try {
                    var file = new java.io.File("src/main/resources/assets/" + TEN.MOD_ID + "/lang/zh_cn.json");
                    if (file.exists()) {
                        var json = JsonParser.parseReader(new java.io.FileReader(file))
                                .getAsJsonObject();
                        json.entrySet().forEach(entry -> add(entry.getKey(), entry.getValue().getAsString()));
                    }
                } catch (Exception e) {
                    // Silently skip if file doesn't exist
                }
            }
        });
        CompletableFuture<HolderLookup.Provider> lookUp = event.getLookupProvider();

        // Material variant recipes
        generator.addProvider(event.includeServer(), new TENRecipeGen(output, lookUp));
        // c:mats/* 聚合标签（锭或粉）
        generator.addProvider(event.includeServer(), new TENMaterialTagGen(output));
        // 邻居模组兼容配方（EIO 系，条件门控）
        generator.addProvider(event.includeServer(), new TENCompatGen(output));
        // Vanilla pack/split recipes
        generator.addProvider(event.includeServer(), new TENVanillaPackGen(output));
        // Vanilla pack/split recipes
        generator.addProvider(event.includeServer(), new TENDataMapGen(output, lookUp));
        // 引擎燃料配方（数据包 engine_fuel，运行期唯一事实源）
        generator.addProvider(event.includeServer(), new TENFuelGen(output));
        // 主世界锡与镍的矿石生成（configured/placed feature 与 biome modifier）
        generator.addProvider(event.includeServer(), new DatapackBuiltinEntriesProvider(output, lookUp, TENWorldGenGen.BUILDER, Set.of(TEN.MOD_ID)));
    }
}
