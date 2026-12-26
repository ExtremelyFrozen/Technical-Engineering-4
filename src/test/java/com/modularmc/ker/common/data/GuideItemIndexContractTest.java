package com.modularmc.ker.common.data;

import com.modularmc.ker.data.lang.KERLangHandler;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GuideME 物品索引契约：指南页 frontmatter 的 item_ids 决定悬停物品时
 * 按 G 能跳到哪些页面。本测试保证映射唯一、ID 有效，且注册物品全部有指南入口。
 */
class GuideItemIndexContractTest {

    private static final Path GUIDE_DIR = Path.of("src/main/resources/assets/kenergyengineering/kenergyguide");
    private static final Path ZH_LANG = Path.of("src/generated/resources/assets/kenergyengineering/lang/zh_cn.json");
    private static final Pattern REAL_ITEM_KEY =
            Pattern.compile("\"(?:item|block)\\.kenergyengineering\\.([a-z0-9_]+)\"");

    private record Mappings(Map<String, List<String>> byPage, List<String> duplicates) {}

    private static Mappings readGuideMappings() throws IOException {
        Map<String, List<String>> byPage = new LinkedHashMap<>();
        List<String> duplicates = new ArrayList<>();
        Map<String, String> seen = new LinkedHashMap<>();
        try (Stream<Path> files = Files.walk(GUIDE_DIR)) {
            for (Path page : files.filter(p -> p.toString().endsWith(".md")).sorted().toList()) {
                boolean inList = false;
                List<String> ids = new ArrayList<>();
                for (String line : Files.readAllLines(page)) {
                    if (line.equals("item_ids:")) {
                        inList = true;
                        continue;
                    }
                    if (inList) {
                        if (line.startsWith("- ")) {
                            String id = line.substring(2).trim();
                            ids.add(id);
                            String previous = seen.putIfAbsent(id, page.getFileName().toString());
                            if (previous != null) {
                                duplicates.add(id + " in " + previous + " and " + page.getFileName());
                            }
                        } else {
                            inList = false;
                        }
                    }
                }
                byPage.put(page.getFileName().toString(), ids);
            }
        }
        return new Mappings(byPage, duplicates);
    }

    private static Set<String> realRegisteredItemIds() throws IOException {
        String json = Files.readString(ZH_LANG);
        Matcher matcher = REAL_ITEM_KEY.matcher(json);
        Set<String> ids = new LinkedHashSet<>();
        while (matcher.find()) {
            String id = "kenergyengineering:" + matcher.group(1);
            // guide 是 GuideME 动态物品，不在常规物品注册表内；liquid_* 是流体方块描述键。
            if (id.equals("kenergyengineering:guide")
                    || id.matches("kenergyengineering:liquid_(bizarrerie|honey|royal_jelly|spicy_jelly|xp)")) {
                continue;
            }
            ids.add(id);
        }
        return ids;
    }

    @Test
    void guideItemIdsAreUniqueAndValid() throws Exception {
        Mappings mappings = readGuideMappings();
        assertTrue(mappings.duplicates().isEmpty(),
                "Guide item_ids must be unique across pages: " + mappings.duplicates());

        Set<String> realItems = realRegisteredItemIds();
        List<String> invalid = new ArrayList<>();
        for (Map.Entry<String, List<String>> entry : mappings.byPage().entrySet()) {
            for (String id : entry.getValue()) {
                if (!realItems.contains(id)) {
                    invalid.add(id + " (" + entry.getKey() + ")");
                }
            }
        }
        assertTrue(invalid.isEmpty(), "Guide item_ids reference unknown items: " + invalid);
    }

    @Test
    void everyRegisteredItemCanOpenAGuidePage() throws Exception {
        Mappings mappings = readGuideMappings();
        Set<String> mapped = new LinkedHashSet<>();
        mappings.byPage().values().forEach(mapped::addAll);

        Set<String> unmapped = new LinkedHashSet<>(realRegisteredItemIds());
        unmapped.removeAll(mapped);
        assertFalse(realRegisteredItemIds().isEmpty(), "Lang file must expose registered item ids");
        assertTrue(unmapped.isEmpty(), "Registered items without guide page pointer: " + unmapped);
    }

    @Test
    void machineInfoButtonHasFunctionLines() {
        String[] machines = {
                "smelter", "pulverizer", "compressor", "refiner", "induction_furnace", "psionicant",
                "beacon_simulator", "mob_ripper", "quarry", "enchantment_flusher", "matter_condenser",
                "farm_manager", "block_breaker", "block_former", "cooler",
                "engine_extraction", "engine_metal", "engine_biomass", "engine_solar", "energy_cell"
        };
        for (String machine : machines) {
            String key = "kenergyengineering.info." + machine + ".0";
            assertTrue(KERLangHandler.EN_ENTRIES.containsKey(key), "EN missing machine info line " + key);
            assertTrue(KERLangHandler.ZH_ENTRIES.containsKey(key), "ZH missing machine info line " + key);
        }
    }

    @Test
    void photosynUpgradeHasWeatherLines() {
        assertTrue(KERLangHandler.EN_ENTRIES.containsKey("kenergyengineering.photosyn_levelup.4"));
        assertTrue(KERLangHandler.EN_ENTRIES.containsKey("kenergyengineering.photosyn_levelup.5"));
        assertTrue(KERLangHandler.ZH_ENTRIES.containsKey("kenergyengineering.photosyn_levelup.4"));
        assertTrue(KERLangHandler.ZH_ENTRIES.containsKey("kenergyengineering.photosyn_levelup.5"));
    }
}