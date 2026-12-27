package com.modularmc.kenergy.data;

import com.modularmc.kenergy.KER;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * 虚拟采掘数据生成：把冰川开采 / 熔岩开采的产物与概率写成
 * {@code data/kenergyengineering/recipe/virtual_mining/*.json}。
 *
 * <p>生成的 JSON 是运行期事实源；数据包或 KubeJS 覆盖同名文件即可调整产出表、
 * 追加最多 9 条物品产出与 2 条流体产出。
 */
public class KERVirtualMiningGen implements DataProvider {

    private record ItemEntry(String id, int count, double chance) {}

    private record FluidEntry(String id, int amount, double chance) {}

    private record RecipeSpec(String name, String upgrade, List<ItemEntry> items, List<FluidEntry> fluids) {}

    private final PackOutput output;

    public KERVirtualMiningGen(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        Path dir = output.getOutputFolder().resolve("data/" + KER.MOD_ID + "/recipe/virtual_mining");
        List<CompletableFuture<?>> futures = new ArrayList<>();
        for (RecipeSpec spec : recipes()) {
            futures.add(DataProvider.saveStable(cache, json(spec), dir.resolve(spec.name() + ".json")));
        }
        return CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new));
    }

    private static JsonObject json(RecipeSpec spec) {
        JsonObject root = new JsonObject();
        root.addProperty("type", KER.MOD_ID + ":virtual_mining");
        root.addProperty("upgrade", KER.MOD_ID + ":" + spec.upgrade());

        JsonArray outputs = new JsonArray();
        for (ItemEntry entry : spec.items()) {
            JsonObject item = new JsonObject();
            item.addProperty("item", entry.id());
            if (entry.count() != 1) item.addProperty("count", entry.count());
            item.addProperty("chance", entry.chance());
            outputs.add(item);
        }
        root.add("outputs", outputs);

        if (!spec.fluids().isEmpty()) {
            JsonArray fluids = new JsonArray();
            for (FluidEntry entry : spec.fluids()) {
                JsonObject fluid = new JsonObject();
                fluid.addProperty("fluid", entry.id());
                fluid.addProperty("amount", entry.amount());
                fluid.addProperty("chance", entry.chance());
                fluids.add(fluid);
            }
            root.add("fluids", fluids);
        }
        return root;
    }

    private static List<RecipeSpec> recipes() {
        return List.of(
                new RecipeSpec("ice_levelup", "ice_levelup", List.of(
                        new ItemEntry("minecraft:ice", 1, 0.75),
                        new ItemEntry("minecraft:packed_ice", 1, 0.1875),
                        new ItemEntry("minecraft:blue_ice", 1, 0.0625)
                ), List.of()),
                new RecipeSpec("magma_levelup", "magma_levelup", List.of(
                        new ItemEntry("minecraft:magma_block", 1, 0.75),
                        new ItemEntry("minecraft:magma_cream", 1, 0.25)
                ), List.of())
        );
    }

    @Override
    public String getName() {
        return "KER Virtual Mining Recipes";
    }
}