package com.modularmc.kenergy.integration.emi;

import com.modularmc.kenergy.KERConstants;
import com.modularmc.kenergy.api.recipe.VirtualMiningRecipe;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 虚拟采掘页的 EMI 包装：左侧 1 个升级槽，右侧 3×3 物品输出槽与 2 个流体输出槽，
 * 槽位坐标、概率文字与 tooltip 与 {@code VirtualMiningJeiCategory} 保持一致。
 */
public class VirtualMiningEmiRecipe implements EmiRecipe {

    public static final int WIDTH = 152;
    public static final int HEIGHT = 70;

    // 以下均为 18x18 槽框左上角；对应 JEI 槽位的 setBackground(-1, -1) 后的位置。
    private static final int LEFT_FRAME_X = 9;
    private static final int LEFT_FRAME_Y = 25;
    private static final int GRID_FRAME_X = 49;
    private static final int GRID_FRAME_Y = 7;
    private static final int GRID_COLS = 3;
    private static final int GRID_ROWS = 3;
    private static final int ITEM_SLOT_COUNT = GRID_COLS * GRID_ROWS;
    private static final int FLUID_FRAME_X = 106;
    private static final int FLUID_FRAME_Y = 10;
    private static final int FLUID_STEP = 20;
    private static final float CHANCE_TEXT_SCALE = 0.5f;

    private record ChanceLabel(int x, int y, String text) {}

    private final EmiRecipeCategory category;
    private final ResourceLocation id;
    private final VirtualMiningRecipe recipe;

    public VirtualMiningEmiRecipe(EmiRecipeCategory category, ResourceLocation id, VirtualMiningRecipe recipe) {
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
        List<EmiIngredient> inputs = new ArrayList<>();
        var upgrade = EmiIngredient.of(recipe.upgrade());
        if (!upgrade.isEmpty()) {
            inputs.add(upgrade);
        }
        return inputs;
    }

    @Override
    public List<EmiStack> getOutputs() {
        List<EmiStack> outputs = new ArrayList<>();
        for (VirtualMiningRecipe.ItemOutput output : recipe.itemOutputs()) {
            ItemStack[] candidates = output.ingredient().getItems();
            for (ItemStack candidate : candidates) {
                if (candidate.isEmpty()) continue;
                var stack = candidate.copy();
                stack.setCount(output.count());
                var emiStack = EmiStack.of(stack);
                emiStack.setChance((float) output.chance());
                outputs.add(emiStack);
            }
        }
        for (VirtualMiningRecipe.FluidOutput output : recipe.fluidOutputs()) {
            BuiltInRegistries.FLUID.getOptional(output.fluid()).ifPresent(fluid -> {
                var emiStack = EmiStack.of(fluid, output.amount());
                emiStack.setChance((float) output.chance());
                outputs.add(emiStack);
            });
        }
        return outputs;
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
        List<ChanceLabel> chanceLabels = new ArrayList<>();

        // 左侧升级组件槽（始终渲染槽框）
        widgets.addTexture(KERConstants.ITEM_SLOT_SMALL, LEFT_FRAME_X, LEFT_FRAME_Y, 18, 18,
                0, 0, 18, 18, 18, 18);
        var upgradeIngredient = EmiIngredient.of(recipe.upgrade());
        var upgradeSlot = widgets.addSlot(upgradeIngredient, LEFT_FRAME_X, LEFT_FRAME_Y).drawBack(false);
        if (!upgradeIngredient.isEmpty()) {
            upgradeSlot.recipeContext(this);
        }

        // 右侧 3×3 物品输出槽，始终渲染全部 9 格
        List<VirtualMiningRecipe.ItemOutput> itemOutputs = recipe.itemOutputs();
        for (int i = 0; i < ITEM_SLOT_COUNT; i++) {
            int col = i % GRID_COLS;
            int row = i / GRID_COLS;
            int x = GRID_FRAME_X + col * 18;
            int y = GRID_FRAME_Y + row * 18;
            widgets.addTexture(KERConstants.ITEM_SLOT_SMALL, x, y, 18, 18,
                    0, 0, 18, 18, 18, 18);
            EmiIngredient outputIngredient = EmiStack.EMPTY;
            double chance = 0.0d;
            if (i < itemOutputs.size()) {
                VirtualMiningRecipe.ItemOutput output = itemOutputs.get(i);
                if (!output.ingredient().isEmpty()) {
                    outputIngredient = EmiIngredient.of(output.ingredient(), output.count());
                }
                chance = output.chance();
            }
            var slot = widgets.addSlot(outputIngredient, x, y).drawBack(false);
            if (chance > 0.0d) {
                slot.recipeContext(this);
                String percent = formatPercent(chance);
                slot.appendTooltip(Component.translatable("kenergyengineering.jei.virtual_mining.chance", percent));
                chanceLabels.add(new ChanceLabel(x, y, percent));
            }
        }

        // 右侧 2 个流体输出槽，始终渲染全部 2 格
        List<VirtualMiningRecipe.FluidOutput> fluidOutputs = recipe.fluidOutputs();
        for (int i = 0; i < VirtualMiningRecipe.MAX_FLUID_OUTPUTS; i++) {
            int x = FLUID_FRAME_X + i * FLUID_STEP;
            int y = FLUID_FRAME_Y;
            widgets.addTexture(KERConstants.FLUID_SLOT, x, y, 18, 50,
                    0, 0, 18, 50, 18, 50);
            EmiIngredient fluidIngredient = EmiStack.EMPTY;
            int amount = 1;
            double chance = 0.0d;
            if (i < fluidOutputs.size()) {
                VirtualMiningRecipe.FluidOutput output = fluidOutputs.get(i);
                var fluid = BuiltInRegistries.FLUID.getOptional(output.fluid()).orElse(null);
                if (fluid != null) {
                    amount = Math.max(1, output.amount());
                    fluidIngredient = EmiStack.of(fluid, amount);
                }
                chance = output.chance();
            }
            var tank = widgets.addTank(fluidIngredient, x, y, 18, 50, amount).drawBack(false);
            // 覆盖层在 tank 之后加入，保证叠在流体与空槽之上
            widgets.addTexture(KERConstants.FLUID_SLOT_OVERLAY, x, y, 18, 50,
                    0, 0, 18, 50, 18, 50);
            if (chance > 0.0d) {
                tank.recipeContext(this);
                String percent = formatPercent(chance);
                tank.appendTooltip(Component.translatable("kenergyengineering.jei.virtual_mining.chance", percent));
                chanceLabels.add(new ChanceLabel(x, y, percent));
            }
        }

        // 概率文字在全部槽位之后统一绘制，避免被物品/流体覆盖
        if (!chanceLabels.isEmpty()) {
            widgets.addDrawable(0, 0, WIDTH, HEIGHT, (draw, mouseX, mouseY, delta) -> {
                for (var label : chanceLabels) {
                    drawChance(draw, label.x(), label.y(), label.text());
                }
            });
        }
    }

    private static void drawChance(GuiGraphics graphics, int x, int y, String text) {
        Font font = Minecraft.getInstance().font;
        float centeredX = (18.0f - font.width(text) * CHANCE_TEXT_SCALE) / 2.0f;
        graphics.pose().pushPose();
        graphics.pose().translate(x + centeredX, y - 1, 0);
        graphics.pose().scale(CHANCE_TEXT_SCALE, CHANCE_TEXT_SCALE, 1.0f);
        graphics.drawString(font, text, 0, 0, 0xFFFFFFFF, true);
        graphics.pose().popPose();
    }

    private static String formatPercent(double chance) {
        double percent = Math.max(0.0d, chance * 100.0d);
        String formatted = String.format(Locale.ROOT, "%.2f", percent);
        if (formatted.contains(".")) {
            formatted = formatted.replaceAll("0+$", "").replaceAll("\\.$", "");
        }
        return formatted + "%";
    }
}
