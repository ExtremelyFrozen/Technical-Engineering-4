package com.modularmc.ker.adapterTest;

import com.modularmc.ker.api.blockentity.CmMachineBlockEntity;
import com.modularmc.ker.api.capability.OversizedItemStackCodec;
import com.modularmc.ker.common.blockentity.machine.FurnaceBlockEntity;
import com.modularmc.ker.common.blockentity.machine.IndfurBlockEntity;
import com.modularmc.ker.common.data.KERBlocks;
import com.modularmc.ker.common.data.KERItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.TagValueInput;
import net.neoforged.testframework.annotation.TestHolder;
import net.neoforged.testframework.gametest.EmptyTemplate;
import net.neoforged.testframework.gametest.ExtendedGameTestHelper;
import net.neoforged.testframework.gametest.GameTest;

/**
 * 三线熔炼机与基类槽位约束的服务端行为验证。
 */
public class FurnaceLaneGameTest {

    private static final BlockPos POS = new BlockPos(1, 1, 1);

    /** 三条 lane 独立运行：不同原料分别进入自己的输出槽，互不串线。 */
    @TestHolder(value = "furnace_three_lanes_run_independently", enabledByDefault = true)
    @GameTest(required = true)
    @EmptyTemplate(value = "5x5x5", floor = true)
    public static void threeLanesRunIndependently(ExtendedGameTestHelper helper) {
        FurnaceBlockEntity furnace = placeMachine(helper, POS, KERBlocks.MACHINE_SMELTER.get(), FurnaceBlockEntity.class);
        if (furnace == null) return;
        furnace.energyStorage.setEnergy(100_000);

        furnace.itemHandler.setStackInSlot(FurnaceBlockEntity.inputSlot(0), new ItemStack(Items.RAW_IRON, 1));
        furnace.itemHandler.setStackInSlot(FurnaceBlockEntity.inputSlot(1), new ItemStack(Items.OAK_LOG, 1));
        furnace.itemHandler.setStackInSlot(FurnaceBlockEntity.inputSlot(2), new ItemStack(Items.RAW_COPPER, 1));

        // 半程检查：三条 lane 都应在各自推进，且进度镜像不串线。
        for (int i = 0; i < 100; i++) {
            furnace.serverTick();
        }
        helper.assertTrue(furnace.laneProgress0 > 0 && furnace.laneProgress0 < furnace.laneMaxProgress0,
                "lane0 must be mid-progress after 100 ticks");
        helper.assertTrue(furnace.laneProgress1 > 0 && furnace.laneProgress2 > 0,
                "lane1/lane2 must progress in parallel");
        helper.assertTrue(furnace.laneProgress0 == furnace.laneProgress1 && furnace.laneProgress1 == furnace.laneProgress2,
                "three lanes at identical speed must stay in lockstep");

        for (int i = 0; i < 110; i++) {
            furnace.serverTick();
        }

        helper.assertTrue(furnace.itemHandler.getStackInSlot(FurnaceBlockEntity.inputSlot(0)).isEmpty(),
                "lane0 raw iron must be consumed");
        helper.assertTrue(furnace.itemHandler.getStackInSlot(FurnaceBlockEntity.inputSlot(1)).isEmpty(),
                "lane1 oak log must be consumed");
        helper.assertTrue(furnace.itemHandler.getStackInSlot(FurnaceBlockEntity.inputSlot(2)).isEmpty(),
                "lane2 raw copper must be consumed");

        ItemStack out0 = furnace.itemHandler.getStackInSlot(FurnaceBlockEntity.outputSlot(0));
        ItemStack out1 = furnace.itemHandler.getStackInSlot(FurnaceBlockEntity.outputSlot(1));
        ItemStack out2 = furnace.itemHandler.getStackInSlot(FurnaceBlockEntity.outputSlot(2));
        helper.assertTrue(out0.is(Items.IRON_INGOT) && out0.getCount() == 1, "lane0 output must be 1 iron ingot, got " + out0);
        helper.assertTrue(out1.is(Items.CHARCOAL) && out1.getCount() == 1, "lane1 output must be 1 charcoal, got " + out1);
        helper.assertTrue(out2.is(Items.COPPER_INGOT) && out2.getCount() == 1, "lane2 output must be 1 copper ingot, got " + out2);
        helper.succeed();
    }

    /** 基类默认开启同角色槽位唯一：感应炉三输入槽不能重复放同一种物品；熔炼机显式关闭。 */
    @TestHolder(value = "machine_unique_item_slot_rule", enabledByDefault = true)
    @GameTest(required = true)
    @EmptyTemplate(value = "5x5x5", floor = true)
    public static void uniqueItemSlotRule(ExtendedGameTestHelper helper) {
        IndfurBlockEntity indfur = placeMachine(helper, POS, KERBlocks.MACHINE_INDUCTION_FURNACE.get(), IndfurBlockEntity.class);
        if (indfur == null) return;
        ItemStack iron = new ItemStack(Items.IRON_INGOT, 1);
        indfur.itemHandler.setStackInSlot(0, iron.copy());
        helper.assertFalse(indfur.canPlaceItem(1, iron.copy()),
                "default machine must reject same item in another input slot");
        helper.assertTrue(indfur.canPlaceItem(1, new ItemStack(Items.GOLD_INGOT, 1)),
                "different item must still be accepted in second input slot");

        FurnaceBlockEntity furnace = placeMachine(helper, new BlockPos(3, 1, 3), KERBlocks.MACHINE_SMELTER.get(), FurnaceBlockEntity.class);
        if (furnace == null) return;
        furnace.itemHandler.setStackInSlot(0, new ItemStack(Items.RAW_IRON, 1));
        helper.assertTrue(furnace.canPlaceItem(1, new ItemStack(Items.RAW_IRON, 1)),
                "furnace lanes must allow same raw material in different input lanes");
        helper.succeed();
    }

    /** 基类并行槽位上限与升级槽单张限制：并行 III 安装后输入槽上限为 64 × 理论 B，升级槽最多 1 张。 */
    @TestHolder(value = "machine_batch_slot_limit_and_upgrade_slot_single", enabledByDefault = true)
    @GameTest(required = true)
    @EmptyTemplate(value = "5x5x5", floor = true)
    public static void batchSlotLimitAndUpgradeSlot(ExtendedGameTestHelper helper) {
        FurnaceBlockEntity furnace = placeMachine(helper, POS, KERBlocks.MACHINE_SMELTER.get(), FurnaceBlockEntity.class);
        if (furnace == null) return;

        helper.assertTrue(furnace.upgradeHandler.getSlotLimit(0) == 1,
                "upgrade slot must allow exactly one card, got " + furnace.upgradeHandler.getSlotLimit(0));

        ItemStack cards = new ItemStack(KERItems.PARALLEL_LEVELUP_3.get(), 2);
        ItemStack remainder = furnace.upgradeHandler.insertItem(0, cards, false);
        helper.assertTrue(furnace.upgradeHandler.getStackInSlot(0).getCount() == 1,
                "upgrade slot must accept only one card from a stacked insert");
        helper.assertTrue(remainder.getCount() == 1, "second card must be rejected back to caller");
        furnace.doBaseData();

        int theoreticalB = furnace.getTheoreticalBatchSize();
        helper.assertTrue(theoreticalB > 1, "parallel III must raise theoretical batch size, got " + theoreticalB);
        int limit = furnace.itemHandler.getEffectiveSlotLimit(0, new ItemStack(Items.RAW_IRON, 1));
        helper.assertTrue(limit == 64 * theoreticalB,
                "input slot limit must be 64 × theoretical B, expected " + (64 * theoreticalB) + ", got " + limit);
        helper.succeed();
    }

    /** 旧 2 槽存档迁移：旧输入落 slot 0，旧输出落中间输出槽 slot 3，其余槽清空。 */
    @TestHolder(value = "furnace_legacy_two_slot_inventory_migrates_to_center_lane", enabledByDefault = true)
    @GameTest(required = true)
    @EmptyTemplate(value = "5x5x5", floor = true)
    public static void legacyTwoSlotInventoryMigrates(ExtendedGameTestHelper helper) {
        FurnaceBlockEntity furnace = placeMachine(helper, POS, KERBlocks.MACHINE_SMELTER.get(), FurnaceBlockEntity.class);
        if (furnace == null) return;

        var legacy = java.util.List.of(
                new ItemStack(Items.RAW_IRON, 12),
                new ItemStack(Items.IRON_INGOT, 7));
        var encoded = OversizedItemStackCodec.LIST_CODEC.encodeStart(NbtOps.INSTANCE, legacy);
        CompoundTag tag = new CompoundTag();
        tag.put("inventory", encoded.getOrThrow());
        furnace.loadCustomOnly(TagValueInput.create(
                ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));

        helper.assertTrue(furnace.itemHandler.getStackInSlot(FurnaceBlockEntity.inputSlot(0)).is(Items.RAW_IRON),
                "legacy input must land in center input slot 0");
        helper.assertTrue(furnace.itemHandler.getStackInSlot(FurnaceBlockEntity.inputSlot(0)).getCount() == 12,
                "legacy input count must be preserved");
        helper.assertTrue(furnace.itemHandler.getStackInSlot(FurnaceBlockEntity.outputSlot(0)).is(Items.IRON_INGOT),
                "legacy output must land in center output slot 3");
        helper.assertTrue(furnace.itemHandler.getStackInSlot(FurnaceBlockEntity.outputSlot(0)).getCount() == 7,
                "legacy output count must be preserved");
        helper.assertTrue(furnace.itemHandler.getStackInSlot(FurnaceBlockEntity.inputSlot(1)).isEmpty()
                        && furnace.itemHandler.getStackInSlot(FurnaceBlockEntity.inputSlot(2)).isEmpty(),
                "other input slots must stay empty after migration");
        helper.assertTrue(furnace.isBalanceInputEnabled(),
                "legacy save without balanceInput key must default to balanced input enabled");
        helper.succeed();
    }

    /** 物品输入均分默认开启：外部物品能力插入按水位均分到 3 条输入槽，关闭后回到优先填满 slot 0。 */
    @TestHolder(value = "furnace_balance_input_default_and_toggle", enabledByDefault = true)
    @GameTest(required = true)
    @EmptyTemplate(value = "5x5x5", floor = true)
    public static void balanceInputDefaultAndToggle(ExtendedGameTestHelper helper) {
        FurnaceBlockEntity furnace = placeMachine(helper, POS, KERBlocks.MACHINE_SMELTER.get(), FurnaceBlockEntity.class);
        if (furnace == null) return;
        helper.assertTrue(furnace.isBalanceInputEnabled(), "balanceInput must default to true");

        // 外部 capability 插入 7 个：均分结果应为 3 / 2 / 2
        ItemStack remainder = furnace.getItemHandler(Direction.UP)
                .insertItem(0, new ItemStack(Items.RAW_IRON, 7), false);
        helper.assertTrue(remainder.isEmpty(), "balanced insert must accept all 7 items, remainder=" + remainder);
        helper.assertTrue(furnace.itemHandler.getStackInSlot(0).getCount() == 3
                        && furnace.itemHandler.getStackInSlot(1).getCount() == 2
                        && furnace.itemHandler.getStackInSlot(2).getCount() == 2,
                "balanced insert must split 7 items as 3/2/2, got "
                        + furnace.itemHandler.getStackInSlot(0).getCount() + "/"
                        + furnace.itemHandler.getStackInSlot(1).getCount() + "/"
                        + furnace.itemHandler.getStackInSlot(2).getCount());

        // 不同物品独立：slot0 已有原木时，铁矿均分到空着的 lane1/lane2
        for (int slot = 0; slot < 3; slot++) {
            furnace.itemHandler.setStackInSlot(slot, ItemStack.EMPTY);
        }
        furnace.itemHandler.setStackInSlot(0, new ItemStack(Items.OAK_LOG, 5));
        ItemStack ironRemainder = furnace.insertBalancedIntoInputs(new ItemStack(Items.RAW_IRON, 4), 4, false);
        helper.assertTrue(ironRemainder.isEmpty(), "different item must still fit empty lanes");
        helper.assertTrue(furnace.itemHandler.getStackInSlot(0).is(Items.OAK_LOG)
                        && furnace.itemHandler.getStackInSlot(0).getCount() == 5,
                "existing oak log lane must stay untouched");
        helper.assertTrue(furnace.itemHandler.getStackInSlot(1).getCount() == 2
                        && furnace.itemHandler.getStackInSlot(2).getCount() == 2,
                "4 raw iron must split across the two empty lanes as 2/2");

        // 关闭开关：回到按槽序优先填满 slot 0
        for (int slot = 0; slot < 3; slot++) {
            furnace.itemHandler.setStackInSlot(slot, ItemStack.EMPTY);
        }
        furnace.balanceInput = false;
        ItemStack legacy = furnace.getItemHandler(Direction.UP)
                .insertItem(0, new ItemStack(Items.RAW_IRON, 7), false);
        helper.assertTrue(legacy.isEmpty(), "non-balanced insert must accept all 7 items");
        helper.assertTrue(furnace.itemHandler.getStackInSlot(0).getCount() == 7
                        && furnace.itemHandler.getStackInSlot(1).isEmpty()
                        && furnace.itemHandler.getStackInSlot(2).isEmpty(),
                "disabled balance must fill slot 0 first, got "
                        + furnace.itemHandler.getStackInSlot(0).getCount() + "/"
                        + furnace.itemHandler.getStackInSlot(1).getCount() + "/"
                        + furnace.itemHandler.getStackInSlot(2).getCount());
        helper.succeed();
    }

    private static <T extends CmMachineBlockEntity> T placeMachine(ExtendedGameTestHelper helper, BlockPos pos, Block block, Class<T> type) {
        helper.setBlock(pos, block);
        T machine = helper.getBlockEntity(pos, type);
        if (machine == null) {
            helper.fail("Expected " + type.getSimpleName() + " at " + pos);
            return null;
        }
        machine.initMachine();
        if (machine.energyStorage == null) {
            helper.fail("Expected energy storage on " + type.getSimpleName());
            return null;
        }
        return machine;
    }
}