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

    /**
     * 主动面开关禁用标签：带对应标签的方块不能开启该类资源的主动输入/输出。
     * 基础模组当前不打条目，留给整合包按需整体收回某类资源的主动面开关。
     */
    public static final TagKey<Block> NO_ACTIVE_FACE_ENERGY = blockTag("no_active_face_energy");
    public static final TagKey<Block> NO_ACTIVE_FACE_ITEM = blockTag("no_active_face_item");
    public static final TagKey<Block> NO_ACTIVE_FACE_FLUID = blockTag("no_active_face_fluid");

    public static final TagKey<Item> MOULDS = itemTag("moulds");

    private static TagKey<Block> blockTag(String path) {
        return BlockTags.create(Identifier.fromNamespaceAndPath(KER.MOD_ID, path));
    }

    private static TagKey<Item> itemTag(String path) {
        return ItemTags.create(Identifier.fromNamespaceAndPath(KER.MOD_ID, path));
    }

    public static void init() {}
}
