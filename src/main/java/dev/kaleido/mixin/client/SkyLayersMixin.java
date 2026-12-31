package dev.kaleido.mixin.client;

import net.minecraft.client.renderer.SkyRenderer;
import org.spongepowered.asm.mixin.Mixin;
//? if <26.1 {
/*import com.mojang.blaze3d.vertex.PoseStack;
import dev.kaleido.State;
import dev.kaleido.render.SkyLayers;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

/** Draws the extra Kaleido sky layers (twinkling stars, Milky Way, constellations) after the vanilla stars. */
@Mixin(SkyRenderer.class)
public class SkyLayersMixin {
    //? if <26.1 {
    /*@Inject(method = "renderStars", at = @At("TAIL"))
    private void kaleido$skyLayers(float starBrightness, PoseStack pose, CallbackInfo ci) {
        if (!State.skyActive) return;
        SkyLayers.draw(pose, starBrightness);
    }
    *///?}
}
