package com.modularmc.kenergy.common.item.upgrades;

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
                "src/main/java/com/modularmc/kenergy/common/item/upgrades/UpgradeItem.java"));
        assertTrue(item.contains("boolean doesSneakBypassUse(ItemStack stack, LevelReader level, BlockPos pos, Player player)"));
        assertTrue(item.contains("return true;"));

        String block = Files.readString(Path.of(
                "src/main/java/com/modularmc/kenergy/common/block/machine/BaseMachineBlock.java"));
        // 1.21.1 分支保留普通右键直接安装升级；这里校验数据驱动识别与安装入口均接线。
        assertTrue(block.contains("UpgradeDefinitions.definition(stack) != null"));
        assertTrue(block.contains("machine.upgradeHandler, stack, machine::validUpgrade"));
    }
}
