package com.modularmc.ten.common.data;

import com.modularmc.ten.TEN;
import com.modularmc.ten.common.features.SpringLakeFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.LakeFeature;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class TENFeatures {
    public static final DeferredRegister<Feature<?>> FEATURE = DeferredRegister.create(Registries.FEATURE, TEN.MOD_ID);

    public static final Supplier<SpringLakeFeature> SulfurPool = FEATURE.register("spring_lake", () -> new SpringLakeFeature(SpringLakeFeature.Configuration.CODEC, TENBlocks.OIL_SPRING.get()));

    private TENFeatures() {
    }
}
