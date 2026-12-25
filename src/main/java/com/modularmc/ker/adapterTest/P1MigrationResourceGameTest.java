package com.modularmc.ker.adapterTest;

import com.modularmc.ker.KER;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.testframework.annotation.TestHolder;
import net.neoforged.testframework.gametest.EmptyTemplate;
import net.neoforged.testframework.gametest.ExtendedGameTestHelper;
import net.neoforged.testframework.gametest.GameTest;

import java.util.List;
import java.util.Optional;

/**
 * P1 迁移资源：1.21.1 独有的 30 条配方与 3 个兼容标签必须真的被数据包加载。
 */
public class P1MigrationResourceGameTest {

    private static final List<String> RECIPES = List.of(
            "pulverizer/amethyst",
            "pulverizer/andesite",
            "pulverizer/bone_block",
            "pulverizer/coarse_dirt",
            "pulverizer/cobbled_deepslate",
            "pulverizer/cobweb",
            "pulverizer/dark_prismarine",
            "pulverizer/deepslate",
            "pulverizer/diorite",
            "pulverizer/emerald_ore",
            "pulverizer/glass",
            "pulverizer/granite",
            "pulverizer/lapis_ore",
            "pulverizer/mossy_cobblestone",
            "pulverizer/nether_wart",
            "pulverizer/prismarine_brick",
            "pulverizer/prismarine_shard",
            "pulverizer/prismarine",
            "pulverizer/quartz_block",
            "pulverizer/quartz_slabs",
            "pulverizer/quartz_stairs",
            "pulverizer/stone",
            "pulverizer/tuff",
            "pulverizer/white_dye",
            "pulverizer/wool",
            "vanilla/machine/channel_connector",
            "vanilla/machine/machine_block_breaker",
            "vanilla/machine/machine_block_former",
            "vanilla/machine/machine_cooler",
            "induction_furnace/mushrium_ingot"
    );

    /** 这两条按 EnderIO 兼容开关条件加载，测试环境允许被条件跳过，但文件必须在。 */
    private static final List<String> CONDITIONAL = List.of(
            "pulverizer/cobbled_deepslate",
            "pulverizer/mossy_cobblestone"
    );

    private static final List<String> MOULDS = List.of(
            "mould_blank", "mould_gear", "mould_plate", "mould_rod", "mould_string",
            "mould_compressed_small", "mould_compressed_large", "mould_split", "mould_coin", "mould_dense_plate"
    );

    @TestHolder(value = "ported_p1_recipes_are_loaded", enabledByDefault = true)
    @GameTest(required = true)
    @EmptyTemplate(value = "5x5x5", floor = true)
    public static void portedRecipesAreLoaded(ExtendedGameTestHelper helper) {
        var recipes = ((net.minecraft.world.item.crafting.RecipeManager) helper.getLevel().recipeAccess()).getRecipes();
        for (String path : RECIPES) {
            String resource = "data/kenergyengineering/recipe/" + path + ".json";
            helper.assertTrue(P1MigrationResourceGameTest.class.getClassLoader().getResource(resource) != null,
                    "recipe resource " + resource + " must be present");
            if (CONDITIONAL.contains(path)) {
                continue;
            }
            Identifier id = Identifier.fromNamespaceAndPath(KER.MOD_ID, path);
            boolean found = recipes.stream().map(RecipeHolder::id).anyMatch(holderId -> holderId.identifier().equals(id));
            helper.assertTrue(found, "recipe " + id + " must be loaded from the data pack");
        }
        helper.succeed();
    }

    @TestHolder(value = "ported_p1_compat_tags_are_loaded", enabledByDefault = true)
    @GameTest(required = true)
    @EmptyTemplate(value = "5x5x5", floor = true)
    public static void portedTagsAreLoaded(ExtendedGameTestHelper helper) {
        TagKey<Item> spannerTag = TagKey.create(Registries.ITEM,
                Identifier.fromNamespaceAndPath(KER.MOD_ID, "spanner"));
        TagKey<Item> wrenchTag = TagKey.create(Registries.ITEM,
                Identifier.fromNamespaceAndPath("c", "tools/wrench"));
        TagKey<Item> mouldsTag = TagKey.create(Registries.ITEM,
                Identifier.fromNamespaceAndPath("c", "moulds"));

        Identifier spannerId = Identifier.fromNamespaceAndPath(KER.MOD_ID, "spanner");
        helper.assertTrue(containsItem(spannerTag, spannerId), "kenergyengineering:spanner tag must contain the spanner");
        helper.assertTrue(containsItem(wrenchTag, spannerId), "c:tools/wrench must contain the spanner");

        for (String mould : MOULDS) {
            Identifier mouldId = Identifier.fromNamespaceAndPath(KER.MOD_ID, mould);
            helper.assertTrue(containsItem(mouldsTag, mouldId), "c:moulds must contain " + mouldId);
        }
        helper.succeed();
    }

    private static boolean containsItem(TagKey<Item> tag, Identifier expected) {
        for (var holder : BuiltInRegistries.ITEM.getTagOrEmpty(tag)) {
            if (expected.equals(BuiltInRegistries.ITEM.getKey(holder.value()))) {
                return true;
            }
        }
        return false;
    }
}