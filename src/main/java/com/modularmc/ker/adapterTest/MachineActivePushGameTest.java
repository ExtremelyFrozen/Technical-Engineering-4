package com.modularmc.ker.adapterTest;

import com.modularmc.ker.KER;
import com.modularmc.ker.api.blockentity.CmMachineBlockEntity;
import com.modularmc.ker.api.capability.MachineItemHandler;
import com.modularmc.ker.api.option.FaceOption;
import com.modularmc.ker.common.data.KERBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.neoforged.testframework.gametest.GameTest;
import net.neoforged.testframework.gametest.EmptyTemplate;
import net.neoforged.testframework.gametest.ExtendedGameTestHelper;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;


import com.modularmc.ker.api.capability.compat.IItemHandler;
import net.neoforged.testframework.annotation.TestHolder;

/**
 * 面语义与主动输出记账契约。
 *
 * <p>
 * 语义定义：面状态决定开放方向与外部权限——{@code BE_OUT} 允许外部抽取、{@code BE_IN} 允许外部塞入、
 * {@code BOTH} 两者皆可；资源页的主动开关只追加「机器自己拉/推」的动作，关闭时机器本 tick 不动手。
 * 同一面 {@code BOTH} 且主动输入/输出双开时可同时拉与推。
 *
 * <p>
 * 记账以 capability 的实际提取量为准：超堆叠输出槽（并行运行升级，单槽上限 64×B）不能按意欲推送量
 * 记账，否则目标接收量会超过槽内实际扣减量。
 */
public class MachineActivePushGameTest {

    private static final BlockPos MACHINE_POS = new BlockPos(1, 1, 1);
    private static final Direction OUT_SIDE = Direction.EAST;
    private static final int OVERSTACK = 256;

    /**
     * handler 层契约：一次调用即可交出整个超堆叠槽，模拟提取不改状态。
     * 这是主动推出/扳手拆卸/管道抽取共同依赖的提取语义。
     */
    @TestHolder(value = "machine_item_handler_extracts_whole_overstack", enabledByDefault = true)
    @GameTest(required = true)
    @EmptyTemplate(value = "5x5x5", floor = true)
    public static void handlerExtractsWholeOverstack(ExtendedGameTestHelper helper) {
        MachineItemHandler handler = new MachineItemHandler(1);
        handler.setDynamicSlotLimit((slot, stack) -> 64 * 4);
        handler.setStackInSlot(0, new ItemStack(Items.IRON_INGOT, OVERSTACK));

        ItemStack simulated = handler.extractItem(0, Integer.MAX_VALUE, true);
        helper.assertTrue(simulated.getCount() == OVERSTACK,
                "simulated extract must offer the whole overstacked slot, got " + simulated.getCount());
        helper.assertTrue(handler.getStackInSlot(0).getCount() == OVERSTACK,
                "simulated extract must not mutate the slot");

        ItemStack extracted = handler.extractItem(0, Integer.MAX_VALUE, false);
        helper.assertTrue(extracted.getCount() == OVERSTACK,
                "real extract must hand out the whole overstacked slot, got " + extracted.getCount());
        helper.assertTrue(handler.getStackInSlot(0).isEmpty(),
                "slot must be empty after extracting the whole overstack");
        helper.succeed();
    }

    /**
     * 端到端契约：输出面设为 BE_OUT 且开启物品页主动输出，输出槽塞入超堆叠后，机器与相邻箱子内的物品总数守恒。
     */
    @TestHolder(value = "active_push_overstack_conserves_items", enabledByDefault = true)
    @GameTest(required = true)
    @EmptyTemplate(value = "5x5x5", floor = true)
    public static void activePushOverstackConservesItems(ExtendedGameTestHelper helper) {
        CmMachineBlockEntity machine = placeRefinerWithChest(helper);
        if (machine == null) return;

        machine.itemFaceMode.put(OUT_SIDE, FaceOption.BE_OUT);
        machine.setFaceActiveSwitch(FaceOption.TYPE_ITEM, true, true);
        // 并行运行升级后的单槽上限：64 × 4
        machine.itemHandler.setDynamicSlotLimit((slot, stack) -> 64 * 4);
        machine.itemHandler.setStackInSlot(1, new ItemStack(Items.IRON_INGOT, OVERSTACK));

        machine.doBaseData();

        int inMachine = machine.itemHandler.getStackInSlot(1).getCount();
        int inChest = countChest(helper, MACHINE_POS.relative(OUT_SIDE));
        helper.assertTrue(inChest > 0,
                "BE_OUT + active output must push items into the adjacent chest, got " + inChest);
        helper.assertTrue(inMachine + inChest == OVERSTACK,
                "items must be conserved: machine=" + inMachine + " + chest=" + inChest + " != " + OVERSTACK + " (duplication or voiding)");
        helper.succeed();
    }

    /**
     * 被动输出面（BE_OUT）是「仅可被输出」：机器不主动推，外部可抽，外部不可塞。
     */
    @TestHolder(value = "be_out_face_is_drain_only", enabledByDefault = true)
    @GameTest(required = true)
    @EmptyTemplate(value = "5x5x5", floor = true)
    public static void beOutFaceIsDrainOnly(ExtendedGameTestHelper helper) {
        CmMachineBlockEntity machine = placeRefinerWithChest(helper);
        if (machine == null) return;

        machine.itemFaceMode.put(OUT_SIDE, FaceOption.BE_OUT);
        machine.itemHandler.setStackInSlot(1, new ItemStack(Items.IRON_INGOT, 32));

        machine.doBaseData();

        helper.assertTrue(countChest(helper, MACHINE_POS.relative(OUT_SIDE)) == 0,
                "BE_OUT face must not push items into the adjacent chest");

        IItemHandler exposed = machine.getItemHandler(OUT_SIDE);
        helper.assertTrue(exposed != null, "expected a side-facing item handler");

        ItemStack drained = exposed.extractItem(1, 16, false);
        helper.assertTrue(drained.getCount() == 16,
                "BE_OUT face must be drainable by external devices, got " + drained.getCount());

        ItemStack leftover = exposed.insertItem(0, new ItemStack(Items.COBBLESTONE, 4), true);
        helper.assertTrue(leftover.getCount() == 4,
                "BE_OUT face must reject external inserts, leftover=" + leftover.getCount());
        helper.succeed();
    }

    /**
     * 被动双向面（BOTH）是「既可被输入也可被输出」：机器不主动推，外部塞/抽都通。
     */
    @TestHolder(value = "both_face_is_open_but_passive", enabledByDefault = true)
    @GameTest(required = true)
    @EmptyTemplate(value = "5x5x5", floor = true)
    public static void bothFaceIsOpenButPassive(ExtendedGameTestHelper helper) {
        CmMachineBlockEntity machine = placeRefinerWithChest(helper);
        if (machine == null) return;

        machine.itemFaceMode.put(OUT_SIDE, FaceOption.BOTH);
        machine.itemHandler.setStackInSlot(1, new ItemStack(Items.IRON_INGOT, 32));

        machine.doBaseData();

        helper.assertTrue(countChest(helper, MACHINE_POS.relative(OUT_SIDE)) == 0,
                "BOTH face must not push items — passive means the machine itself stays still");

        IItemHandler exposed = machine.getItemHandler(OUT_SIDE);
        helper.assertTrue(exposed != null, "expected a side-facing item handler");

        ItemStack drained = exposed.extractItem(1, 16, false);
        helper.assertTrue(drained.getCount() == 16,
                "BOTH face must be drainable, got " + drained.getCount());

        ItemStack leftover = exposed.insertItem(0, new ItemStack(Items.COBBLESTONE, 4), false);
        helper.assertTrue(leftover.isEmpty(),
                "BOTH face must accept external inserts, leftover=" + leftover.getCount());
        helper.succeed();
    }

    /**
     * 输入面（BE_IN）且开启物品页主动输入：相邻箱子的物品被机器自拉进输入槽，且总量守恒。
     */
    @TestHolder(value = "in_face_pulls_from_neighbour", enabledByDefault = true)
    @GameTest(required = true)
    @EmptyTemplate(value = "5x5x5", floor = true)
    public static void inFacePullsFromNeighbour(ExtendedGameTestHelper helper) {
        CmMachineBlockEntity machine = placeRefinerWithChest(helper);
        if (machine == null) return;

        ChestBlockEntity chest = helper.getBlockEntity(MACHINE_POS.relative(OUT_SIDE), ChestBlockEntity.class);
        if (chest == null) {
            helper.fail("Expected a chest block entity next to the machine");
            return;
        }
        chest.setItem(0, new ItemStack(Items.IRON_INGOT, 32));
        machine.itemFaceMode.put(OUT_SIDE, FaceOption.BE_IN);
        machine.setFaceActiveSwitch(FaceOption.TYPE_ITEM, false, true);

        machine.doBaseData();

        int pulled = machine.itemHandler.getStackInSlot(0).getCount();
        helper.assertTrue(pulled > 0,
                "BE_IN + active input must pull items from the adjacent chest, got " + pulled);
        helper.assertTrue(countChest(helper, MACHINE_POS.relative(OUT_SIDE)) + pulled == 32,
                "items must be conserved while pulling");
        helper.succeed();
    }

    /** 放置一台精炼机与其东侧的箱子，返回已初始化的机器（失败时返回 null 并已 helper.fail）。 */
    private static CmMachineBlockEntity placeRefinerWithChest(ExtendedGameTestHelper helper) {
        helper.setBlock(MACHINE_POS, KERBlocks.MACHINE_REFINER.get());
        helper.setBlock(MACHINE_POS.relative(OUT_SIDE), Blocks.CHEST);

        CmMachineBlockEntity machine = helper.getBlockEntity(MACHINE_POS, CmMachineBlockEntity.class);
        if (machine == null) {
            helper.fail("Expected a machine block entity at " + MACHINE_POS);
            return null;
        }
        machine.initMachine();
        if (machine.itemHandler == null) {
            helper.fail("Expected the machine to have an item handler after initMachine()");
            return null;
        }
        if (machine.itemHandler.getSlots() < 2) {
            helper.fail("Expected the refiner to expose an output slot at index 1");
            return null;
        }
        return machine;
    }

    private static int countChest(ExtendedGameTestHelper helper, BlockPos pos) {
        ChestBlockEntity chest = helper.getBlockEntity(pos, ChestBlockEntity.class);
        if (chest == null) {
            helper.fail("Expected a chest block entity at " + pos);
            return 0;
        }
        int total = 0;
        for (int i = 0; i < chest.getContainerSize(); i++) {
            total += chest.getItem(i).getCount();
        }
        return total;
    }
}
