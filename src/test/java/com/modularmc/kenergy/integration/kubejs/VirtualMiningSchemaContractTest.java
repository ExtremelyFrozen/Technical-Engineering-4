package com.modularmc.kenergy.integration.kubejs;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 虚空采掘 KubeJS schema 接线契约：schema 注册、自定义组件注册、列表 bounds 与跨字段后处理器必须同时存在。
 */
class VirtualMiningSchemaContractTest {

    private static final Path KJS_DIR = Path.of("src/main/java/com/modularmc/kenergy/integration/kubejs");

    @Test
    void virtualMiningSchema_isRegisteredAndComponentsWired() throws Exception {
        String schemas = Files.readString(KJS_DIR.resolve("KERRecipeSchemas.java"));
        assertTrue(schemas.contains("event.register(KER.id(\"virtual_mining\"), virtualMiningSchema())"));
        assertTrue(schemas.contains("VirtualMiningUpgradeComponent.INSTANCE.otherKey(\"upgrade\")"));
        assertTrue(schemas.contains("VIRTUAL_MINING_ITEM_OUTPUTS_KEY"));
        assertTrue(schemas.contains("VIRTUAL_MINING_FLUID_OUTPUTS_KEY"));
        assertTrue(schemas.contains("NumberComponent.INT.otherKey(\"priority\").optional(0)"));
        assertTrue(schemas.contains("IntBounds.of(0, VirtualMiningRecipe.MAX_ITEM_OUTPUTS)"));
        assertTrue(schemas.contains("IntBounds.of(0, VirtualMiningRecipe.MAX_FLUID_OUTPUTS)"));
        assertTrue(schemas.contains(".postProcessor(VirtualMiningRecipeValidator.INSTANCE)"));

        String plugin = Files.readString(KJS_DIR.resolve("KERKubeJSPlugin.java"));
        // 1.21.1 KubeJS 的组件注册事件只有 register(RecipeComponentType)，没有 unit(...) 重载。
        assertTrue(plugin.contains("event.register(VirtualMiningUpgradeComponent.TYPE)"));
        assertTrue(plugin.contains("event.register(VirtualMiningItemOutputComponent.TYPE)"));
        assertTrue(plugin.contains("event.register(VirtualMiningFluidOutputComponent.TYPE)"));
        assertTrue(plugin.contains("registry.register(VirtualMiningRecipeValidator.TYPE)"));

        assertTrue(Files.exists(KJS_DIR.resolve("VirtualMiningUpgradeComponent.java")));
        assertTrue(Files.exists(KJS_DIR.resolve("VirtualMiningItemOutputComponent.java")));
        assertTrue(Files.exists(KJS_DIR.resolve("VirtualMiningFluidOutputComponent.java")));
        String serializer = Files.readString(Path.of(
                "src/main/java/com/modularmc/kenergy/api/recipe/VirtualMiningRecipeSerializer.java"));
        assertTrue(serializer.contains("Codec.STRING"), "upgrade/output item must also accept plain id strings");
        assertTrue(serializer.contains("startsWith(\"#\")"), "string ingredients must accept #tag syntax");
        String validator = Files.readString(KJS_DIR.resolve("VirtualMiningRecipeValidator.java"));
        assertTrue(validator.contains("at least one output is required"));
        assertTrue(validator.contains("chance sum must be <= 1.0"));
        assertTrue(validator.contains("recipe.id"));
    }

    @Test
    void machineSchemas_declarePerMachineSlotBounds() throws Exception {
        String schemas = Files.readString(KJS_DIR.resolve("KERRecipeSchemas.java"));
        assertTrue(schemas.contains("event.register(KER.id(\"pulverizer\"), machineSchema(1, 1, 1, 4))"));
        assertTrue(schemas.contains("event.register(KER.id(\"compressor\"), machineSchema(2, 2, 1, 1))"));
        assertTrue(schemas.contains("event.register(KER.id(\"psionicant\"), machineSchema(2, 2, 1, 1))"));
        assertTrue(schemas.contains("event.register(KER.id(\"induction_furnace\"), machineSchema(1, 3, 1, 1))"));
        assertTrue(schemas.contains("event.register(KER.id(\"refiner\"), machineSchema(1, 2, 1, 2))"));
        assertTrue(schemas.contains("INPUTS.withBounds(IntBounds.of(minInputs, maxInputs)).inputKey(\"inputs\")"));
        assertTrue(schemas.contains("OUTPUTS.withBounds(IntBounds.of(minOutputs, maxOutputs)).outputKey(\"outputs\")"));
    }

    @Test
    void virtualMiningTiesAreResolvedByRecipeIdWithConflictWarning() throws Exception {
        String lookup = Files.readString(Path.of(
                "src/main/java/com/modularmc/kenergy/common/blockentity/VirtualMiningRecipes.java"));
        assertTrue(lookup.contains("thenComparing(Entry::id)"),
                "same priority/exactness must tie-break by recipe id");
        assertTrue(lookup.contains("entry.recipe.priority() == winner.recipe.priority()"),
                "conflict detection must check equal priority");
        assertTrue(lookup.contains("entry.recipe.upgrade().getItems().length == winner.recipe.upgrade().getItems().length"),
                "conflict detection must check equal exactness");
        assertTrue(lookup.contains("KER.LOGGER.warn("),
                "same priority/exactness conflict must log a warning");
        assertTrue(lookup.contains("WARNED"),
                "conflict warning must be deduplicated per manager");
    }
}
