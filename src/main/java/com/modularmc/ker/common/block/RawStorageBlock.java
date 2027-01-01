package com.modularmc.ker.common.block;

import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.material.MapColor;

public class RawStorageBlock extends KERBaseBlock {

    public RawStorageBlock(double hs) {
        super(createProperties(hs, hs, MapColor.STONE, BlockSoundSets.STONE, 0, true));
    }
}
