package com.modularmc.ker.api.upgrade;

import com.modularmc.ker.KER;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class UpgradeChannelsTest {

    @Test
    void builtInChannelsUseLegacyIdentitiesAndRules() {
        assertEquals(1.0, UpgradeChannels.identity(UpgradeChannels.POWER));
        assertEquals(0.0, UpgradeChannels.identity(UpgradeChannels.SPEED));
        assertEquals(1.0, UpgradeChannels.identity(UpgradeChannels.DURATION));
        assertEquals(0.0, UpgradeChannels.identity(UpgradeChannels.BATCH));
        assertEquals(0.0, UpgradeChannels.identity(UpgradeChannels.ENERGY_CAPACITY));
        assertEquals(0.0, UpgradeChannels.identity(UpgradeChannels.FLUID_CAPACITY));

        assertEquals(0.8, UpgradeChannels.aggregate(UpgradeChannels.POWER, List.of(0.9, 0.9)), 1e-9);
        assertEquals(3.0, UpgradeChannels.aggregate(UpgradeChannels.SPEED, List.of(1.0, 2.0)), 1e-9);
        assertEquals(0.9, UpgradeChannels.aggregate(UpgradeChannels.DURATION, List.of(0.9)), 1e-9);
        assertEquals(4.0, UpgradeChannels.aggregate(UpgradeChannels.BATCH, List.of(1.0, 3.0)), 1e-9);
        // 容量旧口径：只累加非 1.0 有效倍率
        assertEquals(4.0, UpgradeChannels.aggregate(UpgradeChannels.ENERGY_CAPACITY, List.of(2.0, 2.0)), 1e-9);
        assertEquals(0.0, UpgradeChannels.aggregate(UpgradeChannels.FLUID_CAPACITY, List.of()), 1e-9);
    }

    @Test
    void parseIdCompletesDefaultNamespaceAndRejectsBlankOrInvalid() {
        assertEquals(KER.id("power"), UpgradeChannels.parseId("power"));
        assertEquals(KER.id("power"), UpgradeChannels.parseId("kenergyengineering:power"));
        assertEquals(Identifier.fromNamespaceAndPath("mymod", "flux"), UpgradeChannels.parseId("mymod:flux"));
        assertThrows(IllegalArgumentException.class, () -> UpgradeChannels.parseId(" "));
        assertThrows(IllegalArgumentException.class, () -> UpgradeChannels.parseId("bad id!"));
    }

    @Test
    void customRulesCombineAsDeclared() {
        Identifier add = Identifier.fromNamespaceAndPath("m3test", "add");
        Identifier mult = Identifier.fromNamespaceAndPath("m3test", "mult");
        Identifier max = Identifier.fromNamespaceAndPath("m3test", "max");
        Identifier custom = Identifier.fromNamespaceAndPath("m3test", "custom");
        UpgradeChannels.register(add, 0.0, UpgradeChannels.MergeRule.ADD);
        UpgradeChannels.register(mult, 1.0, UpgradeChannels.MergeRule.MULTIPLY);
        UpgradeChannels.register(max, 0.0, UpgradeChannels.MergeRule.MAX);
        UpgradeChannels.register(custom, 10.0, (a, b) -> Math.min(a, b));

        assertEquals(5.0, UpgradeChannels.aggregate(add, List.of(2.0, 3.0)), 1e-9);
        assertEquals(6.0, UpgradeChannels.aggregate(mult, List.of(2.0, 3.0)), 1e-9);
        assertEquals(7.0, UpgradeChannels.aggregate(max, List.of(3.0, 7.0, 5.0)), 1e-9);
        assertEquals(3.0, UpgradeChannels.aggregate(custom, List.of(8.0, 3.0)), 1e-9);
    }

    @Test
    void duplicateRegistrationAndUnknownLookupFailFast() {
        Identifier dup = Identifier.fromNamespaceAndPath("m3test", "dup");
        UpgradeChannels.register(dup, 0.0, UpgradeChannels.MergeRule.ADD);
        assertThrows(IllegalArgumentException.class,
                () -> UpgradeChannels.register(dup, 0.0, UpgradeChannels.MergeRule.ADD));
        assertThrows(IllegalArgumentException.class,
                () -> UpgradeChannels.require(Identifier.fromNamespaceAndPath("m3test", "missing")));
        assertFalse(UpgradeChannels.isRegistered(Identifier.fromNamespaceAndPath("m3test", "missing")));
    }

    @Test
    void mergeUsesPerChannelRulesAndDropsIdentityValues() {
        Identifier add = Identifier.fromNamespaceAndPath("m3test", "merge_add");
        Identifier mult = Identifier.fromNamespaceAndPath("m3test", "merge_mult");
        UpgradeChannels.register(add, 0.0, UpgradeChannels.MergeRule.ADD);
        UpgradeChannels.register(mult, 1.0, UpgradeChannels.MergeRule.MULTIPLY);

        Map<Identifier, Double> merged = UpgradeChannels.merge(
                Map.of(add, 2.0, mult, 1.5),
                Map.of(add, 3.0, mult, 2.0));
        assertEquals(5.0, merged.get(add), 1e-9);
        assertEquals(3.0, merged.get(mult), 1e-9);
        assertTrue(UpgradeChannels.merge(Map.of(add, 0.0), Map.of()).isEmpty());
    }
}