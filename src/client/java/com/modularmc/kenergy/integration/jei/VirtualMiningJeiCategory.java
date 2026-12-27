package com.modularmc.kenergy.integration.jei;

import com.modularmc.kenergy.KERConstants;
import com.modularmc.kenergy.api.recipe.VirtualMiningRecipe;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;

import java.util.Arrays;
import java.util.List;

/**
 * 虚拟采掘 JEI 页：左侧上下居中 1 个升级槽，右侧间隔 1 个物品槽 + 4px，
 * 3×3 共 9 个物品输出槽，其右侧并排 2 个流体输出槽；产物槽均显示概率。
 */
public final class VirtualMiningJeiCategory implements IRecipeCategory<VirtualMiningRecipe> {

    public static final int WIDTH = 152;
    public static final int HEIGHT = 70;

    /** 左侧升级槽（上下居中）。 */
    public static final int LEFT_SLOT_X = 8;
    public static final int LEFT_SLOT_Y = (HEIGHT - 18) / 2;

    /** 右侧物品区起点：左侧槽 18 + 间隔(1 槽 18 + 4) = 48。 */
    public static final int GRID_X = LEFT_SLOT_X + 18 + 18 + 4;
    public static final int GRID_Y = (HEIGHT - 54) / 2;
    public static final int GRID_COLS = 3;
    public static final int GRID_ROWS = 3;
    public static final int ITEM_SLOT_COUNT = GRID_COLS * GRID_ROWS;

    /** 流体区：紧贴物品区右侧 4px，两个 18×50 流体槽并排。 */
    public static final int FLUID_X = GRID_X + GRID_COLS * 18 + 4;
    public static final int FLUID_Y = (HEIGHT - 50) / 2;
    public static final int FLUID_STEP = 20;

    private final RecipeType<VirtualMiningRecipe> recipeType;
    private final IDrawable icon;
    private final IDrawable itemSlot;
    private final IDrawable fluidSlot;
    private final Component title;

    public VirtualMiningJeiCategory(IGuiHelper helper, RecipeType<VirtualMiningRecipe> type, ItemStack iconStack) {
        this.recipeType = type;
        this.icon = helper.createDrawableItemStack(iconStack);
        this.itemSlot = helper.drawableBuilder(KERConstants.ITEM_SLOT_SMALL, 0, 0, 18, 18).setTextureSize(18, 18).build();
        this.fluidSlot = helper.drawableBuilder(KERConstants.FLUID_SLOT, 0, 0, 18, 50).setTextureSize(18, 50).build();
        this.title = Component.translatable("kenergyengineering.jei.virtual_mining");
    }

    @Override
    public RecipeType<VirtualMiningRecipe> getRecipeType() {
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
    public void setRecipe(IRecipeLayoutBuilder builder, VirtualMiningRecipe recipe, IFocusGroup focuses) {
        // 左侧升级组件槽
        var upgradeSlot = builder.addSlot(RecipeIngredientRole.INPUT, LEFT_SLOT_X + 2, LEFT_SLOT_Y)
                .setBackground(itemSlot, -1, -1);
        List<ItemStack> upgrades = Arrays.stream(recipe.upgrade().getItems())
                .filter(stack -> !stack.isEmpty())
                .toList();
        if (!upgrades.isEmpty()) {
            upgradeSlot.addItemStacks(upgrades);
        }

        // 右侧 3×3 = 9 个物品输出槽，始终渲染全部 9 格
        List<VirtualMiningRecipe.ItemOutput> itemOutputs = recipe.itemOutputs();
        for (int i = 0; i < ITEM_SLOT_COUNT; i++) {
            int col = i % GRID_COLS;
            int row = i / GRID_COLS;
            int x = GRID_X + col * 18 + 2;
            int y = GRID_Y + row * 18;
            var slot = builder.addSlot(RecipeIngredientRole.OUTPUT, x, y).setBackground(itemSlot, -1, -1);
            if (i < itemOutputs.size()) {
                VirtualMiningRecipe.ItemOutput output = itemOutputs.get(i);
                ItemStack[] candidates = output.ingredient().getItems();
                if (candidates.length > 0 && !candidates[0].isEmpty()) {
                    ItemStack display = candidates[0].copy();
                    display.setCount(output.count());
                    slot.addItemStack(display);
                }
                attachChance(slot, output.chance());
            }
        }

        // 右侧 2 个流体输出槽，始终渲染全部 2 格
        List<VirtualMiningRecipe.FluidOutput> fluidOutputs = recipe.fluidOutputs();
        for (int i = 0; i < VirtualMiningRecipe.MAX_FLUID_OUTPUTS; i++) {
            int x = FLUID_X + i * FLUID_STEP + 1;
            int y = FLUID_Y + 1;
            var slot = builder.addSlot(RecipeIngredientRole.OUTPUT, x, y).setBackground(fluidSlot, -1, -1);
            if (i < fluidOutputs.size()) {
                VirtualMiningRecipe.FluidOutput output = fluidOutputs.get(i);
                var fluid = BuiltInRegistries.FLUID.getOptional(output.fluid()).orElse(null);
                if (fluid != null) {
                    slot.setFluidRenderer(Math.max(1, output.amount()), true, 16, 48);
                    slot.addFluidStack(fluid, output.amount());
                }
                attachChance(slot, output.chance());
            }
        }
    }

    private static void attachChance(IRecipeSlotBuilder slot, double chance) {
        slot.setOverlay(new KERChanceTextOverlay(chance), -1, -1);
        slot.addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.translatable(
                "kenergyengineering.jei.virtual_mining.chance",
                KERChanceTextOverlay.formatPercent(chance))));
    }

    @Override
    public void draw(VirtualMiningRecipe recipe, IRecipeSlotsView slotsView, GuiGraphics graphics,
            double mouseX, double mouseY) {
        // 背景为空白，槽位底图与文字覆盖均由 JEI 槽位渲染管线绘制。
    }
}