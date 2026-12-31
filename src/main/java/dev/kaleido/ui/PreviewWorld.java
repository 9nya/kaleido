package dev.kaleido.ui;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
//? if <26.3 {
/*import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
*///?} else {
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
//?}
import net.minecraft.client.Minecraft;

/**
 * Captures the real game frame (world and first person hand, without the HUD) into a texture so
 * the live preview shows the actual in-game view. The copy runs once per frame right before the
 * GUI is drawn, and only while the Kaleido menu is open in a world.
 */
public final class PreviewWorld {
    private PreviewWorld() {}

    private static TextureTarget target;
    private static long capturedAt;
    private static GpuSampler sampler;

    /** Copies the main render target into the preview texture when the menu wants the world view. */
    public static void capture(Minecraft mc) {
        if (mc.level == null || mc.player == null) return;
        if (!(GameCompat.currentScreen(mc) instanceof KaleidoScreen screen) || !screen.wantsWorldPreview()) return;
        //? if <26.2 {
        /*RenderTarget main = mc.getMainRenderTarget();
        *///?} else {
        RenderTarget main = mc.gameRenderer.mainRenderTarget();
        //?}
        GpuTexture color = main.getColorTexture();
        if (color == null) return;
        int w = main.width, h = main.height;
        if (w <= 0 || h <= 0) return;
        if (target == null || target.width != w || target.height != h) {
            if (target != null) target.destroyBuffers();
            target = makeTarget(w, h);
        }
        GpuTexture dst = target.getColorTexture();
        if (dst == null) return;
        RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(color, dst, 0, 0, 0, 0, 0, w, h);
        capturedAt = System.nanoTime();
        if (sampler == null) sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
    }

    //? if <26.2 {
    /*private static TextureTarget makeTarget(int w, int h) {
        return new TextureTarget("kaleido_preview", w, h, false);
    }
    *///?} else {
    //? if <26.3 {
    /*private static TextureTarget makeTarget(int w, int h) {
        return new TextureTarget("kaleido_preview", w, h, false, com.mojang.blaze3d.GpuFormat.RGBA8_UNORM);
    }
    *///?} else {
    private static TextureTarget makeTarget(int w, int h) {
        return new TextureTarget("kaleido_preview", w, h, com.mojang.renderpearl.api.GpuFormat.RGBA8_UNORM, null);
    }
    //?}
    //?}

    /** True when a recent world frame is available. */
    public static boolean usable() {
        return target != null && target.getColorTextureView() != null
                && System.nanoTime() - capturedAt < 2_000_000_000L;
    }

    public static GpuTextureView view() {
        return target == null ? null : target.getColorTextureView();
    }

    public static GpuSampler sampler() {
        return sampler;
    }

    public static int width() {
        return target == null ? 0 : target.width;
    }

    public static int height() {
        return target == null ? 0 : target.height;
    }
}
