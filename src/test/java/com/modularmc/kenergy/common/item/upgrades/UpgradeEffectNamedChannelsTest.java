package com.modularmc.kenergy.common.item.upgrades;

import com.modularmc.kenergy.api.upgrade.UpgradeChannels;
import com.modularmc.kenergy.api.upgrade.UpgradeDefinition;

import net.minecraft.resources.ResourceLocation;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class UpgradeEffectNamedChannelsTest {

    @Test
    void legacyConstructorAndGettersMapToBuiltInChannels() {
        UpgradeEffect effect = new UpgradeEffect(0.9, 2, 0.8, 1, 2.0, 4.0);
        assertEquals(0.9, effect.power(), 1e-9);
        assertEquals(2, effect.speed());
        assertEquals(0.8, effect.duration(), 1e-9);
        assertEquals(1, effect.batch());
        assertEquals(2.0, effect.energyCapacity(), 1e-9);
        assertEquals(4.0, effect.fluidCapacity(), 1e-9);
        assertEquals(0.9, effect.channelValue(UpgradeChannels.POWER), 1e-9);
        assertEquals(2.0, effect.channels().get(UpgradeChannels.ENERGY_CAPACITY), 1e-9);
    }

    @Test
    void identityValuesAreNormalizedAway() {
        UpgradeEffect none = new UpgradeEffect(1.0, 0, 1.0, 0, 1.0, 1.0);
        assertTrue(none.isNone());
        assertTrue(none.channels().isEmpty());
        assertTrue(UpgradeDefinition.isNoneEffect(none));
        assertSame(UpgradeEffect.NONE, UpgradeEffect.combine(UpgradeEffect.NONE, UpgradeEffect.NONE));
    }

    @Test
    void capacityStackingPreservesLegacyAddChangedValuesSemantics() {
        UpgradeEffect first = UpgradeEffect.ofEnergyCapacity(2.0);
        UpgradeEffect second = UpgradeEffect.ofEnergyCapacity(2.0);
        UpgradeEffect merged = UpgradeEffect.combine(first, second);
        assertEquals(4.0, merged.channelValue(UpgradeChannels.ENERGY_CAPACITY), 1e-9);

        UpgradeEffect withNeutral = UpgradeEffect.combine(first, UpgradeEffect.ofEnergyCapacity(1.0));
        assertEquals(2.0, withNeutral.channelValue(UpgradeChannels.ENERGY_CAPACITY), 1e-9);
    }

    @Test
    void linearPowerAndDurationStackingMatchOldFormula() {
        UpgradeEffect merged = UpgradeEffect.combine(
                UpgradeEffect.ofEfficiency(0.9),
                UpgradeEffect.ofDuration(0.8));
        assertEquals(0.9, merged.channelValue(UpgradeChannels.POWER), 1e-9);
        assertEquals(0.8, merged.channelValue(UpgradeChannels.DURATION), 1e-9);

        UpgradeEffect twoPower = UpgradeEffect.combine(UpgradeEffect.ofEfficiency(0.9), UpgradeEffect.ofEfficiency(0.9));
        assertEquals(0.8, twoPower.channelValue(UpgradeChannels.POWER), 1e-9);
        UpgradeEffect twoSpeed = UpgradeEffect.combine(UpgradeEffect.ofSpeed(1), UpgradeEffect.ofSpeed(2));
        assertEquals(3.0, twoSpeed.channelValue(UpgradeChannels.SPEED), 1e-9);
    }

    @Test
    void namedCustomChannelWorksAndUnknownOrInvalidValuesRejected() {
        ResourceLocation custom = ResourceLocation.fromNamespaceAndPath("m3test", "effect_custom");
        UpgradeChannels.register(custom, 1.0, UpgradeChannels.MergeRule.MULTIPLY);
        UpgradeEffect first = UpgradeEffect.ofChannel(custom, 2.0);
        UpgradeEffect second = UpgradeEffect.ofChannel(custom, 3.0);
        assertEquals(6.0, UpgradeEffect.combine(first, second).channelValue(custom), 1e-9);

        assertThrows(IllegalArgumentException.class,
                () -> UpgradeEffect.ofChannel(ResourceLocation.fromNamespaceAndPath("m3test", "unknown_channel"), 1.0));
        assertThrows(IllegalArgumentException.class, () -> UpgradeEffect.ofEfficiency(0.0));
        assertThrows(IllegalArgumentException.class, () -> UpgradeEffect.ofSpeed(-1));
        assertThrows(IllegalArgumentException.class, () -> UpgradeEffect.ofChannels(
                Map.of(UpgradeChannels.SPEED, 1.5)));
    }
}
