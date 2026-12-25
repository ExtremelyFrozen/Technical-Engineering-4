package com.modularmc.ker.common.blockentity.machine;

import com.modularmc.ker.api.blockentity.EngineBlockEntity;
import com.modularmc.ker.api.option.IngredientType;
import com.modularmc.ker.api.option.MachineType;
import com.modularmc.ker.common.blockentity.EngineFuels;
import com.modularmc.ker.common.blockentity.MatchFuel.FuelProfile;
import com.modularmc.ker.common.gui.KERMachineBlockUIFactory;
import com.modularmc.ker.utils.SkyLightHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;

public class SolarBlockEntity extends EngineBlockEntity {

    /** Base FE/t generation rate for Solar. Pinned by BaseGenerationRateTest. */
    public static final int BASE_GENERATION_RATE = 10;

    /** 晴天一份「光照燃料」的总能量（FE）。 */
    private static final int SOLAR_CLEAR_SKY_BUDGET = 600;

    public SolarBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        setCapacity(kFE(80));
        setEfficiency(BASE_GENERATION_RATE);
    }

    @Override
    public int machineType() {
        return MachineType.ENGINE_SOLAR;
    }

    /** 白天/黑夜与光照变化没有事件源，待机探针缩短到 10 tick。 */
    @Override
    protected int idleProbePeriod() {
        return 10;
    }

    /** 光合引擎没有燃料槽，并行运行对它没有「并行燃烧几份」的语义，不开放并行运行。 */
    @Override
    public boolean supportsBatch() {
        return false;
    }

    @Override
    public int inventorySize() {
        return 0;
    }

    @Override
    public IngredientType slotType(int slot) {
        return IngredientType.IGNORE;
    }

    @Override
    public boolean valid(int slot, ItemStack stack) {
        return true;
    }

    @Override
    public IngredientType tankType(int tank) {
        return IngredientType.IGNORE;
    }

    @Override
    public boolean valid(int slot, FluidStack stack) {
        return true;
    }

    @Override
    public ModularUI createUI(BlockUIMenuType.BlockUIHolder holder) {
        return buildMachineUI(holder, KERMachineBlockUIFactory.backgroundFor(machineType()), root -> {}, root -> {
            root.addChild(KERMachineBlockUIFactory.energyGaugeModular(this, 80, 12, true));
            // 光合引擎独立燃料表（fuel_gauge_solar_* 13×13 渐显）
            root.addChild(KERMachineBlockUIFactory.fuelGaugeModular13(this, 81, 64, false));
        });
    }

    /**
     * 晴天一份「光照燃料」的总能量（FE）。
     * 使用共享光照判定 helper（可看到天空、不下雨、昼间三者同时成立）。
     */
    @Override
    public FuelProfile fuelProfile(ItemStack stack) {
        if (SkyLightHelper.hasEffectiveLight(level, worldPosition)) {
            return FuelProfile.of(SOLAR_CLEAR_SKY_BUDGET, BASE_GENERATION_RATE, 1.0);
        }
        return FuelProfile.EMPTY;
    }

    /** 光合引擎不烧物品，燃料由天空条件续杯，不参与 {@code engine_fuel} 配方匹配。 */
    @Override
    public String fuelEngineId() {
        return EngineFuels.SOLAR;
    }
}