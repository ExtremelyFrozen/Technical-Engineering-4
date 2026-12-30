package com.modularmc.kenergy.integration.xei;

import com.modularmc.kenergy.KER;
import com.modularmc.kenergy.api.xei.KERXeiApi;

/**
 * 把 KER 内置 XEI 类别显式登记到 {@link KERXeiApi}，让 JEI/EMI 与附属共用同一份
 * 类别 → 机器方块映射；禁用机器统一由 {@link KERXeiApi#isCategoryVisible} 过滤。
 */
public final class KERXeiCategories {

    private static volatile boolean registered;

    private KERXeiCategories() {}

    public static void ensureRegistered() {
        if (registered) return;
        synchronized (KERXeiCategories.class) {
            if (registered) return;
            KERXeiApi.registerBuiltInCategory("pulverizer", KER.id("machine_pulverizer"));
            KERXeiApi.registerBuiltInCategory("compressor", KER.id("machine_compressor"));
            KERXeiApi.registerBuiltInCategory("refiner", KER.id("machine_refiner"));
            KERXeiApi.registerBuiltInCategory("induction_furnace", KER.id("machine_induction_furnace"));
            KERXeiApi.registerBuiltInCategory("psionicant", KER.id("machine_psionicant"));
            KERXeiApi.registerBuiltInCategory("smelter_smelting", KER.id("machine_smelter"));
            KERXeiApi.registerBuiltInCategory("smelter_blasting", KER.id("machine_smelter"));
            KERXeiApi.registerBuiltInCategory("smelter_smoking", KER.id("machine_smelter"));
            KERXeiApi.registerBuiltInCategory("extractor_fuel", KER.id("engine_extraction"));
            KERXeiApi.registerBuiltInCategory("metalizer_fuel", KER.id("engine_metal"));
            KERXeiApi.registerBuiltInCategory("biomass_fuel", KER.id("engine_biomass"));
            KERXeiApi.registerBuiltInCategory("cooler_coolant", KER.id("machine_cooler"));
            KERXeiApi.registerBuiltInCategory("virtual_mining", KER.id("machine_quarry"));
            KERXeiApi.registerBuiltInCategory("matter_condenser_catalysts", KER.id("machine_matter_condenser"));
            registered = true;
        }
    }
}
