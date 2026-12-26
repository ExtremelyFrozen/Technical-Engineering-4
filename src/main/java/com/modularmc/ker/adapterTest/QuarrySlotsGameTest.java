package com.modularmc.ker.adapterTest;

import com.modularmc.ker.api.option.IngredientType;
import com.modularmc.ker.common.blockentity.machine.QuarryBlockEntity;
import com.modularmc.ker.common.data.KERBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.testframework.annotation.TestHolder;
import net.neoforged.testframework.gametest.EmptyTemplate;
import net.neoforged.testframework.gametest.ExtendedGameTestHelper;
import net.neoforged.testframework.gametest.GameTest;

/** 采矿场三工具槽布局与槽位校验回归（从 1.21.1 迁移）。 */
public class QuarrySlotsGameTest {

    private static final BlockPos POS = new BlockPos(1, 1, 1);

    @TestHolder(value = "quarry_three_tool_slots_and_outputs", enabledByDefault = true)
    @GameTest(required = true)
    @EmptyTemplate(value = "5x5x5", floor = true)
    public static void quarryThreeToolSlotsAndOutputs(ExtendedGameTestHelper helper) {
        helper.setBlock(POS, KERBlocks.MACHINE_QUARRY.get());
        QuarryBlockEntity quarry = helper.getBlockEntity(POS, QuarryBlockEntity.class);
        if (quarry == null) {
            helper.fail("Expected QuarryBlockEntity at " + POS);
            return;
        }
        quarry.initMachine();

        helper.assertTrue(quarry.inventorySize() == 15, "quarry must expose 3 tool + 12 output slots");
        helper.assertTrue(quarry.itemHandler.getSlots() == 15, "item handler must have 15 slots");
        helper.assertTrue(quarry.TOOL_SLOTS == 3 && quarry.OUTPUT_START == 3,
                "tool slots must be 0..2 and outputs 3..14");

        for (int slot = 0; slot < 3; slot++) {
            helper.assertTrue(quarry.slotType(slot) == IngredientType.INPUT, "tool slot type: " + slot);
            helper.assertTrue(quarry.valid(slot, new ItemStack(Items.IRON_PICKAXE)), "pickaxe must fit tool slot " + slot);
            helper.assertFalse(quarry.valid(slot, new ItemStack(Items.DIRT)), "non-tool must not fit tool slot " + slot);
        }
        helper.assertTrue(quarry.slotType(3) == IngredientType.OUTPUT, "slot 3 must be first output");
        helper.assertTrue(quarry.valid(3, new ItemStack(Items.DIRT)), "output must accept arbitrary drops");
        helper.assertTrue(quarry.supportsRangeAdjust(),
                "quarry must register the range adjust sidebar tab (rangeAdjustReady override)");

        helper.succeed();
    }
}