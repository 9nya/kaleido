package dev.kaleido.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.kaleido.State;
import dev.kaleido.render.SkyLayers;
import net.minecraft.client.renderer.SkyRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >=26.3 {
import com.mojang.renderpearl.api.commands.RenderPass;
//?}

/** Draws the extra Kaleido sky layers (twinkling stars, Milky Way, constellations) after the vanilla stars. */
@Mixin(SkyRenderer.class)
public class SkyLayersMixin {
    //? if <26.3 {
    /*@Inject(method = "renderStars", at = @At("TAIL"))
    private void kaleido$skyLayers(float starBrightness, PoseStack pose, CallbackInfo ci) {
        if (!State.skyActive) return;
        SkyLayers.draw(pose, starBrightness);
    }
    *///?} else {
    @Inject(method = "renderStars", at = @At("TAIL"))
    private void kaleido$skyLayers(RenderPass pass, float starBrightness, PoseStack pose, CallbackInfo ci) {
        if (!State.skyActive) return;
        SkyLayers.draw(pass, pose, starBrightness);
    }
    //?}
}
