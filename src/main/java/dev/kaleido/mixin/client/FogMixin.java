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
        color.set(State.r(c), State.g(c), State.b(c), 1.0f);
        return color;
    }

    @ModifyVariable(method = "updateBuffer", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float kaleido$envStart(float vanilla) {
        if (!State.fogActive) return vanilla;
        return Math.min(State.fogStart, vanilla);
    }

    @ModifyVariable(method = "updateBuffer", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private float kaleido$envEnd(float vanilla) {
        if (!State.fogActive) return vanilla;
        return Math.min(State.fogEnd, vanilla);
    }

    @ModifyVariable(method = "updateBuffer", at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private float kaleido$renderStart(float vanilla) {
        if (!State.fogActive) return vanilla;
        return Math.min(State.fogStart, vanilla);
    }

    @ModifyVariable(method = "updateBuffer", at = @At("HEAD"), argsOnly = true, ordinal = 3)
    private float kaleido$renderEnd(float vanilla) {
        if (!State.fogActive) return vanilla;
        return Math.min(State.fogEnd, vanilla);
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
        cir.setReturnValue(fog);
    }
    //?}
}
