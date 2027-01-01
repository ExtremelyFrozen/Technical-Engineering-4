package com.modularmc.ker.common.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

public class KERBaseBlock extends Block {

    public static Properties createProperties(double h, double r, MapColor color, ResourceKey<BlockSoundSet> s, int light, boolean solid) {
        var p = BlockBehaviour.Properties.of()
                .mapColor(color)
                .strength((float) h, (float) r)
                .requiresCorrectToolForDrops()
                .lightLevel(state -> light)
                .sound(s);
        if (!solid) p.noOcclusion();
        return p;
    }

    public KERBaseBlock(double h, double r, MapColor color, ResourceKey<BlockSoundSet> s, int light, boolean solid) {
        super(createProperties(h, r, color, s, light, solid));
    }

    public KERBaseBlock(Properties p) {
        super(p);
    }
}
