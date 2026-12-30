package com.modularmc.ker.integration.kubejs;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 虚空采掘 KubeJS schema 接线契约：schema 注册、自定义组件注册、列表 bounds 与跨字段后处理器必须同时存在。
 */
class VirtualMiningSchemaContractTest {

    private static final Path KJS_DIR = Path.of("src/main/java/com/modularmc/ker/integration/kubejs");

    @Test
    void virtualMiningSchema_isRegisteredAndComponentsWired() throws Exception {
        String schemas = Files.readString(KJS_DIR.resolve("KERRecipeSchemas.java"));
        assertTrue(schemas.contains("event.register(KER.id(\"virtual_mining\"), virtualMiningSchema())"));
        assertTrue(schemas.contains("IngredientComponent.INGREDIENT.otherKey(\"upgrade\")"));
        assertTrue(schemas.contains("VIRTUAL_MINING_ITEM_OUTPUTS_KEY"));
        assertTrue(schemas.contains("VIRTUAL_MINING_FLUID_OUTPUTS_KEY"));
        assertTrue(schemas.contains("NumberComponent.INT.otherKey(\"priority\").optional(0)"));
        assertTrue(schemas.contains("IntBounds.of(0, VirtualMiningRecipe.MAX_ITEM_OUTPUTS)"));
        assertTrue(schemas.contains("IntBounds.of(0, VirtualMiningRecipe.MAX_FLUID_OUTPUTS)"));
        assertTrue(schemas.contains(".postProcessor(VirtualMiningRecipeValidator.INSTANCE)"));

        String plugin = Files.readString(KJS_DIR.resolve("KERKubeJSPlugin.java"));
        assertTrue(plugin.contains("event.unit(VirtualMiningItemOutputComponent.INSTANCE)"));
        assertTrue(plugin.contains("event.unit(VirtualMiningFluidOutputComponent.INSTANCE)"));
        assertTrue(plugin.contains("registry.register(VirtualMiningRecipeValidator.TYPE)"));

        assertTrue(Files.exists(KJS_DIR.resolve("VirtualMiningItemOutputComponent.java")));
        assertTrue(Files.exists(KJS_DIR.resolve("VirtualMiningFluidOutputComponent.java")));
        String validator = Files.readString(KJS_DIR.resolve("VirtualMiningRecipeValidator.java"));
        assertTrue(validator.contains("at least one output is required"));
        assertTrue(validator.contains("chance sum must be <= 1.0"));
        assertTrue(validator.contains("recipe.id"));
    }

    @Test
    void machineSchemas_declarePerMachineSlotBounds() throws Exception {
        String schemas = Files.readString(KJS_DIR.resolve("KERRecipeSchemas.java"));
        assertTrue(schemas.contains("event.register(KER.id(\"pulverizer\"), machineSchema(1, 4))"));
        assertTrue(schemas.contains("event.register(KER.id(\"compressor\"), machineSchema(2, 1))"));
        assertTrue(schemas.contains("event.register(KER.id(\"psionicant\"), machineSchema(2, 1))"));
        assertTrue(schemas.contains("event.register(KER.id(\"induction_furnace\"), machineSchema(3, 1))"));
        assertTrue(schemas.contains("event.register(KER.id(\"refiner\"), machineSchema(2, 2))"));
        assertTrue(schemas.contains("INPUTS.withBounds(IntBounds.of(1, maxInputs)).inputKey(\"inputs\")"));
        assertTrue(schemas.contains("OUTPUTS.withBounds(IntBounds.of(1, maxOutputs)).outputKey(\"outputs\")"));
    }
}