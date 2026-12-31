package dev.kaleido.ui;

import dev.kaleido.HudData;
import dev.kaleido.State;
//? if <26.3 {
/*import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
*///?} else {
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
//?}
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/**
 * Live preview canvas for the menu. In a world it shows the real game frame (the world and the
 * first person hand, copied from the main render target), with the real HUD, crosshair, chat
 * and hand aura renderers drawn on top. On the title screen, and for the Day/Night and Compare
 * buttons and the Hurt Cam mod, it falls back to a drawn scene that uses the same sky maths,
 * hand aura and HUD renderers as the game.
 */
public final class Preview {
    public static final String[] ITEM_NAMES = {"Sword", "Pickaxe", "Apple", "Block"};
    private static final String[][] ITEMS = {
            { // sword
                    ".........aa.",
                    "........aa..",
                    ".......aa...",
                    "......aa....",
                    ".....aa.....",
                    "....aa......",
                    ".b.aa.......",
                    "..ba........",
                    ".b.b........",
                    "b...b.......",
                    "............",
                    "............"},
            { // pickaxe
                    "............",
                    "...aaaaaa...",
                    "..a......a..",
                    "..b......a..",
                    "...b....a...",
                    "....b..a....",
                    ".....bb.....",
                    ".....bb.....",
                    ".....b......",
                    ".....b......",
                    ".....b......",
                    "............"},
            { // apple
                    "............",
                    "......b.....",
                    ".....b......",
                    "..aaaaaa....",
                    ".aaaaaaaa...",
                    "aaaaaaaaaa..",
                    "aaaaaaaaaa..",
                    "aaaaaaaaaa..",
                    ".aaaaaaaa...",
                    "..aaaa......",
                    "............",
                    "............"},
            { // block
                    "............",
                    "....aaaa....",
                    "...aaaaaa...",
                    "..aaaaaaaa..",
                    ".aaaaaaaaaa.",
                    "aaaaaaaaaaaa",
                    ".bbbbbbbbbb.",
                    "bbbbbbbbbbbb",
                    "bbbbbbbbbbbb",
                    "bbbbbbbbbbbb",
                    "............",
                    "............"}
    };

    public float yaw = 0f;        // drag rotation in degrees
    public float zoom = 1f;       // 0.8 .. 1.5
    public boolean night = false;
    public int item = 0;
    public boolean compare = false;
    /** Position of the before/after slider line (0.15 .. 0.85 of the canvas width). */
    public float split = 0.5f;

    public void setSplitFromX(double mx, int x, int w) {
        if (w <= 0) return;
        split = Mth.clamp((float) ((mx - x) / w), 0.15f, 0.85f);
    }

    public void resetView() {
        yaw = 0f;
        zoom = 1f;
    }

    public void drag(float dx) {
        yaw = Mth.clamp(yaw + dx * 1.4f, -55f, 55f);
    }

    public void scroll(double dy) {
        zoom = Mth.clamp(zoom + (float) dy * 0.08f, 0.8f, 1.5f);
    }

    public void cycleItem(int dir) {
        item = (item + dir + ITEM_NAMES.length) % ITEM_NAMES.length;
    }

    /** Canvas pixel inside the preview for the main hand item. */
    public static int[] handHit(float h) {
        return new int[]{0, 0};
    }

    // ------------------------------------------------------------------ entry

    /** True when this mod's preview should use the real game frame (if one is available). */
    public boolean worldWanted(String modId) {
        if (compare || night) return false;
        return !"hurtCam".equals(modId);
    }

    /** True when the preview is drawing the real game frame right now. */
    public boolean showingWorld(Minecraft mc, String modId) {
        return worldWanted(modId) && mc.level != null && mc.player != null && PreviewWorld.usable();
    }

    /** Renders the preview canvas at (x, y, w, h) for the given mod. */
    public void render(Draw d, String modId, int x, int y, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        float t = (System.currentTimeMillis() % 600000L) / 1000f;
        if (showingWorld(mc, modId)) {
            d.scissor(x, y, x + w, y + h);
            worldScene(d, mc, modId, x, y, w, h);
            d.unscissor();
            return;
        }
        if (compare) {
            int half = Mth.clamp(Math.round(w * split), 8, Math.max(8, w - 8));
            d.scissor(x, y, x + half, y + h);
            drawScene(d, mc, modId, x, y, w, h, t, true);
            d.unscissor();
            d.scissor(x + half, y, x + w, y + h);
            drawScene(d, mc, modId, x, y, w, h, t, false);
            d.unscissor();
            d.scissor(x, y, x + w, y + h);
            d.pushMatrix();
            d.translate(x, y);
            // before | after slider: 1px line with a small grab handle
            d.fill(half - 1, 0, half + 1, h, 0xCCFFFFFF);
            d.fill(half - 3, h / 2 - 9, half + 3, h / 2 + 9, 0xFFE7E9EE);
            d.fill(half - 1, h / 2 - 5, half + 1, h / 2 - 1, 0xFF0B0D11);
            d.fill(half - 1, h / 2 + 1, half + 1, h / 2 + 5, 0xFF0B0D11);
            d.popMatrix();
            d.unscissor();
        } else {
            d.scissor(x, y, x + w, y + h);
            drawScene(d, mc, modId, x, y, w, h, t, false);
            d.unscissor();
        }
    }

    private void drawScene(Draw d, Minecraft mc, String modId, int x, int y, int w, int h, float t, boolean before) {
        d.pushMatrix();
        d.translate(x, y);
        scene(d, mc, modId, w, h, t, before);
        d.popMatrix();
    }

    // ------------------------------------------------------------------ real world frame

    /** Draws the captured game frame cropped for the canvas, then the mod overlays on top. */
    private void worldScene(Draw d, Minecraft mc, String modId, int x, int y, int w, int h) {
        GpuTextureView view = PreviewWorld.view();
        GpuSampler sampler = PreviewWorld.sampler();
        int tw = PreviewWorld.width(), th = PreviewWorld.height();
        if (view == null || sampler == null || tw <= 0 || th <= 0) return;
        // cover the canvas with the source frame, then apply zoom and horizontal pan (drag)
        float aspect = w / (float) h;
        float srcW = tw, srcH = th;
        if (tw / (float) th > aspect) srcW = th * aspect;
        else srcH = tw / aspect;
        float z = Mth.clamp(zoom, 0.8f, 1.5f);
        srcW = Math.min(tw, srcW / z);
        srcH = Math.min(th, srcH / z);
        float cx = tw / 2f + (-yaw / 55f) * 0.24f * tw;
        float cy = th / 2f;
        float sx0 = Mth.clamp(cx - srcW / 2f, 0f, tw - srcW);
        float sy0 = Mth.clamp(cy - srcH / 2f, 0f, th - srcH);
        d.fill(x, y, x + w, y + h, 0xFF000000);
        d.texture(view, sampler, x, y, x + w, y + h, sx0 / tw, (sx0 + srcW) / tw, sy0 / th, (sy0 + srcH) / th);
        d.pushMatrix();
        d.translate(x, y);
        worldOverlay(d, mc, modId, w, h);
        d.popMatrix();
    }

    /** Overlays drawn on top of the real frame (the frame itself has no HUD and no crosshair). */
    private void worldOverlay(Draw d, Minecraft mc, String modId, int w, int h) {
        float t = (System.currentTimeMillis() % 600000L) / 1000f;
        switch (modId == null ? "" : modId) {
            case "aura", "viewModel", "screenshots", "move" -> auraOverlay(d, w, h, t);
            case "effects", "zoom" -> {
                if (State.gradeActive) {
                    d.fill(0, 0, w, h, Draw.withAlpha(State.gradeTint | 0xFF000000, State.gradeStrength));
                    float v = State.gradeVignette;
                    if (v > 0.01f) {
                        int edge = Math.round(Math.min(w, h) * 0.3f * v + 4);
                        int dark = Draw.withAlpha(0xFF000000, 0.55f * v);
                        d.gradient(0, 0, w, edge, dark, 0);
                        d.gradient(0, h - edge, w, h, 0, dark);
                        d.gradient(0, 0, edge, h, dark, 0);
                        d.gradient(w - edge, 0, w, h, 0, dark);
                    }
                }
            }
            case "target" -> {
                hitBurst(d, w / 2, h / 2, t);
                if (State.crosshairActive) Crosshair.draw(d, w / 2, h / 2);
                else vanillaCrosshair(d, w / 2, h / 2);
            }
            case "hud" -> {
                if (State.hudActive) drawHudElements(d, mc, w, h, 0.75f);
            }
            case "chat" -> chatLinesFor(d, w, h, false);
            case "overlay" -> drawBossBoard(d, w, h, false);
            case "nameTags" -> drawNameTagDemo(d, w, h, false);
            case "itemPhysics" -> drawItemDemo(d, w, h, t, false);
            default -> {}
        }
    }

    /** Hand aura around the real first person hands, at the same relative anchors as in game. */
    private void auraOverlay(Draw d, int w, int h, float t) {
        if (!State.auraActive) return;
        float sf = h / 360f;
        float sc = Math.max(0.4f, sf);
        if (State.auraMain) {
            HandAura.draw(d, w - 62f * sf + (State.vmActive ? State.vmMainX * 90f * sf : 0f), h - 92f * sf - (State.vmActive ? State.vmMainY * 90f * sf : 0f), sc * HandAura.mainScale(), t,
                    State.auraMainStyle, State.auraMainColor, State.auraMainSize, State.auraMainSpeed, State.auraMainOpacity);
        }
        if (State.auraOff) {
            HandAura.draw(d, 62f * sf + (State.vmActive ? State.vmOffX * 90f * sf : 0f), h - 92f * sf - (State.vmActive ? State.vmOffY * 90f * sf : 0f), sc * HandAura.offScale(), t,
                    State.auraOffStyle, State.auraOffColor, State.auraOffSize, State.auraOffSpeed, State.auraOffOpacity);
        }
    }

    private void scene(Draw d, Minecraft mc, String modId, int w, int h, float t, boolean before) {
        switch (modId == null ? "" : modId) {
            case "aura", "viewModel", "screenshots", "move" -> handScene(d, w, h, t, before);
            case "sky", "timeWeather", "fog", "effects", "zoom" -> skyScene(d, w, h, modId, before);
            case "target" -> targetScene(d, mc, w, h, t, before);
            case "hud" -> hudScene(d, mc, w, h, before);
            case "chat" -> chatScene(d, w, h, before);
            case "overlay" -> overlayScene(d, w, h, before);
            case "nameTags" -> nameTagScene(d, w, h, before);
            case "hurtCam" -> tiltScene(d, w, h, t, before);
            case "itemPhysics" -> itemScene(d, w, h, t, before);
            default -> handScene(d, w, h, t, before);
        }
    }

    // ------------------------------------------------------------------ sky

    private void skyScene(Draw d, int w, int h, String modId, boolean before) {
        float zoomFactor = 1f;
        if (!before && "zoom".equals(modId) && State.zoomKeyEnabled) {
            zoomFactor = Mth.clamp(1f + (1f / State.zoomFov - 1f) * 0.3f, 1f, 1.9f) * zoom;
        }
        d.pushMatrix();
        if (zoomFactor != 1f) {
            d.translate(w / 2f, h / 2f);
            d.scale(zoomFactor, zoomFactor);
            d.translate(-w / 2f, -h / 2f);
        }
        drawSky(d, w, h, before, true);
        // ground strip
        int gy = Math.round(h * 0.70f);
        d.fill(-w, gy, w * 2, h * 2, before ? 0xFF5E8F3C : 0xFF4E7A34);
        d.fill(-w, gy, w * 2, gy + 2, before ? 0xFF74A84C : 0xFF638F40);
        if (!before) {
            if (State.gradeActive) {
                d.fill(-w, -h, w * 2, h * 2, Draw.withAlpha(State.gradeTint | 0xFF000000, State.gradeStrength));
                float v = State.gradeVignette;
                if (v > 0.01f) {
                    int edge = Math.round(Math.min(w, h) * 0.3f * v + 4);
                    int dark = Draw.withAlpha(0xFF000000, 0.55f * v);
                    d.gradient(0, 0, w, edge, dark, 0);
                    d.gradient(0, h - edge, w, h, 0, dark);
                    d.gradient(0, 0, edge, h, dark, 0);
                    d.gradient(w - edge, 0, w, h, 0, dark);
                }
            }
        }
        d.popMatrix();
    }

    private void drawSky(Draw d, int w, int h, boolean before, boolean stars) {
        boolean custom = !before && State.skyActive;
        boolean useNight = night;
        float sunHeight;
        if (useNight) sunHeight = -0.85f;
        else if (!before && State.timeOverride) sunHeight = (float) Math.cos(State.skyTime * Math.PI * 2.0);
        else sunHeight = 0.45f;

        int top, bottom;
        if (custom) {
            int c0 = SkyMath.skyColor(Mth.clamp(sunHeight + 0.35f, -1f, 1f));
            int c1 = SkyMath.skyColor(Mth.clamp(sunHeight - 0.35f, -1f, 1f));
            float sb = SkyMath.starBrightness(sunHeight);
            top = SkyMath.tintWithStars(c0, sunHeight, sb);
            bottom = SkyMath.tintWithStars(c1, sunHeight, sb);
        } else if (useNight) {
            top = 0xFF090D1C;
            bottom = 0xFF1A2440;
        } else {
            top = 0xFF6C97E8;
            bottom = 0xFFAFC8F2;
        }
        d.gradient(0, 0, w, h, top, bottom);

        // horizon glow (custom sky) or fog tint
        if (custom) {
            int glow = SkyMath.glowColor(sunHeight, 0f);
            int gy = Math.round(h * 0.62f);
            d.gradient(0, gy - Math.round(h * 0.30f), w, gy, 0, State.alpha(glow, State.a(glow) * 0.8f));
        }
        if (!before && State.fogActive) {
            int fy = h - Math.round(h * 0.38f);
            d.gradient(0, fy, w, h, 0, Draw.withAlpha(State.fogColor | 0xFF000000, Mth.clamp(State.fogStrength, 0f, 1f) * 0.85f));
        }

        // stars
        float sb = useNight ? 1f : (custom ? SkyMath.starBrightness(sunHeight) : 0f);
        float density = custom ? State.skyStarDensity : 1f;
        if (stars && sb > 0.05f && density > 0.05f) {
            int col = custom ? State.skyStarColor : 0xFFFFFFFF;
            int count = Math.round(46 * density * sb);
            for (int i = 0; i < count; i++) {
                float fx = frac(i * 0.7548777f + 0.13f);
                float fy = frac(i * 0.5698403f + 0.37f);
                int sx = Math.round(fx * w);
                int sy = Math.round(fy * h * 0.62f);
                int a = (int) (255 * sb * (i % 3 == 0 ? 0.95f : 0.55f));
                d.fill(sx, sy, sx + 1, sy + 1, Draw.withAlpha(col, a / 255f));
            }
        }

        // aurora
        if (custom && State.skyAurora > 0.01f) {
            HudRenderer.drawAurora(d, 0, 0, w, h);
        }

        // sun / moon as a crisp square, size follows the Sky settings
        float bodySize = useNight ? (custom ? State.skyMoonScale : 1f) : (custom ? State.skySunScale : 1f);
        int size = Math.max(5, Math.round(h * 0.11f * bodySize));
        float angle = (!before && State.timeOverride) ? State.skyTime * (float) (Math.PI * 2.0) : (useNight ? (float) Math.PI : (float) (Math.PI * 0.28));
        int cx = w / 2 + Math.round((float) Math.sin(angle) * w * 0.34f);
        int cy = Math.round(h * 0.40f - (float) Math.cos(angle) * h * 0.28f);
        if (cx > -size && cx < w + size) {
            int body = useNight ? 0xFFDCE4F2 : 0xFFFFD75E;
            int edge = useNight ? 0xFFB9C4D8 : 0xFFFFB938;
            d.fill(cx - size / 2, cy - size / 2, cx + size / 2, cy + size / 2, body);
            d.frame(cx - size / 2, cy - size / 2, size, size, edge);
        }
    }

    // ------------------------------------------------------------------ target

    private void targetScene(Draw d, Minecraft mc, int w, int h, float t, boolean before) {
        Minecraft m = mc;
        if (before) {
            drawSky(d, w, h, true, true);
            int gy = Math.round(h * 0.66f);
            d.fill(0, gy, w, h, 0xFF5E8F3C);
            int s = 30;
            int cx = w / 2, cy = Math.round(h * 0.52f);
            cube(d, cx, cy, s, 0f, 0, 0xB0000000, 0);
            vanillaCrosshair(d, cx, cy);
            return;
        }
        if (State.skyActive || State.timeOverride) drawSky(d, w, h, false, false);
        else d.gradient(0, 0, w, h, night ? 0xFF101830 : 0xFF6C97E8, night ? 0xFF1B2540 : 0xFFAFC8F2);
        int gy = Math.round(h * 0.66f);
        d.fill(0, gy, w, h, 0xFF4E7A34);
        d.fill(0, gy, w, gy + 2, 0xFF638F40);

        int s = 30;
        int cx = w / 2, cy = Math.round(h * 0.52f);
        // block outline colour + width from the Target settings
        if (State.outlineActive) {
            cube(d, cx, cy, s, yaw, Math.max(1, Math.round(State.outlineWidth)), State.outlineColor | 0xFF000000, 0xFF7A5F3E);
        } else {
            cube(d, cx, cy, s, yaw, 1, 0xE0000000, 0xFF7A5F3E);
        }

        // hit particles burst on the cube (deterministic, looping)
        hitBurst(d, cx, cy, t);

        // the real crosshair renderer, exactly as in game
        if (State.crosshairActive) {
            Crosshair.draw(d, cx, cy);
        } else {
            vanillaCrosshair(d, cx, cy);
        }
    }

    private static void hitBurst(Draw d, int cx, int cy, float t) {
        if (!State.hitActive) return;
        int n = Math.max(1, Math.round(State.hitCount));
        float phase = (t * 0.9f) % 1f;
        for (int i = 0; i < n; i++) {
            float ang = (float) (i * 2.39996);
            float dist = (6 + 22 * phase) * (0.6f + 0.4f * frac(i * 0.618f));
            int px = cx + Math.round((float) Math.cos(ang) * dist);
            int py = cy - 4 + Math.round((float) Math.sin(ang) * dist * 0.7f - phase * 8f);
            int ps = Math.max(1, Math.round(State.hitSize * 2.5f));
            int a = (int) (255 * (1f - phase));
            d.fill(px, py, px + ps, py + ps, Draw.withAlpha(State.hitColor | 0xFF000000, a / 255f));
        }
    }

    private static void vanillaCrosshair(Draw d, int cx, int cy) {
        for (int i = 0; i < 2; i++) {
            int col = i == 0 ? 0xC0000000 : 0xFFFFFFFF;
            int o = i == 0 ? 1 : 0;
            d.fill(cx - 4 - o, cy - 1 - o, cx + 5 + o, cy + 2 + o, 0x00000000);
            d.fill(cx - 1 - o, cy - 4 - o, cx + 2 + o, cy + 5 + o, 0x00000000);
            d.fill(cx - 4, cy - 1, cx - 1, cy + 1, col);
            d.fill(cx + 1, cy - 1, cx + 4, cy + 1, col);
            d.fill(cx - 1, cy - 4, cx + 1, cy - 1, col);
            d.fill(cx - 1, cy + 1, cx + 1, cy + 4, col);
        }
    }

    /** Small flat-shaded cube. Thickness of the outline frame is the outline width. */
    private static void cube(Draw d, int cx, int cy, int s, float yawDeg, int outline, int outlineCol, int faceCol) {
        int skew = Math.round(yawDeg * 0.12f);
        int half = s / 2;
        int topH = 8;
        // top face (skewed rows)
        for (int i = 0; i < topH; i++) {
            int shift = Math.round(skew * (1f - i / (float) topH));
            int y = cy - half - topH + i;
            d.fill(cx - half + shift, y, cx + half + shift, y + 1, 0xFF6F8F4A);
        }
        // front face
        d.fill(cx - half, cy - half, cx + half, cy + half, faceCol);
        // side highlight
        d.fill(cx + half - 5, cy - half, cx + half, cy + half, 0xFF6B5234);
        // outline
        if (outline > 0 && outlineCol != 0) {
            for (int i = 0; i < Math.min(outline, 5); i++) {
                d.frame(cx - half - i, cy - half + i, s + i * 2, s - i * 2, outlineCol);
            }
            // top edge of the top face follows the skew
            for (int i = 0; i < topH; i++) {
                int shift = Math.round(skew * (1f - i / (float) topH));
                int y = cy - half - topH + i;
                d.fill(cx - half + shift, y, cx + half + shift, y + 1, i == 0 ? outlineCol : 0xFF6F8F4A);
            }
            d.fill(cx - half + Math.round(skew), cy - half - 1, cx - half + Math.round(skew) + 1, cy - half, outlineCol);
            d.fill(cx + half + Math.round(skew) - 1, cy - half - 1, cx + half + Math.round(skew), cy - half, outlineCol);
        }
    }

    // ------------------------------------------------------------------ hand

    private void handScene(Draw d, int w, int h, float t, boolean before) {
        // backdrop: vanilla sky or the custom sky, then ground
        if (!before && (State.skyActive || State.timeOverride)) drawSky(d, w, h, false, true);
        else d.gradient(0, 0, w, h, night ? 0xFF101830 : 0xFF6C97E8, night ? 0xFF1B2540 : 0xFFAFC8F2);
        int gy = Math.round(h * 0.64f);
        d.fill(0, gy, w, h, before ? 0xFF5E8F3C : 0xFF4E7A34);
        d.fill(0, gy, w, gy + 2, before ? 0xFF74A84C : 0xFF638F40);

        boolean vm = !before && State.vmActive;
        float z = zoom;
        float mainX = w - 46 * z + (vm ? State.vmMainX * 46f : 0f) + yaw * 0.2f;
        float mainY = h - 4 + (vm ? State.vmMainY * 46f : 0f);
        float mainS = (vm ? State.vmMainScale : 1f) * z;
        float mainRot = vm ? State.vmMainRotZ : 0f;
        float offX = 26 * z + (vm ? State.vmOffX * 46f : 0f) + yaw * 0.2f;
        float offY = h - 2 + (vm ? State.vmOffY * 46f : 0f);
        float offS = (vm ? State.vmOffScale : 1f) * z;
        float offRot = vm ? State.vmOffRotZ : 0f;

        // aura (the same particle renderer as in game)
        if (!before && State.auraActive) {
            float at = (System.currentTimeMillis() % 600000L) / 1000f;
            if (State.auraMain) {
                HandAura.draw(d, mainX + 4 * z, mainY - 36 * z, 0.62f * z, at, State.auraMainStyle, State.auraMainColor, State.auraMainSize, State.auraMainSpeed, State.auraMainOpacity);
            }
            if (State.auraOff) {
                HandAura.draw(d, offX + 2 * z, offY - 28 * z, 0.52f * z, at, State.auraOffStyle, State.auraOffColor, State.auraOffSize, State.auraOffSpeed, State.auraOffOpacity);
            }
        }

        // off hand arm
        d.pushMatrix();
        d.translate(offX, offY);
        d.rotate((float) Math.toRadians(offRot + 12f));
        d.scale(offS * 0.8f, offS * 0.8f);
        d.fill(-10, -24, 24, 26, 0xFF343A46);
        d.frame(-10, -24, 24, 26, 0xFF1D2129);
        d.fill(-8, -34, 20, 10, 0xFFCFA07A);
        d.frame(-8, -34, 20, 10, 0xFF7A5236);
        d.popMatrix();

        // main hand arm + held item
        d.pushMatrix();
        d.translate(mainX, mainY);
        d.rotate((float) Math.toRadians(mainRot - 14f));
        d.scale(mainS, mainS);
        d.fill(-9, -30, 26, 32, 0xFF3A4150);
        d.frame(-9, -30, 26, 32, 0xFF1C2028);
        d.fill(-7, -42, 22, 12, 0xFFD6A276);
        d.frame(-7, -42, 22, 12, 0xFF7A5236);
        float tilt = vm ? State.vmMainRotX * 0.25f : 0f;
        float yawShift = vm ? State.vmMainRotY * 0.2f : 0f;
        drawArt(d, ITEMS[item], Math.round(1 + yawShift), Math.round(-70 + tilt), 2,
                item == 2 ? 0xFFE0483E : 0xFFD5DCE6, item == 2 ? 0xFF6B4A2E : 0xFF7A5A3A);
        d.popMatrix();
    }

    private static void drawArt(Draw d, String[] rows, int x, int y, int px, int colA, int colB) {
        for (int r = 0; r < rows.length; r++) {
            String row = rows[r];
            for (int c = 0; c < row.length(); c++) {
                char ch = row.charAt(c);
                if (ch == '.') continue;
                int col = ch == 'a' ? colA : colB;
                d.fill(x + c * px, y + r * px, x + (c + 1) * px, y + (r + 1) * px, col);
            }
        }
    }

    // ------------------------------------------------------------------ hud

    private void hudScene(Draw d, Minecraft mc, int w, int h, boolean before) {
        d.gradient(0, 0, w, h, night ? 0xFF141C30 : 0xFF5C82C8, night ? 0xFF1D2740 : 0xFF8FAAD6);
        int gy = Math.round(h * 0.62f);
        d.fill(0, gy, w, h, 0xFF44682E);
        if (before || !State.hudActive) return;
        drawHudElements(d, mc, w, h, 0.75f);
    }

    /** The real HUD widget renderer, laid out in two columns inside a w x h area. */
    private static void drawHudElements(Draw d, Minecraft mc, int w, int h, float s) {
        int colX = 4, y = 4;
        int colW = Math.round(w * 0.5f);
        for (int id = 0; id < HudRenderer.ELEMENT_COUNT; id++) {
            if (!HudRenderer.elementEnabled(id)) continue;
            int[] sz = HudRenderer.size(d, mc, id);
            int ew = Math.round(sz[0] * s), eh = Math.round(sz[1] * s);
            if (y + eh > h - 4) {
                colX += colW;
                y = 4;
            }
            if (colX + ew > w - 2) break;
            HudRenderer.drawElement(d, mc, id, colX, y, s);
            y += eh + 3;
        }
    }

    // ------------------------------------------------------------------ chat / overlays / tags

    private void chatScene(Draw d, int w, int h, boolean before) {
        d.gradient(0, 0, w, h, night ? 0xFF141C30 : 0xFF5C82C8, night ? 0xFF1D2740 : 0xFF8FAAD6);
        int gy = Math.round(h * 0.62f);
        d.fill(0, gy, w, h, 0xFF44682E);
        chatLinesFor(d, w, h, before);
    }

    private static void chatLinesFor(Draw d, int w, int h, boolean before) {
        if (before || !State.chatActive) {
            chatLines(d, w, h, 1f, false, 0xFFFFFFFF);
            return;
        }
        int col = State.chatColorEnabled ? (State.chatColor | 0xFF000000) : 0xFFFFFFFF;
        chatLines(d, w, h, State.chatScale, true, col);
    }

    private static void chatLines(Draw d, int w, int h, float scale, boolean bg, int col) {
        String[] lines = {"Steve joined the game", "Alex: nice view", "Kaleido preview"};
        int lh = Math.round(10 * scale);
        int blockH = lines.length * lh + 2;
        int by = h - blockH - 4;
        if (bg) {
            d.fill(0, by - 1, w, by + blockH, 0x60000000);
        }
        d.pushMatrix();
        d.translate(2, by);
        d.scale(scale, scale);
        for (int i = 0; i < lines.length; i++) {
            d.textOver(lines[i], 0, i * 10, col);
        }
        d.popMatrix();
    }

    private void overlayScene(Draw d, int w, int h, boolean before) {
        d.gradient(0, 0, w, h, night ? 0xFF141C30 : 0xFF5C82C8, night ? 0xFF1D2740 : 0xFF8FAAD6);
        int gy = Math.round(h * 0.62f);
        d.fill(0, gy, w, h, 0xFF44682E);
        drawBossBoard(d, w, h, before);
    }

    private static void drawBossBoard(Draw d, int w, int h, boolean before) {
        boolean hideBoard = !before && State.scoreboardHide;
        boolean hideBoss = !before && State.bossHide;
        float bs = before ? 1f : State.bossScale;

        // boss bar at the top, scaled about the top centre
        if (!hideBoss) {
            int bw = Math.round(110 * bs), bh = Math.max(4, Math.round(6 * bs));
            int bx = w / 2 - bw / 2, by = 8;
            d.fill(bx - 1, by - 1, bx + bw + 1, by + bh + 1, 0xCC000000);
            d.fill(bx, by, bx + Math.round(bw * (before ? 0.55f : 0.55f)), by + bh, 0xFFB04A9E);
            d.textCentered(before ? "Boss" : "Boss", w / 2, by + bh + 4, 0xFFFFFFFF);
        }
        // scoreboard sidebar
        if (!hideBoard) {
            int sw = 74, sh = 52;
            int sx = w - sw - 4, sy = 10;
            d.fill(sx, sy, sx + sw, sy + sh, 0x90000000);
            d.text("KALEIDO", sx + 4, sy + 3, State.accent);
            String[] rows = {"Diamond 12", "Mode Survival", "Ping 24 ms", "World Day 3"};
            for (int i = 0; i < rows.length; i++) {
                d.textOver(rows[i], sx + 4, sy + 15 + i * 9, 0xFFE9EBEF);
            }
        }
    }

    private void nameTagScene(Draw d, int w, int h, boolean before) {
        d.gradient(0, 0, w, h, night ? 0xFF141C30 : 0xFF5C82C8, night ? 0xFF1D2740 : 0xFF8FAAD6);
        int gy = Math.round(h * 0.62f);
        d.fill(0, gy, w, h, 0xFF44682E);
        drawNameTagDemo(d, w, h, before);
    }

    private static void drawNameTagDemo(Draw d, int w, int h, boolean before) {
        // a simple player figure
        int cx = w / 2, fy = Math.round(h * 0.56f);
        d.fill(cx - 8, fy, cx + 8, fy + 24, 0xFF3D7FB8);      // body
        d.fill(cx - 6, fy - 12, cx + 6, fy, 0xFFC9976B);       // head
        d.fill(cx - 6, fy - 13, cx + 6, fy - 10, 0xFF4A3324);  // hair
        d.fill(cx - 9, fy + 24, cx - 1, fy + 34, 0xFF2F3C52);  // legs
        d.fill(cx + 1, fy + 24, cx + 9, fy + 34, 0xFF2F3C52);
        boolean hide = !before && State.nameTagHide;
        if (hide) return;
        int col = (!before && State.nameTagColorEnabled) ? (State.nameTagColor | 0xFF000000) : 0xFFFFFFFF;
        String name = "Steve";
        int tw = d.textWidth(name);
        int tx = cx - tw / 2, ty = fy - 24;
        d.fill(tx - 2, ty - 2, tx + tw + 2, ty + 10, 0x55000000);
        d.text(name, tx, ty, col);
    }

    private void tiltScene(Draw d, int w, int h, float t, boolean before) {
        d.gradient(0, 0, w, h, 0xFF5783D6, 0xFF9DB9E8);
        boolean smooth = !before && State.hurtCamOff;
        float tilt = smooth ? 0f : (float) (Math.sin(t * 6.0) * 10.0);
        d.pushMatrix();
        d.translate(w / 2f, h / 2f);
        d.rotate((float) Math.toRadians(tilt));
        d.fill(-w, 0, w, h, 0xFF44682E);
        d.fill(-w, 0, w, 2, 0xFF5E8F3C);
        // a few blocks sitting on the horizon so the tilt is visible
        int[] xs = {-46, -30, -10, 18, 40};
        int[] hs = {10, 16, 8, 14, 9};
        for (int i = 0; i < xs.length; i++) {
            d.fill(xs[i], -hs[i], xs[i] + 9, 0, i % 2 == 0 ? 0xFF6B5234 : 0xFF7A5F3E);
            d.fill(xs[i], -hs[i] - 2, xs[i] + 9, -hs[i], 0xFF5B8A3A);
        }
        d.popMatrix();
        if (!smooth) {
            d.fill(0, 0, w, h, 0x22FF0000);
        }
    }

    private void itemScene(Draw d, int w, int h, float t, boolean before) {
        d.gradient(0, 0, w, h, night ? 0xFF141C30 : 0xFF5C82C8, night ? 0xFF1D2740 : 0xFF8FAAD6);
        int gy = Math.round(h * 0.66f);
        d.fill(0, gy, w, h, 0xFF44682E);
        drawItemDemo(d, w, h, t, before);
    }

    private static void drawItemDemo(Draw d, int w, int h, float t, boolean before) {
        boolean still = !before && State.itemPhysics;
        float bob = still ? 0f : (float) (Math.sin(t * 2.4) * 3.0);
        float spin = still ? 0f : ((t * 90f) % 360f);
        int cx = w / 2 + Math.round((float) Math.sin(Math.toRadians(spin)) * 10f);
        int cy = Math.round(h * 0.56f + bob);
        cube(d, cx, cy, 20, spin % 60f - 30f, 1, 0xB0000000, 0xFF7A5F3E);
    }

    private static float frac(float v) {
        return v - (float) Math.floor(v);
    }
}
