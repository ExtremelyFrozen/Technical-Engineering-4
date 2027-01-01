package com.modularmc.kenergy.api.upgrade;

import com.modularmc.kenergy.common.item.upgrades.CustomUpgradeSpec;
import com.modularmc.kenergy.common.item.upgrades.UpgradeCategory;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UpgradeBuilderTest {

    @Test
    void builder_matchesCustomUpgradeSpecChannels() {
        UpgradeBuilder builder = KERUpgrades.builder()
                .category(UpgradeCategory.TIER)
                .family("test")
                .tier(2)
                .maxPerMachine(1)
                .global(4.0)
                .speed(2)
                .duration(0.75)
                .batch(3);

        CustomUpgradeSpec spec = builder.buildSpec();
        assertEquals(UpgradeCategory.TIER, spec.category());
        assertEquals("test", spec.family());
        assertEquals(2, spec.tier());
        assertEquals(1, spec.maxPerMachine());
        assertEquals(4.0, spec.effect().power(), 1e-9);
        assertEquals(2, spec.effect().speed());
        assertEquals(0.75, spec.effect().duration(), 1e-9);
        assertEquals(3, spec.effect().batch());
    }

    @Test
    void builder_supportsMachineFiltersAndSpecialMarkers() {
        CustomUpgradeSpec spec = KERUpgrades.builder()
                .onlyMachines("quarry", "farm")
                .excludeMachine("furnace")
                .photosyn(true)
                .unlimitedEnergyTransfer(true)
                .recipeMode(1)
                .rangeCapMultiplier(4)
                .buildSpec();

        assertEquals(java.util.Set.of("quarry", "farm"), spec.onlyMachines());
        assertEquals(java.util.Set.of("furnace"), spec.excludeMachines());
        assertTrue(spec.photosyn());
        assertTrue(spec.unlimitedEnergyTransfer());
        assertEquals(1, spec.recipeMode());
        assertEquals(4, spec.rangeCapMultiplier());
    }

    @Test
    void builder_defaultsAreSafeModifier() {
        CustomUpgradeSpec spec = KERUpgrades.builder().buildSpec();
        assertEquals(UpgradeCategory.MODIFIER, spec.category());
        assertEquals(1.0, spec.effect().power(), 1e-9);
        assertEquals(0, spec.effect().speed());
        assertFalse(spec.photosyn());
        assertFalse(spec.unlimitedEnergyTransfer());
        assertEquals(-1, spec.recipeMode());
        assertEquals(0, spec.maxPerMachine());
    }

    @Test
    void maxPerMachine_zeroMeansCategoryDefault_negativeRejected() {
        assertEquals(0, KERUpgrades.builder().maxPerMachine(0).buildSpec().maxPerMachine());
        assertThrows(IllegalArgumentException.class, () -> KERUpgrades.builder().maxPerMachine(-1));
    }

    @Test
    void specialization_rejectsNumericalChannelsInsteadOfSilentlyDroppingThem() {
        assertThrows(IllegalArgumentException.class,
                () -> KERUpgrades.builder().category(UpgradeCategory.SPECIALIZATION).speed(2).buildSpec());
        assertThrows(IllegalArgumentException.class,
                () -> KERUpgrades.builder().category(UpgradeCategory.SPECIALIZATION).maxPerMachine(2).buildSpec());
        assertEquals(1, KERUpgrades.builder().category(UpgradeCategory.SPECIALIZATION).buildSpec().maxPerMachine());
    }
}
