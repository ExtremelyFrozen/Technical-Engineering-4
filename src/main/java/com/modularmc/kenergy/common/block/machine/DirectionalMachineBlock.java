package com.modularmc.kenergy.common.block.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;

public class DirectionalMachineBlock extends BaseMachineBlock {

    public static final DirectionProperty FACING = DirectionProperty.create("facing", d -> true);

    private static final Map<Direction, VoxelShape> SHAPES = Map.of(
            Direction.NORTH, Block.box(1, 1, 0, 15, 15, 3),
            Direction.SOUTH, Block.box(1, 1, 13, 15, 15, 16),
            Direction.EAST, Block.box(13, 1, 1, 16, 15, 15),
            Direction.WEST, Block.box(0, 1, 1, 3, 15, 15),
            Direction.UP, Block.box(1, 13, 1, 15, 16, 15),
            Direction.DOWN, Block.box(1, 0, 1, 15, 3, 15));

    /**
     * 频道方块统一属性：与机器同硬度并带 noOcclusion（六向薄壳形状需要）。
     *
     * <p>
     * 注册处必须经 {@code .properties(DirectionalMachineBlock::applyChannelProperties)} 套用，
     * 原因同 {@link BaseMachineBlock#applyMachineProperties}。
     */
    public static BlockBehaviour.Properties applyChannelProperties(BlockBehaviour.Properties props) {
        return props.mapColor(MapColor.METAL)
                // 与 BaseMachineBlock 同口径：铁块硬度，避免机器被轻易破坏
                .strength(5, 6)
                .requiresCorrectToolForDrops()
                .sound(SoundType.STONE)
                .lightLevel(state -> state.getValue(ACTIVE) ? 6 : 0)
                .noOcclusion();
    }

    public DirectionalMachineBlock() {
        this(applyChannelProperties(Properties.of()));
    }

    public DirectionalMachineBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ACTIVE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState()
                .setValue(FACING, context.getClickedFace().getOpposite())
                .setValue(ACTIVE, false);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }
}
