package com.modularmc.ker.api.blockentity;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * P7 迁移契约：配方机批量/耗时统一走基类口径，共享存储类设备解除唯一槽位约束，
 * 频道退出先注销成员再回流本地缓冲。
 */
class P7ParityContractTest {

    private static String read(String relativePath) throws Exception {
        return Files.readString(Path.of("src/main/java/com/modularmc/ker/" + relativePath));
    }

    @Test
    void recipeMachine_usesTheoreticalBatchAndScaledDuration() throws Exception {
        String source = read("api/blockentity/RecipeMachineBlockEntity.java");
        assertTrue(source.contains("maxProgress = scaledDuration(baseTickTime());"),
                "recipe machines must lock progress via scaledDuration(baseTickTime())");
        assertFalse(source.contains("maxProgress = Math.max(1, (int) Math.ceil(baseTickTime() * durationMultiplier));"),
                "old ceil-based progress formula must be gone");
        assertFalse(source.contains("Math.max(1, 1 + batch)"),
                "recipe machines must use getTheoreticalBatchSize(), not raw 1 + batch");
        assertTrue(source.contains("int B_theory = getTheoreticalBatchSize();"),
                "recipe batch sizing must include the global batch multiplier");
        assertTrue(source.contains("installBatchSlotLimit();"),
                "dynamic slot limit must delegate to the shared base implementation");
    }

    @Test
    void storageLikeMachines_disableUniqueItemSlots() throws Exception {
        String channel = read("common/blockentity/channel/AbstractChannelBlockEntity.java");
        String cell = read("common/blockentity/machine/CellBlockEntity.java");
        String creative = read("common/blockentity/machine/CreativeCellBlockEntity.java");
        for (String source : new String[]{ channel, cell, creative }) {
            assertTrue(source.contains("protected boolean enforcesUniqueItemSlots()"),
                    "shared-storage/charge devices must explicitly opt out of unique slot rule");
            assertTrue(source.contains("return false;"),
                    "shared-storage/charge devices must allow the same item in multiple slots");
        }
    }

    @Test
    void channel_hasNoUpgradePanel_andLeavesBeforeLocalReflux() throws Exception {
        String channel = read("common/blockentity/channel/AbstractChannelBlockEntity.java");
        assertTrue(channel.contains("public boolean hasUpgrade() {\n        return false;\n    }"),
                "channel must not report an upgrade panel");
        int unregister = channel.indexOf("reg.leave(key, memberId());");
        int reflux = channel.indexOf("pushLocalToShared();", unregister);
        assertTrue(unregister >= 0 && reflux > unregister,
                "leave must unregister the member before pushing local buffer back to shared storage");
        assertTrue(channel.contains("catch (Exception e)"),
                "leave must guard local reflux failures so a ghost member cannot remain");
    }

    @Test
    void fluidSlot_drawsOverlayAboveFluid_andSolarUsesDedicatedFuelGauge() throws Exception {
        String fluidSlot = read("common/gui/KERFluidSlot.java");
        assertTrue(fluidSlot.contains("public void drawBackgroundAdditional("),
                "KERFluidSlot must draw fluid then slot overlay then hover in that order");
        int drawFluid = fluidSlot.indexOf("drawFluid(guiContext");
        int drawOverlay = fluidSlot.indexOf("drawSlotOverlay(guiContext");
        int drawHover = fluidSlot.indexOf("drawHover(guiContext");
        assertTrue(drawFluid >= 0 && drawOverlay > drawFluid && drawHover > drawOverlay,
                "overlay must be drawn above the fluid and below hover");

        String solar = read("common/blockentity/machine/SolarBlockEntity.java");
        assertTrue(solar.contains("fuelGaugeModular13(this, 81, 64, false)"),
                "solar engine must use its dedicated fuel gauge");
        String constants = read("KERConstants.java");
        assertTrue(constants.contains("FUEL_GAUGE_SOLAR_BG") && constants.contains("FUEL_GAUGE_SOLAR_FILL"),
                "solar fuel gauge texture constants must exist");
    }
}