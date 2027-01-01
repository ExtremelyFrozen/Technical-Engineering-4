package com.modularmc.ker.common.block.machine;

import com.modularmc.ker.api.transmission.ConnectionType;
import com.modularmc.ker.api.transmission.ITransmitterProvider;
import com.modularmc.ker.api.transmission.Transmitter;
import com.modularmc.ker.common.blockentity.PipeBlockEntity;
import com.modularmc.ker.common.item.SpannerItem;
import com.modularmc.ker.utils.ComponentHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;
import java.util.concurrent.atomic.AtomicReferenceArray;

public class CableBased extends HorizontalMachineBlock implements SimpleWaterloggedBlock {

    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    public static final Map<Direction, IntegerProperty> CONNECTION = Map.of(
            Direction.NORTH, IntegerProperty.create("north", 0, 2),
            Direction.EAST, IntegerProperty.create("east", 0, 2),
            Direction.SOUTH, IntegerProperty.create("south", 0, 2),
            Direction.WEST, IntegerProperty.create("west", 0, 2),
            Direction.UP, IntegerProperty.create("up", 0, 2),
            Direction.DOWN, IntegerProperty.create("down", 0, 2));

    protected static final VoxelShape CORE_SHAPE = Block.box(5, 5, 5, 11, 11, 11);
    // ── Shape helpers matching JSON model sizes ──────────────────────────
    // Type 1 (part) — 6×6×5 connector: core face → block edge
    private static final VoxelShape[] PART_SHAPES = new VoxelShape[6];
    // Type 2 (connect) — 6×6×4 inner + 8×8×2 flange at block edge
    private static final VoxelShape[] CONNECT_SHAPES = new VoxelShape[6];
    static {
        Direction[] dirs = Direction.values();
        for (int i = 0; i < 6; i++) {
            Direction d = dirs[i];
            VoxelShape part, connect;
            switch (d) {
                case NORTH -> {
                    part = Block.box(5, 5, 0, 11, 11, 5);
                    connect = Shapes.or(Block.box(5, 5, 1, 11, 11, 5), Block.box(4, 4, 0, 12, 12, 2));
                }
                case SOUTH -> {
                    part = Block.box(5, 5, 11, 11, 11, 16);
                    connect = Shapes.or(Block.box(5, 5, 11, 11, 11, 15), Block.box(4, 4, 14, 12, 12, 16));
                }
                case EAST -> {
                    part = Block.box(11, 5, 5, 16, 11, 11);
                    connect = Shapes.or(Block.box(11, 5, 5, 15, 11, 11), Block.box(14, 4, 4, 16, 12, 12));
                }
                case WEST -> {
                    part = Block.box(0, 5, 5, 5, 11, 11);
                    connect = Shapes.or(Block.box(1, 5, 5, 5, 11, 11), Block.box(0, 4, 4, 2, 12, 12));
                }
                case UP -> {
                    part = Block.box(5, 11, 5, 11, 16, 11);
                    connect = Shapes.or(Block.box(5, 11, 5, 11, 15, 11), Block.box(4, 14, 4, 12, 16, 12));
                }
                case DOWN -> {
                    part = Block.box(5, 0, 5, 11, 5, 11);
                    connect = Shapes.or(Block.box(5, 1, 5, 11, 5, 11), Block.box(4, 0, 4, 12, 2, 12));
                }
                default -> {
                    throw new AssertionError("unexpected direction: " + d);
                }
            }
            PART_SHAPES[i] = part;
            CONNECT_SHAPES[i] = connect;
        }
    }

    /**
     * Thread-safe shape cache shared across all Cable/Pipe block variants.
     * <p>
     * Key = base-3 encoding of the six connection property values (0..2 each),
     * read in {@link Direction#values()} order: DOWN, UP, NORTH, SOUTH, WEST, EAST.
     * Range [0, 728] covers all 3^6 = 729 connection combinations.
     * <p>
     * {@code ACTIVE}, {@code FACING}, and {@code WATERLOGGED} are deliberately
     * excluded from the key because {@link #buildShape(BlockState)} only reads
     * the six connection properties. Including them would inflate the cache to
     * 11,664 entries per block variant without any benefit.
     */
    private static final AtomicReferenceArray<VoxelShape> SHAPE_CACHE = new AtomicReferenceArray<>(729);

    public CableBased(Properties props) {
        super(props);
    }

    public CableBased() {
        this(Properties.of()
                .mapColor(MapColor.NONE)
                .strength(1, 3)
                .sound(BlockSoundSets.GLASS)
                .noOcclusion()
                .isViewBlocking((s, l, p, box) -> false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(WATERLOGGED);
        CONNECTION.values().forEach(builder::add);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return buildShape(state);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return buildShape(state);
    }

    private static VoxelShape buildShape(BlockState state) {
        // Cache key from the six connection properties only.
        // ACTIVE, FACING, WATERLOGGED are NOT read by this method,
        // so they are excluded — keeping the cache at 729 entries
        // instead of 11,664 per block variant across 7 blocks.
        Direction[] dirs = Direction.values(); // DOWN, UP, NORTH, SOUTH, WEST, EAST
        int key = 0;
        int mult = 1;
        for (int i = 0; i < 6; i++) {
            key += state.getValue(CONNECTION.get(dirs[i])) * mult;
            mult *= 3;
        }

        // Fast path: already cached (lock-free O(1) read)
        VoxelShape cached = SHAPE_CACHE.get(key);
        if (cached != null) {
            return cached;
        }

        // Compute shape via original Shapes.or() logic — unchanged semantics
        VoxelShape shape = CORE_SHAPE;
        for (int i = 0; i < 6; i++) {
            int conn = state.getValue(CONNECTION.get(dirs[i]));
            if (conn == 1) {
                shape = Shapes.or(shape, PART_SHAPES[i]);
            } else if (conn == 2) {
                shape = Shapes.or(shape, CONNECT_SHAPES[i]);
            }
        }

        // Publish to cache atomically.
        // If another thread computed first, use the already-cached value.
        if (!SHAPE_CACHE.compareAndSet(key, null, shape)) {
            shape = SHAPE_CACHE.get(key);
        }

        return shape;
    }

    /**
     * 由 BE 的传输节点权威连接位驱动外观刷新。
     * 连接位由 {@link ITransmitterProvider#refreshRenderState()} 写入 BlockState（仅 UPDATE_CLIENTS）。
     */
    public void updateConnections(Level level, BlockPos pos) {
        if (level.isClientSide()) {
            return;
        }
        if (level.getBlockEntity(pos) instanceof ITransmitterProvider provider) {
            provider.refreshRenderState();
        }
    }

    /**
     * 按落点解析被点击的连接臂方向。
     * <p>{@code hit.getDirection()} 是击中面法线，不一定等于连接臂朝向（例如斜着点连接臂侧面），
     * 因此先按落点与六向连接件（part/connect）的包围盒匹配，命中不了才回退到面法线。
     */
    private static Direction resolveClickedEdge(BlockHitResult hit, BlockPos pos) {
        Vec3 rel = hit.getLocation().subtract(pos.getX(), pos.getY(), pos.getZ());
        for (Direction d : Direction.values()) {
            int i = d.ordinal();
            // 容差 0.02：点击臂表面时落点在 box 边界上，需外扩才能命中
            for (AABB bb : PART_SHAPES[i].toAabbs()) {
                if (bb.inflate(0.02).contains(rel)) {
                    return d;
                }
            }
            for (AABB bb : CONNECT_SHAPES[i].toAabbs()) {
                if (bb.inflate(0.02).contains(rel)) {
                    return d;
                }
            }
        }
        return null;
    }

    /**
     * 扳手调边：设备边按 输入(PUSH) → 输出(PULL) → 禁用(NONE) → 无(NORMAL) 四态循环，
     * 以容器视角描述该面；管道间边保持 NONE/NORMAL 二态（断开/连接）。
     * 非扳手交互回落到 BaseMachineBlock 原有流程（过滤管道潜行右键开 GUI 等）。
     */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof SpannerItem) || player.isShiftKeyDown()) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(level.getBlockEntity(pos) instanceof ITransmitterProvider provider) || provider.getTransmitter() == null) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        Transmitter<?, ?, ?> transmitter = provider.getTransmitter();
        Direction clicked = resolveClickedEdge(hit, pos);
        if (clicked == null) {
            // 点击管道核心本体（非任何连接臂）：不属于任何边，不切换模式
            return InteractionResult.PASS;
        }
        ConnectionType old = transmitter.getConnectionType(clicked);
        boolean neighborIsTransmitter = level.getBlockEntity(pos.relative(clicked)) instanceof ITransmitterProvider;
        ConnectionType next;
        String modeKey;
        if (neighborIsTransmitter) {
            // 管道间边不区分方向：保持 断开 ↔ 连接。
            next = old == ConnectionType.NONE ? ConnectionType.NORMAL : ConnectionType.NONE;
            modeKey = next == ConnectionType.NONE ? "pipe_none" : "pipe_normal";
        } else {
            // 容器视角：输入(管道→容器) → 输出(容器→管道) → 禁用(断开) → 无(默认连接) → 输入。
            next = switch (old) {
                case PUSH -> ConnectionType.PULL;
                case PULL -> ConnectionType.NONE;
                case NONE -> ConnectionType.NORMAL;
                case NORMAL -> ConnectionType.PUSH;
            };
            modeKey = switch (next) {
                case PUSH -> "push";
                case PULL -> "pull";
                case NONE -> "device_none";
                case NORMAL -> "device_normal";
            };
        }
        transmitter.setConnectionTypeRaw(clicked, next);
        transmitter.onModeChange(clicked);
        transmitter.refreshConnections();
        transmitter.rebuild();
        provider.refreshRenderState();
        Component feedback = Component.translatable(ComponentHelper.getKey("connection_mode"))
                .append(": ")
                .append(Component.translatable(ComponentHelper.getKey("connection_mode." + modeKey)));
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendSystemMessage(feedback, true);
        } else {
            player.sendSystemMessage(feedback);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        FluidState fluid = context.getLevel().getFluidState(context.getClickedPos());
        BlockState state = defaultBlockState();
        state = state.setValue(ACTIVE, false)
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(WATERLOGGED, fluid.getType() == Fluids.WATER);
        for (Direction dir : Direction.values()) {
            state = state.setValue(CONNECTION.get(dir), 0);
        }
        return state;
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource() : super.getFluidState(state);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide()) {
            refreshTransmitter(level, pos);
        }
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, net.minecraft.world.level.redstone.Orientation orientation, boolean moved) {
        super.neighborChanged(state, level, pos, neighborBlock, orientation, moved);
        if (!level.isClientSide()) {
            refreshTransmitter(level, pos);
        }
    }

    private static void refreshTransmitter(Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof ITransmitterProvider provider) {
            provider.getTransmitter().refreshConnections();
            provider.refreshRenderState();
        }
    }
}
