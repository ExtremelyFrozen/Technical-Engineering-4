package com.modularmc.ker.data;

import com.modularmc.ker.KER;
import com.modularmc.ker.common.data.KERBlocks;
import com.modularmc.ker.common.data.KERCreativeModeTabs;
import com.modularmc.ker.common.data.KERFluids;
import com.modularmc.ker.common.data.KERItems;
import com.modularmc.ker.data.lang.KERLangHandler;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.data.DatapackBuiltinEntriesProvider;
import net.neoforged.neoforge.common.data.LanguageProvider;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import java.util.Set;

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
     * Private nested language provider that generates en_us or zh_cn from paired
     * data sources. Single {@link #addTranslations()} structure for both locales —
     * locale parameter selects EN vs ZH data source. Never writes duplicate keys.
     */
    private static final class LangProvider extends LanguageProvider {

        private final boolean isEnglish;

        LangProvider(net.minecraft.data.PackOutput output, String locale) {
            super(output, KER.MOD_ID, locale);
            this.isEnglish = "en_us".equals(locale);
        }

        @Override
        protected void addTranslations() {
            if (isEnglish) {
                KERBlocks.EN_NAMES.forEach((id, name) -> addBlockName(id, name));
                KERItems.EN_NAMES.forEach((id, name) -> addItemName(id, name));
                KERFluids.EN_NAMES.forEach((id, name) -> addBlockName(id, name));
                KERLangHandler.EN_ENTRIES.forEach(this::add);
                KERCreativeModeTabs.EN_NAMES.forEach(this::add);
                KERItems.EN_NAMES.forEach((id, name) -> add(KER.MOD_ID + "." + id, name));
                KERBlocks.EN_NAMES.forEach((id, name) -> add(KER.MOD_ID + "." + id, name));
                KERFluids.EN_FLUID_KEYS.forEach(this::add);
                KERFluids.EN_NAMES.forEach((id, en) -> add("item." + KER.MOD_ID + "." + id + "_bucket", en + " Bucket"));
            } else {
                KERBlocks.ZH_NAMES.forEach((id, name) -> addBlockName(id, name));
                KERItems.ZH_NAMES.forEach((id, name) -> addItemName(id, name));
                KERFluids.ZH_NAMES.forEach((id, name) -> addBlockName(id, name));
                KERLangHandler.ZH_ENTRIES.forEach(this::add);
                KERCreativeModeTabs.ZH_NAMES.forEach(this::add);
                KERItems.ZH_NAMES.forEach((id, name) -> add(KER.MOD_ID + "." + id, name));
                KERBlocks.ZH_NAMES.forEach((id, name) -> add(KER.MOD_ID + "." + id, name));
                KERFluids.ZH_FLUID_KEYS.forEach(this::add);
                KERFluids.ZH_NAMES.forEach((id, cn) -> add("item." + KER.MOD_ID + "." + id + "_bucket", cn + "桶"));
            }
        }

        private void addBlockName(String id, String name) {
            add("block." + KER.MOD_ID + "." + id, name);
        }

        private void addItemName(String id, String name) {
            add("item." + KER.MOD_ID + "." + id, name);
        }
    }

    @SubscribeEvent
    public static void gatherData(GatherDataEvent.Client event) {
        var generator = event.getGenerator();
        var output = generator.getPackOutput();

        // TWO language providers — same structure, different locale
        generator.addProvider(true, new LangProvider(output, "en_us"));
        generator.addProvider(true, new LangProvider(output, "zh_cn"));

        // Matrix validator — runs before recipe providers to catch
        // registration-recipe mismatches early (fail-fast only, no file output)
        generator.addProvider(true, new KERRecipeMatrixValidator());

        // Material variant recipes — auto-generated from Mat enum
        generator.addProvider(true, new KERRecipeGen(output, event.getLookupProvider()));
        // Vanilla pack/split recipes — separate from mod materials
        generator.addProvider(true, new KERVanillaPackGen(output));
        // Engine fuel recipes — datapack source of truth for extractor/metalizer/biomass fuels
        generator.addProvider(true, new KERFuelGen(output));
        // Neighbour mod compat recipes (EnderIO / AE2 / etc.), condition-gated at load time
        generator.addProvider(true, new KERCompatGen(output));
        // Material aggregate tags (c:mats/<material>) used by induction furnace compat recipes
        generator.addProvider(true, new KERMaterialTagGen(output));
        // Overworld tin & nickel ore generation (configured/placed feature + biome modifier)
        generator.addProvider(true, new DatapackBuiltinEntriesProvider(
                output, event.getLookupProvider(), KERWorldGenGen.BUILDER, Set.of(KER.MOD_ID)));

        // Model/blockstate provider — generates all blockstates, block models, and item models
        generator.addProvider(true, new KERModelProvider(output, KER.MOD_ID));

        // Block loot tables — generates self-drop loot for all 38 blocks
        generator.addProvider(true, new KERLootTableProvider(output));

        // Block, item, and fluid tags (mod + minecraft namespace)
        generator.addProvider(true, new KERTagProvider(output));
    }
}
