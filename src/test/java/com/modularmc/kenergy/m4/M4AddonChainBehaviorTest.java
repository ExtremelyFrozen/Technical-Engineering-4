package com.modularmc.kenergy.m4;

import com.modularmc.kenergy.api.machine.KERMachines;
import com.modularmc.kenergy.api.machine.MachineDefinition;
import com.modularmc.kenergy.api.machine.MachineStateStore;
import com.modularmc.kenergy.api.option.ChannelTierDefinition;
import com.modularmc.kenergy.api.option.ChannelTiers;
import com.modularmc.kenergy.api.option.Coolant;
import com.modularmc.kenergy.api.option.CoolantTiers;
import com.modularmc.kenergy.api.transmission.TransmissionTiers;
import com.modularmc.kenergy.api.upgrade.KERUpgrades;
import com.modularmc.kenergy.api.upgrade.UpgradeBuilder;
import com.modularmc.kenergy.api.upgrade.UpgradeChannels;
import com.modularmc.kenergy.common.item.upgrades.UpgradeEffect;

import net.minecraft.resources.ResourceLocation;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** M4 附属链路行为测试：不启动游戏，验证纯 Java API 与示例资源/源码契约。 */
class M4AddonChainBehaviorTest {

    @Test
    void addonCanRegisterChannelAndUseItInBuilder() {
        ResourceLocation channel = ResourceLocation.fromNamespaceAndPath("m4addon", "power");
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
        ResourceLocation tx = ResourceLocation.fromNamespaceAndPath("m4addon", "cable");
        TransmissionTiers.register(tx, 4321L, 321L);
        assertEquals(4321L, TransmissionTiers.require(tx).capacity());
        assertEquals(321L, TransmissionTiers.require(tx).throughput());

        ResourceLocation ch = ResourceLocation.fromNamespaceAndPath("m4addon", "channel");
        ChannelTiers.register(ch, new ChannelTierDefinition(16, 512, 2048));
        assertEquals(16, ChannelTiers.require(ch).itemStackLimit());
        assertEquals(2048, ChannelTiers.require(ch).energyCapacity());

        ResourceLocation cool = ResourceLocation.fromNamespaceAndPath("m4addon", "coolant");
        CoolantTiers.register(cool, new Coolant(6, 25, 16));
        assertEquals(new Coolant(6, 25, 16), CoolantTiers.get(cool));
    }

    @Test
    void addonMachineRegistrationAndCustomStateWork() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("m4addon", "example_machine");
        MachineDefinition def = new MachineDefinition(id, "m4addon_machine", 1001, "machine_process",
                0, 1, 0, 1, "block.m4addon.example_machine",
                ResourceLocation.fromNamespaceAndPath("m4addon", "machines"),
                ResourceLocation.fromNamespaceAndPath("m4addon", "example_machine"), false);
        KERMachines.register(def);
        assertSame(def, KERMachines.byId(id));
        assertSame(def, KERMachines.byBlockId(ResourceLocation.fromNamespaceAndPath("m4addon", "example_machine")));
        assertFalse(def.builtIn());

        MachineStateStore store = new MachineStateStore();
        ResourceLocation tickKey = ResourceLocation.fromNamespaceAndPath("m4addon", "tick_count");
        ResourceLocation recipeKey = ResourceLocation.fromNamespaceAndPath("m4addon", "last_recipe");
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
