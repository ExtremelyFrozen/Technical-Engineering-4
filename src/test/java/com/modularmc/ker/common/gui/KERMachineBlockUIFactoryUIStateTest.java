package com.modularmc.ker.common.gui;

import com.modularmc.ker.api.option.FaceOption;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 侧栏三面板互斥与快照记忆回归。 */
class KERMachineBlockUIFactoryUIStateTest {

    @Test
    void sidePanelsAreMutuallyExclusive() {
        var state = new KERMachineBlockUIFactory.UIState("test:mutual-exclusion");
        state.setControlOpen(true);
        assertTrue(state.isControlOpen());
        assertFalse(state.isUpgradeOpen());
        assertFalse(state.isAdjustOpen());

        state.setUpgradeOpen(true);
        assertFalse(state.isControlOpen());
        assertTrue(state.isUpgradeOpen());
        assertFalse(state.isAdjustOpen());

        state.setAdjustOpen(true);
        assertFalse(state.isControlOpen());
        assertFalse(state.isUpgradeOpen());
        assertTrue(state.isAdjustOpen());
    }

    @Test
    void openStateIsRememberedPerKey() {
        String key = "test:remembered/" + System.nanoTime();
        var first = new KERMachineBlockUIFactory.UIState(key);
        first.setUpgradeOpen(true);
        first.setSelectedTransferMode(1);

        var second = new KERMachineBlockUIFactory.UIState(key);
        assertTrue(second.isUpgradeOpen());
        assertFalse(second.isControlOpen());
        assertFalse(second.isAdjustOpen());
        assertTrue(second.getSelectedTransferMode() == 1);
    }

    @Test
    void faceConfigDefaultsToItemPage() {
        var state = new KERMachineBlockUIFactory.UIState("test:face-default/" + System.nanoTime());
        assertEquals(FaceOption.TYPE_ITEM, state.getSelectedTransferMode(),
                "面配置首次打开应默认落在物品配置页");
    }
}