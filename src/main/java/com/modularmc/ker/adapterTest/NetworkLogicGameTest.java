package com.modularmc.ker.adapterTest;

import com.modularmc.ker.api.option.FaceOption;
import com.modularmc.ker.api.transmission.ConnectionType;
import com.modularmc.ker.common.blockentity.machine.CellBlockEntity;
import com.modularmc.ker.common.blockentity.PipeBlockEntity;
import com.modularmc.ker.common.data.KERBlocks;
import com.modularmc.ker.common.data.KERItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.testframework.annotation.TestHolder;
import net.neoforged.testframework.gametest.EmptyTemplate;
import net.neoforged.testframework.gametest.ExtendedGameTestHelper;
import net.neoforged.testframework.gametest.GameTest;

/**
 * GameTest for the 1.21.1-style transmission network (pipe + cable).
 *
 * <p>
 * Covers: PULL/NORMAL two/three-state spanner cycling, pipe-pipe disconnect/merge
 * (deferred rebuild), pipe item transfer with filters, and cable energy transfer
 * between cells via the buffered energy network.
 */
public class NetworkLogicGameTest {

    @TestHolder(value = "pipe_pull_mode_controls_extraction", enabledByDefault = true)
    @GameTest(required = true)
    @EmptyTemplate(value = "5x5x5", floor = true)
    public static void pipePullModeControlsExtraction(ExtendedGameTestHelper helper) {
        BlockPos sourcePos = new BlockPos(0, 1, 1);
        BlockPos pipePos = new BlockPos(1, 1, 1);
        BlockPos targetPos = new BlockPos(2, 1, 1);
        helper.setBlock(sourcePos, Blocks.CHEST);
        helper.setBlock(pipePos, KERBlocks.PIPE.get());
        helper.setBlock(targetPos, Blocks.CHEST);

        ChestBlockEntity source = helper.getBlockEntity(sourcePos, ChestBlockEntity.class);
        ChestBlockEntity target = helper.getBlockEntity(targetPos, ChestBlockEntity.class);
        PipeBlockEntity pipe = helper.getBlockEntity(pipePos, PipeBlockEntity.class);
        source.setItem(0, new ItemStack(Items.IRON_INGOT, 4));

        helper.runAtTickTime(30, () -> {
            helper.assertTrue(!source.getItem(0).isEmpty() && source.getItem(0).getCount() == 4,
                    "expected NORMAL face to NOT auto-extract items");
            helper.assertTrue(spannerUseOn(helper, pipePos, Direction.WEST).consumesAction(),
                    "expected spanner useItemOn to consume action");
            helper.assertTrue(pipe.getTransmitter().getConnectionTypeRaw(Direction.WEST) == ConnectionType.PUSH,
                    "expected first click NORMAL->PUSH, got " + pipe.getTransmitter().getConnectionTypeRaw(Direction.WEST));
        });
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(!source.getItem(0).isEmpty() && source.getItem(0).getCount() == 4,
                    "expected PUSH (input only) face to NOT extract from source chest");
            helper.assertTrue(spannerUseOn(helper, pipePos, Direction.WEST).consumesAction(), "second click");
            helper.assertTrue(pipe.getTransmitter().getConnectionTypeRaw(Direction.WEST) == ConnectionType.PULL,
                    "expected second click PUSH->PULL, got " + pipe.getTransmitter().getConnectionTypeRaw(Direction.WEST));
        });
        helper.runAtTickTime(66, () -> {
            var net = pipe.getTransmitter().getNetwork();
            String diag = "src=" + source.getItem(0) + " tgt=" + target.getItem(0)
                    + " mode=" + pipe.getTransmitter().getConnectionTypeRaw(Direction.WEST)
                    + " netSize=" + (net == null ? -1 : net.size());
            helper.assertTrue(source.getItem(0).isEmpty(), "expected PULL face to auto-extract: " + diag);
            helper.assertTrue(!target.getItem(0).isEmpty(), "expected item routed to target: " + diag);
            helper.assertTrue(spannerUseOn(helper, pipePos, Direction.WEST).consumesAction(), "third click");
            helper.assertTrue(pipe.getTransmitter().getConnectionTypeRaw(Direction.WEST) == ConnectionType.NONE,
                    "expected third click PULL->NONE, got " + pipe.getTransmitter().getConnectionTypeRaw(Direction.WEST));
            source.setItem(0, new ItemStack(Items.IRON_INGOT, 2));
        });
        helper.runAtTickTime(82, () -> {
            helper.assertTrue(source.getItem(0).getCount() == 2,
                    "expected NONE (disabled) face to not extract items");
            helper.assertTrue(spannerUseOn(helper, pipePos, Direction.WEST).consumesAction(), "fourth click");
            helper.assertTrue(pipe.getTransmitter().getConnectionTypeRaw(Direction.WEST) == ConnectionType.NORMAL,
                    "expected fourth click NONE->NORMAL, got " + pipe.getTransmitter().getConnectionTypeRaw(Direction.WEST));
            helper.succeed();
        });
    }

    @TestHolder(value = "pipe_machine_face_four_state", enabledByDefault = true)
    @GameTest(required = true)
    @EmptyTemplate(value = "5x5x5", floor = true)
    public static void pipeMachineFaceFourState(ExtendedGameTestHelper helper) {
        BlockPos machinePos = new BlockPos(0, 1, 1);
        BlockPos pipePos = new BlockPos(1, 1, 1);
        helper.setBlock(machinePos, KERBlocks.CELL.get());
        helper.setBlock(pipePos, KERBlocks.PIPE.get());

        PipeBlockEntity pipe = helper.getBlockEntity(pipePos, PipeBlockEntity.class);

        helper.runAtTickTime(5, () -> {
            helper.assertTrue(spannerUseOn(helper, pipePos, Direction.WEST).consumesAction(), "first click consume");
            var afterFirst = pipe.getTransmitter().getConnectionTypeRaw(Direction.WEST);
            helper.assertTrue(afterFirst == ConnectionType.PUSH, "machine face first click should be PUSH, got " + afterFirst);
            helper.assertTrue(spannerUseOn(helper, pipePos, Direction.WEST).consumesAction(), "second click consume");
            var afterSecond = pipe.getTransmitter().getConnectionTypeRaw(Direction.WEST);
            helper.assertTrue(afterSecond == ConnectionType.PULL, "machine face second click should be PULL, got " + afterSecond);
            helper.assertTrue(spannerUseOn(helper, pipePos, Direction.WEST).consumesAction(), "third click consume");
            var afterThird = pipe.getTransmitter().getConnectionTypeRaw(Direction.WEST);
            helper.assertTrue(afterThird == ConnectionType.NONE, "machine face third click should be NONE, got " + afterThird);
            helper.assertTrue(spannerUseOn(helper, pipePos, Direction.WEST).consumesAction(), "fourth click consume");
            var afterFourth = pipe.getTransmitter().getConnectionTypeRaw(Direction.WEST);
            helper.assertTrue(afterFourth == ConnectionType.NORMAL, "machine face fourth click should be NORMAL, got " + afterFourth);
            helper.succeed();
        });
    }

    @TestHolder(value = "pipe_core_click_does_not_toggle", enabledByDefault = true)
    @GameTest(required = true)
    @EmptyTemplate(value = "5x5x5", floor = true)
    public static void pipeCoreClickDoesNotToggle(ExtendedGameTestHelper helper) {
        BlockPos pipePos = new BlockPos(1, 1, 1);
        helper.setBlock(pipePos, KERBlocks.PIPE.get());
        PipeBlockEntity pipe = helper.getBlockEntity(pipePos, PipeBlockEntity.class);

        helper.runAtTickTime(5, () -> {
            ConnectionType before = pipe.getTransmitter().getConnectionTypeRaw(Direction.WEST);
            spannerUseOnCore(helper, pipePos, Direction.WEST);
            helper.assertTrue(pipe.getTransmitter().getConnectionTypeRaw(Direction.WEST) == before,
                    "clicking the pipe core (not a connection arm) must not toggle any edge mode");
            helper.succeed();
        });
    }

    @TestHolder(value = "pipe_pipe_disconnect_toggle", enabledByDefault = true)
    @GameTest(required = true)
    @EmptyTemplate(value = "5x5x5", floor = true)
    public static void pipePipeDisconnectToggle(ExtendedGameTestHelper helper) {
        BlockPos pipeA = new BlockPos(1, 1, 1);
        BlockPos pipeB = new BlockPos(2, 1, 1);
        helper.setBlock(pipeA, KERBlocks.PIPE.get());
        helper.setBlock(pipeB, KERBlocks.PIPE.get());

        PipeBlockEntity a = helper.getBlockEntity(pipeA, PipeBlockEntity.class);
        PipeBlockEntity b = helper.getBlockEntity(pipeB, PipeBlockEntity.class);

        helper.runAtTickTime(5, () -> {
            var netA0 = a.getTransmitter().getNetwork();
            helper.assertTrue(netA0 != null && netA0 == b.getTransmitter().getNetwork(), "expected A/B initially in same network");
            helper.assertTrue(spannerUseOn(helper, pipeA, Direction.EAST).consumesAction(), "disconnect click consume");
            var afterCut = a.getTransmitter().getConnectionTypeRaw(Direction.EAST);
            helper.assertTrue(afterCut == ConnectionType.NONE, "expected A EAST raw NONE after first click, got " + afterCut);
        });
        helper.runAtTickTime(8, () -> {
            var netA1 = a.getTransmitter().getNetwork();
            helper.assertTrue(netA1 == null || netA1 != b.getTransmitter().getNetwork(),
                    "expected A/B networks split after disconnect tick");
            helper.assertTrue(spannerUseOn(helper, pipeA, Direction.EAST).consumesAction(), "reconnect click consume");
            var afterRec = a.getTransmitter().getConnectionTypeRaw(Direction.EAST);
            helper.assertTrue(afterRec == ConnectionType.NORMAL, "expected A EAST raw NORMAL after second click, got " + afterRec);
        });
        helper.runAtTickTime(11, () -> {
            var netA2 = a.getTransmitter().getNetwork();
            helper.assertTrue(netA2 != null && netA2 == b.getTransmitter().getNetwork(), "expected A/B re-joined into same network");
            helper.succeed();
        });
    }

    @TestHolder(value = "cable_moves_energy_between_cells", enabledByDefault = true)
    @GameTest(required = true)
    @EmptyTemplate(value = "5x5x5", floor = true)
    public static void cableMovesEnergyBetweenCells(ExtendedGameTestHelper helper) {
        BlockPos sourcePos = new BlockPos(0, 1, 1);
        BlockPos cablePos = new BlockPos(1, 1, 1);
        BlockPos targetPos = new BlockPos(2, 1, 1);
        helper.setBlock(sourcePos, KERBlocks.CELL.get());
        helper.setBlock(cablePos, KERBlocks.CABLE.get());
        helper.setBlock(targetPos, KERBlocks.CELL.get());

        CellBlockEntity source = helper.getBlockEntity(sourcePos, CellBlockEntity.class);
        CellBlockEntity target = helper.getBlockEntity(targetPos, CellBlockEntity.class);
        source.initMachine();
        target.initMachine();
        target.energyFaceMode.put(Direction.WEST, FaceOption.BE_IN);
        source.energyStorage.setEnergy(4000);
        target.energyStorage.setEnergy(0);

        helper.runAtTickTime(25, () -> {
            if (target.energyStorage.getEnergyStored() > 0) {
                helper.succeed();
                return;
            }
            helper.runAtTickTime(60, () -> {
                var cap = target.getEnergyStorage(Direction.WEST);
                helper.assertTrue(target.energyStorage.getEnergyStored() > 0,
                        "expected cable network to move energy between cells, source=" + source.energyStorage.getEnergyStored()
                                + " target=" + target.energyStorage.getEnergyStored()
                                + " targetFaces=" + target.energyFaceMode + " sourceFaces=" + source.energyFaceMode
                                + " westCanReceive=" + (cap != null && cap.canReceive()));
                helper.succeed();
            });
        });
    }

    @TestHolder(value = "pipe_moves_items_between_containers", enabledByDefault = true)
    @GameTest(required = true)
    @EmptyTemplate(value = "5x5x5", floor = true)
    public static void pipeMovesItemsBetweenContainers(ExtendedGameTestHelper helper) {
        BlockPos sourcePos = new BlockPos(0, 1, 1);
        BlockPos pipePos = new BlockPos(1, 1, 1);
        BlockPos targetPos = new BlockPos(2, 1, 1);
        helper.setBlock(sourcePos, Blocks.CHEST);
        helper.setBlock(pipePos, KERBlocks.PIPE.get());
        helper.setBlock(targetPos, Blocks.CHEST);

        ChestBlockEntity source = helper.getBlockEntity(sourcePos, ChestBlockEntity.class);
        ChestBlockEntity target = helper.getBlockEntity(targetPos, ChestBlockEntity.class);
        source.setItem(0, new ItemStack(Items.IRON_INGOT, 1));
        helper.getBlockEntity(pipePos, PipeBlockEntity.class).getTransmitter()
                .setConnectionTypeRaw(Direction.WEST, ConnectionType.PULL);

        helper.runAtTickTime(25, () -> {
            helper.assertTrue(source.getItem(0).isEmpty(), "expected source chest to be drained by pipe");
            helper.assertTrue(!target.getItem(0).isEmpty(), "expected target chest to receive item from pipe");
            helper.succeed();
        });
    }

    @TestHolder(value = "pipe_whitelist_blocks_unlisted_items", enabledByDefault = true)
    @GameTest(required = true)
    @EmptyTemplate(value = "5x5x5", floor = true)
    public static void pipeWhitelistBlocksUnlistedItems(ExtendedGameTestHelper helper) {
        BlockPos sourcePos = new BlockPos(0, 1, 1);
        BlockPos pipePos = new BlockPos(1, 1, 1);
        BlockPos targetPos = new BlockPos(2, 1, 1);
        helper.setBlock(sourcePos, Blocks.CHEST);
        helper.setBlock(pipePos, KERBlocks.PIPE_WHITE.get());
        helper.setBlock(targetPos, Blocks.CHEST);

        ChestBlockEntity source = helper.getBlockEntity(sourcePos, ChestBlockEntity.class);
        ChestBlockEntity target = helper.getBlockEntity(targetPos, ChestBlockEntity.class);
        PipeBlockEntity pipe = helper.getBlockEntity(pipePos, PipeBlockEntity.class);
        source.setItem(0, new ItemStack(Items.IRON_INGOT, 1));
        pipe.getFilterInventory().setStackInSlot(0, new ItemStack(Items.GOLD_INGOT));
        pipe.getTransmitter().setConnectionTypeRaw(Direction.WEST, ConnectionType.PULL);

        helper.runAtTickTime(25, () -> {
            helper.assertTrue(!source.getItem(0).isEmpty(), "expected whitelist pipe to keep unlisted item in source chest");
            helper.assertTrue(target.getItem(0).isEmpty(), "expected whitelist pipe to block transfer");
            helper.succeed();
        });
    }

    /** 反射调用块侧 useItemOn（服务端交互路径），落点位于指定面的连接臂上。 */
    private static InteractionResult spannerUseOn(ExtendedGameTestHelper helper, BlockPos rel, Direction face) {
        Vec3 armPoint = Vec3.atCenterOf(helper.absolutePos(rel))
                .add(face.getStepX() * 0.4, face.getStepY() * 0.4, face.getStepZ() * 0.4);
        return invokeSpannerUseOn(helper, rel, face, armPoint);
    }

    /** 落点位于方块核心本体（非连接臂）。 */
    private static InteractionResult spannerUseOnCore(ExtendedGameTestHelper helper, BlockPos rel, Direction face) {
        return invokeSpannerUseOn(helper, rel, face, Vec3.atCenterOf(helper.absolutePos(rel)));
    }

    private static InteractionResult invokeSpannerUseOn(ExtendedGameTestHelper helper, BlockPos rel, Direction face, Vec3 hitVec) {
        try {
            var be = helper.getBlockEntity(rel, net.minecraft.world.level.block.entity.BlockEntity.class);
            BlockState state = be.getBlockState();
            java.lang.reflect.Method method = null;
            Class<?> c = state.getBlock().getClass();
            while (c != null && c != Object.class) {
                try {
                    method = c.getDeclaredMethod("useItemOn", ItemStack.class, BlockState.class,
                            net.minecraft.world.level.Level.class, BlockPos.class,
                            Player.class, InteractionHand.class, BlockHitResult.class);
                    break;
                } catch (NoSuchMethodException ignored) {
                    c = c.getSuperclass();
                }
            }
            if (method == null) {
                throw new NoSuchMethodException("useItemOn");
            }
            method.setAccessible(true);
            var player = helper.makeMockPlayer();
            BlockPos abs = helper.absolutePos(rel);
            BlockHitResult hit = new BlockHitResult(hitVec, face, abs, false);
            return (InteractionResult) method.invoke(state.getBlock(), new ItemStack(KERItems.SPANNER.get()),
                    state, helper.getLevel(), abs, player, InteractionHand.MAIN_HAND, hit);
        } catch (Exception e) {
            throw new RuntimeException("spanner useItemOn failed", e);
        }
    }
}