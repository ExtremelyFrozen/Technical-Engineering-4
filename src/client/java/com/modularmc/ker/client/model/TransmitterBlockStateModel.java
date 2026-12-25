package com.modularmc.ker.client.model;

import com.mojang.math.Quadrant;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.modularmc.ker.KER;
import com.modularmc.ker.common.block.machine.BaseMachineBlock;
import com.modularmc.ker.common.block.machine.CableBased;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.neoforged.neoforge.client.model.DynamicBlockStateModel;
import net.neoforged.neoforge.client.model.block.CustomUnbakedBlockStateModel;

import java.util.List;
import java.util.Optional;

/**
 * 26.1.2 线缆/管道动态模型：替代 blockstate multipart 的 2 × 27 静态选择器。
 * <p>
 * 每个方块状态只引用一个模型类型 {@code kenergyengineering:transmitter}；
 * bake 阶段把 core/part/connect（以及线缆的 active 版）按六个方向预旋转成
 * {@link BlockStateModelPart}，运行期 {@link #collectParts} 仅按当前 BlockState 的
 * 六向 {@code CONNECTION} 与 {@code ACTIVE} 组合已烘焙部件，不分配 quad 列表。
 */
public final class TransmitterBlockStateModel implements DynamicBlockStateModel {

    /** Direction.values() 顺序：DOWN, UP, NORTH, SOUTH, WEST, EAST。 */
    private static final int[] ROT_X = { 90, 270, 0, 0, 0, 0 };
    private static final int[] ROT_Y = { 0, 0, 0, 180, 270, 90 };

    private final PartSet parts;

    private TransmitterBlockStateModel(PartSet parts) {
        this.parts = parts;
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
                             List<BlockStateModelPart> output) {
        boolean active = isActive(state);
        output.add(active ? this.parts.coreOn : this.parts.coreOff);

        Direction[] dirs = Direction.values();
        for (int i = 0; i < dirs.length; i++) {
            int connection = connection(state, dirs[i]);
            if (connection == 1) {
                output.add(active ? this.parts.partOn[i] : this.parts.partOff[i]);
            } else if (connection == 2) {
                output.add(active ? this.parts.connectOn[i] : this.parts.connectOff[i]);
            }
        }
    }

    @Override
    @Deprecated
    public void collectParts(RandomSource random, List<BlockStateModelPart> output) {
        output.add(this.parts.coreOff);
    }

    @Override
    @Deprecated
    public Material.Baked particleMaterial() {
        return this.parts.coreOff.particleMaterial();
    }

    @Override
    public Material.Baked particleMaterial(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        return (isActive(state) ? this.parts.coreOn : this.parts.coreOff).particleMaterial();
    }

    @Override
    @Deprecated
    @BakedQuad.MaterialFlags
    public int materialFlags() {
        return this.parts.materialFlags;
    }

    @Override
    @BakedQuad.MaterialFlags
    public int materialFlags(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        return this.parts.materialFlags;
    }

    @Override
    public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
        return new GeometryKey(this, packState(state));
    }

    private static boolean isActive(BlockState state) {
        return state.hasProperty(BaseMachineBlock.ACTIVE) && state.getValue(BaseMachineBlock.ACTIVE);
    }

    private static int connection(BlockState state, Direction direction) {
        IntegerProperty property = CableBased.CONNECTION.get(direction);
        return property != null && state.hasProperty(property) ? state.getValue(property) : 0;
    }

    /** 低 9 位为六向三进制连接值，第 10 位（729）为 active，共 2 × 3^6 = 1458 种。 */
    private static int packState(BlockState state) {
        int key = 0;
        int multiplier = 1;
        for (Direction direction : Direction.values()) {
            key += connection(state, direction) * multiplier;
            multiplier *= 3;
        }
        return isActive(state) ? 729 + key : key;
    }

    private record GeometryKey(TransmitterBlockStateModel model, int packed) {}

    private static final class PartSet {
        private final BlockStateModelPart coreOff;
        private final BlockStateModelPart coreOn;
        private final BlockStateModelPart[] partOff;
        private final BlockStateModelPart[] partOn;
        private final BlockStateModelPart[] connectOff;
        private final BlockStateModelPart[] connectOn;
        @BakedQuad.MaterialFlags
        private final int materialFlags;

        private PartSet(BlockStateModelPart coreOff, BlockStateModelPart coreOn,
                        BlockStateModelPart[] partOff, BlockStateModelPart[] partOn,
                        BlockStateModelPart[] connectOff, BlockStateModelPart[] connectOn) {
            this.coreOff = coreOff;
            this.coreOn = coreOn;
            this.partOff = partOff;
            this.partOn = partOn;
            this.connectOff = connectOff;
            this.connectOn = connectOn;

            int flags = coreOff.materialFlags() | coreOn.materialFlags();
            for (int i = 0; i < partOff.length; i++) {
                flags |= partOff[i].materialFlags() | partOn[i].materialFlags();
                flags |= connectOff[i].materialFlags() | connectOn[i].materialFlags();
            }
            this.materialFlags = flags;
        }
    }

    /**
     * 注册进 {@code RegisterBlockStateModels} 的模型类型，blockstate JSON 通过
     * {@code "type": "kenergyengineering:transmitter"} 引用。
     */
    public record Unbaked(
            Identifier core,
            Identifier part,
            Identifier connect,
            Optional<Identifier> coreActive,
            Optional<Identifier> partActive,
            Optional<Identifier> connectActive
    ) implements CustomUnbakedBlockStateModel {

        public static final Identifier ID = KER.id("transmitter");

        public static final MapCodec<Unbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Identifier.CODEC.fieldOf("core").forGetter(Unbaked::core),
                Identifier.CODEC.fieldOf("part").forGetter(Unbaked::part),
                Identifier.CODEC.fieldOf("connect").forGetter(Unbaked::connect),
                Identifier.CODEC.optionalFieldOf("core_active").forGetter(Unbaked::coreActive),
                Identifier.CODEC.optionalFieldOf("part_active").forGetter(Unbaked::partActive),
                Identifier.CODEC.optionalFieldOf("connect_active").forGetter(Unbaked::connectActive)
        ).apply(instance, Unbaked::new));

        @Override
        public MapCodec<? extends CustomUnbakedBlockStateModel> codec() {
            return MAP_CODEC;
        }

        @Override
        public void resolveDependencies(ResolvableModel.Resolver resolver) {
            resolver.markDependency(this.core);
            resolver.markDependency(this.part);
            resolver.markDependency(this.connect);
            this.coreActive.ifPresent(resolver::markDependency);
            this.partActive.ifPresent(resolver::markDependency);
            this.connectActive.ifPresent(resolver::markDependency);
        }

        @Override
        public BlockStateModel bake(ModelBaker modelBaker) {
            BlockStateModelPart coreOff = new Variant(this.core).bake(modelBaker);
            BlockStateModelPart coreOn = this.coreActive
                    .map(location -> new Variant(location).bake(modelBaker))
                    .orElse(coreOff);

            BlockStateModelPart[] partOff = bakeRotated(modelBaker, this.part);
            BlockStateModelPart[] partOn = this.partActive
                    .map(location -> bakeRotated(modelBaker, location))
                    .orElse(partOff);
            BlockStateModelPart[] connectOff = bakeRotated(modelBaker, this.connect);
            BlockStateModelPart[] connectOn = this.connectActive
                    .map(location -> bakeRotated(modelBaker, location))
                    .orElse(connectOff);

            return new TransmitterBlockStateModel(new PartSet(coreOff, coreOn, partOff, partOn, connectOff, connectOn));
        }

        private static BlockStateModelPart[] bakeRotated(ModelBaker modelBaker, Identifier location) {
            BlockStateModelPart[] result = new BlockStateModelPart[6];
            for (int i = 0; i < 6; i++) {
                Variant variant = new Variant(location);
                if (ROT_X[i] != 0) {
                    variant = variant.withXRot(quadrant(ROT_X[i]));
                }
                if (ROT_Y[i] != 0) {
                    variant = variant.withYRot(quadrant(ROT_Y[i]));
                }
                result[i] = variant.bake(modelBaker);
            }
            return result;
        }

        private static Quadrant quadrant(int degrees) {
            return switch (degrees) {
                case 90 -> Quadrant.R90;
                case 180 -> Quadrant.R180;
                case 270 -> Quadrant.R270;
                default -> Quadrant.R0;
            };
        }
    }
}