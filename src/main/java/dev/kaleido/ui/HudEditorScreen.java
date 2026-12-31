package dev.kaleido.ui;

import dev.kaleido.Config;
import dev.kaleido.State;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
//? if <26.1 {
/*import net.minecraft.client.gui.GuiGraphics;
*///?} else {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?}
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

/**
 * HUD layout editor. Drag a widget to move it (snaps to the 4px grid and the screen edges),
 * drag its bottom-right handle to resize, right-click to toggle it. Reset restores defaults.
 */
public class HudEditorScreen extends Screen {
    private static final int GRID = 4;
    private static final int SNAP = 3;
    private static final int EDGE = 4;
    private static final int BG = 0xFF0D0F13;
    private static final int BAR = 0xFF12151A;
    private static final int BORDER = 0xFF23272F;
    private static final int BORDER_HI = 0xFF3A404D;
    private static final int TEXT = 0xFFE7E9EE;
    private static final int TEXT_DIM = 0xFF8B929E;
    private static final int TEXT_MUTE = 0xFF5C6270;

    private final Screen parent;
    private final int[][] boxes = new int[HudRenderer.ELEMENT_COUNT][];
    private final int[][] hits = new int[HudRenderer.ELEMENT_COUNT][];
    private int dragId = -1;
    private int resizeId = -1;
    private float dragOffX, dragOffY;
    private float resizeStartW, resizeBaseScale;
    private int hoverId = -1;
    private float tabX = -100f, tabY = -100f;
    private int resetX, resetW, doneX, doneW;
    private boolean resetHover, doneHover;
    private float resetAnim, doneAnim;
    private String toast = "";
    private long toastUntil;

    public HudEditorScreen(Screen parent) {
        super(Component.literal("Kaleido HUD layout"));
        this.parent = parent;
    }

    /** Opens the editor from the menu action or a key. */
    public static void openNow() {
        Minecraft mc = Minecraft.getInstance();
        Screen current = GameCompat.currentScreen(mc);
        Screen parent = current instanceof KaleidoScreen || current instanceof HudEditorScreen ? current : new KaleidoScreen();
        GameCompat.openScreen(mc, new HudEditorScreen(parent));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        Config.save();
        if (minecraft != null) GameCompat.openScreen(minecraft, parent);
    }

    private void renderEditor(Draw d, int mouseX, int mouseY) {
        Minecraft mc = minecraft;
        int sw = d.width(), sh = d.height();
        lastSh = sh;
        int accent = State.accent;
        d.fill(0, 0, sw, sh, 0x99050608);

        // element boxes
        hoverId = -1;
        for (int i = HudRenderer.ELEMENT_COUNT - 1; i >= 0; i--) {
            int[] r = HudRenderer.rect(d, mc, i, sw, sh);
            boxes[i] = r;
            int[] h = new int[]{r[0] - 3, r[1] - 3, r[2] + 6, r[3] + 6};
            hits[i] = h;
            if (mouseX >= h[0] && mouseX < h[0] + h[2] && mouseY >= h[1] && mouseY < h[1] + h[3]) {
                hoverId = i;
            }
        }
        for (int i = HudRenderer.ELEMENT_COUNT - 1; i >= 0; i--) {
            int[] r = boxes[i];
            if (r == null) continue;
            boolean on = HudRenderer.elementEnabled(i);
            boolean hov = i == hoverId;
            boolean active = hov || i == dragId || i == resizeId;
            if (on) {
                float es = State.hudElScale[i] * (State.hudScale <= 0f ? 1f : State.hudScale);
                HudRenderer.drawElement(d, mc, i, r[0], r[1], es);
            } else {
                d.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], 0x660B0D11);
                d.frame(r[0], r[1], r[2], r[3], 0x55FFFFFF);
                d.text(d.fit(HudRenderer.elementName(i) + " (off)", r[2] - 4), r[0] + 3, r[1] + (r[3] - 8) / 2, TEXT_DIM);
            }
            if (active) {
                d.frame(r[0] - 2, r[1] - 2, r[2] + 4, r[3] + 4, accent);
                // resize handle at bottom-right corner
                d.fill(r[0] + r[2] - 2, r[1] + r[3] - 2, r[0] + r[2] + 4, r[1] + r[3] + 4, accent);
                d.fill(r[0] + r[2] - 1, r[1] + r[3] - 1, r[0] + r[2] + 3, r[1] + r[3] + 3, drawThemeDark());
            }
        }
        if (hoverId >= 0 || dragId >= 0) {
            int id = dragId >= 0 ? dragId : (resizeId >= 0 ? resizeId : hoverId);
            int[] r = boxes[id];
            if (r != null) {
                String name = HudRenderer.elementName(id);
                int tw = d.textWidth(name);
                int lx = Math.max(2, Math.min(sw - tw - 8, r[0]));
                int ly = r[1] - 13 >= 24 ? r[1] - 13 : r[1] + r[3] + 4;
                d.fill(lx, ly, lx + tw + 8, ly + 12, 0xE612151A);
                d.frame(lx, ly, tw + 8, 12, BORDER_HI);
                d.text(name, lx + 4, ly + 2, accent);
            }
        }

        // footer bar (drawn after the widgets so it stays readable)
        int fy = sh - 24;
        d.fill(0, fy, sw, sh, BAR);
        d.fill(0, fy, sw, fy + 1, BORDER);
        d.fill(6, fy + 7, 12, fy + 13, accent);
        d.text("HUD LAYOUT", 16, fy + 8, TEXT);
        String hint = sw > 520 ? "Drag to move   Corner to resize   Right-click to toggle" : "Drag move   Corner resize   Right-click toggle";
        d.text(hint, 16 + d.textWidth("HUD LAYOUT") + 10, fy + 8, TEXT_MUTE);

        doneW = 12 + d.textWidth("Done") + 10;
        resetW = 12 + d.textWidth("Reset") + 10;
        doneX = sw - 4 - doneW;
        resetX = doneX - 4 - resetW;
        resetHover = mouseX >= resetX && mouseX < resetX + resetW && mouseY >= fy + 4 && mouseY < fy + 18;
        doneHover = mouseX >= doneX && mouseX < doneX + doneW && mouseY >= fy + 4 && mouseY < fy + 18;
        resetAnim = step(resetAnim, resetHover);
        doneAnim = step(doneAnim, doneHover);
        d.fill(resetX, fy + 4, resetX + resetW, fy + 18, Draw.lerpColor(BAR, 0xFF1C2029, resetAnim));
        d.frame(resetX, fy + 4, resetW, 14, Draw.lerpColor(BORDER, BORDER_HI, resetAnim));
        d.textCentered("Reset", resetX + resetW / 2, fy + 8, Draw.lerpColor(TEXT_DIM, TEXT, resetAnim));
        d.fill(doneX, fy + 4, doneX + doneW, fy + 18, Draw.lerpColor(0xFF171B22, accent, doneAnim));
        d.frame(doneX, fy + 4, doneW, 14, accent);
        d.textCentered("Done", doneX + doneW / 2, fy + 8, Draw.lerpColor(TEXT, 0xFF0B0D11, doneAnim));

        if (!toast.isEmpty() && System.nanoTime() < toastUntil) {
            int tw = d.textWidth(toast);
            int x = sw / 2 - (tw + 16) / 2, y = sh - 42;
            d.fill(x, y, x + tw + 16, y + 16, 0xF0161A21);
            d.frame(x, y, tw + 16, 16, BORDER_HI);
            d.text(toast, x + 8, y + 4, TEXT);
        }
    }

    private static int drawThemeDark() {
        return 0xFF0B0D11;
    }

    private static float step(float cur, boolean on) {
        float t = on ? 1f : 0f;
        if (cur < t) return Math.min(t, cur + 0.15f);
        if (cur > t) return Math.max(t, cur - 0.15f);
        return cur;
    }

    private void toast(String text) {
        toast = text;
        toastUntil = System.nanoTime() + 1_500_000_000L;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        if (mx >= doneX && mx < doneX + doneW && my >= lastSh - 20 && my < lastSh - 6) {
            onClose();
            return true;
        }
        if (mx >= resetX && mx < resetX + resetW && my >= lastSh - 20 && my < lastSh - 6) {
            HudRenderer.resetLayout();
            Config.save();
            toast("Layout reset");
            return true;
        }
        for (int i = 0; i < HudRenderer.ELEMENT_COUNT; i++) {
            int[] r = boxes[i], h = hits[i];
            if (r == null || h == null) continue;
            if (mx >= h[0] && mx < h[0] + h[2] && my >= h[1] && my < h[1] + h[3]) {
                if (event.button() == 1) {
                    HudRenderer.toggleElement(i);
                    Config.save();
                    toast(HudRenderer.elementName(i) + (HudRenderer.elementEnabled(i) ? " on" : " off"));
                    return true;
                }
                if (event.button() == 0) {
                    boolean onHandle = mx >= r[0] + r[2] - 4 && mx < r[0] + r[2] + 5 && my >= r[1] + r[3] - 4 && my < r[1] + r[3] + 5;
                    if (onHandle) {
                        resizeId = i;
                        resizeStartW = r[2];
                        resizeBaseScale = State.hudElScale[i];
                    } else {
                        dragId = i;
                        dragOffX = (float) mx - r[0];
                        dragOffY = (float) my - r[1];
                    }
                    return true;
                }
            }
        }
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        Draw d = lastDraw;
        if (d == null) return true;
        int sw = d.width(), sh = d.height();
        double mx = event.x(), my = event.y();
        if (resizeId >= 0) {
            int[] r = boxes[resizeId];
            if (r == null) return true;
            int[] intrinsic = HudRenderer.size(d, minecraft, resizeId);
            float gs = State.hudScale <= 0f ? 1f : State.hudScale;
            float newW = (float) (mx - r[0]);
            float scale = newW / Math.max(1f, intrinsic[0] * gs);
            scale = Math.round(scale * 20f) / 20f;
            scale = Math.max(0.5f, Math.min(2.0f, scale));
            HudRenderer.setElementScale(resizeId, scale);
            return true;
        }
        if (dragId >= 0) {
            int[] r = boxes[dragId];
            if (r == null) return true;
            float nx = (float) mx - dragOffX;
            float ny = (float) my - dragOffY;
            int w = r[2], h = r[3];
            // edges
            if (nx <= EDGE) nx = 0f;
            if (nx + w >= sw - EDGE) nx = sw - w;
            if (ny <= EDGE) ny = 0f;
            if (ny + h >= sh - EDGE) ny = sh - h;
            // 4px grid
            if (Math.abs(nx - Math.round(nx / GRID) * GRID) <= SNAP) nx = Math.round(nx / GRID) * GRID;
            if (Math.abs(ny - Math.round(ny / GRID) * GRID) <= SNAP) ny = Math.round(ny / GRID) * GRID;
            nx = Math.max(0f, Math.min(sw - w, nx));
            ny = Math.max(0f, Math.min(sh - h, ny));
            HudRenderer.setElementPos(dragId, nx, ny, sw);
            tabX = nx;
            tabY = ny;
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragId >= 0 || resizeId >= 0) {
            dragId = -1;
            resizeId = -1;
            Config.save();
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (KeyCompat.isEscape(event) || KeyCompat.isEnter(event)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    private Draw lastDraw;
    private int lastSh = 240;

    //? if <26.1 {
    /*@Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        lastDraw = new Draw(g);
        renderEditor(lastDraw, mouseX, mouseY);
    }
    *///?} else {
    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        lastDraw = new Draw(g);
        renderEditor(lastDraw, mouseX, mouseY);
    }
    //?}
}
