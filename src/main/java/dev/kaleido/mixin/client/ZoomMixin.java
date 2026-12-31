package dev.kaleido.mixin.client;

import dev.kaleido.State;
import net.minecraft.client.Camera;
//? if <26.1 {
/*import net.minecraft.client.renderer.GameRenderer;
*///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Smooth zoom: scales the field of view while the zoom key is held. */
//? if <26.1 {
/*@Mixin(GameRenderer.class)
*///?} else {
@Mixin(Camera.class)
//?}
public class ZoomMixin {
    //? if <26.1 {
    /*@Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void kaleido$fov(Camera camera, float partialTicks, boolean firstPerson, CallbackInfoReturnable<Float> cir) {
        State.updateZoom();
        if (State.zoomCurrent < 0.999f) {
            cir.setReturnValue(cir.getReturnValueF() * State.zoomCurrent);
        }
    }
    *///?} else {
    @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
    private void kaleido$fov(float partialTicks, CallbackInfoReturnable<Float> cir) {
        State.updateZoom();
        if (State.zoomCurrent < 0.999f) {
            cir.setReturnValue(cir.getReturnValueF() * State.zoomCurrent);
        }
    }
    //?}
}
