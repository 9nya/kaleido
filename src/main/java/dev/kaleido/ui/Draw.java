package dev.kaleido.ui;

//? if <26.3 {
/*import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
*///?} else {
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
//?}
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
//? if <26.1 {
/*import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.BlitRenderState;
import net.minecraft.client.renderer.RenderPipelines;
import org.joml.Matrix3x2f;
*///?} else {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?}

/**
 * Drawing adapter. Hides the 1.21.11 -> 26.1 GUI rendering rewrite so the rest of the mod
 * calls one set of methods on every version. Everything is flat and pixel sharp: no rounded
 * corners, no blur, no gradients apart from explicit vertical sky/gradient fills.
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

    public void scale(float sx, float sy) {
        g.pose().scale(sx, sy);
    }

    public void rotate(float radians) {
        g.pose().rotate(radians);
    }

    public void texture(GpuTextureView view, GpuSampler sampler, int x0, int y0, int x1, int y1, float u0, float u1, float v0, float v1) {
        g.guiRenderState.submitGuiElement(new BlitRenderState(RenderPipelines.GUI_TEXTURED, TextureSetup.singleTexture(view, sampler),
                new Matrix3x2f(g.pose()), x0, y0, x1, y1, u0, u1, v0, v1, -1, null));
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

    public void scale(float sx, float sy) {
        g.pose().scale(sx, sy);
    }

    public void rotate(float radians) {
        g.pose().rotate(radians);
    }

    public void texture(GpuTextureView view, GpuSampler sampler, int x0, int y0, int x1, int y1, float u0, float u1, float v0, float v1) {
        g.blit(view, sampler, x0, y0, x1, y1, u0, u1, v0, v1);
    }
    //?}

    // ------------------------------------------------------------------ helpers

    /** Starts a new layer for scissor/strata changes on 26.x. No-op on 1.21.11. */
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

    public int fontHeight() {
        return font().lineHeight;
    }

    public void text(String s, int x, int y, int argb) {
        rawText(s, x, y, argb, false);
    }

    public void textShadow(String s, int x, int y, int argb) {
        rawText(s, x, y, argb, true);
    }

    public void textCentered(String s, int cx, int y, int argb) {
        rawText(s, cx - textWidth(s) / 2, y, argb, false);
    }

    public void textRight(String s, int rightX, int y, int argb) {
        rawText(s, rightX - textWidth(s), y, argb, false);
    }

    /** Shortens a string with ".." until it fits in maxW pixels. */
    public String fit(String s, int maxW) {
        if (textWidth(s) <= maxW) return s;
        String cut = s;
        while (cut.length() > 1 && textWidth(cut + "..") > maxW) {
            cut = cut.substring(0, cut.length() - 1);
        }
        return cut + "..";
    }

    /** 1px border drawn inside the given rectangle. */
    public void frame(int x, int y, int w, int h, int argb) {
        if (w <= 0 || h <= 0) return;
        fill(x, y, x + w, y + 1, argb);
        fill(x, y + h - 1, x + w, y + h, argb);
        if (h > 2) {
            fill(x, y + 1, x + 1, y + h - 1, argb);
            fill(x + w - 1, y + 1, x + w, y + h - 1, argb);
        }
    }

    /** Filled box with a 1px border. */
    public void box(int x, int y, int w, int h, int fill, int border) {
        fill(x, y, x + w, y + h, fill);
        frame(x, y, w, h, border);
    }

    /** Text with a 1px darkened offset, used over the game view (HUD widgets). */
    public void textOver(String s, int x, int y, int argb) {
        rawText(s, x + 1, y + 1, (argb & 0x00FFFFFF) | 0x99000000, false);
        rawText(s, x, y, argb, false);
    }

    public static int lerpColor(int c1, int c2, float t) {
        if (t <= 0f) return c1;
        if (t >= 1f) return c2;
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
