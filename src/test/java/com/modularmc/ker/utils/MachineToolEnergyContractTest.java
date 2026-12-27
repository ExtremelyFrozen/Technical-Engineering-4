package com.modularmc.ker.utils;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 采石场/方块破坏器工具供能回归：机器 FE 充能而非按固定 FE/块直接扣费。 */
class MachineToolEnergyContractTest {

    private static final Path ROOT = Path.of("src/main/java/com/modularmc/ker");

    private static String read(String relative) throws Exception {
        return Files.readString(ROOT.resolve(relative)).replace("\r\n", "\n");
    }

    @Test
    void aeConversionUsesTwoFePerAe() {
        assertEquals(2, MachineToolEnergy.FE_PER_AE, "1 AE 必须折算 2 FE");
    }

    @Test
    void chargerUsesMachineEnergyToChargeToolsInsteadOfFlatPerBlockCost() throws Exception {
        String helper = read("utils/MachineToolEnergy.java");
        assertTrue(helper.contains("chargeToolSlots"), "必须提供机器 FE 给工具槽充能的入口");
        assertTrue(helper.contains("chargeTool("), "必须提供单工具充能实现");
        assertTrue(helper.contains("extractEnergy") && helper.contains("receiveEnergy"),
                "FE 工具充能应通过机器储能与工具物品能量能力转移 FE");
        assertFalse(helper.contains("FE_PER_TOOL_USE"),
                "不得再保留按固定 FE/块直接扣费的常量");
        assertFalse(helper.contains("100 FE"), "不得按 100 FE/块统一计费");
    }

    @Test
    void aeToolsAreChargedThroughInjectAePower() throws Exception {
        String ae = read("utils/AeToolPower.java");
        assertTrue(ae.contains("IAEItemPowerStorage"), "AE 工具必须通过 AE2 能量接口识别");
        assertTrue(ae.contains("injectAEPower"), "AE 工具充能必须走 injectAEPower");
        assertTrue(ae.contains("Actionable.SIMULATE") && ae.contains("Actionable.MODULATE"),
                "AE 充能需要先模拟再落账");
    }

    @Test
    void bothMachinesChargeToolSlotsAndDoNotDirectlyDamagePoweredTools() throws Exception {
        String quarry = read("common/blockentity/machine/QuarryBlockEntity.java");
        String breaker = read("common/blockentity/machine/BlockBreakerBlockEntity.java");
        assertTrue(quarry.contains("MachineToolEnergy.chargeToolSlots(this, 0, 1, 2)"),
                "采石场 tick 必须给 3 个工具槽充能");
        assertTrue(breaker.contains("MachineToolEnergy.chargeToolSlots(this, 0)"),
                "方块破坏器 tick 必须给槽 0 工具充能");
        assertTrue(quarry.contains("MachineToolEnergy.tryConsumeUse(this, tool, level)"));
        assertTrue(breaker.contains("MachineToolEnergy.tryConsumeUse(this, tool, level)"));
        assertFalse(quarry.contains("ItemNBTHelper.damage(tool, level, 1)"),
                "采石场不得再直接对工具做耐久 damage（普通工具统一走 MachineToolEnergy）");
        assertFalse(breaker.contains("ItemNBTHelper.damage(tool, level, 1)"),
                "方块破坏器不得再直接对工具做耐久 damage（普通工具统一走 MachineToolEnergy）");
    }

    @Test
    void chargingContinuesWhileActiveUntilToolIsFull() throws Exception {
        String helper = read("utils/MachineToolEnergy.java");
        String quarry = read("common/blockentity/machine/QuarryBlockEntity.java");
        String breaker = read("common/blockentity/machine/BlockBreakerBlockEntity.java");
        assertFalse(quarry.contains("if (!isActive()) {\n            MachineToolEnergy.chargeToolSlots"),
                "采石场不得只在待机时充能，否则工具拿到少量电量进入运行态后永远停在 100 FE 左右");
        assertFalse(breaker.contains("if (!isActive()) {\n            MachineToolEnergy.chargeToolSlots"),
                "方块破坏器不得只在待机时充能");
        assertTrue(helper.contains("getLockedBatchSize()"),
                "充能预留必须考虑当前 lockedB 的作业耗能，避免运行中充能抢走当 tick 作业储能");
        assertTrue(helper.contains("getActualEfficiency()"),
                "充能预留必须考虑机器实际 FE/t");
        assertTrue(helper.contains("getMaxEnergyStored()"),
                "FE 工具充能需检查工具容量，持续充至 max");
    }
}