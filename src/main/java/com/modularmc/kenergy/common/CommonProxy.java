package com.modularmc.kenergy.common;

import com.modularmc.kenergy.common.block.machine.BaseMachineBlock;
import com.modularmc.kenergy.common.data.*;
import com.modularmc.kenergy.common.item.EnergyUnitItem;
import com.modularmc.kenergy.data.KERDataGen;
import com.modularmc.kenergy.network.KERRecipeSync;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.registries.RegisterEvent;

import static com.modularmc.kenergy.common.registry.Registration.REGISTRATE;

public class CommonProxy {

    private static IEventBus modBus;

    public static void init(final IEventBus modBus) {
        CommonProxy.modBus = modBus;

        KERDataGen.init();

        REGISTRATE.registerEventListeners(modBus);
        KERCreativeModeTabs.init();
        modBus.addListener(net.neoforged.bus.api.EventPriority.LOWEST, KERCreativeModeTabs::onBuildTabContents);

        KERRecipeTypes.SERIALIZERS.register(modBus);
        KERRecipeTypes.TYPES.register(modBus);
        KERRecipeConditions.CONDITIONS.register(modBus);
        KERDataComponents.DATA_COMPONENTS.register(modBus);
        MachineRecipeFilter.init();
        modBus.register(CommonProxy.class);
        KERRecipeSync.init();

        if (ModList.get().isLoaded("guideme")) {
            KERGuideItems.init(modBus);
        }
    }

    @SubscribeEvent
    public static void onRegister(RegisterEvent event) {
        KERBlocks.init();
        KERFluids.init();
        KERBlockEntities.init();
        KERRecipeTypes.init();
        KERItems.init();
    }

    @SubscribeEvent
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        for (var block : net.minecraft.core.registries.BuiltInRegistries.BLOCK) {
            if (block instanceof BaseMachineBlock) {
                event.registerBlock(Capabilities.EnergyStorage.BLOCK, (level, pos, state, blockEntity, side) -> {
                    if (blockEntity instanceof com.modularmc.kenergy.common.blockentity.CableBlockEntity cable) {
                        return cable.getEnergy(side);
                    }
                    if (blockEntity instanceof com.modularmc.kenergy.api.blockentity.CmMachineBlockEntity machine) {
                        if (!machine.isMachineEnabled()) return null;
                        return machine.getEnergyStorage(side);
                    }
                    return null;
                }, block);

                event.registerBlock(Capabilities.ItemHandler.BLOCK, (level, pos, state, blockEntity, side) -> {
                    if (blockEntity instanceof com.modularmc.kenergy.common.blockentity.PipeBlockEntity pipe) {
                        return pipe.getTransportHandler(side);
                    }
                    if (blockEntity instanceof com.modularmc.kenergy.api.blockentity.CmMachineBlockEntity machine) {
                        if (!machine.isMachineEnabled()) return null;
                        return machine.getItemHandler(side);
                    }
                    return null;
                }, block);

                event.registerBlock(Capabilities.FluidHandler.BLOCK, (level, pos, state, blockEntity, side) -> {
                    if (blockEntity instanceof com.modularmc.kenergy.api.blockentity.CmMachineBlockEntity machine) {
                        if (!machine.isMachineEnabled()) return null;
                        return machine.getFluidHandler(side);
                    }
                    return null;
                }, block);
            }
        }

        // Portable energy unit item capability
        event.registerItem(Capabilities.EnergyStorage.ITEM, (stack, ctx) -> {
            var data = com.modularmc.kenergy.component.EnergyUnitData.of(stack);
            return new IEnergyStorage() {

                /** 容量随升级变化，读的时候现算，不缓存开能力那一刻的旧值。 */
                private int capacity() {
                    return com.modularmc.kenergy.component.EnergyUnitData.of(stack).capacity();
                }

                private int doReceive(int maxReceive) {
                    int capacity = capacity();
                    int stored = data.getEnergy();
                    int canAccept = Math.min(capacity - stored, Math.min(maxReceive, EnergyUnitItem.inputRate()));
                    if (canAccept <= 0) return 0;
                    data.setEnergy(stored + canAccept);
                    data.save(stack);
                    return canAccept;
                }

                @Override
                public int receiveEnergy(int maxReceive, boolean simulate) {
                    if (!canReceive() || maxReceive <= 0) return 0;
                    if (simulate) {
                        int capacity = capacity();
                        int stored = data.getEnergy();
                        return Math.min(capacity - stored, Math.min(maxReceive, EnergyUnitItem.inputRate()));
                    }
                    return doReceive(maxReceive);
                }

                @Override
                public int extractEnergy(int maxExtract, boolean simulate) {
                    if (!canExtract() || maxExtract <= 0) return 0;
                    int stored = data.getEnergy();
                    int canGive = Math.min(stored, Math.min(maxExtract, EnergyUnitItem.outputRate()));
                    if (canGive <= 0) return 0;
                    if (!simulate) {
                        data.setEnergy(stored - canGive);
                        data.save(stack);
                    }
                    return canGive;
                }

                @Override
                public int getEnergyStored() {
                    return data.getEnergy();
                }

                @Override
                public int getMaxEnergyStored() {
                    return capacity();
                }

                @Override
                public boolean canExtract() {
                    return EnergyUnitItem.outputRate() > 0 && data.getEnergy() > 0;
                }

                @Override
                public boolean canReceive() {
                    return EnergyUnitItem.inputRate() > 0 && data.getEnergy() < capacity();
                }
            };
        }, com.modularmc.kenergy.common.data.KERItems.ENERGY_CAPACITY.get());
    }
}
