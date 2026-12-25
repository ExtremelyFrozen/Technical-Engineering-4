package com.modularmc.ker.common.data;

import com.modularmc.ker.KER;

import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public class KERTags {

    public static final TagKey<Block> MACHINES = blockTag("machines");
    public static final TagKey<Block> WRENCH_DISMANTLEABLE = blockTag("wrench_dismantleable");
    public static final TagKey<Item> MOULDS = itemTag("moulds");

    private static TagKey<Block> blockTag(String path) {
        return BlockTags.create(Identifier.fromNamespaceAndPath(KER.MOD_ID, path));
    }

    private static TagKey<Item> itemTag(String path) {
        return ItemTags.create(Identifier.fromNamespaceAndPath(KER.MOD_ID, path));
    }

    public static void init() {}
}
