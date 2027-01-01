package com.modularmc.ker.adapterTest;

import com.modularmc.ker.KER;
import com.modularmc.ker.api.blockentity.CmMachineBlockEntity;
import com.modularmc.ker.api.capability.CapabilityAdapters;
import com.modularmc.ker.api.option.FaceOption;
import com.modularmc.ker.common.data.KERBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.neoforged.testframework.gametest.GameTest;
import net.neoforged.testframework.gametest.EmptyTemplate;
import net.neoforged.testframework.gametest.ExtendedGameTestHelper;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import com.modularmc.ker.api.capability.compat.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;


import net.neoforged.testframework.annotation.TestHolder;

/**
 * 主动输入（资源页主动输入开关 + 对应向内面状态）的拉取契约：机器自拉只依赖相邻方块暴露的 capability，
 * 不按方块类型特判——能量靠 {@code IEnergyStorage}，流体靠 {@code IFluidHandler}。
 */
public class MachineActivePullGameTest {

    private static final BlockPos MACHINE_POS = new BlockPos(1, 1, 1);
    private static final Direction SOURCE_SIDE = Direction.EAST;

    /**
     * 能量 BE_IN 面 + 能量页主动输入开启，从相邻 BE_OUT 的创造能量单元抽电。
     */
    @TestHolder(value = "in_face_pulls_energy_from_passive_cell", enabledByDefault = true)
    @GameTest(required = true)
    @EmptyTemplate(value = "5x5x5", floor = true)
    public static void inFacePullsEnergyFromPassiveCell(ExtendedGameTestHelper helper) {
        CmMachineBlockEntity machine = placeMachine(helper, MACHINE_POS, KERBlocks.MACHINE_REFINER.get());
        CmMachineBlockEntity cell = placeMachine(helper, MACHINE_POS.relative(SOURCE_SIDE), KERBlocks.CREATIVE_CELL.get());
        if (machine == null || cell == null) return;

        machine.energyStorage.setEnergy(0);
        cell.energyStorage.setEnergy(50_000);
        // 单元朝机器的一面设为 BE_OUT，机器朝单元的一面设为 BE_IN 并开启能量页主动输入
        cell.energyFaceMode.put(SOURCE_SIDE.getOpposite(), FaceOption.BE_OUT);
        machine.energyFaceMode.put(SOURCE_SIDE, FaceOption.BE_IN);
        machine.setFaceActiveSwitch(FaceOption.TYPE_ENERGY, false, true);

        IEnergyStorage source = CapabilityAdapters.getEnergy(helper.getLevel(), helper.absolutePos(MACHINE_POS.relative(SOURCE_SIDE)), SOURCE_SIDE.getOpposite());
        helper.assertTrue(source != null, "adjacent creative cell must expose IEnergyStorage");
        helper.assertTrue(source.canExtract(), "passive-output cell face must be extractable");
        helper.assertTrue(source.extractEnergy(1_000, true) > 0, "passive-output cell must offer energy");

        machine.doBaseData();

        int stored = machine.energyStorage.getEnergyStored();
        helper.assertTrue(stored > 0,
                "BE_IN energy face with active input must pull from the adjacent BE_OUT cell, got " + stored);
        helper.succeed();
    }

    /**
     * 流体 BE_IN 面 + 流体页主动输入开启，从相邻机器的输出罐抽液。
     */
    @TestHolder(value = "in_face_pulls_fluid_from_neighbour", enabledByDefault = true)
    @GameTest(required = true)
    @EmptyTemplate(value = "5x5x5", floor = true)
    public static void inFacePullsFluidFromNeighbour(ExtendedGameTestHelper helper) {
        CmMachineBlockEntity machine = placeMachine(helper, MACHINE_POS, KERBlocks.MACHINE_REFINER.get());
        CmMachineBlockEntity source = placeMachine(helper, MACHINE_POS.relative(SOURCE_SIDE), KERBlocks.MACHINE_REFINER.get());
        if (machine == null || source == null) return;

        // 源机器的输出罐（精炼机 tank 1）装水；朝机器的一面 BE_OUT
        source.tanks.get(1).setFluid(new FluidStack(Fluids.WATER, 1_000));
        source.fluidFaceMode.put(SOURCE_SIDE.getOpposite(), FaceOption.BE_OUT);
        // 目标机器的输入罐（tank 0）留空，朝源的一面 BE_IN 并开启流体页主动输入
        machine.tanks.get(0).setFluid(FluidStack.EMPTY);
        machine.fluidFaceMode.put(SOURCE_SIDE, FaceOption.BE_IN);
        machine.setFaceActiveSwitch(FaceOption.TYPE_FLUID, false, true);

        machine.doBaseData();

        int pulled = machine.tanks.get(0).getFluidAmount();
        helper.assertTrue(pulled > 0,
                "BE_IN fluid face with active input must pull from the adjacent machine tank, got " + pulled);
        helper.assertTrue(source.tanks.get(1).getFluidAmount() + pulled == 1_000,
                "fluid must be conserved while pulling, source=" + source.tanks.get(1).getFluidAmount() + " pulled=" + pulled);
        helper.succeed();
    }

    private static CmMachineBlockEntity placeMachine(ExtendedGameTestHelper helper, BlockPos pos, Block block) {
        helper.setBlock(pos, block);
        CmMachineBlockEntity machine = helper.getBlockEntity(pos, CmMachineBlockEntity.class);
        if (machine == null) {
            helper.fail("Expected a machine block entity at " + pos);
            return null;
        }
        machine.initMachine();
        // 初始化后 energyStorage 才存在；能力缓存若在 setBlock 阶段记过 null，必须此时失效，
        // 否则同一 tick 内的 capability 查询仍返回 null（GameTest 的 setBlock 不走常规更新链）。
        // 注意：GameTest 的 pos 是结构内相对坐标，level 的世界坐标要经 absolutePos 转换。
        helper.getLevel().invalidateCapabilities(helper.absolutePos(pos));
        if (machine.energyStorage == null) {
            helper.fail("Expected the machine to expose energy storage at " + pos);
            return null;
        }
        return machine;
    }
}
