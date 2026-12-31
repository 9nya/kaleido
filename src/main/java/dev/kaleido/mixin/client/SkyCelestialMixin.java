package dev.kaleido.mixin.client;

import dev.kaleido.State;
import net.minecraft.client.renderer.SkyRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Scales the sun and moon quads. */
@Mixin(SkyRenderer.class)
public class SkyCelestialMixin {
    //? if <26.3 {
    /*@ModifyArg(method = "renderSun", at = @At(value = "INVOKE", target = "Lorg/joml/Matrix4fStack;scale(FFF)Lorg/joml/Matrix4fStack;"), index = 0)
    private float kaleido$sunX(float s) {
        return State.skyActive ? s * State.skySunScale : s;
    }

    @ModifyArg(method = "renderSun", at = @At(value = "INVOKE", target = "Lorg/joml/Matrix4fStack;scale(FFF)Lorg/joml/Matrix4fStack;"), index = 2)
    private float kaleido$sunZ(float s) {
        return State.skyActive ? s * State.skySunScale : s;
    }

    @ModifyArg(method = "renderMoon", at = @At(value = "INVOKE", target = "Lorg/joml/Matrix4fStack;scale(FFF)Lorg/joml/Matrix4fStack;"), index = 0)
    private float kaleido$moonX(float s) {
        return State.skyActive ? s * State.skyMoonScale : s;
    }

    @ModifyArg(method = "renderMoon", at = @At(value = "INVOKE", target = "Lorg/joml/Matrix4fStack;scale(FFF)Lorg/joml/Matrix4fStack;"), index = 2)
    private float kaleido$moonZ(float s) {
        return State.skyActive ? s * State.skyMoonScale : s;
    }
    *///?} else {
    @ModifyArg(method = "renderSun", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/SkyRenderer;applyCelestialBodyTransform(Lcom/mojang/blaze3d/vertex/PoseStack;FF)Lorg/joml/Matrix4f;"), index = 2)
    private float kaleido$sunScale(float s) {
        return State.skyActive ? s * State.skySunScale : s;
    }

    @ModifyArg(method = "renderMoon", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/SkyRenderer;applyCelestialBodyTransform(Lcom/mojang/blaze3d/vertex/PoseStack;FF)Lorg/joml/Matrix4f;"), index = 2)
    private float kaleido$moonScale(float s) {
        return State.skyActive ? s * State.skyMoonScale : s;
    }
    //?}
}
