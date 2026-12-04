package com.modularmc.ten.common.features;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.LakeFeature;
import org.jetbrains.annotations.NotNull;

public class SpringLakeFeature extends LakeFeature {
    private final Block block;
    public SpringLakeFeature(Codec<Configuration> codec, Block block) {
        super(codec);
        this.block = block;
    }

    @Override
    public boolean place(@NotNull FeaturePlaceContext<Configuration> context) {
        boolean place = super.place(context);
        findSolidUnderLake(context.level(), context.origin().offset(8, 0, 8));
        return place;
    }

    private void findSolidUnderLake(WorldGenLevel level, BlockPos center) {
        int maxHorizontalRadius = 4;
        int maxDownSearch = 8;

        for (int r = 0; r <= maxHorizontalRadius; r++) {
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, 0, -r), center.offset(r, 0, r))) {
                if (distSq(pos.getX() - center.getX(), pos.getZ() - center.getZ()) != r * r)
                    continue;
                for (int down = 0; down < maxDownSearch; down++) {
                    if (!level.getFluidState(pos.below(down)).isEmpty()) {
                        if (level.getBlockState(pos.below(down + 1)).isSolid()) {
                            BlockState state = block.defaultBlockState();
                            level.setBlock(pos.below(down + 1), state, 2);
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
