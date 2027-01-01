package com.modularmc.ker.data;

import com.modularmc.ker.KER;
import com.modularmc.ker.common.data.KERBlocks;
import com.modularmc.ker.common.data.KERCreativeModeTabs;
import com.modularmc.ker.common.data.KERFluids;
import com.modularmc.ker.common.data.KERItems;
import com.modularmc.ker.data.lang.EnglishUpsideDown;
import com.modularmc.ker.data.lang.KERLangHandler;
import com.modularmc.ker.data.lang.KERTagLangGen;

import net.minecraft.server.packs.PackType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.data.LanguageProvider;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;

import java.util.LinkedHashMap;

/**
 * Data generator entry point for all auto-generated assets and data.
 * <p>
 * <b>Language ownership</b>:
 * <ul>
 * <li><b>src/generated/resources</b> — sole owner of both {@code en_us.json}
 * and {@code zh_cn.json}. Generated via the nested {@link LangProvider} from
 * paired data sources ({@code EN_NAMES}/{@code ZH_NAMES} and
 * {@link KERLangHandler#EN_ENTRIES}/{@code ZH_ENTRIES}).</li>
 * <li><b>src/main/resources/assets/kenergyengineering/lang/</b> — empty directory.
 * No hand-written locale files exist.</li>
 * </ul>
 */
@EventBusSubscriber(modid = KER.MOD_ID, value = Dist.CLIENT)
public class DataGenerators {

    /**
     * Private nested language provider that generates en_us, zh_cn or en_ud from paired
     * data sources. Single {@link #addTranslations()} structure for all locales —
     * locale selects the data source. Never writes duplicate keys.
     */
    private static final class LangProvider extends LanguageProvider {

        private final String locale;

        LangProvider(net.minecraft.data.PackOutput output, String locale) {
            // 26.4.1：LanguageProvider 移除了 modid 参数，modId 改为从 PackOutput 读取
            super(output, locale);
            this.locale = locale;
        }

        @Override
        protected void addTranslations() {
            if ("en_ud".equals(locale)) {
                englishEntries().forEach((key, value) -> add(key, EnglishUpsideDown.flip(value)));
            } else if ("en_us".equals(locale)) {
                englishEntries().forEach(this::add);
            } else {
                KERBlocks.ZH_NAMES.forEach((id, name) -> add("block." + KER.MOD_ID + "." + id, name));
                KERItems.ZH_NAMES.forEach((id, name) -> add("item." + KER.MOD_ID + "." + id, name));
                KERFluids.ZH_NAMES.forEach((id, name) -> add("block." + KER.MOD_ID + "." + id, name));
                KERLangHandler.ZH_ENTRIES.forEach(this::add);
                KERTagLangGen.ZH_ENTRIES.forEach(this::add);
                KERCreativeModeTabs.ZH_NAMES.forEach(this::add);
                KERItems.ZH_NAMES.forEach((id, name) -> add(KER.MOD_ID + "." + id, name));
                KERBlocks.ZH_NAMES.forEach((id, name) -> add(KER.MOD_ID + "." + id, name));
                KERFluids.ZH_FLUID_KEYS.forEach(this::add);
                KERFluids.ZH_NAMES.forEach((id, cn) -> add("item." + KER.MOD_ID + "." + id + "_bucket", cn + "桶"));
            }
        }
    }

    /**
     * 英文条目全集（en_us 原样写入，en_ud 由 {@link EnglishUpsideDown#flip} 翻转）。
     * 键顺序与原 en_us 生成顺序一致，重复键后写覆盖前写，与 LanguageProvider 去重一致。
     */
    private static LinkedHashMap<String, String> englishEntries() {
        var entries = new LinkedHashMap<String, String>();
        KERBlocks.EN_NAMES.forEach((id, name) -> entries.put("block." + KER.MOD_ID + "." + id, name));
        KERItems.EN_NAMES.forEach((id, name) -> entries.put("item." + KER.MOD_ID + "." + id, name));
        KERFluids.EN_NAMES.forEach((id, name) -> entries.put("block." + KER.MOD_ID + "." + id, name));
        entries.putAll(KERLangHandler.EN_ENTRIES);
        entries.putAll(KERTagLangGen.EN_ENTRIES);
        entries.putAll(KERCreativeModeTabs.EN_NAMES);
        KERItems.EN_NAMES.forEach((id, name) -> entries.put(KER.MOD_ID + "." + id, name));
        KERBlocks.EN_NAMES.forEach((id, name) -> entries.put(KER.MOD_ID + "." + id, name));
        entries.putAll(KERFluids.EN_FLUID_KEYS);
        KERFluids.EN_NAMES.forEach((id, en) -> entries.put("item." + KER.MOD_ID + "." + id + "_bucket", en + " Bucket"));
        return entries;
    }

    /**
     * 26.4.1：数据包注册表条目改由 {@link GatherDataRegistryEntriesEvent} 收集，
     * NeoForge 的 DatapackRegistryGatherer 会按 world / reloadable 层自动挂上对应生成器。
     */
    @SubscribeEvent
    public static void gatherRegistryEntries(GatherDataRegistryEntriesEvent event) {
        KERWorldGenGen.register(event);
    }

    @SubscribeEvent
    public static void gatherData(GatherDataEvent.Client event) {
        var resourceManager = event.getResourceManager(PackType.SERVER_DATA);

        // THREE language providers — en_us, zh_cn and flipped en_ud
        event.addProvider(output -> new LangProvider(output, "en_us"));
        event.addProvider(output -> new LangProvider(output, "zh_cn"));
        event.addProvider(output -> new LangProvider(output, "en_ud"));

        // Matrix validator — runs before recipe providers to catch
        // registration-recipe mismatches early (fail-fast only, no file output)
        event.addProvider(output -> new KERRecipeMatrixValidator());

        // Material variant recipes — auto-generated from Mat enum
        event.addProvider((output, registries) -> new KERRecipeGen(output, registries));
        // Vanilla pack/split recipes — auto-derived from loaded vanilla crafting recipes + c:storage_blocks tags
        event.addProvider(output -> new KERVanillaPackGen(output, resourceManager));
        // Engine fuel recipes — datapack source of truth for extractor/metalizer/biomass fuels
        event.addProvider(output -> new KERFuelGen(output));
        // Virtual mining recipes — datapack source of truth for ice/magma quarry upgrades
        event.addProvider(output -> new KERVirtualMiningGen(output));
        // M3: machine_stats / tier definitions / upgrade channels format
        event.addProvider(output -> new KERM3DataGen(output));
        // Neighbour mod compat recipes (EnderIO / AE2 / etc.), condition-gated at load time
        event.addProvider(output -> new KERCompatGen(output));
        // Material aggregate tags (c:mats/<material>) used by induction furnace compat recipes
        event.addProvider(output -> new KERMaterialTagGen(output));
        // Overworld tin & nickel ore generation (feature/placed feature + biome modifier) are
        // gathered through GatherDataRegistryEntriesEvent (see gatherRegistryEntries above)

        // Model/blockstate provider — generates all blockstates, block models, and item models
        event.addProvider(output -> new KERModelProvider(output, KER.MOD_ID));

        // Block loot tables — generates self-drop loot for all 38 blocks
        event.addProvider(output -> new KERLootTableProvider(output));

        // Block, item, and fluid tags (mod + minecraft namespace)
        event.addProvider(output -> new KERTagProvider(output));
    }
}
