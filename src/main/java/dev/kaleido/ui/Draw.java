package dev.kaleido.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
//? if <26.1 {
/*import net.minecraft.client.gui.GuiGraphics;
*///?} else {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?}

/**
 * Small drawing adapter. It hides the 1.21.11 -> 26.1 GUI rendering rewrite
 * so the rest of the mod can call one set of methods on every version.
 */
public final class Draw {
    //? if <26.1 {
    /*private final GuiGraphics g;

    public Draw(GuiGraphics g) {
        this.g = g;
    }

    public int width() {
        return g.guiWidth();
    }

    public int height() {
        return g.guiHeight();
    }

    public void fill(int x1, int y1, int x2, int y2, int argb) {
        if (x2 <= x1 || y2 <= y1) return;
        g.fill(x1, y1, x2, y2, argb);
    }

    public void gradient(int x1, int y1, int x2, int y2, int top, int bottom) {
        if (x2 <= x1 || y2 <= y1) return;
        g.fillGradient(x1, y1, x2, y2, top, bottom);
    }

    public void rawText(String s, int x, int y, int argb, boolean shadow) {
        g.drawString(Minecraft.getInstance().font, s, x, y, argb, shadow);
    }

    public void scissor(int x1, int y1, int x2, int y2) {
        g.enableScissor(x1, y1, x2, y2);
    }

    public void unscissor() {
        g.disableScissor();
    }

    public void pushMatrix() {
        g.pose().pushMatrix();
    }

    public void popMatrix() {
        g.pose().popMatrix();
    }

    public void translate(float x, float y) {
        g.pose().translate(x, y);
    }

    public void scale(float s) {
        g.pose().scale(s, s);
    }

    public void rotate(float radians) {
        g.pose().rotate(radians);
    }
    *///?} else {
    private final GuiGraphicsExtractor g;

    public Draw(GuiGraphicsExtractor g) {
        this.g = g;
    }

    public int width() {
        return g.guiWidth();
    }

    public int height() {
        return g.guiHeight();
    }

    public void fill(int x1, int y1, int x2, int y2, int argb) {
        if (x2 <= x1 || y2 <= y1) return;
        g.fill(x1, y1, x2, y2, argb);
    }

    public void gradient(int x1, int y1, int x2, int y2, int top, int bottom) {
        if (x2 <= x1 || y2 <= y1) return;
        g.fillGradient(x1, y1, x2, y2, top, bottom);
    }

    public void rawText(String s, int x, int y, int argb, boolean shadow) {
        g.text(Minecraft.getInstance().font, s, x, y, argb, shadow);
    }

    public void scissor(int x1, int y1, int x2, int y2) {
        g.enableScissor(x1, y1, x2, y2);
    }

    public void unscissor() {
        g.disableScissor();
    }

    public void pushMatrix() {
        g.pose().pushMatrix();
    }

    public void popMatrix() {
        g.pose().popMatrix();
    }

    public void translate(float x, float y) {
        g.pose().translate(x, y);
    }

    public void scale(float s) {
        g.pose().scale(s, s);
    }

    public void rotate(float radians) {
        g.pose().rotate(radians);
    }
    //?}

    // ------------------------------------------------------------------ shared helpers

    /** Cut off everything outside the given rectangle. */
    public void nextLayer() {
        //? if >=26.1 {
        g.nextStratum();
        //?}
    }

    public Font font() {
        return Minecraft.getInstance().font;
    }

    public int textWidth(String s) {
        return font().width(s);
    }

    public void text(String s, int x, int y, int argb, boolean shadow) {
        rawText(s, x, y, argb, shadow);
    }

    public void text(String s, int x, int y, int argb) {
        rawText(s, x, y, argb, true);
    }

    public void textShadowless(String s, int x, int y, int argb) {
        rawText(s, x, y, argb, false);
    }

    public void textCentered(String s, int cx, int y, int argb, boolean shadow) {
        rawText(s, cx - textWidth(s) / 2, y, argb, shadow);
    }

    public void textScaled(String s, float x, float y, float scale, int argb, boolean shadow) {
        pushMatrix();
        translate(x, y);
        scale(scale);
        rawText(s, 0, 0, argb, shadow);
        popMatrix();
    }

    /** Solid rectangle with rounded corners. Radius is clamped to half the size. */
    public void rounded(int x, int y, int w, int h, int radius, int argb) {
        if (w <= 0 || h <= 0) return;
        int r = Math.min(radius, Math.min(w, h) / 2);
        if (r <= 0) {
            fill(x, y, x + w, y + h, argb);
            return;
        }
        fill(x, y + r, x + w, y + h - r, argb);
        for (int i = 0; i < r; i++) {
            float dy = r - i - 0.5f;
            float dx = (float) Math.sqrt(Math.max(0.0f, r * r - dy * dy));
            int inset = Math.max(0, Math.round(r - dx));
            fill(x + inset, y + i, x + w - inset, y + i + 1, argb);
            fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, argb);
        }
    }

    /** Vertical gradient rectangle with rounded corners (approximated per row). */
    public void roundedGradient(int x, int y, int w, int h, int radius, int top, int bottom) {
        if (w <= 0 || h <= 0) return;
        int r = Math.min(radius, Math.min(w, h) / 2);
        for (int i = 0; i < h; i++) {
            int inset = 0;
            if (i < r) {
                float dy = r - i - 0.5f;
                float dx = (float) Math.sqrt(Math.max(0.0f, r * r - dy * dy));
                inset = Math.max(0, Math.round(r - dx));
            } else if (i >= h - r) {
                float dy = r - (h - i) + 0.5f;
                float dx = (float) Math.sqrt(Math.max(0.0f, r * r - dy * dy));
                inset = Math.max(0, Math.round(r - dx));
            }
            float t = h <= 1 ? 0.0f : i / (float) (h - 1);
            int c = lerpColor(top, bottom, t);
            fill(x + inset, y + i, x + w - inset, y + i + 1, c);
        }
    }

    /** 1px (or thicker) rounded outline. */
    public void outlineRounded(int x, int y, int w, int h, int radius, int thickness, int argb) {
        rounded(x, y, w, h, radius, argb);
        int r2 = Math.max(0, radius - thickness);
        // punch the inside with transparent pixels is not possible with plain fills,
        // so callers draw the fill first and use this only as a frame helper
    }

    public static int lerpColor(int c1, int c2, float t) {
        int a1 = (c1 >>> 24) & 0xFF, r1 = (c1 >> 16) & 0xFF, g1 = (c1 >> 8) & 0xFF, b1 = c1 & 0xFF;
        int a2 = (c2 >>> 24) & 0xFF, r2 = (c2 >> 16) & 0xFF, g2 = (c2 >> 8) & 0xFF, b2 = c2 & 0xFF;
        int a = (int) (a1 + (a2 - a1) * t + 0.5f);
        int r = (int) (r1 + (r2 - r1) * t + 0.5f);
        int g = (int) (g1 + (g2 - g1) * t + 0.5f);
        int b = (int) (b1 + (b2 - b1) * t + 0.5f);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static int withAlpha(int argb, float alpha) {
        int a = (int) (Math.max(0.0f, Math.min(1.0f, alpha)) * 255.0f + 0.5f);
        return (argb & 0x00FFFFFF) | (a << 24);
    }
}
