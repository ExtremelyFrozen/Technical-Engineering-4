package com.modularmc.ker.common.blockentity.machine;

import com.modularmc.ker.api.blockentity.EngineBlockEntity;
import com.modularmc.ker.api.option.IngredientType;
import com.modularmc.ker.api.option.MachineType;
import com.modularmc.ker.common.blockentity.EngineFuels;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;

public class ExtractorBlockEntity extends EngineBlockEntity {

    /** 引擎基础产能（FE/t），与 setEfficiency 一致，供 JEI 燃料页显示。 */
    public static final int BASE_GENERATION_RATE = 30;

    public ExtractorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        setCapacity(kFE(60));
        setEfficiency(BASE_GENERATION_RATE);
    }

    @Override
    public int machineType() {
        return MachineType.ENGINE_EXTRACTION;
    }

    @Override
    public int inventorySize() {
        return 1;
    }

    @Override
    public IngredientType slotType(int slot) {
        return IngredientType.INPUT;
    }

    @Override
    public boolean valid(int slot, ItemStack stack) {
        return !fuelProfile(stack).isEmpty();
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
    public String fuelEngineId() {
        return EngineFuels.EXTRACTOR;
    }
}