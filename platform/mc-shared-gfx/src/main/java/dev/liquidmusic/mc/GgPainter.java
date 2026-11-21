package dev.liquidmusic.mc;

import dev.liquidmusic.core.Painter;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.lang.reflect.Method;

/** 1.20.x ~ 1.21.11 通用的 GuiGraphics 绘制实现。 */
public final class GgPainter implements Painter {
    private static final Method BLUR = findBlur();
    private GuiGraphics gg;
    private Font font;

    private static Method findBlur() {
        try {
            return GuiGraphics.class.getMethod("blurBeforeThisStratum");
        } catch (Throwable t) {
            return null;
        }
    }

    public void begin(GuiGraphics gg, Font font) {
        this.gg = gg;
        this.font = font;
    }

    @Override
    public void rect(float x, float y, float w, float h, int argb) {
        if (w <= 0 || h <= 0) return;
        int x0 = Math.round(x), y0 = Math.round(y);
        int x1 = Math.round(x + w), y1 = Math.round(y + h);
        if (x1 > x0) gg.fill(x0, y0, x1, y1, argb);
    }

    @Override
    public void gradientV(float x, float y, float w, float h, int topArgb, int bottomArgb) {
        if (w <= 0 || h <= 0) return;
        int x0 = Math.round(x), y0 = Math.round(y);
        int x1 = Math.round(x + w), y1 = Math.round(y + h);
        if (x1 > x0) gg.fillGradient(x0, y0, x1, y1, topArgb, bottomArgb);
    }

    @Override
    public void text(String s, float x, float y, int argb, boolean shadow) {
        if (s == null || s.isEmpty()) return;
        gg.drawString(font, s, Math.round(x), Math.round(y), argb, shadow);
    }

    @Override
    public int textWidth(String s) {
        return s == null ? 0 : font.width(s);
    }

    @Override
    public int textHeight() {
        return font.lineHeight;
    }

    @Override
    public void pushClip(float x, float y, float w, float h) {
        gg.enableScissor(Math.round(x), Math.round(y), Math.round(x + w), Math.round(y + h));
    }

    @Override
    public void popClip() {
        gg.disableScissor();
    }

    @Override
    public boolean canBlur() {
        return BLUR != null;
    }

    @Override
    public void blur() {
        if (BLUR == null) return;
        try {
            BLUR.invoke(gg);
        } catch (Throwable ignored) {
        }
    }
}
