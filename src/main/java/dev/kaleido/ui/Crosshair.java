package dev.kaleido.ui;

import dev.kaleido.State;
import net.minecraft.util.Mth;

/** Draws the custom crosshair on any {@link Draw} surface (HUD, preview, HUD editor). */
public final class Crosshair {
    private Crosshair() {}

    public static void draw(Draw d, int cx, int cy) {
        int col = State.crosshairColor;
        int outline = State.crosshairOutline ? 0x99000000 : 0;
        int style = Math.round(State.crosshairStyle);
        int size = Math.round(State.crosshairSize);
        int gap = Math.round(State.crosshairGap);
        int thick = Math.max(1, Math.round(State.crosshairThickness));
        boolean ring = style == 1;
        if (style == 1) {
            // dot
            int s = Math.max(2, thick + 1);
            box(d, cx - s / 2, cy - s / 2, s, s, col, outline);
            return;
        }
        if (style == 2) {
            // ring
            int r = Math.max(3, size / 2);
            int steps = Math.max(16, r * 5);
            for (int i = 0; i < steps; i++) {
                double a = (i / (double) steps) * Math.PI * 2.0;
                int x = cx + (int) Math.round(Math.cos(a) * r) - thick / 2;
                int y = cy + (int) Math.round(Math.sin(a) * r) - thick / 2;
                box(d, x, y, thick, thick, col, outline);
            }
            return;
        }
        if (style == 4) {
            // diagonal X: draw the cross rotated by 45 degrees
            d.pushMatrix();
            d.translate(cx, cy);
            d.rotate((float) Math.toRadians(45.0));
            int g = Math.max(0, gap - 1);
            int len = size;
            bars(d, -len, -g, len, g, thick, col, outline, true);
            d.popMatrix();
            return;
        }
        // cross, optionally with centre dot
        d.pushMatrix();
        d.translate(cx, cy);
        bars(d, -size, -gap, size, gap, thick, col, outline, false);
        if (style == 3) {
            int s = Math.max(2, thick);
            box(d, -s / 2, -s / 2, s, s, col, outline);
        }
        d.popMatrix();
    }

    /** Draws the four bars around (0,0) after translating to the centre. */
    private static void bars(Draw d, int neg, int negGap, int pos, int gap, int thick, int col, int outline, boolean rotated) {
        int half = thick / 2;
        // horizontal: left and right
        box(d, neg, -half, gap - neg, thick, col, outline);
        box(d, gap, -half, pos - gap, thick, col, outline);
        // vertical: top and bottom
        box(d, -half, neg, thick, gap - neg, col, outline);
        box(d, -half, gap, thick, pos - gap, col, outline);
    }

    private static void box(Draw d, int x, int y, int w, int h, int col, int outline) {
        if (outline != 0) {
            d.fill(x - 1, y - 1, x + w + 1, y + h + 1, outline);
        }
        d.fill(x, y, x + w, y + h, col);
    }
}
