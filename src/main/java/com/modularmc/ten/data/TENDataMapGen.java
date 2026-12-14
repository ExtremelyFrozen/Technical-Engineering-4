package com.modularmc.ten.data;

import com.modularmc.ten.common.data.TENBlocks;
import com.modularmc.ten.common.data.TENItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.DataMapProvider;
import net.neoforged.neoforge.registries.datamaps.builtin.FurnaceFuel;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;

import java.util.concurrent.CompletableFuture;

public class TENDataMapGen extends DataMapProvider {
    protected TENDataMapGen(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(packOutput, lookupProvider);
    }

    @Override
    protected void gather(HolderLookup.Provider provider) {
        final var fuels = builder(NeoForgeDataMaps.FURNACE_FUELS);

        // Mojang decided to use an exclusion tag for nether wood
        fuels.add(TENItems.PARAFFIN.getId(), new FurnaceFuel(200), false);
        fuels.add(TENBlocks.PARAFFIN_BLOCK.getId(), new FurnaceFuel(2000), false);
    }
}
