package com.modularmc.kenergy.api.data;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 禁用机器必须从玩家可见入口（创造物品栏、配方、JEI/EMI）隐藏，且判定统一走 MachineAvailability。
 */
class MachineVisibilityContractTest {

    private static String read(String path) throws Exception {
        return Files.readString(Path.of(path));
    }

    @Test
    void creativeTabHidesDisabledMachines() throws Exception {
        String tabs = read("src/main/java/com/modularmc/kenergy/common/data/KERCreativeModeTabs.java");
        assertTrue(tabs.contains("MachineAvailability.isEnabled(stack)"));
        assertTrue(tabs.contains("event.remove(stack, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS)"));
        assertTrue(tabs.contains("CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS"));
        assertTrue(tabs.contains("MachineAvailability.isEnabled(holder.value().defaultBlockState())"));
        String proxy = read("src/main/java/com/modularmc/kenergy/common/CommonProxy.java");
        assertTrue(proxy.contains("EventPriority.LOWEST, KERCreativeModeTabs::onBuildTabContents"));
    }

    @Test
    void recipeLoaderFiltersRecipesForDisabledMachines() throws Exception {
        String filter = read("src/main/java/com/modularmc/kenergy/common/data/MachineRecipeFilter.java");
        assertTrue(filter.contains("public static int filterRecipeJsons(Map<ResourceLocation, JsonElement> recipeJsons)"));
        assertTrue(filter.contains("MachineAvailability.isConfigEnabled(blockItem.getBlock())"));
        assertTrue(filter.contains("MachineTuningRecipeGate.isDisabled("));
        assertTrue(filter.contains("recipeJsons.remove(id)"));
        assertTrue(filter.contains("AddReloadListenerEvent"));
        assertTrue(filter.contains("event.addListener(MachineTuningRecipeGate.INSTANCE)"));
        String mixin = read("src/main/java/com/modularmc/kenergy/core/mixin/RecipeManagerMixin.java");
        assertTrue(mixin.contains("MachineRecipeFilter.filterRecipeJsons(recipeJsons)"));
        String gate = read("src/main/java/com/modularmc/kenergy/common/data/MachineTuningRecipeGate.java");
        assertTrue(gate.contains("FileToIdConverter.json(\"data_maps/block\")"));
        assertTrue(gate.contains("root.get(\"replace\")"));
        assertTrue(gate.contains("value.getAsJsonObject().get(\"enabled\")"));
        String proxy = read("src/main/java/com/modularmc/kenergy/common/CommonProxy.java");
        assertTrue(proxy.contains("MachineRecipeFilter.init()"));
    }

    @Test
    void jeiHidesDisabledMachineCategoriesRecipesAndItems() throws Exception {
        String plugin = read("src/client/java/com/modularmc/kenergy/integration/jei/KERJeiPlugin.java");
        assertTrue(plugin.contains("if (!machineEnabled(data.block) || !categoryVisible(data.id)) continue;"));
        assertTrue(plugin.contains("removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, disabledMachines)"));
        assertTrue(plugin.contains("if (!machineEnabled(KERBlocks.MACHINE_QUARRY) || !categoryVisible(VIRTUAL_MINING.getUid())) return;"));
        assertTrue(plugin.contains("if (machineEnabled(KERBlocks.MACHINE_CONDENSER))"));
    }

    @Test
    void emiHidesDisabledMachineCategoriesRecipesAndItems() throws Exception {
        // 1.21.1 的 EMI 集成在主源集。
        String plugin = read("src/main/java/com/modularmc/kenergy/integration/emi/KEREmiPlugin.java");
        assertTrue(plugin.contains("KERXeiCategories.ensureRegistered()"));
        assertTrue(plugin.contains("!categoryVisible(def.id())"));
        assertTrue(plugin.contains("registry.removeEmiStacks(EmiStack.of(new ItemStack(block)))"));
        assertTrue(plugin.contains("if (!machineEnabled(KERBlocks.MACHINE_COOLER) || !categoryVisible(KER.id(\"cooler_coolant\"))) return;"));
        assertTrue(plugin.contains("if (!machineEnabled(KERBlocks.MACHINE_QUARRY) || !categoryVisible(KER.id(\"virtual_mining\"))) return;"));
        assertTrue(plugin.contains("if (!machineEnabled(KERBlocks.MACHINE_CONDENSER) || !categoryVisible(KER.id(\"matter_condenser_catalysts\"))) return;"));
        assertTrue(plugin.contains("case com.modularmc.kenergy.common.blockentity.EngineFuels.EXTRACTOR -> machineEnabled(KERBlocks.ENGINE_EXTRACTION)"));
    }
}
