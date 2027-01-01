package com.example.keraddon;

import com.modularmc.kenergy.api.blockentity.CmMachineBlockEntity;
import com.modularmc.kenergy.api.machine.MachineUpgradeHooks;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;

/**
 * 继承 {@link CmMachineBlockEntity} 即自动获得升级槽、钩子派发与自定义状态持久化；
 * 只需实现库存/旧式机器类型并覆写需要的钩子。
 */
public class ExampleMachineBlockEntity extends CmMachineBlockEntity {

    private final ExampleAddon.ExampleHooks hooksDelegate = new ExampleAddon.ExampleHooks();

    public ExampleMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public int inventorySize() {
        return 1;
    }

    @Override
    public int machineType() {
        return 1000;
    }

    @Override
    public void onUpgradesChanged(CmMachineBlockEntity machine, Map<ResourceLocation, Double> channels) {
        hooksDelegate.onUpgradesChanged(machine, channels);
    }

    @Override
    public void onMachineTick(CmMachineBlockEntity machine) {
        hooksDelegate.onMachineTick(machine);
    }

    @Override
    public void onRecipeCompleted(CmMachineBlockEntity machine, ResourceLocation recipeId, int batch) {
        hooksDelegate.onRecipeCompleted(machine, recipeId, batch);
    }

    // MachineUpgradeHooks.customState 的默认实现已转发到 CmMachineBlockEntity.customState()。
}