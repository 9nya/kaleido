package dev.kaleido.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.kaleido.State;
//? if >=26.1 {
import net.minecraft.client.renderer.state.level.CameraRenderState;
//?}
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hurt cam control: removes the camera tilt when the player takes damage. */
@Mixin(GameRenderer.class)
public class HurtCamMixin {
    //? if <26.1 {
    /*@Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
    private void kaleido$hurt(PoseStack poseStack, float partialTicks, CallbackInfo ci) {
        if (State.hurtCamOff) ci.cancel();
    }
    *///?} else {
    @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
    private void kaleido$hurt(CameraRenderState cameraState, PoseStack poseStack, CallbackInfo ci) {
        if (State.hurtCamOff) ci.cancel();
    }
    //?}
}
