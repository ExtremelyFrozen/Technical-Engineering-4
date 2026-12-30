package com.modularmc.ker.api.data;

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
        String tabs = read("src/main/java/com/modularmc/ker/common/data/KERCreativeModeTabs.java");
        assertTrue(tabs.contains("MachineAvailability.isEnabled(stack)"));
        assertTrue(tabs.contains("event.removeIf("));
        assertTrue(tabs.contains("CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS"));
        assertTrue(tabs.contains("MachineAvailability.isEnabled(holder.get().defaultBlockState())"));
        String proxy = read("src/main/java/com/modularmc/ker/common/CommonProxy.java");
        assertTrue(proxy.contains("EventPriority.LOWEST, KERCreativeModeTabs::onBuildTabContents"));
    }

    @Test
    void recipeLoaderFiltersRecipesForDisabledMachines() throws Exception {
        String filter = read("src/main/java/com/modularmc/ker/common/data/MachineRecipeFilter.java");
        assertTrue(filter.contains("ModifyRecipeJsonsEvent"));
        assertTrue(filter.contains("MachineAvailability.isConfigEnabled(blockItem.getBlock())"));
        assertTrue(filter.contains("MachineTuningRecipeGate.isDisabled("));
        assertTrue(filter.contains("event.getRecipeJsons().remove(id)"));
        assertTrue(filter.contains("AddServerReloadListenersEvent"));
        assertTrue(filter.contains("event.addDependency(key, VanillaServerListeners.RECIPES)"));
        String gate = read("src/main/java/com/modularmc/ker/common/data/MachineTuningRecipeGate.java");
        assertTrue(gate.contains("FileToIdConverter.json(\"data_maps/block\")"));
        assertTrue(gate.contains("root.get(\"replace\")"));
        assertTrue(gate.contains("value.getAsJsonObject().get(\"enabled\")"));
        String proxy = read("src/main/java/com/modularmc/ker/common/CommonProxy.java");
        assertTrue(proxy.contains("MachineRecipeFilter.init()"));
    }

    @Test
    void jeiHidesDisabledMachineCategoriesRecipesAndItems() throws Exception {
        String plugin = read("src/client/java/com/modularmc/ker/integration/jei/KERJeiPlugin.java");
        assertTrue(plugin.contains("if (!machineEnabled(data.block)) continue;"));
        assertTrue(plugin.contains("if (!MachineAvailability.isEnabled(def.block.get())) continue;"));
        assertTrue(plugin.contains("removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, disabledMachines)"));
        assertTrue(plugin.contains("if (machineEnabled(KERBlocks.MACHINE_QUARRY) && !virtualMiningRecipes.isEmpty())"));
        assertTrue(plugin.contains("if (machineEnabled(KERBlocks.MACHINE_CONDENSER))"));
    }

    @Test
    void emiHidesDisabledMachineCategoriesRecipesAndItems() throws Exception {
        String plugin = read("src/client/java/com/modularmc/ker/integration/emi/KEREmiPlugin.java");
        assertTrue(plugin.contains("KERXeiCategories.ensureRegistered()"));
        assertTrue(plugin.contains("if (!com.modularmc.ker.api.xei.KERXeiApi.isCategoryVisible(def.id())) continue;"));
        assertTrue(plugin.contains("registry.removeEmiStacks(EmiStack.of(new ItemStack(block)))"));
        assertTrue(plugin.contains("if (!com.modularmc.ker.api.xei.KERXeiApi.isCategoryVisible(KER.id(\"cooler_coolant\"))) return;"));
        assertTrue(plugin.contains("if (!com.modularmc.ker.api.xei.KERXeiApi.isCategoryVisible(KER.id(\"virtual_mining\"))) return;"));
        assertTrue(plugin.contains("if (!com.modularmc.ker.api.xei.KERXeiApi.isCategoryVisible(KER.id(\"matter_condenser_catalysts\"))) return;"));
        assertTrue(plugin.contains("machineEnabled(KERBlocks.ENGINE_EXTRACTION)"));
    }
}