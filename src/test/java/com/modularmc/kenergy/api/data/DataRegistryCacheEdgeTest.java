package com.modularmc.kenergy.api.data;

import com.modularmc.kenergy.api.upgrade.UpgradeDefinitions;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 无注册表接入时的缓存边界：未加载/空注册表必须稳定返回空值与兜底值。
 */
class DataRegistryCacheEdgeTest {

    @BeforeEach
    @AfterEach
    void clearCaches() {
        UpgradeDefinitions.clearCache();
        CompatSources.clearCache();
    }

    @Test
    void emptyUpgradeCacheReturnsNullDefinitions() {
        assertTrue(UpgradeDefinitions.snapshot().isEmpty());
        assertNull(UpgradeDefinitions.get(null));
        assertNull(UpgradeDefinitions.get(net.minecraft.resources.ResourceLocation.parse("kenergyengineering:missing")));
        assertNull(UpgradeDefinitions.definition(null));
        assertNull(UpgradeDefinitions.definition((net.minecraft.world.item.ItemStack) null));
    }

    @Test
    void unknownCompatSourceFallsBackToEnabledAndProvidedPriority() {
        assertTrue(CompatSources.sortedIds().isEmpty());
        assertNull(CompatSources.get("missing"));
        assertTrue(CompatSources.isEnabled("missing"));
        assertEquals(42, CompatSources.priorityOf("missing", 42));
    }
}
