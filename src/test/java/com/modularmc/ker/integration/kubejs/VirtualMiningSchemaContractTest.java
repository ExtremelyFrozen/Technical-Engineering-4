package com.modularmc.ker.integration.kubejs;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 虚空采掘 KubeJS schema 接线契约：schema 注册、自定义组件注册与两个产出组件文件必须同时存在。
 */
class VirtualMiningSchemaContractTest {

    private static final Path KJS_DIR = Path.of("src/main/java/com/modularmc/ker/integration/kubejs");

    @Test
    void virtualMiningSchema_isRegisteredAndComponentsWired() throws Exception {
        String schemas = Files.readString(KJS_DIR.resolve("KERRecipeSchemas.java"));
        assertTrue(schemas.contains("event.register(KER.id(\"virtual_mining\"), virtualMiningSchema())"));
        assertTrue(schemas.contains("IngredientComponent.INGREDIENT.otherKey(\"upgrade\")"));
        assertTrue(schemas.contains("VIRTUAL_MINING_ITEM_OUTPUTS.otherKey(\"outputs\")"));
        assertTrue(schemas.contains("VIRTUAL_MINING_FLUID_OUTPUTS.otherKey(\"fluids\")"));
        assertTrue(schemas.contains("NumberComponent.INT.otherKey(\"priority\").optional(0)"));

        String plugin = Files.readString(KJS_DIR.resolve("KERKubeJSPlugin.java"));
        assertTrue(plugin.contains("event.unit(VirtualMiningItemOutputComponent.INSTANCE)"));
        assertTrue(plugin.contains("event.unit(VirtualMiningFluidOutputComponent.INSTANCE)"));

        assertTrue(Files.exists(KJS_DIR.resolve("VirtualMiningItemOutputComponent.java")));
        assertTrue(Files.exists(KJS_DIR.resolve("VirtualMiningFluidOutputComponent.java")));
    }
}