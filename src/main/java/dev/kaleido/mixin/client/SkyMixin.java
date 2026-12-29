package dev.kaleido.mixin.client;

import dev.kaleido.State;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
//? if <26.1 {
/*import net.minecraft.client.renderer.state.SkyRenderState;
*///?} else {
import net.minecraft.client.renderer.state.level.SkyRenderState;
//?}
import net.minecraft.util.Mth;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >=26.3 {
import org.joml.Vector3f;
import org.joml.Vector4f;
//?}

/**
 * Custom sky: gradient tint (zenith disc + horizon glow), star density/colour and visual time of day.
 * Only touches the sky render state, never gameplay time.
 */
@Mixin(SkyRenderer.class)
public class SkyMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void kaleido$sky(ClientLevel level, float partialTicks, Camera camera, SkyRenderState state, CallbackInfo ci) {
        if (!State.skyActive) return;
        if (state.skybox == DimensionType.Skybox.END || state.skybox == DimensionType.Skybox.NONE) return;

        if (State.skyTimeOverride) {
            float angle = State.skyTime * (float) (Math.PI * 2.0);
            state.sunAngle = angle;
            state.moonAngle = angle + (float) Math.PI;
            state.starAngle = angle;
        }

        // sun height: 1 = zenith, 0 = horizon, -1 = midnight
        float sunHeight = Mth.cos(state.sunAngle);
        float t = 0.5f + 0.5f * sunHeight;
        t = t * t * (3.0f - 2.0f * t);
        int horizon = State.scaleRgb(State.skyHorizon, 0.45f + 0.4f * t);
        int col = State.mix(horizon, State.skyTop, t);

        // star colour tints the night sky a little
        float night = Mth.clamp(state.starBrightness, 0.0f, 1.0f);
        float starTint = 0.22f * night * Mth.clamp(State.skyStarDensity, 0.0f, 1.0f);
        col = State.mix(col, State.rgba(State.r(State.skyStarColor), State.g(State.skyStarColor), State.b(State.skyStarColor), 1.0f), starTint);

        // horizon glow peaks when the sun is close to the horizon
        float glow = Mth.clamp(1.0f - Math.abs(sunHeight) * 2.4f, 0.0f, 1.0f);
        float glowAlpha = State.a(State.skyHorizon) * State.skyHorizonBlend * (0.35f + 0.65f * glow);

        //? if <26.3 {
        /*state.skyColor = col;
        state.sunriseAndSunsetColor = State.alpha(State.skyHorizon, glowAlpha);
        *///?} else {
        state.skyColor = new Vector3f(State.r(col), State.g(col), State.b(col));
        state.sunriseAndSunsetColor = new Vector4f(State.r(State.skyHorizon), State.g(State.skyHorizon), State.b(State.skyHorizon), glowAlpha);
        //?}

        state.starBrightness = Mth.clamp(state.starBrightness * State.skyStarDensity, 0.0f, 2.0f);
    }
}
