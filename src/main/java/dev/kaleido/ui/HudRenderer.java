package dev.kaleido.ui;

import dev.kaleido.Config;
import dev.kaleido.HudData;
import dev.kaleido.State;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffectInstance;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Draws the HUD widgets, the hand aura, the custom crosshair and the colour-grading overlay.
 * Every widget is also drawn by the menu preview through the same element renderer.
 * Flat surfaces, 1px borders, square corners, no raw OpenGL.
 */
public final class HudRenderer {
    private HudRenderer() {}

    public static final int EL_FPS = 0, EL_COORDS = 1, EL_ARMOR = 2, EL_POTIONS = 3, EL_KEYSTROKES = 4,
            EL_CPS_LEFT = 5, EL_CPS_RIGHT = 6, EL_PING = 7, EL_DIRECTION = 8, EL_BIOME = 9, EL_CLOCK = 10,
            EL_SESSION = 11, EL_MEMORY = 12, EL_SERVER = 13, EL_ITEM = 14, EL_COMBO = 15, EL_REACH = 16;
    public static final int ELEMENT_COUNT = 17;

    public static final String[] ELEMENT_NAMES = {
            "FPS", "Coordinates", "Armor", "Potion Effects", "Keystrokes",
            "CPS Left", "CPS Right", "Ping", "Direction", "Biome", "Clock",
            "Session Timer", "Memory", "Server", "Item Counter", "Combo", "Reach"
    };

    public static final int TEXT = 0xFFE9EBEF;
    public static final int VALUE = 0xFFF4F5F7;
    public static final int DIM = 0xFF9AA1AC;
    public static final int PANEL_BG = 0xB60B0D11;
    public static final int PANEL_BORDER = 0xFF24272E;
    private static final int ROW_H = 14;
    private static final DateTimeFormatter HHMM = DateTimeFormatter.ofPattern("HH:mm");

    public static String elementName(int id) {
        return ELEMENT_NAMES[id];
    }

    public static boolean elementEnabled(int id) {
        return switch (id) {
            case EL_FPS -> State.hudFps;
            case EL_COORDS -> State.hudCoords;
            case EL_ARMOR -> State.hudArmor;
            case EL_POTIONS -> State.hudPotions;
            case EL_KEYSTROKES -> State.hudKeystrokes;
            case EL_CPS_LEFT -> State.hudCpsLeft;
            case EL_CPS_RIGHT -> State.hudCpsRight;
            case EL_PING -> State.hudPing;
            case EL_DIRECTION -> State.hudDirection;
            case EL_BIOME -> State.hudBiome;
            case EL_CLOCK -> State.hudClock;
            case EL_SESSION -> State.hudSession;
            case EL_MEMORY -> State.hudMemory;
            case EL_SERVER -> State.hudServer;
            case EL_ITEM -> State.hudItem;
            case EL_COMBO -> State.hudCombo;
            default -> State.hudReach;
        };
    }

    public static float elementX(int id) {
        return State.hudX[id];
    }

    public static float elementY(int id) {
        return State.hudY[id];
    }

    /** Stores a position given in screen pixels (converted back to HUD space). */
    public static void setElementPos(int id, float screenX, float screenY, int screenW) {
        float gs = State.hudScale <= 0f ? 1f : State.hudScale;
        Config.Hud c = Config.get().hud;
        float ox = elementX(id);
        float nx = ox < 0 ? (screenX - screenW) / gs : screenX / gs;
        float ny = screenY / gs;
        switch (id) {
            case EL_FPS -> { c.fpsX = nx; c.fpsY = ny; }
            case EL_COORDS -> { c.coordsX = nx; c.coordsY = ny; }
            case EL_ARMOR -> { c.armorX = nx; c.armorY = ny; }
            case EL_POTIONS -> { c.potionsX = nx; c.potionsY = ny; }
            case EL_KEYSTROKES -> { c.keystrokesX = nx; c.keystrokesY = ny; }
            case EL_CPS_LEFT -> { c.cpsLeftX = nx; c.cpsLeftY = ny; }
            case EL_CPS_RIGHT -> { c.cpsRightX = nx; c.cpsRightY = ny; }
            case EL_PING -> { c.pingX = nx; c.pingY = ny; }
            case EL_DIRECTION -> { c.directionX = nx; c.directionY = ny; }
            case EL_BIOME -> { c.biomeX = nx; c.biomeY = ny; }
            case EL_CLOCK -> { c.clockX = nx; c.clockY = ny; }
            case EL_SESSION -> { c.sessionX = nx; c.sessionY = ny; }
            case EL_MEMORY -> { c.memoryX = nx; c.memoryY = ny; }
            case EL_SERVER -> { c.serverX = nx; c.serverY = ny; }
            case EL_ITEM -> { c.itemX = nx; c.itemY = ny; }
            case EL_COMBO -> { c.comboX = nx; c.comboY = ny; }
            default -> { c.reachX = nx; c.reachY = ny; }
        }
        State.recompute();
    }

    public static float elementScale(int id) {
        return State.hudElScale[id];
    }

    public static void setElementScale(int id, float scale) {
        Config.get().hud.elScale[id] = Math.max(0.5f, Math.min(2.0f, scale));
        State.recompute();
    }

    public static void toggleElement(int id) {
        Config.Hud c = Config.get().hud;
        switch (id) {
            case EL_FPS -> c.fps = !c.fps;
            case EL_COORDS -> c.coords = !c.coords;
            case EL_ARMOR -> c.armor = !c.armor;
            case EL_POTIONS -> c.potions = !c.potions;
            case EL_KEYSTROKES -> c.keystrokes = !c.keystrokes;
            case EL_CPS_LEFT -> c.cpsLeft = !c.cpsLeft;
            case EL_CPS_RIGHT -> c.cpsRight = !c.cpsRight;
            case EL_PING -> c.ping = !c.ping;
            case EL_DIRECTION -> c.direction = !c.direction;
            case EL_BIOME -> c.biome = !c.biome;
            case EL_CLOCK -> c.clock = !c.clock;
            case EL_SESSION -> c.session = !c.session;
            case EL_MEMORY -> c.memory = !c.memory;
            case EL_SERVER -> c.server = !c.server;
            case EL_ITEM -> c.item = !c.item;
            case EL_COMBO -> c.combo = !c.combo;
            default -> c.reach = !c.reach;
        }
        State.recompute();
    }

    /** Resets every widget position and size to the defaults. */
    public static void resetLayout() {
        Config.Hud fresh = new Config.Hud();
        Config.Hud c = Config.get().hud;
        c.fpsX = fresh.fpsX; c.fpsY = fresh.fpsY;
        c.coordsX = fresh.coordsX; c.coordsY = fresh.coordsY;
        c.armorX = fresh.armorX; c.armorY = fresh.armorY;
        c.potionsX = fresh.potionsX; c.potionsY = fresh.potionsY;
        c.keystrokesX = fresh.keystrokesX; c.keystrokesY = fresh.keystrokesY;
        c.cpsLeftX = fresh.cpsLeftX; c.cpsLeftY = fresh.cpsLeftY;
        c.cpsRightX = fresh.cpsRightX; c.cpsRightY = fresh.cpsRightY;
        c.pingX = fresh.pingX; c.pingY = fresh.pingY;
        c.directionX = fresh.directionX; c.directionY = fresh.directionY;
        c.biomeX = fresh.biomeX; c.biomeY = fresh.biomeY;
        c.clockX = fresh.clockX; c.clockY = fresh.clockY;
        c.sessionX = fresh.sessionX; c.sessionY = fresh.sessionY;
        c.memoryX = fresh.memoryX; c.memoryY = fresh.memoryY;
        c.serverX = fresh.serverX; c.serverY = fresh.serverY;
        c.itemX = fresh.itemX; c.itemY = fresh.itemY;
        c.comboX = fresh.comboX; c.comboY = fresh.comboY;
        c.reachX = fresh.reachX; c.reachY = fresh.reachY;
        c.elScale = fresh.elScale;
        c.scale = fresh.scale;
        State.recompute();
    }

    // ------------------------------------------------------------------ text data

    private static String valueFor(int id, Minecraft mc) {
        LocalPlayer p = mc.player;
        switch (id) {
            case EL_FPS:
                return String.valueOf(mc.getFps());
            case EL_CPS_LEFT:
                return String.valueOf(HudData.cpsLeft());
            case EL_CPS_RIGHT:
                return String.valueOf(HudData.cpsRight());
            case EL_PING: {
                int ms = HudData.ping(mc);
                return ms < 0 ? "--" : ms + " ms";
            }
            case EL_COORDS:
                return p == null ? "0, 0, 0" : p.getBlockX() + ", " + p.getBlockY() + ", " + p.getBlockZ();
            case EL_DIRECTION:
                return p == null ? "North" : HudData.facingName(p);
            case EL_BIOME:
                return HudData.biomeName(mc);
            case EL_CLOCK:
                return LocalTime.now().format(HHMM);
            case EL_SESSION: {
                long s = HudData.sessionSeconds();
                return String.format(Locale.ROOT, "%d:%02d:%02d", s / 3600, (s / 60) % 60, s % 60);
            }
            case EL_MEMORY: {
                Runtime rt = Runtime.getRuntime();
                long used = (rt.totalMemory() - rt.freeMemory()) >> 20;
                long max = rt.maxMemory() >> 20;
                return used + " / " + max + " MB";
            }
            case EL_SERVER:
                return HudData.serverName(mc);
            case EL_ITEM:
                if (p == null) return "Empty";
                var stack = p.getMainHandItem();
                if (stack.isEmpty()) return "Empty";
                return stack.getHoverName().getString() + " x" + stack.getCount();
            case EL_COMBO:
                return "x" + HudData.combo();
            case EL_REACH: {
                float r = HudData.lastReach();
                return r < 0f ? "--" : String.format(Locale.ROOT, "%.2f m", r);
            }
            default:
                return "";
        }
    }

    private static String labelFor(int id) {
        return switch (id) {
            case EL_CPS_LEFT -> "LMB";
            case EL_CPS_RIGHT -> "RMB";
            case EL_PING -> "PING";
            case EL_COORDS -> "XYZ";
            case EL_DIRECTION -> "FACING";
            case EL_BIOME -> "BIOME";
            case EL_CLOCK -> "TIME";
            case EL_SESSION -> "SESSION";
            case EL_MEMORY -> "MEM";
            case EL_SERVER -> "SERVER";
            case EL_ITEM -> "ITEM";
            case EL_COMBO -> "COMBO";
            case EL_REACH -> "REACH";
            default -> "";
        };
    }

    // ------------------------------------------------------------------ sizing

    /** Intrinsic size of a plain label/value widget at scale 1. */
    private static int lvWidth(Draw d, String label, String value) {
        return 6 + d.textWidth(label) + 6 + d.textWidth(value) + 5;
    }

    /** Intrinsic size of an element at scale 1 for the current data. */
    public static int[] size(Draw d, Minecraft mc, int id) {
        switch (id) {
            case EL_KEYSTROKES:
                return new int[]{58, 58};
            case EL_ARMOR: {
                int armor = mc.player == null ? 0 : mc.player.getArmorValue();
                String v = armor + "/20";
                return new int[]{6 + d.textWidth("ARMOR") + 6 + 44 + 5 + d.textWidth(v) + 5, ROW_H};
            }
            case EL_POTIONS: {
                List<MobEffectInstance> fx = mc.player == null ? List.of() : visibleEffects(mc.player);
                int maxW = lvWidth(d, "EFFECTS", "None");
                for (MobEffectInstance e : fx) {
                    maxW = Math.max(maxW, lvWidth(d, effectName(e), duration(e)));
                }
                return new int[]{maxW, fx.isEmpty() ? ROW_H : ROW_H + (fx.size() - 1) * 11};
            }
            default: {
                return new int[]{lvWidth(d, labelFor(id), valueFor(id, mc)), ROW_H};
            }
        }
    }

    /** Returns {x, y, w, h} in screen pixels for an element, including global HUD scale and its own scale. */
    public static int[] rect(Draw d, Minecraft mc, int id, int sw, int sh) {
        int[] s = size(d, mc, id);
        float gs = State.hudScale <= 0f ? 1f : State.hudScale;
        float es = State.hudElScale[id];
        int w = Math.max(1, Math.round(s[0] * es * gs));
        int h = Math.max(1, Math.round(s[1] * es * gs));
        float ox = elementX(id);
        float oy = elementY(id);
        int x = Math.round(ox < 0 ? sw + ox * gs : ox * gs);
        int y = Math.round(oy * gs);
        return new int[]{x, y, w, h};
    }

    // ------------------------------------------------------------------ drawing

    private static void t(Draw d, String s, int x, int y, int col, boolean onPanel) {
        if (onPanel) d.text(s, x, y, col);
        else d.textOver(s, x, y, col);
    }

    /** Background + accent tick for widgets. Returns whether the panel was drawn. */
    private static boolean panel(Draw d, int x, int y, int w, int h) {
        if (!State.hudBg) {
            // thin dark edge so text stays readable over bright skies
            d.fill(x, y, x + w, y + 1, 0x66000000);
            d.fill(x, y + h - 1, x + w, y + h, 0x66000000);
            return false;
        }
        d.fill(x, y, x + w, y + h, PANEL_BG);
        d.frame(x, y, w, h, PANEL_BORDER);
        d.fill(x + 1, y + 1, x + 3, y + h - 1, State.accent);
        return true;
    }

    /**
     * Draws one element with its top-left corner at (x, y) in the current Draw coordinates.
     * Used by both the in-game HUD and the menu preview.
     */
    public static void drawElement(Draw d, Minecraft mc, int id, int x, int y, float scale) {
        d.pushMatrix();
        d.translate(x, y);
        if (scale != 1f) d.scale(scale);
        drawElementAtOrigin(d, mc, id);
        d.popMatrix();
    }

    private static void drawElementAtOrigin(Draw d, Minecraft mc, int id) {
        if (id == EL_KEYSTROKES) {
            drawKeystrokes(d, mc);
            return;
        }
        int[] sz = size(d, mc, id);
        int w = sz[0], h = sz[1];
        boolean onPanel = panel(d, 0, 0, w, h);
        if (id == EL_ARMOR) {
            int armor = mc.player == null ? 0 : mc.player.getArmorValue();
            String v = armor + "/20";
            int lx = 6;
            t(d, "ARMOR", lx, 3, State.accent, onPanel);
            int bx = lx + d.textWidth("ARMOR") + 6;
            int bw = 44;
            int vw = d.textWidth(v);
            int rw = w - 5 - vw - 6 - bx;
            bw = Math.max(10, rw);
            d.fill(bx, 6, bx + bw, 9, onPanel ? 0xFF20242C : 0x78000000);
            int fw = Math.round(bw * Math.min(20, armor) / 20f);
            if (fw > 0) d.fill(bx, 6, bx + fw, 9, State.accent);
            t(d, v, w - 5 - vw, 3, VALUE, onPanel);
            return;
        }
        if (id == EL_POTIONS) {
            List<MobEffectInstance> fx = mc.player == null ? List.of() : visibleEffects(mc.player);
            if (fx.isEmpty()) {
                t(d, "EFFECTS", 6, 3, State.accent, onPanel);
                int vw = d.textWidth("None");
                t(d, "None", w - 5 - vw, 3, DIM, onPanel);
                return;
            }
            int yy = 3;
            for (MobEffectInstance e : fx) {
                String dur = duration(e);
                int dw = d.textWidth(dur);
                t(d, effectName(e), 6, yy, TEXT, onPanel);
                t(d, dur, w - 5 - dw, yy, VALUE, onPanel);
                yy += 11;
            }
            return;
        }
        String label = labelFor(id), value = valueFor(id, mc);
        t(d, label, 6, 3, State.accent, onPanel);
        int vw = d.textWidth(value);
        t(d, value, w - 5 - vw, 3, VALUE, onPanel);
    }

    private static List<MobEffectInstance> visibleEffects(LocalPlayer p) {
        List<MobEffectInstance> list = new ArrayList<>();
        for (MobEffectInstance e : p.getActiveEffects()) {
            if (e.isVisible()) list.add(e);
        }
        return list;
    }

    private static String effectName(MobEffectInstance e) {
        return HudData.prettify(e.getEffect().value().getDescriptionId().replace("effect.", "").replace('.', '_'));
    }

    private static String duration(MobEffectInstance e) {
        if (e.isInfiniteDuration()) return "**:**";
        int t = Math.max(0, e.getDuration()) / 20;
        return String.format(Locale.ROOT, "%d:%02d", t / 60, t % 60);
    }

    private static void drawKeystrokes(Draw d, Minecraft mc) {
        int k = 18, gap = 2;
        KeyMapping up = mc.options.keyUp, down = mc.options.keyDown, left = mc.options.keyLeft, right = mc.options.keyRight;
        KeyMapping jump = mc.options.keyJump, sneak = mc.options.keyShift;
        key(d, k + gap, 0, k, k, "W", up.isDown());
        key(d, 0, k + gap, k, k, "A", left.isDown());
        key(d, k + gap, k + gap, k, k, "S", down.isDown());
        key(d, 2 * (k + gap), k + gap, k, k, "D", right.isDown());
        int sw = 3 * k + 2 * gap;
        key(d, 0, 2 * (k + gap), sw, 12, "SPACE", jump.isDown());
        key(d, 0, 2 * (k + gap) + 12 + gap, sw, 11, "SHIFT", sneak.isDown());
    }

    private static void key(Draw d, int x, int y, int w, int h, String label, boolean pressed) {
        int bg = pressed ? State.accent : 0xB60B0D11;
        int border = pressed ? State.accent : 0xFF2A2E37;
        d.fill(x, y, x + w, y + h, bg);
        d.frame(x, y, w, h, border);
        int col = pressed ? 0xFF0B0D11 : TEXT;
        int tw = d.textWidth(label);
        if (label.length() > 2) {
            d.pushMatrix();
            d.translate(x + w / 2f - tw * 0.5f, y + (h - 6) / 2f);
            d.scale(0.75f);
            d.text(label, 0, 0, col);
            d.popMatrix();
        } else {
            d.text(label, x + (w - tw) / 2, y + (h - 8) / 2, col);
        }
    }

    // ------------------------------------------------------------------ in-game HUD pass

    public static void renderHud(Draw d, Minecraft mc) {
        if (mc.player == null || mc.level == null) return;
        boolean editor = GameCompat.currentScreen(mc) instanceof HudEditorScreen;

        d.nextLayer();

        // aurora overlay while looking up at the sky
        if (State.skyActive && State.skyAurora > 0.01f && mc.player.getXRot() < -12f && !editor) {
            drawAurora(d, 0, 0, d.width(), d.height());
        }
        if (State.gradeActive) {
            drawGrade(d, mc);
        }
        if (State.auraActive) {
            HandAura.drawInGame(d, (System.currentTimeMillis() % 600000L) / 1000f);
        }

        if (editor || !State.hudActive) return;

        int sw = d.width(), sh = d.height();
        for (int id = 0; id < ELEMENT_COUNT; id++) {
            if (!elementEnabled(id)) continue;
            int[] r = rect(d, mc, id, sw, sh);
            float es = State.hudElScale[id] * (State.hudScale <= 0f ? 1f : State.hudScale);
            drawElement(d, mc, id, r[0], r[1], es);
        }
    }

    /** Aurora curtains with depth (back violet-blue to front green), shared by the in-game overlay and the preview. */
    public static void drawAurora(Draw d, int rx, int ry, int rw, int rh) {
        if (State.skyAurora <= 0.01f) return;
        float time = (System.currentTimeMillis() % 40000L) / 1000f;
        int[] cols = {0xFF6E56FF, 0xFF4C8CFF, 0xFF38D6E8, 0xFF3DF5C8, 0xFF8CFFBC};
        int step = Math.max(5, rw / 130);
        for (int b = 0; b < cols.length; b++) {
            int col = cols[b];
            int pale = State.mix(col | 0xFF000000, 0xFFFFFFFF, 0.35f);
            float depth = b / (float) (cols.length - 1);
            float speed = 0.20f + 0.34f * depth;
            float freq = 0.016f + 0.010f * depth;
            float amp = rh * (0.055f + 0.075f * depth);
            float base = 0.09f + 0.055f * b;
            float tall = 0.25f - 0.030f * b;
            float lum = 0.10f + 0.16f * depth;
            for (int x = 0; x < rw; x += step) {
                float ph = x * freq + time * speed + b * 1.9f;
                float wave = 0.5f + 0.5f * (float) Math.sin(ph);
                float wave2 = 0.5f + 0.5f * (float) Math.sin(ph * 2.1f + 1.3f + time * 0.11f);
                // vertical folds make narrow bright rays inside each curtain
                float fold = 0.5f + 0.5f * (float) Math.sin(x * 0.085f + time * (0.7f + 0.25f * b) + b * 2.3f);
                float ray = 0.45f + 0.55f * fold * fold;
                int baseY = ry + Math.round(rh * base + wave * amp);
                int height = Math.round(rh * tall * (0.65f + 0.35f * wave2) * (0.85f + 0.15f * ray));
                float alphaPeak = lum * State.skyAurora * (0.55f + 0.45f * wave2) * ray;
                // top fades from a pale tint, the bottom edge is the brightest, then fades out
                int top = Draw.withAlpha(pale, 0.0f);
                int upper = Draw.withAlpha(pale, alphaPeak * 0.45f);
                int mid = Draw.withAlpha(col, alphaPeak);
                int low = Draw.withAlpha(col, alphaPeak * 0.35f);
                int clear = Draw.withAlpha(col, 0.0f);
                int x2 = Math.min(rx + rw, rx + x + step);
                int split = baseY - height / 2;
                d.gradient(rx + x, baseY - height, x2, split, top, upper);
                d.gradient(rx + x, split, x2, baseY, upper, mid);
                d.gradient(rx + x, baseY, x2, baseY + Math.max(3, height / 4), mid, low);
                d.gradient(rx + x, baseY + Math.max(3, height / 4), x2, baseY + Math.max(6, height / 2), low, clear);
            }
        }
    }

    public static void drawGrade(Draw d, Minecraft mc) {
        int w = d.width(), h = d.height();
        int tint = State.gradeTint | 0xFF000000;
        d.fill(0, 0, w, h, Draw.withAlpha(tint, State.gradeStrength));
        float v = State.gradeVignette;
        if (v > 0.01f) {
            int edge = Math.round(Math.min(w, h) * 0.28f * v + 8);
            int dark = Draw.withAlpha(0xFF000000, 0.55f * v);
            int clear = 0x00000000;
            d.gradient(0, 0, w, edge, dark, clear);
            d.gradient(0, h - edge, w, h, clear, dark);
            d.gradient(0, 0, edge, h, dark, clear);
            d.gradient(w - edge, 0, w, h, clear, dark);
        }
    }

    // ------------------------------------------------------------------ crosshair

    public static void renderCrosshair(Draw d, Minecraft mc) {
        Crosshair.draw(d, d.width() / 2, d.height() / 2);
    }

    /** Editor hit box around an element (a few pixels of padding). */
    public static int[] editorHit(Draw d, Minecraft mc, int id, int sw, int sh) {
        int[] r = rect(d, mc, id, sw, sh);
        return new int[]{r[0] - 3, r[1] - 3, r[2] + 6, r[3] + 6};
    }
}
