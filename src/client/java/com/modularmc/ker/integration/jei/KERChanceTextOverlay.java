package com.modularmc.ker.integration.jei;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import mezz.jei.api.gui.drawable.IDrawable;

import java.util.Locale;

/**
 * 概率文字覆盖层：用于虚拟采掘等数据包配方输出槽，显示 75% / 18.75% 等概率。
 * 通过 JEI 槽位的 setOverlay 挂载，保证在物品/流体之后绘制。
 */
public final class KERChanceTextOverlay implements IDrawable {

    public static final int WIDTH = 18;
    public static final int HEIGHT = 18;
    private static final float TEXT_SCALE = 0.5f;

    private final String text;

    public KERChanceTextOverlay(double chance) {
        this.text = formatPercent(chance);
    }

    /** 概率按百分比显示，最多保留两位小数并去掉末尾 0（0.1875 → 18.75%）。 */
    public static String formatPercent(double chance) {
        double percent = Math.max(0.0, chance * 100.0);
        String formatted = String.format(Locale.ROOT, "%.2f", percent);
        if (formatted.contains(".")) {
            formatted = formatted.replaceAll("0+$", "").replaceAll("\\.$", "");
        }
        return formatted + "%";
    }

    @Override
    public void draw(GuiGraphicsExtractor guiGraphics, int xOffset, int yOffset) {
        Font font = Minecraft.getInstance().font;
        float centeredX = (WIDTH - font.width(text) * TEXT_SCALE) / 2.0f;
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(xOffset + centeredX, yOffset - 1);
        guiGraphics.pose().scale(TEXT_SCALE, TEXT_SCALE);
        guiGraphics.text(font, text, 0, 0, 0xFFFFFFFF, true);
        guiGraphics.pose().popMatrix();
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }
}