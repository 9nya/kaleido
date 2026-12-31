package dev.kaleido.mixin.client;

import dev.kaleido.State;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.util.Mth;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Custom fog colour and distance. The custom distance is always clamped to the vanilla distance,
 * so fog is never pushed farther away than the game allows.
 */
@Mixin(FogRenderer.class)
public class FogMixin {
    //? if <26.1 {
    /*@ModifyVariable(method = "updateBuffer", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private Vector4f kaleido$fogColor(Vector4f color) {
        int c = State.rgba(color.x, color.y, color.z, 1.0f);
        if (State.skyActive && !State.fogActive) {
            c = State.mix(c, State.skyHorizon, State.skyHorizonBlend * 0.85f);
        } else if (State.fogActive) {
            c = State.mix(c, State.fogColor, State.fogStrength);
        }
        float hk = State.heightFogFactor(camY());
        if (hk > 0.001f) c = State.mix(c, State.fogHeightColor, hk);
        color.set(State.r(c), State.g(c), State.b(c), 1.0f);
        return color;
    }

    // Camera height, or NaN while the renderer is not initialised yet (early startup / resource load).
    private static double camY() {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.gameRenderer == null || mc.gameRenderer.getMainCamera() == null) return Double.NaN;
        return mc.gameRenderer.getMainCamera().position().y;
    }

    @ModifyVariable(method = "updateBuffer", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float kaleido$envStart(float vanilla) {
        if (!State.fogActive) return vanilla;
        return Math.min(State.fogStart, vanilla);
    }

    @ModifyVariable(method = "updateBuffer", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private float kaleido$envEnd(float vanilla) {
        float v = State.fogActive ? Math.min(State.fogEnd, vanilla) : vanilla;
        float hk = State.heightFogFactor(camY());
        if (hk > 0.001f) v = Math.max(8.0f, v * (1.0f - hk) + 6.0f * hk);
        return v;
    }

    @ModifyVariable(method = "updateBuffer", at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private float kaleido$renderStart(float vanilla) {
        if (!State.fogActive) return vanilla;
        return Math.min(State.fogStart, vanilla);
    }

    @ModifyVariable(method = "updateBuffer", at = @At("HEAD"), argsOnly = true, ordinal = 3)
    private float kaleido$renderEnd(float vanilla) {
        float v = State.fogActive ? Math.min(State.fogEnd, vanilla) : vanilla;
        float hk = State.heightFogFactor(camY());
        if (hk > 0.001f) v = Math.max(8.0f, v * (1.0f - hk) + 6.0f * hk);
        return v;
    }
    *///?} else {
    @Inject(method = "setupFog", at = @At("RETURN"), cancellable = true)
    private void kaleido$fog(Camera camera, int renderDistance, DeltaTracker deltaTracker, float darkenWorld, ClientLevel level, CallbackInfoReturnable<FogData> cir) {
        FogData fog = cir.getReturnValue();
        if (fog == null) return;
        int c = State.rgba(fog.color.x, fog.color.y, fog.color.z, 1.0f);
        if (State.skyActive && !State.fogActive) {
            c = State.mix(c, State.skyHorizon, State.skyHorizonBlend * 0.85f);
        } else if (State.fogActive) {
            c = State.mix(c, State.fogColor, State.fogStrength);
        }
        fog.color.set(State.r(c), State.g(c), State.b(c), 1.0f);

        if (State.fogActive) {
            // never farther than vanilla allows: clamp every custom end distance to the vanilla one
            fog.environmentalEnd = Math.min(State.fogEnd, fog.environmentalEnd);
            fog.renderDistanceEnd = Math.min(State.fogEnd, fog.renderDistanceEnd);
            fog.environmentalStart = Math.min(State.fogStart, Math.min(fog.environmentalStart, fog.environmentalEnd - 0.5f));
            fog.renderDistanceStart = Math.min(State.fogStart, Math.min(fog.renderDistanceStart, fog.renderDistanceEnd - 0.5f));
            fog.environmentalStart = Math.max(0.0f, fog.environmentalStart);
            fog.renderDistanceStart = Math.max(0.0f, fog.renderDistanceStart);
        }

        // height fog: a mist layer at a chosen world height; thickest when the camera is inside it
        float hk = State.heightFogFactor(camera.position().y);
        if (hk > 0.001f) {
            int hc = State.mix(c, State.fogHeightColor, hk);
            fog.color.set(State.r(hc), State.g(hc), State.b(hc), 1.0f);
            float end = Math.max(8.0f, fog.renderDistanceEnd * (1.0f - hk) + 6.0f * hk);
            fog.renderDistanceEnd = Math.min(fog.renderDistanceEnd, end);
            fog.environmentalEnd = Math.min(fog.environmentalEnd, end);
            fog.renderDistanceStart = Math.min(fog.renderDistanceStart, Math.max(0.0f, fog.renderDistanceEnd - 6.0f));
            fog.environmentalStart = Math.min(fog.environmentalStart, Math.max(0.0f, fog.environmentalEnd - 6.0f));
        }
        cir.setReturnValue(fog);
    }
    //?}
}
