package com.modularmc.kenergy.integration.jei;

import com.modularmc.kenergy.KERConstants;
import com.modularmc.kenergy.api.recipe.FormsCombinedIngredient;
import com.modularmc.kenergy.api.recipe.FormsCombinedRecipe;
import com.modularmc.kenergy.integration.xei.KERRecipeWidget;
import com.modularmc.kenergy.utils.RenderHelper;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;

/**
 * JEI 机器配方分类：背景在 {@code draw()} 中绘制，槽位覆盖层只显示 chance/rolls 文本。
 * tooltip 按 {@code ingredient.tooltipKind()} 分类注册。
 */
public class KERJeiCategory implements IRecipeCategory<FormsCombinedRecipe> {

    private final RecipeType<FormsCombinedRecipe> recipeType;
    private final Component title;
    private final IDrawable icon;
    private final IDrawable inputSlot;
    private final IDrawable fluidSlot;
    private final IDrawable fluidSlotOverlay;
    private final KERRecipeWidget.Layout layout;

    public KERJeiCategory(IGuiHelper helper, ResourceLocation categoryId, RecipeType<FormsCombinedRecipe> type, ItemStack iconStack) {
        this.recipeType = type;
        this.layout = KERRecipeWidget.layout(categoryId);
        this.title = KERRecipeWidget.titleJei(categoryId);
        this.icon = helper.createDrawableItemStack(iconStack);
        // 槽位底图使用 LDLib2 modular 素材族。
        this.inputSlot = helper.drawableBuilder(KERConstants.ITEM_SLOT_SMALL, 0, 0, 18, 18).setTextureSize(18, 18).build();
        this.fluidSlot = helper.drawableBuilder(KERConstants.FLUID_SLOT, 0, 0, 18, 50).setTextureSize(18, 50).build();
        // 流体槽覆盖层（与 GUI 侧 fluidGaugeModular 同款）：JEI setOverlay 绘制在流体之上——
        // chance 文本覆盖仅用于物品槽（KERJeiSlotOverlay.shouldHaveOverlay 对 fluid 返回 false），
        // 流体槽的 overlay 入口空闲可复用
        this.fluidSlotOverlay = helper.drawableBuilder(KERConstants.FLUID_SLOT_OVERLAY, 0, 0, 18, 50).setTextureSize(18, 50).build();
    }

    @Override
    public RecipeType<FormsCombinedRecipe> getRecipeType() { return recipeType; }

    @Override
    public Component getTitle() { return title; }

    @Override
    public int getWidth() { return layout.width(); }

    @Override
    public int getHeight() { return layout.height(); }

    @Override
    public IDrawable getIcon() { return icon; }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, FormsCombinedRecipe recipe, IFocusGroup focuses) {
        for (var slot : layout.slots()) {
            var ingredient = KERRecipeWidget.ingredientFor(recipe, slot);
            if (slot.kind() == KERRecipeWidget.SlotKind.ITEM) {
                var jeiSlot = builder.addSlot(toJeiRole(slot.role()), slot.x() + 2, slot.y())
                        .setBackground(inputSlot, -1, -1);
                if (ingredient != null) {
                    var itemStacks = ingredient.itemStacks().stream().filter(s -> !s.isEmpty()).toList();
                    if (!itemStacks.isEmpty()) jeiSlot.addItemStacks(itemStacks);
                    registerSlotTooltips(jeiSlot, slot, ingredient);
                    attachSlotOverlay(jeiSlot, slot, ingredient);
                }
            } else if (slot.kind() == KERRecipeWidget.SlotKind.FLUID) {
                var jeiSlot = builder.addSlot(toJeiRole(slot.role()), slot.x() + 1, slot.y() + 1)
                        .setBackground(fluidSlot, -1, -1)
                        // 覆盖层与底图同几何（offset -1,-1 对齐背景），叠在流体渲染之上
                        .setOverlay(fluidSlotOverlay, -1, -1);
                int capacity = ingredient != null ? Math.max(1, KERRecipeWidget.fluidCapacity(ingredient)) : 1;
                jeiSlot.setFluidRenderer(capacity, true, slot.width() - 2, slot.height() - 2);
                if (ingredient != null) {
                    var fluidStacks = ingredient.fluidStacks().stream().filter(s -> !s.isEmpty()).toList();
                    if (!fluidStacks.isEmpty()) jeiSlot.addIngredients(NeoForgeTypes.FLUID_STACK, fluidStacks);
                    registerSlotTooltips(jeiSlot, slot, ingredient);
                }
            }
        }
    }

    private static void attachSlotOverlay(
            mezz.jei.api.gui.builder.IRecipeSlotBuilder jeiSlot,
            KERRecipeWidget.SlotSpec slot,
            FormsCombinedIngredient ingredient
    ) {
        if (!KERJeiSlotOverlay.shouldHaveOverlay(true, slot.role() == KERRecipeWidget.SlotRole.OUTPUT, ingredient)) return;
        var overlay = KERJeiSlotOverlay.create(ingredient);
        if (overlay != null) {
            jeiSlot.setOverlay(overlay, KERJeiSlotOverlay.X_OFFSET, KERJeiSlotOverlay.Y_OFFSET);
        }
    }

    private static void registerSlotTooltips(
            mezz.jei.api.gui.builder.IRecipeSlotBuilder jeiSlot,
            KERRecipeWidget.SlotSpec slot,
            FormsCombinedIngredient ingredient
    ) {
        boolean isOutput = slot.role() == KERRecipeWidget.SlotRole.OUTPUT;
        switch (ingredient.tooltipKind(isOutput)) {
            case CHANCE_ONLY -> jeiSlot.addRichTooltipCallback(
                    (view, tooltip) -> tooltip.add(Component.translatable(
                            "kenergyengineering.jei_addition_chance",
                            KERRecipeWidget.chancePercent(ingredient.chance()))));
            case CHANCE_WITH_ROLLS -> jeiSlot.addRichTooltipCallback(
                    (view, tooltip) -> tooltip.add(Component.translatable(
                            "kenergyengineering.jei_addition_chance_rolls",
                            KERRecipeWidget.chancePercent(ingredient.chance()),
                            ingredient.rolls())));
            case NOT_CONSUMED -> jeiSlot.addRichTooltipCallback(
                    (view, tooltip) -> tooltip.add(Component.translatable(
                            "kenergyengineering.not_consumed")));
            case NONE -> {}
        }
    }

    @Override
    public void draw(FormsCombinedRecipe recipe, IRecipeSlotsView slotsView, GuiGraphics graphics, double mouseX, double mouseY) {
        RenderHelper.render(graphics, 0, 0, layout.width(), layout.height(), 256, 256, layout.u(), layout.v(), layout.background());
        KERRecipeWidget.drawJei(recipe, graphics, layout);
        // 左下角工作消耗时间（对齐熔炼机兼容层样式；引擎兼容层不调用）
        var timePos = KERRecipeWidget.timeLabelPos(recipeType.getUid().getPath());
        KERRecipeWidget.drawDurationText(graphics, timePos[0], timePos[1], recipe.time());
    }

    private static RecipeIngredientRole toJeiRole(KERRecipeWidget.SlotRole role) {
        return role == KERRecipeWidget.SlotRole.INPUT ? RecipeIngredientRole.INPUT : RecipeIngredientRole.OUTPUT;
    }
}