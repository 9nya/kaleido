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
    public static int skySunsetColor;
    public static float skySunsetStrength;
    public static boolean skyMilkyWay, skyTwinkle, skyStarVaried;
    public static boolean skyShootingStars, skyMeteorShowers;
    public static boolean skyMoonLock;
    public static int skyMoonPhase;
    /** Client-side time override (Time & Weather mod, uses the sky time slider). */
    public static boolean timeOverride;
    public static float skyTime;

    // fog
    public static boolean fogActive;
    public static int fogColor;
    public static float fogStrength, fogStart, fogEnd;
    public static boolean fogHeightOn;
    public static int fogHeightColor;
    public static float fogHeightY, fogHeightStrength;

    /** 0 above the layer, 1 in the middle of the mist layer; already multiplied by the strength. */
    public static float heightFogFactor(double cameraY) {
        if (!fogHeightOn || Double.isNaN(cameraY)) return 0.0f;
        float k = 1.0f - Math.abs((float) cameraY - fogHeightY) / 20.0f;
        return Mth.clamp(k, 0.0f, 1.0f) * fogHeightStrength;
    }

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
    public static boolean biomeParticles;
    public static int biomeParticlesType;
    public static float biomeParticlesDensity;
    public static int trailColor, ambientColor, gradeTint;
    public static float trailIntensity, ambientDensity, gradeStrength, gradeVignette;
    public static boolean zoomEnabled;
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
    public static boolean hudActive;
    public static boolean hudBg, hudFps, hudCoords, hudArmor, hudPotions, hudKeystrokes;
    public static boolean hudCpsLeft, hudCpsRight, hudPing, hudDirection, hudBiome, hudClock, hudSession, hudMemory, hudServer, hudItem, hudCombo, hudReach;
    public static float[] hudX = new float[17];
    public static float[] hudY = new float[17];
    public static float[] hudElScale = new float[17];
    public static float hudScale;

    // hand aura
    public static boolean auraActive, auraMain, auraOff;
    public static int auraMainStyle, auraMainColor, auraOffStyle, auraOffColor;
    public static float auraMainSize, auraMainSpeed, auraMainOpacity;
    public static float auraOffSize, auraOffSpeed, auraOffOpacity;

    // utility
    public static boolean zoomKeyEnabled, toggleSprint, toggleSneak, screenshotHelper;

    // visual extras
    public static boolean itemPhysics, chatActive, chatColorEnabled, scoreboardHide, bossHide;
    public static int chatColor;
    public static float chatScale;
    public static float bossScale;
    public static boolean nameTagsActive, nameTagHide, nameTagColorEnabled;
    public static int nameTagColor;
    public static boolean hurtCamOff;
    /** 0 vanilla, 1 clear, 2 rain, 3 thunder. */
    public static int weather;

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
        skySunsetColor = c.sky.sunsetColor;
        skySunsetStrength = c.sky.sunsetStrength;
        skyMilkyWay = c.sky.milkyWay;
        skyTwinkle = c.sky.twinkle;
        skyStarVaried = c.sky.starVaried;
        skyShootingStars = c.sky.shootingStars;
        skyMeteorShowers = c.sky.meteorShowers;
        skyMoonLock = c.sky.moonLock;
        skyMoonPhase = c.sky.moonPhase;
        timeOverride = c.sky.timeOverride && !irisShaders;
        skyTime = c.sky.timeOfDay;

        fogActive = c.fog.enabled && !irisShaders;
        fogColor = c.fog.color;
        fogStrength = c.fog.strength;
        fogStart = c.fog.start;
        fogEnd = c.fog.end;
        fogHeightOn = c.fog.heightEnabled && !irisShaders;
        fogHeightColor = c.fog.heightColor;
        fogHeightY = c.fog.height;
        fogHeightStrength = c.fog.heightStrength;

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
        biomeParticles = c.effects.biomeEnabled;
        biomeParticlesType = c.effects.biomeType;
        biomeParticlesDensity = c.effects.biomeDensity;
        gradeActive = c.effects.gradeEnabled;
        gradeTint = c.effects.gradeTint;
        gradeStrength = c.effects.gradeStrength;
        gradeVignette = c.effects.gradeVignette;
        zoomEnabled = c.utility.zoomEnabled;
        zoomFov = Math.max(0.05f, c.effects.zoomFov);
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

        hudActive = c.hud.enabled;
        hudBg = c.hud.background;
        hudScale = c.hud.scale;
        hudFps = c.hud.fps;
        hudCoords = c.hud.coords;
        hudArmor = c.hud.armor;
        hudPotions = c.hud.potions;
        hudKeystrokes = c.hud.keystrokes;
        hudCpsLeft = c.hud.cpsLeft;
        hudCpsRight = c.hud.cpsRight;
        hudPing = c.hud.ping;
        hudDirection = c.hud.direction;
        hudBiome = c.hud.biome;
        hudClock = c.hud.clock;
        hudSession = c.hud.session;
        hudMemory = c.hud.memory;
        hudServer = c.hud.server;
        hudItem = c.hud.item;
        hudCombo = c.hud.combo;
        hudReach = c.hud.reach;
        float[] hx = {c.hud.fpsX, c.hud.coordsX, c.hud.armorX, c.hud.potionsX, c.hud.keystrokesX, c.hud.cpsLeftX, c.hud.cpsRightX, c.hud.pingX, c.hud.directionX, c.hud.biomeX, c.hud.clockX, c.hud.sessionX, c.hud.memoryX, c.hud.serverX, c.hud.itemX, c.hud.comboX, c.hud.reachX};
        float[] hy = {c.hud.fpsY, c.hud.coordsY, c.hud.armorY, c.hud.potionsY, c.hud.keystrokesY, c.hud.cpsLeftY, c.hud.cpsRightY, c.hud.pingY, c.hud.directionY, c.hud.biomeY, c.hud.clockY, c.hud.sessionY, c.hud.memoryY, c.hud.serverY, c.hud.itemY, c.hud.comboY, c.hud.reachY};
        System.arraycopy(hx, 0, hudX, 0, 17);
        System.arraycopy(hy, 0, hudY, 0, 17);
        for (int i = 0; i < 17; i++) {
            float s = i < c.hud.elScale.length ? c.hud.elScale[i] : 1f;
            hudElScale[i] = s <= 0f ? 1f : s;
        }

        auraActive = c.aura.enabled;
        auraMain = c.aura.mainEnabled;
        auraMainStyle = c.aura.mainStyle;
        auraMainColor = c.aura.mainColor;
        auraMainSize = c.aura.mainSize;
        auraMainSpeed = c.aura.mainSpeed;
        auraMainOpacity = c.aura.mainOpacity;
        auraOff = c.aura.offEnabled;
        auraOffStyle = c.aura.offStyle;
        auraOffColor = c.aura.offColor;
        auraOffSize = c.aura.offSize;
        auraOffSpeed = c.aura.offSpeed;
        auraOffOpacity = c.aura.offOpacity;

        zoomKeyEnabled = c.utility.zoomEnabled;
        toggleSprint = c.utility.enabled && c.utility.toggleSprint;
        toggleSneak = c.utility.enabled && c.utility.toggleSneak;
        screenshotHelper = c.utility.screenshotHelper;

        itemPhysics = c.itemPhysics.enabled;
        chatActive = c.chat.enabled;
        chatColorEnabled = c.chat.colorEnabled;
        chatColor = c.chat.color;
        chatScale = c.chat.scale;
        scoreboardHide = c.overlay.enabled && c.overlay.scoreboardHide;
        bossHide = c.overlay.enabled && c.overlay.bossHide;
        bossScale = c.overlay.bossScale;
        nameTagsActive = c.nameTags.enabled;
        nameTagHide = c.nameTags.enabled && c.nameTags.hide;
        nameTagColorEnabled = c.nameTags.enabled && c.nameTags.colorEnabled;
        nameTagColor = c.nameTags.color;
        hurtCamOff = c.hurtCam.enabled;
        weather = c.timeWeather.enabled ? c.timeWeather.weather : 0;

        accent = c.accent | 0xFF000000;

        // Without a valid license every feature is off. Configuration is untouched.
        if (!dev.kaleido.license.License.isLicensed()) {
            skyActive = false;
            timeOverride = false;
            fogActive = false;
            fogHeightOn = false;
            skyMoonLock = false;
            biomeParticles = false;
            outlineActive = false;
            crosshairActive = false;
            hitActive = false;
            trailsActive = false;
            ambientActive = false;
            gradeActive = false;
            zoomEnabled = false;
            zoomHeld = false;
            zoomCurrent = 1.0f;
            vmActive = false;
            reduceEquip = false;
            reduceEat = false;
            hudActive = false;
            hudFps = false;
            hudCoords = false;
            hudArmor = false;
            hudPotions = false;
            hudKeystrokes = false;
            hudCpsLeft = false;
            hudCpsRight = false;
            hudPing = false;
            hudDirection = false;
            hudBiome = false;
            hudClock = false;
            hudSession = false;
            hudMemory = false;
            hudServer = false;
            hudItem = false;
            hudCombo = false;
            hudReach = false;
            auraActive = false;
            auraMain = false;
            auraOff = false;
            zoomKeyEnabled = false;
            toggleSprint = false;
            toggleSneak = false;
            screenshotHelper = false;
            itemPhysics = false;
            chatActive = false;
            chatColorEnabled = false;
            scoreboardHide = false;
            bossHide = false;
            nameTagsActive = false;
            nameTagHide = false;
            nameTagColorEnabled = false;
            hurtCamOff = false;
            weather = 0;
        }
        dev.kaleido.render.SkyLayers.settingsChanged();
    }

    private static long lastZoomNanos;

    /** Smoothly eases the zoom factor toward its target. Call once per tick and per frame. */
    public static void updateZoom() {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastZoomNanos) / 1_000_000_000.0f);
        lastZoomNanos = now;
        if (dt <= 0.0f) return;
        if (!zoomEnabled) zoomCurrent = 1.0f;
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
