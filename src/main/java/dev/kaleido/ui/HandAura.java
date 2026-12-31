package dev.kaleido.ui;

import dev.kaleido.State;

/**
 * Hand aura particle field. This is the one renderer used both in game (HudRenderer draws it over
 * the first person view) and in the menu live preview, so the preview shows the real effect.
 * Particles are deterministic functions of time, so they look the same every frame on every machine.
 */
public final class HandAura {
    private HandAura() {}

    public static final String[] STYLE_IDS = {"embers", "orbit", "motes"};
    public static final String[] STYLE_NAMES = {"Embers", "Orbit", "Motes"};
    private static final int COUNT = 30;

    /**
     * Draws one hand aura around the anchor point (ax, ay) in the current Draw coordinates.
     * style: 0 Embers (rising sparks), 1 Orbit (ring around the hand), 2 Motes (slow floating dust).
     */
    public static void draw(Draw d, float ax, float ay, float scale, float t, int style, int color, float size, float speed, float opacity) {
        if (opacity <= 0.01f || size <= 0.01f || speed <= 0.01f) return;
        int rgb = color & 0xFFFFFF;
        float sc = scale;
        for (int i = 0; i < COUNT; i++) {
            float p = frac(i * 0.618034f);
            float q = frac(i * 0.381966f + 0.17f);
            float s = 0.7f + p * 0.9f;
            float px, py, alpha, ps;
            if (style == 1) {
                // Orbit: ellipses around the hand, brighter on the front (lower) half
                float ang = t * 1.7f * speed * s + p * 6.2832f;
                float rx = (26f + 16f * q) * size;
                float ry = (14f + 10f * q) * size;
                px = ax + (float) Math.cos(ang) * rx;
                py = ay + (float) Math.sin(ang) * ry - 6f * size;
                float depth = 0.5f + 0.5f * (float) Math.sin(ang);
                alpha = opacity * (0.3f + 0.7f * depth);
                ps = (1.8f + 1.6f * depth) * sc;
            } else if (style == 2) {
                // Motes: slow drifting dust with a twinkle
                float life = frac(t * 0.10f * speed * s + p);
                px = ax + (float) Math.sin(t * 0.7f * speed + p * 6.2832f) * 24f * size + (q - 0.5f) * 46f * size;
                py = ay + 16f * size - life * 62f * size;
                float twinkle = (float) Math.abs(Math.sin(t * 1.2f * speed * s + p * 9.0f));
                alpha = opacity * (0.2f + 0.8f * twinkle) * (1f - life * 0.75f);
                ps = (1.8f + 1.4f * q) * sc;
            } else {
                // Embers: sparks rising and swaying
                float life = frac(t * 0.30f * speed * s + p);
                px = ax + (float) Math.sin(life * 5.0f + q * 6.2832f) * (8f + 14f * q) * size + (q - 0.5f) * 32f * size;
                py = ay + 18f * size - life * 66f * size;
                alpha = opacity * (1f - life) * (0.5f + 0.5f * (float) Math.sin(life * 3.1416f));
                ps = (1.8f + 1.8f * q) * sc;
            }
            int a = (int) (Math.max(0f, Math.min(1f, alpha)) * 255f + 0.5f);
            if (a < 6) continue;
            int sz = Math.max(1, Math.round(ps));
            int x = Math.round(px);
            int y = Math.round(py);
            d.fill(x, y, x + sz, y + sz, (a << 24) | rgb);
        }
    }

    private static float frac(float v) {
        return v - (float) Math.floor(v);
    }

    // ------------------------------------------------------------------ anchors (HUD coordinates)

    /** Anchor in GUI pixels for the main hand, follows the view model offsets and scale. */
    public static float mainX(int guiW) {
        return guiW - 62f + (State.vmActive ? State.vmMainX * 90f : 0f);
    }

    public static float mainY(int guiH) {
        return guiH - 92f - (State.vmActive ? State.vmMainY * 90f : 0f);
    }

    public static float offX() {
        return 62f + (State.vmActive ? State.vmOffX * 90f : 0f);
    }

    public static float offY(int guiH) {
        return guiH - 92f - (State.vmActive ? State.vmOffY * 90f : 0f);
    }

    public static float mainScale() {
        return State.vmActive ? State.vmMainScale : 1f;
    }

    public static float offScale() {
        return State.vmActive ? State.vmOffScale : 1f;
    }

    /** Draws both hand auras for the in-game HUD overlay. */
    public static void drawInGame(Draw d, float t) {
        if (!State.auraActive) return;
        int w = d.width(), h = d.height();
        if (State.auraMain) {
            draw(d, mainX(w), mainY(h), mainScale(), t, State.auraMainStyle, State.auraMainColor, State.auraMainSize, State.auraMainSpeed, State.auraMainOpacity);
        }
        if (State.auraOff) {
            draw(d, offX(), offY(h), offScale(), t, State.auraOffStyle, State.auraOffColor, State.auraOffSize, State.auraOffSpeed, State.auraOffOpacity);
        }
    }
}
