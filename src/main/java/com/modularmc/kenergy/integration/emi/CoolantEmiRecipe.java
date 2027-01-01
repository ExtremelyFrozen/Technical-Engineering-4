package com.modularmc.kenergy.integration.emi;

import com.modularmc.kenergy.KERConstants;
import com.modularmc.kenergy.api.option.CoolantRecipe;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;

import java.util.List;

/**
 * 冷却器冷却剂页的 EMI 包装：与 {@code CoolantJeiCategory} 使用同一套
 * 背景、输入槽坐标与三行数值文本，详细参数仍放在输入槽 tooltip 中。
 */
public class CoolantEmiRecipe implements EmiRecipe {

    private static final int WIDTH = 150;
    private static final int HEIGHT = 50;

    // JEI 槽位坐标为物品内框，setBackground(-1, -1) 后槽框左上角为 x-1/y-1。
    private static final int INPUT_SLOT_X = 9;
    private static final int INPUT_SLOT_Y = 15;
    private static final int TEXT_X = 36;
    private static final int TEXT_LINE1_Y = 8;
    private static final int TEXT_LINE2_Y = 21;
    private static final int TEXT_LINE3_Y = 34;

    private final EmiRecipeCategory category;
    private final ResourceLocation id;
    private final CoolantRecipe recipe;

    public CoolantEmiRecipe(EmiRecipeCategory category, ResourceLocation id, CoolantRecipe recipe) {
        this.category = category;
        this.id = id;
        this.recipe = recipe;
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return category;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public List<EmiIngredient> getInputs() {
        return recipe.ingredients().stream().map(EmiStack::of).map(s -> (EmiIngredient) s).toList();
    }

    @Override
    public List<EmiStack> getOutputs() {
        return List.of();
    }

    @Override
    public int getDisplayWidth() {
        return WIDTH;
    }

    @Override
    public int getDisplayHeight() {
        return HEIGHT;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        // 与 CoolantJeiCategory 同源：RECIPE_BG 按 256×256 图集语义采样。
        widgets.addTexture(KERConstants.RECIPE_BG, 0, 0, WIDTH, HEIGHT,
                0, 0, WIDTH, HEIGHT, 256, 256);
        // EMI customBackground 硬编码 256 图集采样，独立尺寸槽位文件需真实 texW/texH。
        widgets.addTexture(KERConstants.ITEM_SLOT_SMALL, INPUT_SLOT_X, INPUT_SLOT_Y, 18, 18,
                0, 0, 18, 18, 18, 18);
        var slot = widgets.addSlot(EmiStack.of(recipe.ingredients().get(0)), INPUT_SLOT_X, INPUT_SLOT_Y)
                .drawBack(false)
                .recipeContext(this);
        slot.appendTooltip(Component.translatable("kenergyengineering.jei.coolant_interval", recipe.intervalTicks()));
        slot.appendTooltip(Component.translatable("kenergyengineering.jei.coolant_reduction", recipe.reductionTicks()));
        slot.appendTooltip(Component.translatable("kenergyengineering.jei.coolant_uses", recipe.uses()));
        slot.appendTooltip(Component.translatable("kenergyengineering.jei.coolant_total", recipe.totalReductionTicks()));
        slot.appendTooltip(Component.translatable("kenergyengineering.jei.coolant_lifetime", recipe.lifetimeTicks()));

        int textColor = 0xFF404040;
        widgets.addText(Component.translatable("kenergyengineering.jei.coolant_interval_short", recipe.intervalTicks()),
                TEXT_X, TEXT_LINE1_Y, textColor, false);
        widgets.addText(Component.translatable("kenergyengineering.jei.coolant_reduction_short", recipe.reductionTicks()),
                TEXT_X, TEXT_LINE2_Y, textColor, false);
        widgets.addText(Component.translatable("kenergyengineering.jei.coolant_uses_short", recipe.uses()),
                TEXT_X, TEXT_LINE3_Y, textColor, false);
    }
}
