package dev.kaleido;

import net.minecraft.util.Mth;

/**
 * Derived, render-thread friendly snapshot of {@link Config}.
 * Mixins read only from here, so every feature costs a single boolean check when it is off.
 */
public final class State {
    private State() {}

    // sky
    public static boolean skyActive;
    public static int skyTop, skyHorizon, skyStarColor;
    public static float skyStarDensity, skyAurora, skySunScale, skyMoonScale, skyHorizonBlend;
    public static boolean skyTimeOverride;
    public static float skyTime;

    // fog
    public static boolean fogActive;
    public static int fogColor;
    public static float fogStrength, fogStart, fogEnd;

    // outline + crosshair + hit particles
    public static boolean outlineActive;
    public static int outlineColor;
    public static float outlineWidth;
    public static boolean crosshairActive, crosshairOutline;
    public static int crosshairColor, crosshairStyle;
    public static float crosshairSize, crosshairGap, crosshairThickness;
    public static boolean hitActive;
    public static int hitColor, hitCount;
    public static float hitSize;

    // effects
    public static boolean trailsActive, ambientActive, gradeActive;
    public static int trailColor, ambientColor, gradeTint;
    public static float trailIntensity, ambientDensity, gradeStrength, gradeVignette;
    public static float zoomFov, zoomEase;
    /** Smoothed zoom in [zoomFov, 1]. 1 = not zoomed. */
    public static float zoomCurrent = 1.0f;
    public static boolean zoomHeld;

    // view model
    public static boolean vmActive, reduceEquip, reduceEat;
    public static float vmMainX, vmMainY, vmMainZ, vmMainRotX, vmMainRotY, vmMainRotZ, vmMainScale;
    public static float vmOffX, vmOffY, vmOffZ, vmOffRotX, vmOffRotY, vmOffRotZ, vmOffScale;
    public static float swingSpeed;
    public static int swingStyle;

    // hud
    public static boolean hudBg, hudFps, hudCoords, hudArmor, hudPotions, hudKeystrokes;
    public static float fpsX, fpsY, coordsX, coordsY, armorX, armorY, potionsX, potionsY, keysX, keysY;

    // misc
    public static int accent;
    /** True while an Iris shader pack is in use. Sky, fog and sun/moon tweaks pause so Iris keeps its look. */
    public static boolean irisShaders;

    public static void recompute() {
        Config c = Config.get();

        skyActive = c.sky.enabled && !irisShaders;
        skyTop = c.sky.topColor;
        skyHorizon = c.sky.horizonColor;
        skyStarColor = c.sky.starColor;
        skyStarDensity = c.sky.starDensity;
        skyAurora = c.sky.aurora;
        skySunScale = c.sky.sunScale;
        skyMoonScale = c.sky.moonScale;
        skyHorizonBlend = c.sky.horizonBlend;
        skyTimeOverride = c.sky.timeOverride;
        skyTime = c.sky.timeOfDay;

        fogActive = c.fog.enabled && !irisShaders;
        fogColor = c.fog.color;
        fogStrength = c.fog.strength;
        fogStart = c.fog.start;
        fogEnd = c.fog.end;

        outlineActive = c.target.outlineEnabled;
        outlineColor = c.target.outlineColor;
        outlineWidth = c.target.outlineWidth;
        crosshairActive = c.target.crosshairEnabled;
        crosshairColor = c.target.crosshairColor;
        crosshairStyle = c.target.crosshairStyle;
        crosshairSize = c.target.crosshairSize;
        crosshairGap = c.target.crosshairGap;
        crosshairThickness = c.target.crosshairThickness;
        crosshairOutline = c.target.crosshairOutline;
        hitActive = c.target.hitEnabled;
        hitColor = c.target.hitColor;
        hitCount = c.target.hitCount;
        hitSize = c.target.hitSize;

        trailsActive = c.effects.trailsEnabled;
        trailColor = c.effects.trailColor;
        trailIntensity = c.effects.trailIntensity;
        ambientActive = c.effects.ambientEnabled;
        ambientColor = c.effects.ambientColor;
        ambientDensity = c.effects.ambientDensity;
        gradeActive = c.effects.gradeEnabled;
        gradeTint = c.effects.gradeTint;
        gradeStrength = c.effects.gradeStrength;
        gradeVignette = c.effects.gradeVignette;
        zoomFov = c.effects.zoomFov;
        zoomEase = c.effects.zoomEase;

        vmActive = c.viewModel.enabled;
        vmMainX = c.viewModel.mainX;
        vmMainY = c.viewModel.mainY;
        vmMainZ = c.viewModel.mainZ;
        vmMainRotX = c.viewModel.mainRotX;
        vmMainRotY = c.viewModel.mainRotY;
        vmMainRotZ = c.viewModel.mainRotZ;
        vmMainScale = c.viewModel.mainScale;
        vmOffX = c.viewModel.offX;
        vmOffY = c.viewModel.offY;
        vmOffZ = c.viewModel.offZ;
        vmOffRotX = c.viewModel.offRotX;
        vmOffRotY = c.viewModel.offRotY;
        vmOffRotZ = c.viewModel.offRotZ;
        vmOffScale = c.viewModel.offScale;
        swingSpeed = c.viewModel.swingSpeed;
        swingStyle = c.viewModel.swingStyle;
        reduceEquip = c.viewModel.reduceEquip;
        reduceEat = c.viewModel.reduceEat;

        hudBg = c.hud.background;
        hudFps = c.hud.fps;
        hudCoords = c.hud.coords;
        hudArmor = c.hud.armor;
        hudPotions = c.hud.potions;
        hudKeystrokes = c.hud.keystrokes;
        fpsX = c.hud.fpsX;
        fpsY = c.hud.fpsY;
        coordsX = c.hud.coordsX;
        coordsY = c.hud.coordsY;
        armorX = c.hud.armorX;
        armorY = c.hud.armorY;
        potionsX = c.hud.potionsX;
        potionsY = c.hud.potionsY;
        keysX = c.hud.keystrokesX;
        keysY = c.hud.keystrokesY;

        accent = c.accent;
    }

    private static long lastZoomNanos;

    /** Smoothly eases the zoom factor toward its target. Call once per tick and per frame. */
    public static void updateZoom() {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastZoomNanos) / 1_000_000_000.0f);
        lastZoomNanos = now;
        if (dt <= 0.0f) return;
        float target = zoomHeld ? zoomFov : 1.0f;
        float tau = Math.max(0.03f, zoomEase);
        float k = 1.0f - (float) Math.exp(-dt / tau);
        zoomCurrent += (target - zoomCurrent) * k;
        if (Math.abs(target - zoomCurrent) < 0.001f) zoomCurrent = target;
    }

    // ------------------------------------------------------------------ helpers

    public static float a(int argb) {
        return ((argb >>> 24) & 0xFF) / 255.0f;
    }

    public static float r(int argb) {
        return ((argb >> 16) & 0xFF) / 255.0f;
    }

    public static float g(int argb) {
        return ((argb >> 8) & 0xFF) / 255.0f;
    }

    public static float b(int argb) {
        return (argb & 0xFF) / 255.0f;
    }

    public static int rgba(float r, float g, float b, float a) {
        return (clamp8(a) << 24) | (clamp8(r) << 16) | (clamp8(g) << 8) | clamp8(b);
    }

    private static int clamp8(float v) {
        return (int) (Mth.clamp(v, 0.0f, 1.0f) * 255.0f + 0.5f);
    }

    /** Mixes two ARGB colors, including alpha. */
    public static int mix(int c1, int c2, float t) {
        t = Mth.clamp(t, 0.0f, 1.0f);
        return rgba(Mth.lerp(t, r(c1), r(c2)), Mth.lerp(t, g(c1), g(c2)), Mth.lerp(t, b(c1), b(c2)), Mth.lerp(t, a(c1), a(c2)));
    }

    public static int alpha(int color, float alpha) {
        return (color & 0x00FFFFFF) | (clamp8(alpha) << 24);
    }

    public static int scaleRgb(int color, float factor) {
        return rgba(r(color) * factor, g(color) * factor, b(color) * factor, a(color));
    }
}
