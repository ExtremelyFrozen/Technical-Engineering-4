package com.modularmc.ker.common.item.upgrades;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 潜行右键快速安装依赖物品声明的 sneak-bypass；否则原版会抑制方块交互。
 */
class UpgradeQuickInstallContractTest {

    @Test
    void upgradeItemAllowsSneakUseToReachMachineBlock() throws Exception {
        String item = Files.readString(Path.of(
                "src/main/java/com/modularmc/ker/common/item/upgrades/UpgradeItem.java"));
        assertTrue(item.contains("boolean doesSneakBypassUse(ItemStack stack, LevelReader level, BlockPos pos, Player player)"));
        assertTrue(item.contains("return true;"));

        String block = Files.readString(Path.of(
                "src/main/java/com/modularmc/ker/common/block/machine/BaseMachineBlock.java"));
        assertTrue(block.contains("player.isShiftKeyDown() && be instanceof CmMachineBlockEntity machine"));
        assertTrue(block.contains("UpgradeDefinitions.definition(stack) != null"));
        assertTrue(block.contains("UpgradeInstallHelper.tryInstall"));
    }
}