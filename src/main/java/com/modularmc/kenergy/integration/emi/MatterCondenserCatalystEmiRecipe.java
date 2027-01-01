package com.modularmc.kenergy.integration.emi;

import com.modularmc.kenergy.KERConstants;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Ingredient;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;

import java.util.List;

/**
 * 物质结晶器催化剂页的 EMI 包装：横 9 槽 × 高 3 槽（共 27 槽），
 * 每个槽位为标签组或单物品原料；超过 27 组由插件拆分为多页。
 */
public class MatterCondenserCatalystEmiRecipe implements EmiRecipe {

    public static final int COLS = 9;
    public static final int ROWS = 3;
    public static final int CAPACITY = COLS * ROWS;
    public static final int WIDTH = COLS * 18 + 16;
    public static final int HEIGHT = ROWS * 18 + 16;
    private static final int GRID_X = 8;
    private static final int GRID_Y = 8;

    private final EmiRecipeCategory category;
    private final ResourceLocation id;
    private final List<Ingredient> catalysts;

    public MatterCondenserCatalystEmiRecipe(EmiRecipeCategory category, ResourceLocation id, List<Ingredient> catalysts) {
        this.category = category;
        this.id = id;
        this.catalysts = List.copyOf(catalysts);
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
        return List.of();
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
        for (int i = 0; i < CAPACITY; i++) {
            int col = i % COLS;
            int row = i / COLS;
            int x = GRID_X + col * 18;
            int y = GRID_Y + row * 18;
            widgets.addTexture(KERConstants.ITEM_SLOT_SMALL, x, y, 18, 18,
                    0, 0, 18, 18, 18, 18);
            EmiIngredient display = EmiStack.EMPTY;
            if (i < catalysts.size()) {
                Ingredient catalyst = catalysts.get(i);
                if (catalyst != null && !catalyst.isEmpty()) {
                    display = EmiIngredient.of(catalyst);
                }
            }
            widgets.addSlot(display, x, y).drawBack(false);
        }
    }
}
