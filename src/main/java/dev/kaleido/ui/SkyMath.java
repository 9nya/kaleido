package dev.kaleido.ui;

import dev.kaleido.State;
import net.minecraft.util.Mth;

/**
 * Sky colour maths shared by the SkyMixin (in game) and the live preview, so both compute the
 * same zenith, horizon and star colours from the same settings.
 */
public final class SkyMath {
    private SkyMath() {}

    /** Returns the sky colour for a sun height in [-1, 1] (1 = zenith, 0 = horizon, -1 = midnight). */
    public static int skyColor(float sunHeight) {
        float t = 0.5f + 0.5f * sunHeight;
        t = t * t * (3.0f - 2.0f * t);
        int horizon = State.scaleRgb(State.skyHorizon, 0.45f + 0.4f * t);
        int col = State.mix(horizon, State.skyTop, t);
        return col;
    }

    /** Colour of the sunrise/sunset glow: horizon colour mixed toward the sunset colour. */
    public static int sunsetBase() {
        return State.mix(State.skyHorizon, State.skySunsetColor | 0xFF000000, Mth.clamp(State.skySunsetStrength, 0.0f, 1.0f));
    }

    /** Sun glow colour (sunset base colour with an alpha that peaks when the sun is at the horizon). */
    public static int glowColor(float sunHeight, float starBrightness) {
        float glow = Mth.clamp(1.0f - Math.abs(sunHeight) * 2.4f, 0.0f, 1.0f);
        int base = sunsetBase();
        float glowAlpha = State.a(base) * State.skyHorizonBlend * (0.35f + 0.65f * glow);
        int col = State.alpha(base, glowAlpha);
        return col;
    }

    /** Applies the night star-colour tint to a sky colour. */
    public static int tintWithStars(int col, float sunHeight, float starBrightness) {
        float night = Mth.clamp(starBrightness, 0.0f, 1.0f);
        float starTint = 0.22f * night * Mth.clamp(State.skyStarDensity, 0.0f, 1.0f);
        return State.mix(col, State.rgba(State.r(State.skyStarColor), State.g(State.skyStarColor), State.b(State.skyStarColor), 1.0f), starTint);
    }

    /** True when the sky is dark enough that stars are shown. */
    public static float starBrightness(float sunHeight) {
        return Mth.clamp(1.0f - Math.abs(sunHeight + 0.35f) * 1.9f, 0.0f, 1.0f);
    }
}
