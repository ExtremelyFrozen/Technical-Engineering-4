package com.modularmc.ker.common.blockentity;

import com.modularmc.ker.api.blockentity.EngineBlockEntity;
import com.modularmc.ker.common.blockentity.machine.BiomassBlockEntity;
import com.modularmc.ker.common.blockentity.machine.ExtractorBlockEntity;
import com.modularmc.ker.common.blockentity.machine.MetalizerBlockEntity;
import com.modularmc.ker.common.blockentity.machine.SolarBlockEntity;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Static contract verification for the datapack-driven engine fuel API.
 * <p>
 * 旧硬编码表（{@code MatchFuel.getExtractorFuelValue/matchMetal/matchPlant}）已删除，
 * 引擎燃料改由 {@code EngineFuels.profile(...)} 从 {@code engine_fuel} 配方查询；
 * 各引擎子类只声明自己的 {@code fuelEngineId()}。
 * <p>
 * Run with: {@code gradlew test --tests "*ExtractorFuelContractTest"}
 */
class ExtractorFuelContractTest {

    @Test
    void legacyHardcodedMatchFuelMethodsAreGone() {
        for (var m : MatchFuel.class.getMethods()) {
            assertNotEquals("getExtractorFuelValue", m.getName(), "legacy hardcoded query must be removed");
            assertNotEquals("getMetalFuelValue", m.getName(), "legacy hardcoded query must be removed");
            assertNotEquals("getBiomassFuelValue", m.getName(), "legacy hardcoded query must be removed");
            assertNotEquals("matchFuel", m.getName(), "legacy hardcoded consumer must be removed");
            assertNotEquals("matchMetal", m.getName(), "legacy hardcoded consumer must be removed");
            assertNotEquals("matchPlant", m.getName(), "legacy hardcoded consumer must be removed");
        }
    }

    @Test
    void engineFuels_levelSignatureExists() throws Exception {
        var m = EngineFuels.class.getMethod("profile",
                net.minecraft.world.level.Level.class, String.class, int.class, net.minecraft.world.item.ItemStack.class);
        assertEquals(FuelProfileMarker.TYPE, m.getReturnType().getName());
    }

    @Test
    void engineFuels_recipeListSignatureExistsForDisplayLayers() throws Exception {
        var m = EngineFuels.class.getMethod("profile",
                java.util.List.class, net.minecraft.world.level.Level.class, String.class, int.class,
                net.minecraft.world.item.ItemStack.class);
        assertEquals(FuelProfileMarker.TYPE, m.getReturnType().getName());
    }

    @Test
    void engineBaseDeclaresFuelEngineIdAndProfileQuery() throws Exception {
        assertNotNull(EngineBlockEntity.class.getMethod("fuelEngineId"));
        assertNotNull(EngineBlockEntity.class.getMethod("fuelProfile", net.minecraft.world.item.ItemStack.class));
    }

    @Test
    void engineSubclassesDeclareTheirEngineId() throws Exception {
        assertNotNull(ExtractorBlockEntity.class.getDeclaredMethod("fuelEngineId"));
        assertNotNull(MetalizerBlockEntity.class.getDeclaredMethod("fuelEngineId"));
        assertNotNull(BiomassBlockEntity.class.getDeclaredMethod("fuelEngineId"));
        assertNotNull(SolarBlockEntity.class.getDeclaredMethod("fuelEngineId"));
        // 光伏引擎不烧物品：自己覆写 fuelProfile（天空光照），不再走物品配方
        assertNotNull(SolarBlockEntity.class.getDeclaredMethod("fuelProfile", net.minecraft.world.item.ItemStack.class));
    }

    /** 仅用于字符串比较，避免在测试里加载 Minecraft 类签名。 */
    private static final class FuelProfileMarker {
        static final String TYPE = MatchFuel.FuelProfile.class.getName();
    }
}