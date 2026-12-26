package com.modularmc.ker.data;

import com.modularmc.ker.KER;
import com.modularmc.ker.common.data.Mat;
import com.modularmc.ker.common.data.KERBlocks;
import com.modularmc.ker.common.data.KERItems;

import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Generates all block, item, and fluid tags for the mod, including
 * minecraft-namespace tags (needs_iron_tool, mineable/pickaxe, fluid/water),
 * mod-namespace tags (machines, etc.), and
 * common (c:) tags.
 * <p>
 * <b>Source of truth:</b> Block and item tags that reflect the mod's own
 * registrations are generated from the semantic collections in
 * {@link KERBlocks} and {@link KERItems}, not from hardcoded ID lists.
 * This ensures tag membership automatically stays in sync with registration.
 * <p>
 * <b>Ownership separation:</b>
 * <ul>
 * <li><b>Generated owns:</b> All tags that directly mirror mod registrations:
 * kenergyengineering:machines,
 * mineable/pickaxe, needs_iron_tool, c: item form tags (dusts, ingots, nuggets, plates,
 * gears, rods, wires), c:ores block+item, c:storage_blocks block+item,
 * c:raw_materials item, kenergyengineering:catalyst, kenergyengineering:common_ingots,
 * kenergyengineering:uncommon_ingots, kenergyengineering:valuable_ingots.
 * </li>
 * <li><b>Main owns:</b> Hand-written business tags that are not simple
 * registration mirrors: c:gems/*, c:mushrooms, c:obsidians, c:stones,
 * c:sands, c:gravels, c:netherracks, c:cobblestones, c:raw_materials/iron,
 * c:raw_materials/gold, c:raw_materials/copper, and the aggregate
 * c:ores/tin, c:ores/nickel (for vanilla copper we reference
 * {@code #minecraft:copper_ores} in main).</li>
 * <li><b>Intersection must be 0</b> — no tag file appears in both
 * main and generated.</li>
 * </ul>
 * <p>
 * All tags use {@code "replace": false} (additive) to avoid overwriting
 * vanilla or other mods' tag contributions.
 * <p>
 * Uses a custom {@link DataProvider} because:
 * <ul>
 * <li>The standard {@code TagsProvider} API varies across NeoForge versions</li>
 * <li>Writing to {@code minecraft} and {@code c} namespaces is easier with direct JSON generation</li>
 * <li>Consistent with existing {@link KERModelProvider} and {@link KERRecipeGen}</li>
 * </ul>
 */
public class KERTagProvider implements DataProvider {

    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .create();

    private final PackOutput output;

    public KERTagProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        var futures = new ArrayList<CompletableFuture<?>>();

        generateBlockTags(cache, futures);
        generateItemTags(cache, futures);
        generateCTagItemTags(cache, futures);
        // Block c: tags for ores and storage_blocks
        generateCBlockTags(cache, futures);
        // Item c: tags for ores, storage_blocks, and raw_materials (block items)
        generateCBlockItemTags(cache, futures);
        generateCRawMaterialsItemTags(cache, futures);
        generateFluidTags(cache, futures);
        generateMinecraftTags(cache, futures);

        return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]));
    }

    // ═══════════════════════════════════════════════════════════════════
    // Helpers: convert DeferredHolder to registry ID string
    // ═══════════════════════════════════════════════════════════════════

    private static String blockId(net.neoforged.neoforge.registries.DeferredHolder<?, ?> holder) {
        return holder.getId().toString();
    }

    // ═══════════════════════════════════════════════════════════════════
    // Block tags — kenergyengineering namespace
    // ═══════════════════════════════════════════════════════════════════

    private void generateBlockTags(CachedOutput cache, List<CompletableFuture<?>> futures) {
        var tagDir = output.getOutputFolder()
                .resolve("data/" + KER.MOD_ID + "/tags/block");

        // machines tag — all functional blocks from KERBlocks collections
        writeTag(cache, tagDir, futures, "machines.json",
                KERBlocks.getAllFunctional().stream()
                        .map(KERTagProvider::blockId)
                        .toList(),
                false);

        // quarry_valids — tag references to common tags (unchanged from hand-written)
        writeTag(cache, tagDir, futures, "quarry_valids.json", list(
                "#c:ores",
                "#c:stones",
                "#c:sands",
                "#c:gravels",
                "#c:netherracks",
                "#c:obsidians",
                "#c:cobblestones"), false);
    }

    // ═══════════════════════════════════════════════════════════════════
    // Item tags — kenergyengineering namespace
    // ═══════════════════════════════════════════════════════════════════

    private void generateItemTags(CachedOutput cache, List<CompletableFuture<?>> futures) {
        var tagDir = output.getOutputFolder()
                .resolve("data/" + KER.MOD_ID + "/tags/item");

        // catalyst — pulverizer catalysts
        writeTag(cache, tagDir, futures, "catalyst.json", list(
                "#c:dusts/nickel",
                "#c:dusts/iron",
                "#c:dusts/copper",
                "#c:dusts/gold",
                "minecraft:nether_wart",
                "minecraft:chorus_fruit",
                "minecraft:blaze_powder",
                "minecraft:redstone",
                "minecraft:glowstone_dust",
                "#c:mushrooms"), false);

        // common_ingots — common tier ingots
        writeTag(cache, tagDir, futures, "common_ingots.json", list(
                "minecraft:iron_ingot",
                "minecraft:gold_ingot",
                "#c:ingots/tin",
                "#c:ingots/copper",
                "#c:ingots/nickel"), false);

        // uncommon_ingots — uncommon tier ingots
        writeTag(cache, tagDir, futures, "uncommon_ingots.json", list(
                "#c:ingots/chlorium",
                "#c:ingots/powered_tin"), false);

        // valuable_ingots — valuable tier ingots
        writeTag(cache, tagDir, futures, "valuable_ingots.json", list(
                "minecraft:netherite_ingot"), false);

        }

    // ═══════════════════════════════════════════════════════════════════
    // Common (c:) item tags — generated from Mat registered-forms matrix
    // ═══════════════════════════════════════════════════════════════════

    private static String pluralize(String category) {
        return category + "s";
    }

    private void generateCTagItemTags(CachedOutput cache, List<CompletableFuture<?>> futures) {
        Path cTagDir = output.getOutputFolder().resolve("data/c/tags/item");

        for (String category : Mat.formNames()) {
            Map<String, Mat> formMats = new LinkedHashMap<>();
            for (Mat mat : Mat.values()) {
                if (mat.hasForm(category) && (mat.isRegistered(category) || mat.itemId(category).startsWith("minecraft:"))) {
                    formMats.put(mat.id, mat);
                }
            }

            if (formMats.isEmpty()) {
                continue;
            }

            String catPlural = pluralize(category);

            Path subDir = cTagDir.resolve(catPlural);
            var aggregateValues = new ArrayList<String>();

            for (Map.Entry<String, Mat> entry : formMats.entrySet()) {
                String matId = entry.getKey();
                Mat mat = entry.getValue();
                String itemId = mat.itemId(category);

                writeTag(cache, subDir, futures, matId + ".json",
                        list(itemId), false);

                aggregateValues.add("#c:" + catPlural + "/" + matId);
            }

            writeTag(cache, cTagDir, futures, catPlural + ".json",
                    aggregateValues, false);
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    // Common (c:) block tags — ores and storage_blocks
    // ═══════════════════════════════════════════════════════════════════

    /**
     * Generate {@code c:tags/block/ores/<mat>.json} and {@code c:tags/block/storage_blocks/<mat>.json}
     * sub-tags with aggregate tags, based on {@link Mat} metadata.
     * <p>
     * Only materials with {@code hasOre} or {@code hasBlock} produce tags here.
     * Vanilla copper ore/block is managed via {@code #minecraft:copper_ores} in main.
     */
    private void generateCBlockTags(CachedOutput cache, List<CompletableFuture<?>> futures) {
        Path cBlockDir = output.getOutputFolder().resolve("data/c/tags/block");

        // ── ores ───────────────────────────────────────────────────────
        Path oresDir = cBlockDir.resolve("ores");
        for (Mat mat : Mat.values()) {
            if (!mat.hasOre) continue;
            String blockId = mat.itemId("ore"); // kenergyengineering:tin_ore
            String deepId = mat.hasDeepOre ? mat.itemId("deep_ore") : null;
            var values = new ArrayList<String>();
            values.add(blockId);
            if (deepId != null) values.add(deepId);
            writeTag(cache, oresDir, futures, mat.id + ".json", values, false);
        }
        writeTag(cache, cBlockDir, futures, "ores.json", list(
                "#c:ores/tin",
                "#c:ores/copper",
                "#c:ores/nickel"), false);

        // ── storage_blocks ─────────────────────────────────────────────
        Path storageDir = cBlockDir.resolve("storage_blocks");
        var storageAggregate = new ArrayList<String>();

        for (Mat mat : Mat.values()) {
            if (!mat.hasBlock) continue;
            String blockId = mat.itemId("block"); // kenergyengineering:tin_block
            writeTag(cache, storageDir, futures, mat.id + ".json", list(blockId), false);
            storageAggregate.add("#c:storage_blocks/" + mat.id);

            // Raw storage blocks (raw_tin_block, raw_nickel_block) are individual tags,
            // but are not folded into c:storage_blocks to stay aligned with 1.21.1.
            if (mat.hasRaw) {
                String rawBlockId = mat.itemId("raw_block");
                writeTag(cache, storageDir, futures, "raw_" + mat.id + ".json", list(rawBlockId), false);
            }
        }

        if (!storageAggregate.isEmpty()) {
            writeTag(cache, cBlockDir, futures, "storage_blocks.json", storageAggregate, false);
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    // Common (c:) item tags — for ores and storage_blocks (block items)
    // ═══════════════════════════════════════════════════════════════════

    private void generateCBlockItemTags(CachedOutput cache, List<CompletableFuture<?>> futures) {
        Path cItemDir = output.getOutputFolder().resolve("data/c/tags/item");

        // ── ores (item) ────────────────────────────────────────────────
        Path oresItemDir = cItemDir.resolve("ores");
        for (Mat mat : Mat.values()) {
            if (!mat.hasOre) continue;
            // Item form for ore block: same ID as the block item
            String itemId = mat.itemId("ore"); // kenergyengineering:tin_ore
            var values = new ArrayList<String>();
            values.add(itemId);
            if (mat.hasDeepOre) values.add(mat.itemId("deep_ore"));
            writeTag(cache, oresItemDir, futures, mat.id + ".json", values, false);
        }
        writeTag(cache, oresItemDir, futures, "copper.json", list(
                "minecraft:copper_ore",
                "minecraft:deepslate_copper_ore"), false);
        writeTag(cache, cItemDir, futures, "ores.json", list(
                "#c:ores/tin",
                "#c:ores/copper",
                "#c:ores/nickel"), false);

        // ── storage_blocks (item) ──────────────────────────────────────
        Path storageItemDir = cItemDir.resolve("storage_blocks");
        var storageItemAggregate = new ArrayList<String>();
        for (Mat mat : Mat.values()) {
            if (!mat.hasBlock) continue;
            String itemId = mat.itemId("block");
            writeTag(cache, storageItemDir, futures, mat.id + ".json", list(itemId), false);
            storageItemAggregate.add("#c:storage_blocks/" + mat.id);

            if (mat.hasRaw) {
                String rawItemId = mat.itemId("raw_block");
                writeTag(cache, storageItemDir, futures, "raw_" + mat.id + ".json", list(rawItemId), false);
            }
        }

        if (!storageItemAggregate.isEmpty()) {
            writeTag(cache, cItemDir, futures, "storage_blocks.json", storageItemAggregate, false);
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    // Common (c:) raw_materials item tags
    // ═══════════════════════════════════════════════════════════════════

    private void generateCRawMaterialsItemTags(CachedOutput cache, List<CompletableFuture<?>> futures) {
        Path cItemDir = output.getOutputFolder().resolve("data/c/tags/item");
        Path rawDir = cItemDir.resolve("raw_materials");
        var rawAggregate = new ArrayList<String>();

        for (Mat mat : Mat.values()) {
            if (!mat.hasRaw) continue;
            String itemId = mat.itemId("raw"); // kenergyengineering:raw_tin
            writeTag(cache, rawDir, futures, mat.id + ".json", list(itemId), false);
            rawAggregate.add("#c:raw_materials/" + mat.id);
        }
        if (!rawAggregate.isEmpty()) {
            // Vanilla raw material sub-tags stay as standalone files but are not
            // folded into c:raw_materials, matching 1.21.1.
            writeTag(cache, rawDir, futures, "iron.json", list("minecraft:raw_iron"), false);
            writeTag(cache, rawDir, futures, "gold.json", list("minecraft:raw_gold"), false);
            writeTag(cache, rawDir, futures, "copper.json", list("minecraft:raw_copper"), false);

            writeTag(cache, cItemDir, futures, "raw_materials.json", rawAggregate, false);
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    // Fluid tags — kenergyengineering namespace (none currently)
    // ═══════════════════════════════════════════════════════════════════

    private void generateFluidTags(CachedOutput cache, List<CompletableFuture<?>> futures) {
        // No kenergyengineering:tags/fluid/ entries in baseline.
    }

    // ═══════════════════════════════════════════════════════════════════
    // Minecraft namespace tags — generated from KERBlocks collections
    // ═══════════════════════════════════════════════════════════════════

    private void generateMinecraftTags(CachedOutput cache, List<CompletableFuture<?>> futures) {
        var mcBlockDir = output.getOutputFolder().resolve("data/minecraft/tags/block");

        // ── block/needs_iron_tool ─────────────────────────────────────
        // Ores + storage blocks + raw storage blocks (not functional blocks)
        writeTag(cache, mcBlockDir, futures, "needs_iron_tool.json",
                KERBlocks.getAllNeedsIronTool().stream()
                        .map(KERTagProvider::blockId)
                        .toList(),
                false);

        // ── block/mineable/pickaxe ─────────────────────────────────────
        // Ores + storage + raw storage + all functional blocks
        writeTag(cache, mcBlockDir.resolve("mineable"), futures, "pickaxe.json",
                KERBlocks.getAllMineablePickaxe().stream()
                        .map(KERTagProvider::blockId)
                        .toList(),
                false);
    }

    // ═══════════════════════════════════════════════════════════════════
    // Utilities
    // ═══════════════════════════════════════════════════════════════════

    @SafeVarargs
    private static <T> List<T> list(T... elements) {
        return new ArrayList<>(List.of(elements));
    }

    private void writeTag(CachedOutput cache, Path dir, List<CompletableFuture<?>> futures,
                          String fileName, List<String> values) {
        writeTag(cache, dir, futures, fileName, values, false);
    }

    private void writeTag(CachedOutput cache, Path dir, List<CompletableFuture<?>> futures,
                          String fileName, List<String> values, boolean replace) {
        var json = new JsonObject();
        json.addProperty("replace", replace);

        var array = new JsonArray();
        for (var value : values) {
            array.add(value);
        }
        json.add("values", array);

        writeJson(cache, dir.resolve(fileName), json, futures);
    }

    private void writeJson(CachedOutput cache, Path file, JsonElement json, List<CompletableFuture<?>> futures) {
        futures.add(DataProvider.saveStable(cache, json, file));
    }

    @Override
    public String getName() {
        return "KER Tag Provider";
    }
}
