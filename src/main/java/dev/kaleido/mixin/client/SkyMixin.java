package dev.kaleido.mixin.client;

import dev.kaleido.State;
import dev.kaleido.ui.SkyMath;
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
import net.minecraft.world.level.MoonPhase;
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
 * Only touches the sky render state, never gameplay time. Colour maths is shared with the live preview
 * through {@link SkyMath}.
 */
@Mixin(SkyRenderer.class)
public class SkyMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void kaleido$sky(ClientLevel level, float partialTicks, Camera camera, SkyRenderState state, CallbackInfo ci) {
        if (state.skybox == DimensionType.Skybox.END || state.skybox == DimensionType.Skybox.NONE) return;

        // client-side time (works with or without the custom sky)
        if (State.timeOverride) {
            float angle = State.skyTime * (float) (Math.PI * 2.0);
            state.sunAngle = angle;
            state.moonAngle = angle + (float) Math.PI;
            state.starAngle = angle;
        }
        if (!State.skyActive) return;

        // sun height: 1 = zenith, 0 = horizon, -1 = midnight
        float sunHeight = Mth.cos(state.sunAngle);
        int col = SkyMath.skyColor(sunHeight);
        float night = Mth.clamp(state.starBrightness, 0.0f, 1.0f);
        col = SkyMath.tintWithStars(col, sunHeight, night);
        int glow = SkyMath.glowColor(sunHeight, night);

        //? if <26.3 {
        /*state.skyColor = col;
        state.sunriseAndSunsetColor = glow;
        *///?} else {
        int sunset = SkyMath.sunsetBase();
        state.skyColor = new Vector3f(State.r(col), State.g(col), State.b(col));
        state.sunriseAndSunsetColor = new Vector4f(State.r(sunset), State.g(sunset), State.b(sunset), State.a(glow));
        //?}

        state.starBrightness = Mth.clamp(state.starBrightness * State.skyStarDensity, 0.0f, 2.0f);

        // client-side moon phase (visual only, the world's own time and phase are untouched)
        if (State.skyMoonLock) {
            MoonPhase[] phases = MoonPhase.values();
            state.moonPhase = phases[Mth.clamp(State.skyMoonPhase, 0, phases.length - 1)];
        }
    }
}
