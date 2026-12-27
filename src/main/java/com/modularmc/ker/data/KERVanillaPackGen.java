package com.modularmc.ker.data;

import com.modularmc.ker.KER;
import com.modularmc.ker.common.data.Mat;

import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.Reader;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;

/**
 * Auto-generates compressor pack/split recipes from vanilla crafting recipes.
 * <p>
 * Reads the loaded item tags ({@code c:storage_blocks/...}) and vanilla crafting
 * recipe JSONs from the data-gen resource manager:
 * <ul>
 * <li>Full 2x2 / 3x3 single-material shaped recipes and 4/9 identical-item
 * shapeless recipes whose result carries a {@code c:storage_blocks} tag (or
 * is a {@code *_block} item such as {@code minecraft:iron_block}) are accepted
 * as 4:1 / 9:1 pack rules.</li>
 * <li>Shapeless 1-input recipes whose input carries a {@code c:storage_blocks}
 * tag are accepted as split rules, regardless of output count.</li>
 * <li>No matching inverse recipe is required; the inverse is synthesized when
 * missing (for example clay → clay block).</li>
 * <li>Mod nugget pairs not covered by the material block/ingot system are kept
 * as explicit extra rules.</li>
 * </ul>
 */
public class KERVanillaPackGen implements DataProvider {

    public static final String STORAGE_TAG_PREFIX = "storage_blocks";

    private final PackOutput output;
    private final ResourceManager resourceManager;

    public KERVanillaPackGen(PackOutput output, ResourceManager resourceManager) {
        this.output = output;
        this.resourceManager = resourceManager;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        Path recipeDir = output.getOutputFolder()
                .resolve("data/" + KER.MOD_ID + "/recipe/compressor");

        Set<String> storageItems = loadCommonStorageItems();
        Map<String, PackRule> packs = discoverPackRules(storageItems);
        Map<String, List<SplitRule>> splits = discoverSplitRules(storageItems);

        // Keep the explicit mod nugget pairs that are not covered by Mat blocks/ingots.
        for (Mat mat : Mat.values()) {
            if (mat.hasNugget && !mat.hasIngot) {
                String unit = mat.itemId("nugget");
                String result = mat.itemId("ingot");
                packs.putIfAbsent(result + "|" + unit + "|9", new PackRule(unit, result, 9));
            }
        }

        List<CompletableFuture<?>> futures = new ArrayList<>();
        Set<String> writtenFiles = new HashSet<>();
        Set<String> splitCovered = new HashSet<>();

        List<PackRule> sortedPacks = new ArrayList<>(packs.values());
        sortedPacks.sort(Comparator.comparing(PackRule::result).thenComparing(PackRule::unit));
        for (PackRule pack : sortedPacks) {
            String mould = pack.count() <= 4 ? "mould_compressed_small" : "mould_compressed_large";

            String cpName = packFileName(pack);
            if (writtenFiles.add(cpName)) {
                futures.add(saveJson(cache, recipeDir.resolve(cpName + ".json"),
                        buildVanilla(pack.unit(), pack.result(), pack.count(), 1, mould)));
            }

            SplitRule split = pickSplit(splits.get(pack.result()), pack);
            String splitUnit = split != null ? split.unit() : pack.unit();
            int splitCount = split != null ? split.count() : pack.count();
            String spSuffix = splitCount == 4 ? "sp4_" : splitCount == 9 ? "sp_" : "sp" + splitCount + "_";
            String spName = spSuffix + key(pack.result());
            if (writtenFiles.add(spName)) {
                futures.add(saveJson(cache, recipeDir.resolve(spName + ".json"),
                        buildVanilla(pack.result(), splitUnit, 1, splitCount, "mould_split")));
            }
            splitCovered.add(pack.result());
        }

        List<String> splitBlocks = new ArrayList<>(splits.keySet());
        splitBlocks.sort(String::compareTo);
        for (String blockId : splitBlocks) {
            if (splitCovered.contains(blockId)) continue;
            List<SplitRule> rules = new ArrayList<>(splits.get(blockId));
            rules.sort(Comparator.comparing(SplitRule::unit));
            for (SplitRule split : rules) {
                String spSuffix = split.count() == 4 ? "sp4_" : split.count() == 9 ? "sp_" : "sp" + split.count() + "_";
                String spName = spSuffix + key(split.block());
                if (writtenFiles.add(spName)) {
                    futures.add(saveJson(cache, recipeDir.resolve(spName + ".json"),
                            buildVanilla(split.block(), split.unit(), 1, split.count(), "mould_split")));
                }
            }
        }

        return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]));
    }

    @Override
    public String getName() {
        return "Vanilla Pack/Split Recipes";
    }

    private CompletableFuture<?> saveJson(CachedOutput cache, Path path, JsonObject json) {
        path.getParent().toFile().mkdirs();
        return DataProvider.saveStable(cache, json, path);
    }

    private JsonObject buildVanilla(String inputId, String outputId, int inputCount, int outputCount, String mould) {
        var j = new JsonObject();
        j.addProperty("type", KER.MOD_ID + ":compressor");
        j.add("inputs", arr(
                ingr("item", "static", inputId, inputCount, null),
                ingr("item", "static", KER.MOD_ID + ":" + mould, null, 0.0)));
        j.add("outputs", arr(
                ingr("item", "static", outputId, outputCount, null)));
        j.addProperty("time", 100);
        return j;
    }

    // ── Discovery ────────────────────────────────────────────────────

    private record PackRule(String unit, String result, int count) {}

    private record SplitRule(String block, String unit, int count) {}

    private record TagDef(Set<String> items, Set<String> refs) {}

    private Set<String> loadCommonStorageItems() {
        Map<String, TagDef> definitions = new TreeMap<>();
        Map<Identifier, List<Resource>> tagStacks = resourceManager.listResourceStacks(
                "tags/item",
                id -> id.getNamespace().equals("c") && id.getPath().startsWith("tags/item/"));

        for (var entry : tagStacks.entrySet()) {
            String path = entry.getKey().getPath();
            if (!path.endsWith(".json")) continue;
            String tagPath = path.substring("tags/item/".length(), path.length() - ".json".length());
            String tagId = "c:" + tagPath;

            Set<String> items = new HashSet<>();
            Set<String> refs = new HashSet<>();
            for (Resource resource : entry.getValue()) {
                try (Reader reader = resource.openAsReader()) {
                    JsonElement root = JsonParser.parseReader(reader);
                    if (!root.isJsonObject()) continue;
                    JsonObject obj = root.getAsJsonObject();
                    if (!obj.has("values") || !obj.get("values").isJsonArray()) continue;
                    for (JsonElement value : obj.getAsJsonArray("values")) {
                        String raw = valueId(value);
                        if (raw == null || raw.isEmpty()) continue;
                        if (raw.startsWith("#")) refs.add(raw.substring(1));
                        else items.add(raw);
                    }
                } catch (Exception ignored) {
                    // Malformed or unreadable third-party tag — ignore its contribution.
                }
            }
            definitions.put(tagId, new TagDef(items, refs));
        }

        Set<String> storageItems = new HashSet<>();
        ArrayDeque<String> queue = new ArrayDeque<>();
        for (String tagId : definitions.keySet()) {
            String path = tagId.substring(tagId.indexOf(':') + 1);
            if (path.startsWith(STORAGE_TAG_PREFIX)) queue.add(tagId);
        }
        Set<String> visited = new HashSet<>();
        while (!queue.isEmpty()) {
            String tagId = queue.poll();
            if (!visited.add(tagId)) continue;
            TagDef def = definitions.get(tagId);
            if (def == null) continue;
            storageItems.addAll(def.items());
            for (String ref : def.refs()) {
                String normalized = ref.contains(":") ? ref : "c:" + ref;
                if (!visited.contains(normalized)) queue.add(normalized);
            }
        }
        return storageItems;
    }

    private Map<String, PackRule> discoverPackRules(Set<String> storageItems) {
        Map<String, PackRule> packs = new LinkedHashMap<>();
        Map<Identifier, Resource> recipes = resourceManager.listResources(
                "recipe",
                id -> id.getNamespace().equals("minecraft") && id.getPath().endsWith(".json"));

        for (var entry : recipes.entrySet()) {
            try (Reader reader = entry.getValue().openAsReader()) {
                JsonElement root = JsonParser.parseReader(reader);
                if (!root.isJsonObject()) continue;
                JsonObject obj = root.getAsJsonObject();
                String type = stringField(obj, "type");
                PackRule rule = "minecraft:crafting_shaped".equals(type) ? parseShapedPack(obj, storageItems) : "minecraft:crafting_shapeless".equals(type) ? parseShapelessPack(obj, storageItems) : null;
                if (rule != null) {
                    packs.putIfAbsent(rule.result() + "|" + rule.unit() + "|" + rule.count(), rule);
                }
            } catch (Exception ignored) {
                // Ignore unreadable recipe files.
            }
        }
        return packs;
    }

    private Map<String, List<SplitRule>> discoverSplitRules(Set<String> storageItems) {
        Map<String, List<SplitRule>> splits = new HashMap<>();
        Map<Identifier, Resource> recipes = resourceManager.listResources(
                "recipe",
                id -> id.getNamespace().equals("minecraft") && id.getPath().endsWith(".json"));

        for (var entry : recipes.entrySet()) {
            try (Reader reader = entry.getValue().openAsReader()) {
                JsonElement root = JsonParser.parseReader(reader);
                if (!root.isJsonObject()) continue;
                JsonObject obj = root.getAsJsonObject();
                if (!"minecraft:crafting_shapeless".equals(stringField(obj, "type"))) continue;

                JsonArray ingredients = arrayField(obj, "ingredients");
                if (ingredients == null || ingredients.size() != 1) continue;
                String input = ingredientItem(ingredients.get(0));
                if (input == null || !storageItems.contains(input)) continue;

                JsonObject result = objectField(obj, "result");
                String output = resultItemId(result);
                int count = resultCount(result);
                if (output == null || count <= 1) continue;

                splits.computeIfAbsent(input, k -> new ArrayList<>())
                        .add(new SplitRule(input, output, count));
            } catch (Exception ignored) {
                // Ignore unreadable recipe files.
            }
        }
        return splits;
    }

    private PackRule parseShapedPack(JsonObject obj, Set<String> storageItems) {
        JsonArray pattern = arrayField(obj, "pattern");
        JsonObject key = objectField(obj, "key");
        if (pattern == null || key == null) return null;
        int size = pattern.size();
        if (size != 2 && size != 3) return null;

        String common = null;
        for (JsonElement rowEl : pattern) {
            if (!rowEl.isJsonPrimitive()) return null;
            String row = rowEl.getAsString();
            if (row.length() != size) return null;
            for (int i = 0; i < row.length(); i++) {
                char ch = row.charAt(i);
                if (ch == ' ') return null;
                if (!key.has(String.valueOf(ch))) return null;
                String item = ingredientItem(key.get(String.valueOf(ch)));
                if (item == null) return null;
                if (common == null) common = item;
                else if (!common.equals(item)) return null;
            }
        }
        if (common == null) return null;

        JsonObject result = objectField(obj, "result");
        String resultId = resultItemId(result);
        int count = resultCount(result);
        if (resultId == null || count != 1) return null;
        if (!isStorageResult(resultId, storageItems)) return null;

        return new PackRule(common, resultId, size * size);
    }

    private PackRule parseShapelessPack(JsonObject obj, Set<String> storageItems) {
        JsonArray ingredients = arrayField(obj, "ingredients");
        if (ingredients == null) return null;
        int size = ingredients.size();
        if (size != 4 && size != 9) return null;

        String common = null;
        for (JsonElement ingredient : ingredients) {
            String item = ingredientItem(ingredient);
            if (item == null) return null;
            if (common == null) common = item;
            else if (!common.equals(item)) return null;
        }
        if (common == null) return null;

        JsonObject result = objectField(obj, "result");
        String resultId = resultItemId(result);
        int count = resultCount(result);
        if (resultId == null || count != 1) return null;
        if (!isStorageResult(resultId, storageItems)) return null;

        return new PackRule(common, resultId, size);
    }

    /**
     * 4:1 / 9:1 产物与拆分输入的匹配范围：带 {@code c:storage_blocks} 标签，
     * 或原版方块形式的 {@code *_block} 产物（如 {@code minecraft:iron_block}）。
     */
    private static boolean isStorageResult(String itemId, Set<String> storageItems) {
        return storageItems.contains(itemId) || itemId.endsWith("_block");
    }

    // ── JSON / ingredient helpers ────────────────────────────────────

    private static SplitRule pickSplit(List<SplitRule> candidates, PackRule pack) {
        if (candidates == null || candidates.isEmpty()) return null;
        for (SplitRule split : candidates) {
            if (split.unit().equals(pack.unit()) && split.count() == pack.count()) return split;
        }
        for (SplitRule split : candidates) {
            if (split.unit().equals(pack.unit())) return split;
        }
        return candidates.get(0);
    }

    private static String packFileName(PackRule pack) {
        if (pack.count() == 4) return "cp4_" + key(pack.result());
        if (pack.count() == 9) return "cp_" + key(pack.unit());
        return "cp" + pack.count() + "_" + key(pack.result());
    }

    private static String valueId(JsonElement value) {
        if (value == null) return null;
        if (value.isJsonPrimitive()) return value.getAsString();
        if (value.isJsonObject() && value.getAsJsonObject().has("id")) {
            JsonElement id = value.getAsJsonObject().get("id");
            return id.isJsonPrimitive() ? id.getAsString() : null;
        }
        return null;
    }

    private static String ingredientItem(JsonElement ingredient) {
        if (ingredient == null) return null;
        if (ingredient.isJsonPrimitive()) return normalizeItemId(ingredient.getAsString());
        if (ingredient.isJsonArray()) {
            JsonArray arr = ingredient.getAsJsonArray();
            if (arr.size() != 1) return null;
            return ingredientItem(arr.get(0));
        }
        if (ingredient.isJsonObject()) {
            JsonObject obj = ingredient.getAsJsonObject();
            if (obj.has("tag")) return null;
            if (obj.has("item") && obj.get("item").isJsonPrimitive()) {
                return normalizeItemId(obj.get("item").getAsString());
            }
            if (obj.has("id") && obj.get("id").isJsonPrimitive()) {
                return normalizeItemId(obj.get("id").getAsString());
            }
        }
        return null;
    }

    private static String normalizeItemId(String raw) {
        if (raw == null || raw.isEmpty() || raw.startsWith("#")) return null;
        return raw.contains(":") ? raw : "minecraft:" + raw;
    }

    private static String resultItemId(JsonObject result) {
        if (result == null) return null;
        if (result.has("id") && result.get("id").isJsonPrimitive()) {
            return normalizeItemId(result.get("id").getAsString());
        }
        if (result.has("item") && result.get("item").isJsonPrimitive()) {
            return normalizeItemId(result.get("item").getAsString());
        }
        return null;
    }

    private static int resultCount(JsonObject result) {
        if (result != null && result.has("count") && result.get("count").isJsonPrimitive()) {
            return result.get("count").getAsInt();
        }
        return 1;
    }

    private static String stringField(JsonObject obj, String name) {
        if (obj == null || !obj.has(name) || !obj.get(name).isJsonPrimitive()) return null;
        return obj.get(name).getAsString();
    }

    private static JsonObject objectField(JsonObject obj, String name) {
        if (obj == null || !obj.has(name) || !obj.get(name).isJsonObject()) return null;
        return obj.getAsJsonObject(name);
    }

    private static JsonArray arrayField(JsonObject obj, String name) {
        if (obj == null || !obj.has(name) || !obj.get(name).isJsonArray()) return null;
        return obj.getAsJsonArray(name);
    }

    private static String key(String id) {
        return id.replace(':', '_');
    }

    private static JsonObject ingr(String form, String type, String key, Integer count, Double chance) {
        var o = new JsonObject();
        o.addProperty("form", form);
        o.addProperty("type", type);
        o.addProperty("key", key);
        if (count != null) o.addProperty("count", count);
        if (chance != null) o.addProperty("chance", chance);
        return o;
    }

    private static JsonArray arr(Object... items) {
        var a = new JsonArray();
        for (var item : items) {
            if (item instanceof JsonElement je) a.add(je);
            else a.add(item.toString());
        }
        return a;
    }
}
