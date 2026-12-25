package com.modularmc.ker.common.blockentity;

import com.modularmc.ker.common.blockentity.MatchFuel.FuelProfile;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link FuelProfile} value semantics and {@link EngineFuels} pure math.
 * <p>
 * 数据包配方的实际匹配（物品/标签解析）需要游戏注册表，留给游戏内验证；
 * 这里覆盖不依赖注册表的纯计算部分。
 */
class MatchFuelQueryTest {

    @Test
    void emptyProfile_isEmpty() {
        assertTrue(FuelProfile.EMPTY.isEmpty());
        assertEquals(0, FuelProfile.EMPTY.budget());
    }

    @Test
    void of_emitsRateAndCeilDuration() {
        FuelProfile p = FuelProfile.of(600, 30, 1.0);
        assertEquals(30, p.rate());
        assertEquals(20, p.durationTicks());
        assertEquals(1.0, p.rateMultiplier());
        assertEquals(600, p.budget());
        assertFalse(p.isEmpty());
    }

    @Test
    void of_appliesRateMultiplierBeforeDuration() {
        // round(80 * 1.5) = 120 FE/t → 600 FE 预算只够 5 tick
        FuelProfile p = FuelProfile.of(600, 80, 1.5);
        assertEquals(120, p.rate());
        assertEquals(5, p.durationTicks());
        assertEquals(600, p.budget());
    }

    @Test
    void of_neverEmitsZeroRateOrZeroDuration() {
        FuelProfile p = FuelProfile.of(1, 30, 0.001);
        assertEquals(1, p.rate());
        assertEquals(1, p.durationTicks());
        assertFalse(p.isEmpty());
    }

    @Test
    void rateOf_roundsAndFloorsAtOne() {
        assertEquals(30, EngineFuels.rateOf(30, 1.0));
        assertEquals(45, EngineFuels.rateOf(30, 1.5));
        assertEquals(1, EngineFuels.rateOf(30, 0.001));
    }
}