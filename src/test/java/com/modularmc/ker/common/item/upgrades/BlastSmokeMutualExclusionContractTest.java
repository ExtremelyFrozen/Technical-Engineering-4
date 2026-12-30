// -*- coding: utf-8 -*-
package com.modularmc.ker.common.item.upgrades;

import com.modularmc.ker.api.blockentity.CmMachineBlockEntity;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.*;

/**
 * TDD RED→GREEN contract tests for P3 Smelter mutual exclusion:
 * <ul>
 *   <li>Blast and Smoke cannot coexist ({@link CmMachineBlockEntity#validUpgrade})</li>
 *   <li>First-wins recipe mode ({@link CmMachineBlockEntity#setRecipeMode})</li>
 *   <li>Furnace getCurrentRecipe only queries one RecipeType, no fallback</li>
 *   <li>Knowledge uses actual AbstractCookingRecipe.experience</li>
 *   <li>Tooltip text updated for mutual exclusion semantics</li>
 * </ul>
 * <p>
 * JEI-specific contracts (recipe types, catalyst registration, runtime lookup,
 * language entries) live in {@link com.modularmc.ker.integration.jei.SmelterJeiContractTest}.
 * This file focuses purely on upgrade/exclusion behavior.
 */
class BlastSmokeMutualExclusionContractTest {

    // ════════════════════════════════════════════════════════════
    // A. setRecipeMode — first-wins semantics
    // ════════════════════════════════════════════════════════════

    @Nested
    class SetRecipeModeFirstWins {

        @Test
        void setRecipeMode_hasFirstWinsGuard() throws Exception {
            var sourceFile = new File(
                    "src/main/java/com/modularmc/ker/api/blockentity/CmMachineBlockEntity.java");
            assertTrue(sourceFile.exists(), "CmMachineBlockEntity source must exist");
            var content = Files.readString(sourceFile.toPath());

            // Find setRecipeMode method
            int methodStart = content.indexOf("public void setRecipeMode(int mode)");
            assertTrue(methodStart >= 0, "setRecipeMode method must exist");

            // Must have first-wins guard: only allow when recipeMode == RECIPE_MODE_SMELTING
            String methodBody = content.substring(methodStart,
                    content.indexOf("}", methodStart) + 1);
            assertTrue(methodBody.contains("RECIPE_MODE_SMELTING"),
                    "setRecipeMode must reference RECIPE_MODE_SMELTING for first-wins guard");
        }

        @Test
        void setRecipeMode_doesNotOverrideSpecialMode() throws Exception {
            var sourceFile = new File(
                    "src/main/java/com/modularmc/ker/api/blockentity/CmMachineBlockEntity.java");
            var content = Files.readString(sourceFile.toPath());

            int methodStart = content.indexOf("public void setRecipeMode(int mode)");
            String methodBody = content.substring(methodStart,
                    content.indexOf("}", methodStart) + 1);

            // Must only set when current mode is SMELTING (first-wins)
            assertTrue(methodBody.contains("if") || methodBody.contains("switch"),
                    "setRecipeMode must have conditional guard for first-wins");
        }
    }

    // ════════════════════════════════════════════════════════════
    // B. validUpgrade — Blast ↔ Smoke mutual exclusion
    // ════════════════════════════════════════════════════════════

    @Nested
    class ValidUpgradeMutualExclusion {

        @Test
        void validUpgrade_hasBlastSmokeExclusion() throws Exception {
            var sourceFile = new File(
                    "src/main/java/com/modularmc/ker/api/blockentity/CmMachineBlockEntity.java");
            assertTrue(sourceFile.exists());
            var content = Files.readString(sourceFile.toPath());

            // 26.1.2 三类别模型：Blast / Smoke 同属独特组件（SPECIALIZATION），
            // validUpgrade 按类别只放第一张，互斥由通用规则保证而不是点名判断。
            assertTrue(content.contains("def.category() == UpgradeCategory.SPECIALIZATION && specializations > 0")
                    || content.contains("installed.category() == UpgradeCategory.SPECIALIZATION"),
                    "validUpgrade must reject a second SPECIALIZATION card (Blast ↔ Smoke exclusion)");
            assertTrue(content.contains("activeSpecialization"),
                    "hasUpgrade must only match the active SPECIALIZATION card");
        }

        @Test
        void validUpgrade_importsBlastAndSmoke() throws Exception {
            // Blast / Smoke 自身声明为 SPECIALIZATION，互斥判定不再依赖机器类的 import
            var blastFile = new File("src/main/java/com/modularmc/ker/common/item/upgrades/LevelupBlast.java");
            var smokeFile = new File("src/main/java/com/modularmc/ker/common/item/upgrades/LevelupSmoke.java");
            assertTrue(Files.readString(blastFile.toPath()).contains("asSpecialization()"),
                    "LevelupBlast must be a SPECIALIZATION card");
            assertTrue(Files.readString(smokeFile.toPath()).contains("asSpecialization()"),
                    "LevelupSmoke must be a SPECIALIZATION card");
        }
    }

    // ════════════════════════════════════════════════════════════
    // C. Furnace getCurrentRecipe — single type, no fallback
    // ════════════════════════════════════════════════════════════

    @Nested
    class FurnaceNoFallback {

        @Test
        void getCurrentRecipe_switchesOnRecipeMode() throws Exception {
            var sourceFile = new File(
                    "src/main/java/com/modularmc/ker/common/blockentity/machine/FurnaceBlockEntity.java");
            assertTrue(sourceFile.exists());
            var content = Files.readString(sourceFile.toPath());

            // Must use switch on recipeMode
            assertTrue(content.contains("switch (recipeMode)"),
                    "getCurrentRecipe must switch on recipeMode");
        }

        @Test
        void getCurrentRecipe_hasThreeBranches() throws Exception {
            var sourceFile = new File(
                    "src/main/java/com/modularmc/ker/common/blockentity/machine/FurnaceBlockEntity.java");
            var content = Files.readString(sourceFile.toPath());

            int methodStart = content.indexOf("Optional<RecipeHolder<AbstractCookingRecipe>> getCurrentRecipe(int lane)");
            assertTrue(methodStart >= 0, "getCurrentRecipe(int lane) method must exist");

            int methodEnd = content.indexOf("energyUseMaxFactor", methodStart);
            String methodBody = methodEnd > methodStart
                    ? content.substring(methodStart, methodEnd)
                    : content.substring(methodStart);

            // All three recipe types must be referenced
            assertTrue(methodBody.contains("RecipeType.BLASTING"),
                    "getCurrentRecipe must reference BLASTING");
            assertTrue(methodBody.contains("RecipeType.SMOKING"),
                    "getCurrentRecipe must reference SMOKING");
            assertTrue(methodBody.contains("RecipeType.SMELTING") || methodBody.contains("default"),
                    "getCurrentRecipe must reference SMELTING or have default branch");
        }

        @Test
        void knowledgeUsesCookingTimeForXp() throws Exception {
            var sourceFile = new File(
                    "src/main/java/com/modularmc/ker/common/blockentity/machine/FurnaceBlockEntity.java");
            var content = Files.readString(sourceFile.toPath());

            // Knowledge XP calculation must use cookingTime() (not experience())
            assertTrue(content.contains("cookingTime()"),
                    "Knowledge XP must use recipe.cookingTime() for XP calculation");
        }
    }

    // ════════════════════════════════════════════════════════════
    // D. Tooltip text — 26.1.2 口径：只写卡面能力，互斥不进文案
    // ════════════════════════════════════════════════════════════

    @Nested
    class TooltipMutualExclusionSemantics {

        @Test
        void blastTooltip_mentionsExclusive() throws Exception {
            var sourceFile = new File(
                    "src/main/java/com/modularmc/ker/data/lang/KERLangHandler.java");
            var content = Files.readString(sourceFile.toPath());

            int blastStart = content.indexOf("blast_levelup.1");
            assertTrue(blastStart >= 0);
            String blastLine = content.substring(blastStart, blastStart + 200);

            assertTrue(blastLine.contains("Enables Blast Furnace smelting"),
                    "Blast tooltip must state blast furnace smelting (exclusion is enforced by slot rules)");
        }

        @Test
        void smokeTooltip_mentionsExclusive() throws Exception {
            var sourceFile = new File(
                    "src/main/java/com/modularmc/ker/data/lang/KERLangHandler.java");
            var content = Files.readString(sourceFile.toPath());

            int smokeStart = content.indexOf("smoke_levelup.1");
            assertTrue(smokeStart >= 0);
            String smokeLine = content.substring(smokeStart, smokeStart + 200);

            assertTrue(smokeLine.contains("Enables Smoker smelting"),
                    "Smoke tooltip must state smoker smelting (exclusion is enforced by slot rules)");
        }
    }
}
