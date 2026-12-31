package dev.kaleido.mixin.client;

import dev.kaleido.ui.PreviewWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.GuiRenderer;
//? if <26.2 {
/*import com.mojang.blaze3d.buffers.GpuBufferSlice;
*///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Copies the finished world + hand frame into the preview texture right before the GUI pass,
 * so the menu live preview can show the real game view.
 */
@Mixin(GuiRenderer.class)
public class GuiRendererMixin {
    //? if <26.2 {
    /*@Inject(method = "render", at = @At("HEAD"))
    private void kaleido$captureWorld(GpuBufferSlice fogBuffer, CallbackInfo ci) {
        PreviewWorld.capture(Minecraft.getInstance());
    }
    *///?} else {
    @Inject(method = "render", at = @At("HEAD"))
    private void kaleido$captureWorld(CallbackInfo ci) {
        PreviewWorld.capture(Minecraft.getInstance());
    }
    //?}
}
