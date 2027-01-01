package com.modularmc.kenergy.api.transmission;

import com.modularmc.kenergy.KER;
import com.modularmc.kenergy.api.option.ChannelTierDefinition;
import com.modularmc.kenergy.api.option.ChannelTiers;
import com.modularmc.kenergy.api.option.CoolantTiers;

import net.minecraft.resources.ResourceLocation;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class TiersAndChannelsTest {

    @Test
    void transmissionTierDefaultsMatchLegacyTiers() {
        assertEquals(1000L, TransmissionTiers.require(TransmissionTiers.GLASS).capacity());
        assertEquals(200L, TransmissionTiers.require(TransmissionTiers.GLASS).throughput());
        assertEquals(20_000L, TransmissionTiers.require(TransmissionTiers.QUARTZ).capacity());
        assertEquals(1_000L, TransmissionTiers.require(TransmissionTiers.QUARTZ).throughput());
        assertEquals(50_000L, TransmissionTiers.require(TransmissionTiers.AZURE).capacity());
        assertEquals(4_000L, TransmissionTiers.require(TransmissionTiers.AZURE).throughput());
        assertEquals(Integer.MAX_VALUE, TransmissionTiers.require(TransmissionTiers.STAR).capacity());
        assertEquals(200_000L, TransmissionTiers.require(TransmissionTiers.STAR).throughput());
    }

    @Test
    void transmissionTierRegistrationValidatesAndRejectsDuplicates() {
        ResourceLocation custom = ResourceLocation.fromNamespaceAndPath("m3test", "transmission_custom");
        TransmissionTiers.register(custom, 1234L, 123L);
        assertEquals(1234L, TransmissionTiers.require(custom).capacity());
        assertEquals(123L, TransmissionTiers.require(custom).throughput());
        assertThrows(IllegalArgumentException.class, () -> TransmissionTiers.register(custom, 1L, 1L));
        assertThrows(IllegalArgumentException.class,
                () -> new TransmissionTierDefinition(0L, 10L));
        assertThrows(IllegalArgumentException.class,
                () -> new TransmissionTierDefinition(10L, 0L));
    }

    @Test
    void channelTierDefaultsAndSharedStorageUseTierValues() throws Exception {
        ChannelTierDefinition standard = ChannelTiers.require(ChannelTiers.STANDARD);
        assertEquals(64, standard.itemStackLimit());
        assertEquals(2000, standard.fluidCapacity());
        assertEquals(10000, standard.energyCapacity());

        // 纯 JUnit 测试不拉起 Minecraft，SharedStorage 需要 ItemStack 静态初始化，这里以契约断言校验
        // 容量/槽上限确实取自档位定义而不是硬编码常量。
        String storage = Files.readString(Path.of(
                "src/main/java/com/modularmc/kenergy/common/channel/SharedStorage.java"));
        assertTrue(storage.contains("tier.itemStackLimit() * n"));
        assertTrue(storage.contains("tier.fluidCapacity() * n"));
        assertTrue(storage.contains("tier.energyCapacity() * n"));
        assertTrue(storage.contains("public static SharedStorage forEnergy(com.modularmc.kenergy.api.option.ChannelTierDefinition tier)"));

        ResourceLocation custom = ResourceLocation.fromNamespaceAndPath("m3test", "channel_custom");
        ChannelTiers.register(custom, new ChannelTierDefinition(16, 500, 1000));
        assertEquals(16, ChannelTiers.require(custom).itemStackLimit());
        assertEquals(500, ChannelTiers.require(custom).fluidCapacity());
        assertEquals(1000, ChannelTiers.require(custom).energyCapacity());
        assertThrows(IllegalArgumentException.class,
                () -> new ChannelTierDefinition(0, 1, 1));
    }

    @Test
    void coolantTierDefaultsAreDataDrivenAndReadable() {
        assertEquals(10, CoolantTiers.get(CoolantTiers.BASIC).intervalSeconds());
        assertEquals(20, CoolantTiers.get(CoolantTiers.BASIC).reductionTicks());
        assertEquals(8, CoolantTiers.get(CoolantTiers.STANDARD).intervalSeconds());
        assertEquals(40, CoolantTiers.get(CoolantTiers.STANDARD).reductionTicks());
        assertEquals(5, CoolantTiers.get(CoolantTiers.PREMIUM).intervalSeconds());
        assertEquals(80, CoolantTiers.get(CoolantTiers.PREMIUM).reductionTicks());
        assertTrue(CoolantTiers.summaries().size() >= 3);
    }

    @Test
    void generatedTierFilesMatchCodeDefaultsAndParse() throws IOException {
        Path root = Path.of("src/generated/resources/data/kenergyengineering");
        for (String tier : new String[] { "glass", "quartz", "azure", "star" }) {
            Path file = root.resolve("kenergyengineering/transmission_tier/" + tier + ".json");
            assertTrue(Files.isRegularFile(file), file.toString());
            var def = TransmissionTierDefinition.CODEC.parse(JsonOps.INSTANCE,
                    JsonParser.parseString(Files.readString(file))).getOrThrow();
            var expected = TransmissionTiers.get(KER.id(tier));
            assertEquals(expected, def);
        }
        Path channel = root.resolve("kenergyengineering/channel_tier/standard.json");
        var channelDef = ChannelTierDefinition.CODEC.parse(JsonOps.INSTANCE,
                JsonParser.parseString(Files.readString(channel))).getOrThrow();
        assertEquals(ChannelTiers.require(ChannelTiers.STANDARD), channelDef);

        for (String tier : new String[] { "basic", "standard", "premium" }) {
            Path file = root.resolve("kenergyengineering/coolant_tier/" + tier + ".json");
            assertTrue(Files.isRegularFile(file));
            var coolant = com.modularmc.kenergy.api.option.Coolant.CODEC.parse(JsonOps.INSTANCE,
                    JsonParser.parseString(Files.readString(file))).getOrThrow();
            assertEquals(CoolantTiers.get(KER.id(tier)), coolant);
        }
        for (String map : new String[] { "transmission_tier", "channel_tier", "machine_stats" }) {
            assertTrue(Files.isRegularFile(root.resolve("data_maps/block/" + map + ".json")));
        }
    }
}
