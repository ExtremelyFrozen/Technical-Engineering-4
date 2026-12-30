package com.modularmc.ker.m4;

import com.modularmc.ker.api.upgrade.UpgradeBuilder;
import com.modularmc.ker.api.upgrade.UpgradeChannels;
import com.modularmc.ker.common.item.upgrades.UpgradeEffect;
import com.modularmc.ker.integration.kubejs.KERDataScriptApi;
import com.modularmc.ker.integration.kubejs.KERUpgradeScriptApi;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** M4 KJS 链路行为测试：不启动游戏，直接验证 KJS 绑定的脚本 API 对象。 */
class M4KjsChainBehaviorTest {

    @Test
    void scriptApiChannelAndCombineBehaveLikeJavaBuilder() {
        KERUpgradeScriptApi api = new KERUpgradeScriptApi();
        UpgradeEffect power = api.channel("power", 0.92);
        UpgradeEffect speed = api.speed(2);
        UpgradeEffect combined = api.combine(power, speed);
        assertEquals(0.92, combined.channelValue(UpgradeChannels.POWER), 1e-9);
        assertEquals(2.0, combined.channelValue(UpgradeChannels.SPEED), 1e-9);

        UpgradeEffect built = new UpgradeBuilder()
                .category("modifier")
                .family("kubejs")
                .tier(1)
                .maxPerMachine(2)
                .channel("power", 0.92)
                .buildSpec()
                .effect();
        assertEquals(power, built);
    }

    @Test
    void scriptApiRejectsUnregisteredChannelAndInvalidValues() {
        KERUpgradeScriptApi api = new KERUpgradeScriptApi();
        assertThrows(IllegalArgumentException.class, () -> api.channel("m4kjs:missing", 1.0));
        assertThrows(IllegalArgumentException.class, () -> api.channel("power", 0.0));
        assertThrows(IllegalArgumentException.class, () -> new UpgradeBuilder().speed(-1));
    }

    @Test
    void readonlyQueriesExposeBuiltinsWithoutMcBootstrap() {
        KERDataScriptApi data = new KERDataScriptApi();
        List<Map<String, Object>> channels = data.upgradeChannels();
        assertTrue(channels.stream().anyMatch(row -> "kenergyengineering:power".equals(row.get("id"))
                && "add".equals(row.get("merge_rule"))));
        assertTrue(channels.stream().anyMatch(row -> "kenergyengineering:speed".equals(row.get("id"))));

        List<Map<String, Object>> transmission = data.transmissionTiers();
        assertTrue(transmission.stream().anyMatch(row -> "kenergyengineering:glass".equals(row.get("id"))
                && Long.valueOf(1000L).equals(row.get("capacity"))
                && Long.valueOf(200L).equals(row.get("throughput"))));

        List<Map<String, Object>> channelTiers = data.channelTiers();
        assertTrue(channelTiers.stream().anyMatch(row -> "kenergyengineering:standard".equals(row.get("id"))
                && Integer.valueOf(64).equals(row.get("item_stack_limit"))));

        List<Map<String, Object>> coolants = data.coolantTiers();
        assertTrue(coolants.stream().anyMatch(row -> "kenergyengineering:basic".equals(row.get("id"))
                && Integer.valueOf(10).equals(row.get("interval_seconds"))));
    }

    @Test
    void exampleScriptsUseTheDocumentedKjsEntryPoints() throws IOException {
        Path startup = Path.of("examples/kubejs/startup_scripts/ker_examples_startup.js");
        String startupSrc = Files.readString(startup);
        assertTrue(startupSrc.contains("kenergyengineering:upgrade"));
        assertTrue(startupSrc.contains(".channel('power', 0.92)"));
        assertTrue(startupSrc.contains(".maxPerMachine(2)"));

        Path server = Path.of("examples/kubejs/server_scripts/ker_examples_server.js");
        String serverSrc = Files.readString(server);
        assertTrue(serverSrc.contains("KERData.machineStats('kenergyengineering:machine_pulverizer')"));
        assertTrue(serverSrc.contains("KERData.upgradeChannels()"));
        assertTrue(serverSrc.contains("KERData.transmissionTiers()"));
        assertTrue(serverSrc.contains("KERData.channelTiers()"));
        assertTrue(serverSrc.contains("KERData.coolantTiers()"));
    }
}