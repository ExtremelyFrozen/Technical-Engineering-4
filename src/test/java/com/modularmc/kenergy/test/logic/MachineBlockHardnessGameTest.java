package com.modularmc.kenergy.test.logic;

import com.modularmc.kenergy.KER;
import com.modularmc.kenergy.common.block.machine.CableBased;
import com.modularmc.kenergy.common.data.KERBlocks;
import com.modularmc.kenergy.common.data.KERTags;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.testframework.annotation.TestHolder;

/**
 * 机器类方块属性契约。
 *
 * <p>
 * Registrate 的 {@code block(name, factory)} 把自身默认 Properties 传进 {@code (Properties)} 构造，
 * 注册处漏套 {@code .properties(...)} 就会落到原版默认硬度 0（一碰即碎）。本测试锁定
 * 「硬度、正确工具、镐可挖掘」三件套，防止再次静默退化。
 */
@GameTestHolder(KER.MOD_ID)
public class MachineBlockHardnessGameTest {

    @TestHolder(value = KER.MOD_ID + ":functional_block_hardness", enabledByDefault = true)
    @GameTest(template = "empty_5x5")
    @PrefixGameTestTemplate(false)
    public static void functionalBlockHardness(GameTestHelper helper) {
        var tag = BuiltInRegistries.BLOCK.getTag(KERTags.MACHINES);
        helper.assertTrue(tag.isPresent(), "kenergyengineering:machines tag is missing");
        helper.assertFalse(tag.get().size() == 0, "kenergyengineering:machines tag is empty");

        for (var holder : tag.get()) {
            Block block = holder.value();
            boolean cable = block instanceof CableBased;
            String name = block.getName().getString();

            // 线缆/管道走 CableBased 的低硬度口径，其余功能方块与铁块同级。
            float expected = cable ? 1.0F : 5.0F;
            helper.assertTrue(Math.abs(block.defaultDestroyTime() - expected) < 1.0E-4F,
                    name + ": destroyTime=" + block.defaultDestroyTime() + ", expected " + expected);
            helper.assertTrue(block.defaultBlockState().requiresCorrectToolForDrops() != cable,
                    name + ": requiresCorrectToolForDrops 与口径不符");
            helper.assertTrue(block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE),
                    name + ": 不在 #minecraft:mineable/pickaxe 里");
        }
        helper.succeed();
    }

    /** 抽查最新加入注册链路的三类方块，确认属性真的落在实例上。 */
    @TestHolder(value = KER.MOD_ID + ":functional_block_hardness_spotcheck", enabledByDefault = true)
    @GameTest(template = "empty_5x5")
    @PrefixGameTestTemplate(false)
    public static void spotcheck(GameTestHelper helper) {
        Block[] machines = { KERBlocks.MACHINE_PULVERIZER.get(), KERBlocks.ENGINE_METAL.get(),
                KERBlocks.CELL.get(), KERBlocks.CHANNEL_ENERGY.get() };
        for (Block block : machines) {
            helper.assertTrue(block.defaultDestroyTime() == 5.0F, block.getName().getString() + ": 硬度应为 5");
            helper.assertTrue(block.defaultBlockState().requiresCorrectToolForDrops(),
                    block.getName().getString() + ": 应要求正确工具");
        }
        Block cable = KERBlocks.CABLE.get();
        helper.assertTrue(cable.defaultDestroyTime() == 1.0F, "线缆硬度应为 1");
        helper.assertFalse(cable.defaultBlockState().requiresCorrectToolForDrops(), "线缆不应要求正确工具");
        helper.succeed();
    }
}
