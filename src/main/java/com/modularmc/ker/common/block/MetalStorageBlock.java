package com.modularmc.ker.common.block;

import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.material.MapColor;

public class MetalStorageBlock extends KERBaseBlock {

    public MetalStorageBlock(double hs) {
        super(createProperties(hs, hs, MapColor.METAL, BlockSoundSets.METAL, 0, true));
    }
}
