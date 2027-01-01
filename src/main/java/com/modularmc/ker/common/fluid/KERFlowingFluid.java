package com.modularmc.ker.common.fluid;

import java.util.function.Supplier;

import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;

/**
 * 26.4.1 迁移：原版流体会在 Minecraft 26.4.1 中合并为单流体（SOURCE/LEVEL 状态属性），
 * 且 {@link BaseFlowingFluid} 不再提供可配置的流距/衰减/流动延迟，也不再有 Source/Flowing 子类。
 * 此类保留 KER 各流体原本的流动参数。
 */
public class KERFlowingFluid extends BaseFlowingFluid {
    private final int slopeFindDistance;
    private final int dropOff;
    private final int tickDelay;

    public KERFlowingFluid(Fluid.Properties properties, Supplier<? extends LiquidBlock> block,
                           int slopeFindDistance, int dropOff, int tickDelay) {
        super(properties, block);
        this.slopeFindDistance = slopeFindDistance;
        this.dropOff = dropOff;
        this.tickDelay = tickDelay;
    }

    @Override
    protected int getSlopeFindDistance(LevelReader worldIn) {
        return slopeFindDistance;
    }

    @Override
    protected int getDropOff(LevelReader worldIn) {
        return dropOff;
    }

    @Override
    public int getTickDelay(LevelReader level) {
        return tickDelay;
    }
}
