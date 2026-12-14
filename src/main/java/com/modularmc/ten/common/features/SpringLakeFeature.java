package com.modularmc.ten.common.features;

import com.modularmc.ten.common.block.SpringBlock;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.LakeFeature;
import org.jetbrains.annotations.NotNull;

public class SpringLakeFeature extends LakeFeature {
    private final SpringBlock block;
    public SpringLakeFeature(Codec<Configuration> codec, SpringBlock block) {
        super(codec);
        this.block = block;
    }

    @Override
    public boolean place(@NotNull FeaturePlaceContext<Configuration> context) {
        boolean place = super.place(context);
        if (place) placeSpring(context.level(), context.origin().offset(8, 0, 8));
        return place;
    }

    private void placeSpring(WorldGenLevel level, BlockPos center) {
        int maxHorizontalRadius = 4;
        int maxDownSearch = 8;

        for (int r = 0; r <= maxHorizontalRadius; r++) {
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, 0, -r), center.offset(r, 0, r))) {
                if (distSq(pos.getX() - center.getX(), pos.getZ() - center.getZ()) != r * r)
                    continue;
                for (int down = 0; down < maxDownSearch; down++) {
                    if (!level.getFluidState(pos.below(down)).isEmpty()) {
                        if (level.getBlockState(pos.below(down + 1)).isSolid()) {
                            level.setBlock(pos.below(down + 1), block.defaultBlockState(), 2);
                            level.setBlock(pos, block.getFluid().defaultFluidState().createLegacyBlock(), 2);
                            return;
                        }
                    }
                }
            }
        }
    }

    private static int distSq(int x, int z) {
        return x * x + z * z;
    }
}
