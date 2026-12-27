package com.modularmc.kenergy.integration.jei;

import com.modularmc.kenergy.KERConstants;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;

import java.util.List;

/**
 * 物质结晶器催化剂 JEI 页：横 9 槽 × 高 3 槽（共 27 槽）。
 * 每个槽位是一个标签组（如 {@code c:dusts/iron}）或单个物品；
 * 超过 27 组时由插件新建一份 27 槽页面。
 */
public final class MatterCondenserCatalystJeiCategory implements IRecipeCategory<MatterCondenserCatalystJeiCategory.Display> {

    public static final int COLS = 9;
    public static final int ROWS = 3;
    public static final int CAPACITY = COLS * ROWS;
    public static final int WIDTH = COLS * 18 + 16;
    public static final int HEIGHT = ROWS * 18 + 16;
    public static final int GRID_X = 8;
    public static final int GRID_Y = 8;

    /** 一页最多 27 个槽位；槽位内容可为标签组原料或单物品原料。 */
    public record Display(List<Ingredient> catalysts) {}

    private final RecipeType<Display> recipeType;
    private final IDrawable icon;
    private final IDrawable itemSlot;
    private final Component title;

    public MatterCondenserCatalystJeiCategory(IGuiHelper helper, RecipeType<Display> type, ItemStack iconStack) {
        this.recipeType = type;
        this.icon = helper.createDrawableItemStack(iconStack);
        this.itemSlot = helper.drawableBuilder(KERConstants.ITEM_SLOT_SMALL, 0, 0, 18, 18).setTextureSize(18, 18).build();
        this.title = Component.translatable("kenergyengineering.jei.matter_condenser_catalysts");
    }

    @Override
    public RecipeType<Display> getRecipeType() {
        return recipeType;
    }

    @Override
    public Component getTitle() {
        return title;
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Display display, IFocusGroup focuses) {
        List<Ingredient> catalysts = display.catalysts();
        for (int i = 0; i < CAPACITY; i++) {
            int col = i % COLS;
            int row = i / COLS;
            int x = GRID_X + col * 18 + 1;
            int y = GRID_Y + row * 18 + 1;
            var slot = builder.addSlot(RecipeIngredientRole.OUTPUT, x, y).setBackground(itemSlot, -1, -1);
            if (i < catalysts.size()) {
                Ingredient ingredient = catalysts.get(i);
                if (!ingredient.isEmpty()) {
                    slot.addIngredients(ingredient);
                }
            }
        }
    }

    @Override
    public void draw(Display recipe, IRecipeSlotsView slotsView, GuiGraphics graphics,
            double mouseX, double mouseY) {
        // 空白背景 + 27 格槽位底图
    }
}