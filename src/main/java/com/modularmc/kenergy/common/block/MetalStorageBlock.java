package com.modularmc.kenergy.common.block;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;

public class MetalStorageBlock extends KERBaseBlock {

    public MetalStorageBlock(double hs) {
        super(createProperties(hs, hs, MapColor.METAL, SoundType.METAL, 0, true));
    }
}
