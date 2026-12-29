package dev.kaleido.ui;

import dev.kaleido.Config;
import dev.kaleido.KaleidoClient;
import dev.kaleido.State;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.Collection;
import java.util.Locale;

/**
 * Draws the custom HUD widgets, the custom crosshair and the colour-grading overlay.
 * Everything is drawn with vanilla GUI primitives, no raw OpenGL.
 */
public final class HudRenderer {
    private HudRenderer() {}

    public static final int EL_FPS = 0, EL_COORDS = 1, EL_ARMOR = 2, EL_POTIONS = 3, EL_KEYS = 4;
    public static final int ELEMENT_COUNT = 5;
    private static final String[] ELEMENT_NAMES = {"FPS", "Coordinates", "Armor", "Potion Effects", "Keystrokes"};

    public static String elementName(int id) {
        return ELEMENT_NAMES[id];
    }

    public static boolean elementEnabled(int id) {
        return switch (id) {
            case EL_FPS -> State.hudFps;
            case EL_COORDS -> State.hudCoords;
            case EL_ARMOR -> State.hudArmor;
            case EL_POTIONS -> State.hudPotions;
            default -> State.hudKeystrokes;
        };
    }

    public static float elementX(int id) {
        return switch (id) {
            case EL_FPS -> State.fpsX;
            case EL_COORDS -> State.coordsX;
            case EL_ARMOR -> State.armorX;
            case EL_POTIONS -> State.potionsX;
            default -> State.keysX;
        };
    }

    public static float elementY(int id) {
        return switch (id) {
            case EL_FPS -> State.fpsY;
            case EL_COORDS -> State.coordsY;
            case EL_ARMOR -> State.armorY;
            case EL_POTIONS -> State.potionsY;
            default -> State.keysY;
        };
    }

    public static void setElementPos(int id, float x, float y) {
        new Hud().set(id, x, y);
    }

    public static void toggleElement(int id) {
        Config.Hud c = Config.get().hud;
        switch (id) {
            case EL_FPS -> c.fps = !c.fps;
            case EL_COORDS -> c.coords = !c.coords;
            case EL_ARMOR -> c.armor = !c.armor;
            case EL_POTIONS -> c.potions = !c.potions;
            default -> c.keystrokes = !c.keystrokes;
        }
        State.recompute();
    }

    /** Small helper to write positions back into the config. */
    public static final class Hud {
        public void set(int id, float x, float y) {
            Config.Hud c = Config.get().hud;
            switch (id) {
                case EL_FPS -> { c.fpsX = x; c.fpsY = y; }
                case EL_COORDS -> { c.coordsX = x; c.coordsY = y; }
                case EL_ARMOR -> { c.armorX = x; c.armorY = y; }
                case EL_POTIONS -> { c.potionsX = x; c.potionsY = y; }
                default -> { c.keystrokesX = x; c.keystrokesY = y; }
            }
            State.recompute();
        }
    }

    // ------------------------------------------------------------------ sizing

    public static int[] size(Minecraft mc, Draw d, int id) {
        LocalPlayer p = mc.player;
        switch (id) {
            case EL_FPS:
                return new int[]{Math.max(56, d.textWidth("FPS " + fps()) + 16), 16};
            case EL_COORDS: {
                if (p == null) return new int[]{110, 16};
                String s = coordsText(p);
                return new int[]{d.textWidth(s) + 16, 16};
            }
            case EL_ARMOR: {
                int armor = p == null ? 0 : p.getArmorValue();
                return new int[]{Math.max(96, d.textWidth("ARMOR " + armor) + 46), 18};
            }
            case EL_POTIONS: {
                int n = p == null ? 0 : visibleEffects(p).size();
                int maxW = d.textWidth("No effects") + 16;
                if (n > 0) {
                    for (MobEffectInstance e : visibleEffects(p)) {
                        maxW = Math.max(maxW, d.textWidth(effectText(e)) + 16);
                    }
                }
                return new int[]{maxW, n <= 0 ? 16 : n * 12 + 6};
            }
            default:
                return new int[]{64, 68};
        }
    }

    /** Returns {x, y, w, h} for the element in GUI coordinates. */
    public static int[] rect(Minecraft mc, Draw d, int id, int screenW, int screenH) {
        int[] s = size(mc, d, id);
        float ox = elementX(id), oy = elementY(id);
        int x = ox < 0 ? Math.round(screenW + ox) : Math.round(ox);
        int y = Math.round(oy);
        return new int[]{x, y, s[0], s[1]};
    }

    // ------------------------------------------------------------------ hud

    public static void renderHud(Draw d, Minecraft mc) {
        if (mc.player == null || mc.level == null) return;
        boolean editor = GameCompat.currentScreen(mc) instanceof HudEditorScreen;

        d.nextLayer();

        // ---- aurora overlay (only while looking up at the sky)
        if (State.skyActive && State.skyAurora > 0.01f && mc.player.getXRot() < -12f && !editor) {
            drawAurora(d);
        }

        // ---- colour grading
        if (State.gradeActive) {
            drawGrade(d, mc);
        }

        if (editor) {
            // the editor draws element boxes itself
            return;
        }

        if (State.hudFps) drawFps(d, mc);
        if (State.hudCoords) drawCoords(d, mc);
        if (State.hudArmor) drawArmor(d, mc);
        if (State.hudPotions) drawPotions(d, mc);
        if (State.hudKeystrokes) drawKeystrokes(d, mc);
    }

    private static void drawAurora(Draw d) {
        int w = d.width(), h = d.height();
        double time = (System.currentTimeMillis() % 40000) / 1000.0;
        int bands = 3;
        int[] cols = {0xFF3DF5C8, 0xFF7C5CFF, 0xFFFF5CD6};
        int step = 6;
        for (int b = 0; b < bands; b++) {
            int col = cols[b];
            for (int x = 0; x < w; x += step) {
                float ph = (float) (x * 0.006 + time * (0.35 + 0.12 * b) + b * 1.9);
                float wave = 0.5f + 0.5f * (float) Math.sin(ph);
                float wave2 = 0.5f + 0.5f * (float) Math.sin(ph * 2.1f + 1.3f);
                int baseY = Math.round(h * (0.12f + 0.07f * b) + wave * h * 0.10f);
                int height = Math.round(h * (0.16f + 0.11f * wave2));
                float alphaPeak = 0.34f * State.skyAurora * (0.55f + 0.45f * wave2);
                int top = Draw.withAlpha(col, 0.0f);
                int mid = Draw.withAlpha(col, alphaPeak);
                int x2 = Math.min(w, x + step);
                d.gradient(x, baseY - height, x2, baseY, top, mid);
                d.gradient(x, baseY, x2, baseY + Math.max(8, height / 3), mid, top);
            }
        }
    }

    private static void drawGrade(Draw d, Minecraft mc) {
        int w = d.width(), h = d.height();
        int tint = State.gradeTint | 0xFF000000;
        // tint the frame
        d.fill(0, 0, w, h, Draw.withAlpha(tint, State.gradeStrength));
        // vignette: dark gradients from each edge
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

    private static int fps() {
        return Minecraft.getInstance().getFps();
    }

    private static void drawFps(Draw d, Minecraft mc) {
        int[] r = rect(mc, d, EL_FPS, d.width(), d.height());
        panel(d, r);
        int col = State.accent;
        d.text("FPS", r[0] + 7, r[1] + 4, col, false);
        String v = String.valueOf(fps());
        d.text(v, r[0] + r[2] - 7 - d.textWidth(v), r[1] + 4, 0xFFF1F5F9, false);
    }

    private static String coordsText(LocalPlayer p) {
        return String.format(Locale.ROOT, "%d, %d, %d  %s", p.getBlockX(), p.getBlockY(), p.getBlockZ(), facing(p));
    }

    private static String facing(LocalPlayer p) {
        return switch (p.getDirection()) {
            case NORTH -> "N";
            case SOUTH -> "S";
            case WEST -> "W";
            case EAST -> "E";
            default -> "";
        };
    }

    private static void drawCoords(Draw d, Minecraft mc) {
        int[] r = rect(mc, d, EL_COORDS, d.width(), d.height());
        panel(d, r);
        String s = coordsText(mc.player);
        d.text("XYZ", r[0] + 7, r[1] + 4, State.accent, false);
        String rest = s.substring(0, s.length() - facing(mc.player).length()).trim();
        d.text(rest, r[0] + 28, r[1] + 4, 0xFFF1F5F9, false);
        String f = facing(mc.player);
        if (!f.isEmpty()) d.text(f, r[0] + r[2] - 7 - d.textWidth(f), r[1] + 4, State.accent, false);
    }

    private static void drawArmor(Draw d, Minecraft mc) {
        int[] r = rect(mc, d, EL_ARMOR, d.width(), d.height());
        panel(d, r);
        int armor = mc.player.getArmorValue();
        d.text("ARMOR", r[0] + 7, r[1] + 5, State.accent, false);
        String v = armor + "/20";
        d.text(v, r[0] + r[2] - 7 - d.textWidth(v), r[1] + 5, 0xFFF1F5F9, false);
        // bar between the label and the value
        int bx = r[0] + 46, bw = r[2] - 46 - d.textWidth(v) - 14;
        if (bw > 10) {
            d.rounded(bx, r[1] + 8, bw, 3, 1, 0xFF232B3D);
            int fw = Math.round(bw * Math.min(20, armor) / 20f);
            if (fw > 0) d.rounded(bx, r[1] + 8, fw, 3, 1, 0xFF60A5FA);
        }
    }

    private static Collection<MobEffectInstance> visibleEffects(LocalPlayer p) {
        java.util.List<MobEffectInstance> list = new java.util.ArrayList<>();
        for (MobEffectInstance e : p.getActiveEffects()) {
            if (e.isVisible()) list.add(e);
        }
        return list;
    }

    private static String effectText(MobEffectInstance e) {
        String name = e.getEffect().value().getDisplayName().getString();
        return name + "  " + duration(e);
    }

    private static String duration(MobEffectInstance e) {
        if (e.isInfiniteDuration()) return "**:**";
        int t = Math.max(0, e.getDuration()) / 20;
        return String.format(Locale.ROOT, "%d:%02d", t / 60, t % 60);
    }

    private static void drawPotions(Draw d, Minecraft mc) {
        int[] r = rect(mc, d, EL_POTIONS, d.width(), d.height());
        panel(d, r);
        Collection<MobEffectInstance> effects = visibleEffects(mc.player);
        if (effects.isEmpty()) {
            d.text("No effects", r[0] + 7, r[1] + 4, 0xFF64748B, false);
            return;
        }
        int y = r[1] + 4;
        for (MobEffectInstance e : effects) {
            if (y + 10 > r[1] + r[3]) break;
            String name = e.getEffect().value().getDisplayName().getString();
            String dur = duration(e);
            int durW = d.textWidth(dur);
            d.rounded(r[0] + 6, y + 2, 3, 7, 1, State.accent);
            d.text(name, r[0] + 13, y, 0xFFE2E8F0, false);
            d.text(dur, r[0] + r[2] - 7 - durW, y, 0xFF94A3B8, false);
            y += 12;
        }
    }

    private static void drawKeystrokes(Draw d, Minecraft mc) {
        int[] r = rect(mc, d, EL_KEYS, d.width(), d.height());
        int x = r[0], y = r[1];
        int k = 20, gap = 2;
        KeyMapping up = mc.options.keyUp, down = mc.options.keyDown, left = mc.options.keyLeft, right = mc.options.keyRight;
        KeyMapping jump = mc.options.keyJump, sneak = mc.options.keyShift;
        // W
        key(d, x + k + gap, y, k, k, "W", up.isDown());
        // A S D
        key(d, x, y + k + gap, k, k, "A", left.isDown());
        key(d, x + k + gap, y + k + gap, k, k, "S", down.isDown());
        key(d, x + 2 * (k + gap), y + k + gap, k, k, "D", right.isDown());
        // space
        int sw = 3 * k + 2 * gap;
        key(d, x, y + 2 * (k + gap), sw, 12, "SPACE", jump.isDown());
        // shift
        key(d, x, y + 2 * (k + gap) + 12 + gap, sw, 11, "SHIFT", sneak.isDown());
    }

    private static void key(Draw d, int x, int y, int w, int h, String label, boolean pressed) {
        int accent = State.accent;
        d.rounded(x, y, w, h, 4, pressed ? Draw.withAlpha(accent, 0.85f) : Draw.withAlpha(0xFF0D1018, 0.72f));
        if (!pressed) {
            // thin frame
            d.fill(x + 3, y, x + w - 3, y + 1, Draw.withAlpha(0xFFFFFFFF, 0.14f));
            d.fill(x + 3, y + h - 1, x + w - 3, y + h, Draw.withAlpha(0xFFFFFFFF, 0.14f));
            d.fill(x, y + 3, x + 1, y + h - 3, Draw.withAlpha(0xFFFFFFFF, 0.14f));
            d.fill(x + w - 1, y + 3, x + w, y + h - 3, Draw.withAlpha(0xFFFFFFFF, 0.14f));
        }
        int col = pressed ? 0xFF0D1018 : 0xFFE2E8F0;
        int tw = d.textWidth(label);
        int ty = y + (h - 8) / 2;
        if (label.length() > 2) {
            // small caps label for long keys
            d.pushMatrix();
            d.translate(x + w / 2f - tw * 0.5f, ty + 1);
            d.scale(0.75f);
            d.text(label, 0, 0, col, false);
            d.popMatrix();
        } else {
            d.text(label, x + (w - tw) / 2, ty, col, false);
        }
    }

    private static void panel(Draw d, int[] r) {
        if (!State.hudBg) {
            // soft shadow only, so text stays readable over bright skies
            d.rounded(r[0] - 1, r[1] - 1, r[2] + 2, r[3] + 2, 5, 0x33000000);
            return;
        }
        d.rounded(r[0], r[1], r[2], r[3], 4, 0xB30D1018);
        d.rounded(r[0], r[1] + 3, 2, r[3] - 6, 1, State.accent);
        d.rounded(r[0], r[1], r[2], r[3], 4, 0x14FFFFFF);
    }

    // ------------------------------------------------------------------ crosshair

    public static void renderCrosshair(Draw d, Minecraft mc) {
        Crosshair.draw(d, d.width() / 2, d.height() / 2);
    }

    /** Used by the HUD editor to draw a box for each element. */
    public static void renderEditorElement(Draw d, Minecraft mc, int id, boolean hovered, boolean dragging) {
        int[] r = rect(mc, d, id, d.width(), d.height());
        int accent = State.accent;
        boolean on = elementEnabled(id);
        d.rounded(r[0] - 3, r[1] - 3, r[2] + 6, r[3] + 6, 5, hovered || dragging ? Draw.withAlpha(accent, 0.35f) : Draw.withAlpha(0xFFFFFFFF, 0.10f));
        if (on) {
            switch (id) {
                case EL_FPS -> drawFps(d, mc);
                case EL_COORDS -> drawCoords(d, mc);
                case EL_ARMOR -> drawArmor(d, mc);
                case EL_POTIONS -> drawPotions(d, mc);
                default -> drawKeystrokes(d, mc);
            }
        } else {
            String label = elementName(id) + " (off)";
            d.text(label, r[0] + 4, r[1] + 4, 0xFF64748B, false);
        }
        if (hovered || dragging) {
            d.text(elementName(id), r[0] + 4, r[1] - 12, accent, false);
        }
    }
}
