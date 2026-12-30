package com.modularmc.ker.m4;

import com.google.gson.JsonParser;
import com.modularmc.ker.api.machine.KERMachines;
import com.modularmc.ker.api.machine.MachineDefinition;
import com.modularmc.ker.api.machine.MachineStateStore;
import com.modularmc.ker.api.option.ChannelTierDefinition;
import com.modularmc.ker.api.option.ChannelTiers;
import com.modularmc.ker.api.option.Coolant;
import com.modularmc.ker.api.option.CoolantTiers;
import com.modularmc.ker.api.transmission.TransmissionTiers;
import com.modularmc.ker.api.upgrade.KERUpgrades;
import com.modularmc.ker.api.upgrade.UpgradeBuilder;
import com.modularmc.ker.api.upgrade.UpgradeChannels;
import com.modularmc.ker.common.item.upgrades.UpgradeEffect;

import net.minecraft.resources.Identifier;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** M4 附属链路行为测试：不启动游戏，验证纯 Java API 与示例资源/源码契约。 */
class M4AddonChainBehaviorTest {

    @Test
    void addonCanRegisterChannelAndUseItInBuilder() {
        Identifier channel = Identifier.fromNamespaceAndPath("m4addon", "power");
        KERUpgrades.registerChannel(channel.toString(), 1.0, UpgradeChannels.MergeRule.ADD);
        UpgradeEffect effect = new UpgradeBuilder()
                .category("modifier")
                .maxPerMachine(2)
                .channel(channel.toString(), 1.05)
                .buildSpec()
                .effect();
        assertEquals(1.05, effect.channelValue(channel), 1e-9);
        UpgradeEffect stacked = UpgradeEffect.combine(effect, effect);
        assertEquals(1.10, stacked.channelValue(channel), 1e-9);
    }

    @Test
    void addonCanRegisterCustomTiersWithUniqueIds() {
        Identifier tx = Identifier.fromNamespaceAndPath("m4addon", "cable");
        TransmissionTiers.register(tx, 4321L, 321L);
        assertEquals(4321L, TransmissionTiers.require(tx).capacity());
        assertEquals(321L, TransmissionTiers.require(tx).throughput());

        Identifier ch = Identifier.fromNamespaceAndPath("m4addon", "channel");
        ChannelTiers.register(ch, new ChannelTierDefinition(16, 512, 2048));
        assertEquals(16, ChannelTiers.require(ch).itemStackLimit());
        assertEquals(2048, ChannelTiers.require(ch).energyCapacity());

        Identifier cool = Identifier.fromNamespaceAndPath("m4addon", "coolant");
        CoolantTiers.register(cool, new Coolant(6, 25, 16));
        assertEquals(new Coolant(6, 25, 16), CoolantTiers.get(cool));
    }

    @Test
    void addonMachineRegistrationAndCustomStateWork() {
        Identifier id = Identifier.fromNamespaceAndPath("m4addon", "example_machine");
        MachineDefinition def = new MachineDefinition(id, "m4addon_machine", 1001, "machine_process",
                0, 1, 0, 1, "block.m4addon.example_machine",
                Identifier.fromNamespaceAndPath("m4addon", "machines"),
                Identifier.fromNamespaceAndPath("m4addon", "example_machine"), false);
        KERMachines.register(def);
        assertSame(def, KERMachines.byId(id));
        assertSame(def, KERMachines.byBlockId(Identifier.fromNamespaceAndPath("m4addon", "example_machine")));
        assertFalse(def.builtIn());

        MachineStateStore store = new MachineStateStore();
        Identifier tickKey = Identifier.fromNamespaceAndPath("m4addon", "tick_count");
        Identifier recipeKey = Identifier.fromNamespaceAndPath("m4addon", "last_recipe");
        store.putInt(tickKey, 12);
        store.putString(recipeKey, "minecraft:smelting");
        MachineStateStore restored = new MachineStateStore();
        restored.loadFromSave(store.snapshotForSave());
        assertEquals(12, restored.getInt(tickKey, -1));
        assertEquals("minecraft:smelting", restored.getString(recipeKey, ""));
    }

    @Test
    void exampleAddonProjectAndResourcesAreConsistent() throws IOException {
        assertTrue(Files.readString(Path.of("settings.gradle")).contains("include 'examples:addon'"));

        String addon = Files.readString(Path.of(
                "examples/addon/src/main/java/com/example/keraddon/ExampleAddon.java"));
        assertTrue(addon.contains("KERUpgrades.registerChannel"));
        assertTrue(addon.contains(".channel(EXAMPLE_POWER_CHANNEL.toString(), 1.05)"));
        assertTrue(addon.contains("TransmissionTiers.register"));
        assertTrue(addon.contains("ChannelTiers.register"));
        assertTrue(addon.contains("CoolantTiers.register"));
        assertTrue(addon.contains("KERMachines.register"));

        String machine = Files.readString(Path.of(
                "examples/addon/src/main/java/com/example/keraddon/ExampleMachineBlockEntity.java"));
        assertTrue(machine.contains("onUpgradesChanged"));
        assertTrue(machine.contains("onMachineTick"));
        assertTrue(machine.contains("onRecipeCompleted"));

        Path coolantMap = Path.of(
                "examples/addon/src/main/resources/data/kenergyengineering/data_maps/item/coolant_tier.json");
        assertTrue(Files.isRegularFile(coolantMap));
        var root = JsonParser.parseString(Files.readString(coolantMap)).getAsJsonObject();
        assertEquals("ker_addon_example:example_coolant",
                root.getAsJsonObject("values").get("ker_addon_example:example_coolant").getAsString());
    }
}