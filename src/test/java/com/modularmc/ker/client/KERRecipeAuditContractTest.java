package com.modularmc.ker.client;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * P10 contract: runtime recipe ambiguity audit is ported to the 26.1.2
 * {@code RecipesReceivedEvent} / {@code RecipeMap} API and initialized on client setup.
 */
class KERRecipeAuditContractTest {

    @Test
    void clientSetupInitializesRecipeAudit() throws Exception {
        String setup = Files.readString(Path.of(
                "src/client/java/com/modularmc/ker/client/KERClientSetup.java"));
        assertTrue(setup.contains("KERRecipeAudit.init()"),
                "KERClientSetup must initialize KERRecipeAudit");
    }

    @Test
    void recipeAuditUsesRecipeMapAndSignature() throws Exception {
        String audit = Files.readString(Path.of(
                "src/client/java/com/modularmc/ker/client/KERRecipeAudit.java"));
        assertTrue(audit.contains("RecipesReceivedEvent"), "audit must listen to RecipesReceivedEvent");
        assertTrue(audit.contains("event.getRecipeMap()"), "audit must read RecipeMap");
        assertTrue(audit.contains("recipeMap.values()"), "audit must iterate all loaded recipes");
        assertTrue(audit.contains("instanceof FormsCombinedRecipe"), "audit must only inspect machine recipes");
        assertTrue(audit.contains("RecipeSignature.ofInputs(recipe.input())"), "audit must group by input signature");
        assertTrue(audit.contains("机器配方歧义"), "audit must report duplicate signatures as ERROR");
    }
}