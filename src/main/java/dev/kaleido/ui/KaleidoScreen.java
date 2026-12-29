package dev.kaleido.ui;

import dev.kaleido.Config;
import dev.kaleido.KaleidoClient;
import dev.kaleido.Schema;
import dev.kaleido.State;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

//? if <26.1 {
/*import net.minecraft.client.gui.GuiGraphics;
*///?} else {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?}
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The Kaleido menu: a fully custom-drawn screen with a category sidebar, search,
 * animated settings, colour picker, presets and a live preview.
 */
public class KaleidoScreen extends Screen {
    private static final int[] PALETTE = {
            0xFFFFFFFF, 0xFFB8C0CC, 0xFF6B7280, 0xFF1F2430,
            0xFFFF4D4D, 0xFFFF8A3D, 0xFFFFD23F, 0xFF9BE564,
            0xFF2ED573, 0xFF00E5FF, 0xFF38BDF8, 0xFF3B82F6,
            0xFF8B5CF6, 0xFFC084FC, 0xFFFF4FD8, 0xFFFF8FB1,
            0xFFFF7E5F, 0xFFB91C1C, 0xFFF5E6C8, 0xFF000000
    };
    private static final int[] ACCENTS = {
            0xFF8B5CF6, 0xFF00E5FF, 0xFFFF4FD8, 0xFFFF8A5B, 0xFF4ADE80, 0xFFFFD23F
    };

    // layout
    private int px, py, pw, ph, sidebarW, contentX, contentW, contentTop, contentBottom, previewX, previewW;

    // state
    private int category;
    private float highlightY = -1f;
    private float scroll, scrollTarget;
    private float openAnim;
    private long openedAt;
    private String search = "";
    private boolean searchFocused = true;
    private long lastBlink;
    private final List<Row> rows = new ArrayList<>();
    private float[] hoverAnim = new float[128];
    private Schema.Setting draggingSlider;
    private Schema.Setting openColor;
    private int popupX, popupY;
    private boolean presetOpen;
    private int scrollPage;
    private String toast = "";
    private long toastUntil;
    private long lastFrame = System.currentTimeMillis();
    private float presetRowHover = -1f;
    private int deleteHover = -1;
    private float[] accentHover = new float[ACCENTS.length];

    public KaleidoScreen() {
        super(Component.literal("Kaleido"));
    }

    private static final class Row {
        String header;
        Schema.Setting setting;
        int x, y, w, h;
    }

    // ------------------------------------------------------------------ version glue

    //? if <26.1 {
    /*@Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        renderScreen(new Draw(g), mouseX, mouseY);
    }
    *///?} else {
    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        renderScreen(new Draw(g), mouseX, mouseY);
    }
    //?}

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return handleClick(event.x(), event.y(), event.button());
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        return handleRelease(event.x(), event.y(), event.button());
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        return handleDrag(event.x(), event.y(), event.button());
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        if (my >= contentTop && my <= contentBottom && mx >= contentX && mx <= previewX - 6) {
            scrollTarget -= (float) scrollY * 28f;
            clampScroll();
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (KeyCompat.isEscape(event)) {
            if (openColor != null) {
                openColor = null;
                return true;
            }
            if (presetOpen) {
                presetOpen = false;
                return true;
            }
            onClose();
            return true;
        }
        if (searchFocused) {
            if (KeyCompat.isBackspace(event)) {
                if (!search.isEmpty()) {
                    search = search.substring(0, search.length() - 1);
                    scrollTarget = 0;
                    scroll = 0;
                }
                return true;
            }
            if (KeyCompat.isEnter(event)) {
                searchFocused = false;
                return true;
            }
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        int cp = event.codepoint();
        if (searchFocused && cp >= 32 && cp < 127 && search.length() < 28) {
            search += (char) cp;
            scrollTarget = 0;
            scroll = 0;
            return true;
        }
        return super.charTyped(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        openedAt = System.currentTimeMillis();
        lastFrame = openedAt;
        openAnim = 0f;
        highlightY = -1f;
    }

    private void toast(String text) {
        toast = text;
        toastUntil = System.currentTimeMillis() + 1800;
    }

    // ------------------------------------------------------------------ layout

    private void layout() {
        pw = Math.min(width - 24, 660);
        ph = Math.min(height - 24, 410);
        px = (width - pw) / 2;
        float e = 1f - (1f - openAnim) * (1f - openAnim) * (1f - openAnim);
        py = (height - ph) / 2 + Math.round((1f - e) * 16f);
        sidebarW = 132;
        previewW = 172;
        contentX = px + sidebarW + 14;
        previewX = px + pw - previewW - 10;
        contentW = previewX - contentX - 12;
        contentTop = py + 42;
        contentBottom = py + ph - 40;
    }

    private List<Schema.Category> categories() {
        return Schema.categories();
    }

    private boolean matchesSearch(Schema.Setting s, String q) {
        if (q.isEmpty()) return true;
        return s.label.toLowerCase(Locale.ROOT).contains(q) || s.id.toLowerCase(Locale.ROOT).contains(q);
    }

    private void buildRows() {
        rows.clear();
        String q = search.trim().toLowerCase(Locale.ROOT);
        int y = contentTop - Math.round(scroll);
        if (q.isEmpty()) {
            Schema.Category cat = categories().get(category);
            for (Schema.Setting s : cat.settings) {
                Row r = new Row();
                r.setting = s;
                r.x = contentX;
                r.y = y;
                r.w = contentW;
                r.h = 34;
                rows.add(r);
                y += 38;
            }
        } else {
            for (Schema.Category cat : categories()) {
                boolean headerAdded = false;
                for (Schema.Setting s : cat.settings) {
                    if (!matchesSearch(s, q)) continue;
                    if (!headerAdded) {
                        Row h = new Row();
                        h.header = cat.name;
                        h.x = contentX;
                        h.y = y;
                        h.w = contentW;
                        h.h = 20;
                        rows.add(h);
                        y += 20;
                        headerAdded = true;
                    }
                    Row r = new Row();
                    r.setting = s;
                    r.x = contentX;
                    r.y = y;
                    r.w = contentW;
                    r.h = 34;
                    rows.add(r);
                    y += 38;
                }
                if (headerAdded) y += 6;
            }
        }
    }

    private float maxScroll() {
        int contentHeight = 0;
        String q = search.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) {
            contentHeight = categories().get(category).settings.size() * 38;
        } else {
            for (Schema.Category cat : categories()) {
                int n = 0;
                for (Schema.Setting s : cat.settings) if (matchesSearch(s, q)) n++;
                if (n > 0) contentHeight += 20 + n * 38 + 6;
            }
        }
        int view = contentBottom - contentTop;
        return Math.max(0, contentHeight - view + 8);
    }

    private void clampScroll() {
        scrollTarget = Mth.clamp(scrollTarget, 0f, maxScroll());
    }

    // ------------------------------------------------------------------ events

    private boolean handleClick(double mx, double my, int button) {
        if (openAnim < 0.5f) return true;
        // close popups on outside click
        if (openColor != null) {
            if (handleColorPopupClick(mx, my, button)) return true;
            openColor = null;
            return true;
        }
        if (presetOpen) {
            if (handlePresetClick(mx, my, button)) return true;
            presetOpen = false;
            return true;
        }

        // search box focus
        searchFocused = mx >= contentX && mx <= contentX + contentW && my >= py + 10 && my <= py + 32;

        // sidebar
        if (mx >= px && mx < px + sidebarW) {
            int n = categories().size();
            int sy = py + 60;
            for (int i = 0; i < n; i++) {
                int iy = sy + i * 32;
                if (my >= iy && my < iy + 30) {
                    if (category != i) {
                        category = i;
                        scroll = 0;
                        scrollTarget = 0;
                    }
                    searchFocused = false;
                    return true;
                }
            }
        }

        // footer buttons
        int fy = py + ph - 32;
        if (my >= fy && my < fy + 22) {
            int bx = contentX;
            int resetTabW = 20 + font.width("Reset tab");
            if (mx >= bx && mx < bx + resetTabW) {
                categories().get(category).resetAll.run();
                Config.save();
                toast("Tab reset to defaults");
                return true;
            }
            bx += resetTabW + 6;
            int resetAllW = 20 + font.width("Reset all");
            if (mx >= bx && mx < bx + resetAllW) {
                Config.replace(Config.defaults());
                toast("All settings reset");
                return true;
            }
            bx += resetAllW + 6;
            int presetW = 20 + font.width("Presets");
            if (mx >= bx && mx < bx + presetW) {
                presetOpen = true;
                scrollPage = 0;
                return true;
            }
            bx += presetW + 6;
            if (categories().get(category).hasHudEditor) {
                String lbl = "Edit HUD layout";
                int w = 20 + font.width(lbl);
                if (mx >= bx && mx < bx + w) {
                    if (minecraft != null) GameCompat.openScreen(minecraft, new HudEditorScreen(this));
                    return true;
                }
            }
            // accent dots (right aligned)
            int total = ACCENTS.length * 18;
            int ax = px + pw - 14 - total;
            for (int i = 0; i < ACCENTS.length; i++) {
                if (mx >= ax + i * 18 && mx < ax + i * 18 + 16) {
                    Config.get().accent = ACCENTS[i];
                    Config.save();
                    State.recompute();
                    toast("Accent color updated");
                    return true;
                }
            }
        }

        // rows
        if (mx >= contentX && mx <= previewX - 6 && my >= contentTop && my <= contentBottom) {
            for (int i = 0; i < rows.size(); i++) {
                Row r = rows.get(i);
                if (r.setting == null) continue;
                if (mx < r.x || mx > r.x + r.w || my < r.y || my > r.y + r.h) continue;
                Schema.Setting s = r.setting;
                if (button == 1) {
                    s.reset();
                    Config.save();
                    toast(s.label + " reset");
                    return true;
                }
                switch (s.type) {
                    case TOGGLE -> {
                        s.set(!(Boolean) s.value());
                        Config.save();
                    }
                    case SLIDER -> {
                        draggingSlider = s;
                        applySlider(s, r, mx);
                    }
                    case COLOR -> {
                        openColor = s;
                        popupX = Mth.clamp(r.x + r.w - 208, px + 6, px + pw - 208);
                        popupY = Mth.clamp(r.y + 20, py + 6, py + ph - 176);
                        // keep popup above preview and sidebar
                        if (popupX + 204 > previewX) popupX = Math.max(px + sidebarW + 6, previewX - 206);
                    }
                    case CHOICE -> {
                        float v = (Float) s.value();
                        int idx = Math.round(v);
                        int max = s.options.length - 1;
                        if (mx < r.x + r.w - 110) idx = idx - 1;
                        else if (mx > r.x + r.w - 22) idx = idx + 1;
                        else idx = idx + 1;
                        if (idx < 0) idx = max;
                        if (idx > max) idx = 0;
                        s.set((float) idx);
                        Config.save();
                    }
                }
                return true;
            }
        }
        return true;
    }

    private void applySlider(Schema.Setting s, Row r, double mx) {
        float t = (float) ((mx - (r.x + 4)) / (r.w - 8));
        t = Mth.clamp(t, 0f, 1f);
        float raw = s.min + t * (s.max - s.min);
        float v = Math.round(raw / s.step) * s.step;
        v = Mth.clamp(v, s.min, s.max);
        s.set(v);
        Config.save();
    }

    private boolean handleRelease(double mx, double my, int button) {
        if (draggingSlider != null) {
            draggingSlider = null;
            return true;
        }
        return false;
    }

    private boolean handleDrag(double mx, double my, int button) {
        if (draggingSlider != null) {
            for (Row r : rows) {
                if (r.setting == draggingSlider) {
                    if (my < contentTop - 20 || my > contentBottom + 20) return true;
                    applySlider(draggingSlider, r, mx);
                    return true;
                }
            }
        }
        return false;
    }

    private boolean handleColorPopupClick(double mx, double my, int button) {
        int w = 204, h = 168;
        if (mx < popupX || mx > popupX + w || my < popupY || my > popupY + h) return false;
        int color = (Integer) openColor.value();
        // palette (8 columns, 3 rows)
        for (int i = 0; i < 20; i++) {
            int cx = popupX + 8 + (i % 8) * 23;
            int cy = popupY + 22 + (i / 8) * 20;
            if (mx >= cx && mx < cx + 20 && my >= cy && my < cy + 17) {
                int nc = (color & 0xFF000000) == 0 ? (PALETTE[i] | 0xFF000000) : ((color & 0xFF000000) | (PALETTE[i] & 0x00FFFFFF));
                if ((color >>> 24) == 0) nc = PALETTE[i];
                openColor.set(nc);
                Config.save();
                return true;
            }
        }
        // RGBA sliders
        int baseY = popupY + 92;
        for (int i = 0; i < 4; i++) {
            int sy = baseY + i * 15;
            int sx = popupX + 22, sw = 140;
            if (mx >= sx && mx <= sx + sw && my >= sy - 3 && my < sy + 9) {
                float t = Mth.clamp((float) ((mx - sx) / sw), 0f, 1f);
                int ch = Math.round(t * 255f);
                int shift = 24 - i * 8;
                color = (color & ~(0xFF << shift)) | (ch << shift);
                openColor.set(color);
                Config.save();
                return true;
            }
        }
        return true;
    }

    private boolean handlePresetClick(double mx, double my, int button) {
        List<String> names = Config.presetNames();
        int w = 232;
        int h = 42 + names.size() * 20 + 28;
        int x = px + (pw - w) / 2;
        int y = py + (ph - h) / 2;
        if (mx < x || mx > x + w || my < y || my > y + h) return false;
        for (int i = 0; i < names.size(); i++) {
            int ry = y + 40 + i * 20;
            if (my < ry || my >= ry + 18) continue;
            // delete button
            if (mx >= x + w - 26 && mx < x + w - 8) {
                if (names.size() > 1) {
                    Config.deletePreset(names.get(i));
                    toast("Preset deleted");
                }
                return true;
            }
            if (mx >= x + 8 && mx < x + w - 30) {
                if (Config.applyPreset(names.get(i))) {
                    presetOpen = false;
                    toast("Applied preset: " + names.get(i));
                }
                return true;
            }
        }
        int by = y + h - 26;
        if (my >= by && my < by + 18 && mx >= x + 8 && mx < x + w - 8) {
            String name = "Preset " + (names.size() + 1);
            int n = names.size() + 1;
            while (Config.presetNames().contains(name)) name = "Preset " + (++n);
            Config.savePreset(name);
            toast("Saved preset: " + name);
            return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ rendering

    private void renderScreen(Draw d, int mouseX, int mouseY) {
        long now = System.currentTimeMillis();
        float dt = Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        openAnim = Math.min(1f, (now - openedAt) / 320f);
        layout();

        // smooth scrolling and hover states
        scroll += (scrollTarget - scroll) * Math.min(1f, dt * 16f);
        if (Math.abs(scrollTarget - scroll) < 0.05f) scroll = scrollTarget;
        buildRows();
        for (int i = 0; i < hoverAnim.length; i++) hoverAnim[i] = 0f;
        for (int i = 0; i < rows.size() && i < hoverAnim.length; i++) {
            Row r = rows.get(i);
            boolean hovered = r.setting != null && mouseX >= r.x && mouseX <= r.x + r.w && mouseY >= r.y && mouseY <= r.y + r.h
                    && mouseY >= contentTop && mouseY <= contentBottom;
            hoverAnim[i] = hovered ? 1f : 0f;
        }

        int accent = Config.get().accent;
        float e = 1f - (1f - openAnim) * (1f - openAnim) * (1f - openAnim);

        // dim the world behind the menu
        d.fill(0, 0, d.width(), d.height(), Draw.withAlpha(0xFF05060A, 0.55f * e));

        // soft shadow + main panel
        d.rounded(px - 3, py - 3, pw + 6, ph + 6, 14, Draw.withAlpha(0xFF000000, 0.35f * e));
        d.rounded(px, py, pw, ph, 11, Draw.withAlpha(0xFF0D1018, 0.94f * e));
        // sidebar tint
        d.rounded(px, py, sidebarW, ph, 11, Draw.withAlpha(0xFF111522, 0.96f * e));
        d.fill(px + sidebarW - 1, py + 10, px + sidebarW, py + ph - 10, Draw.withAlpha(0xFFFFFFFF, 0.06f * e));
        // accent top line
        d.fill(px + 12, py, px + pw - 12, py + 1, Draw.withAlpha(accent, 0.55f * e));

        drawSidebar(d, mouseX, mouseY, accent, e, dt);
        drawHeader(d, mouseX, mouseY, accent, e);
        drawRows(d, mouseX, mouseY, accent, e);
        drawPreview(d, accent, e);
        drawFooter(d, mouseX, mouseY, accent, e, dt);

        if (openColor != null) drawColorPopup(d, mouseX, mouseY, accent, e);
        if (presetOpen) drawPresetPopup(d, mouseX, mouseY, accent, e);

        if (now < toastUntil && !toast.isEmpty()) {
            int tw = font.width(toast) + 20;
            int tx = px + (pw - tw) / 2;
            int ty = py + ph + 6;
            d.rounded(tx, ty, tw, 20, 8, Draw.withAlpha(0xFF0D1018, 0.95f));
            d.rounded(tx, ty, 3, 20, 2, accent);
            d.text(toast, tx + 12, ty + 6, 0xFFE5E7EB, false);
        }
    }

    private void drawSidebar(Draw d, int mouseX, int mouseY, int accent, float e, float dt) {
        // logo
        d.rounded(px + 14, py + 14, 26, 26, 8, accent);
        d.rounded(px + 21, py + 21, 12, 12, 4, 0xFF0D1018);
        d.rounded(px + 24, py + 24, 6, 6, 2, accent);
        d.textScaled("KALEIDO", px + 46, py + 16, 1.0f, 0xFFF8FAFC, false);
        d.textScaled("visual studio", px + 46, py + 28, 0.75f, Draw.withAlpha(0xFF94A3B8, e), false);

        List<Schema.Category> cats = categories();
        int sy = py + 60;
        int targetY = sy + category * 32;
        if (highlightY < 0f) highlightY = targetY;
        highlightY += (targetY - highlightY) * Math.min(1f, dt * 18f);

        // sliding highlight
        d.rounded(px + 8, Math.round(highlightY), sidebarW - 16, 30, 8, Draw.withAlpha(accent, 0.20f));
        d.rounded(px + 8, Math.round(highlightY) + 8, 3, 14, 2, accent);

        for (int i = 0; i < cats.size(); i++) {
            int iy = sy + i * 32;
            boolean sel = i == category;
            boolean hov = mouseX >= px && mouseX < px + sidebarW && mouseY >= iy && mouseY < iy + 30 && !sel;
            if (hov) d.rounded(px + 8, iy, sidebarW - 16, 30, 8, Draw.withAlpha(0xFFFFFFFF, 0.05f));
            // icon
            int ic = px + 20;
            int cc = sel ? accent : 0xFF64748B;
            drawCategoryIcon(d, i, ic, iy + 11, cc);
            d.text(cats.get(i).name, px + 38, iy + 11, sel ? 0xFFF8FAFC : 0xFF94A3B8, false);
            if (sel) d.fill(px + sidebarW - 22, iy + 14, px + sidebarW - 18, iy + 16, accent);
        }

        // version footer
        if (State.irisShaders) {
            d.text("Iris shaders on", px + 14, py + ph - 46, Draw.withAlpha(0xFFFBBF24, e), false);
            d.text("sky + fog paused", px + 14, py + ph - 34, Draw.withAlpha(0xFF94A3B8, e), false);
        }
        d.text("Kaleido " + KaleidoClient.VERSION, px + 14, py + ph - 34 + (State.irisShaders ? -10 : 0), Draw.withAlpha(0xFF64748B, e), false);
        d.text("MC " + KaleidoClient.MINECRAFT, px + 14, py + ph - 22, Draw.withAlpha(0xFF475569, e), false);
    }

    private void drawCategoryIcon(Draw d, int index, int x, int y, int c) {
        switch (index) {
            case 0 -> { // sky: sun + horizon
                d.rounded(x, y + 4, 10, 2, 1, c);
                d.rounded(x + 3, y, 4, 4, 2, c);
            }
            case 1 -> { // view model: hand block
                d.rounded(x, y, 6, 10, 2, c);
                d.rounded(x + 6, y + 3, 4, 7, 2, c);
            }
            case 2 -> { // fog: three bars
                d.rounded(x, y, 10, 2, 1, c);
                d.rounded(x + 2, y + 4, 8, 2, 1, c);
                d.rounded(x, y + 8, 6, 2, 1, c);
            }
            case 3 -> { // target: crosshair
                d.rounded(x + 4, y, 2, 4, 1, c);
                d.rounded(x + 4, y + 6, 2, 4, 1, c);
                d.rounded(x, y + 4, 4, 2, 1, c);
                d.rounded(x + 6, y + 4, 4, 2, 1, c);
                d.rounded(x + 4, y + 4, 2, 2, 1, c);
            }
            case 4 -> { // effects: sparkles
                d.rounded(x + 3, y, 4, 10, 2, c);
                d.rounded(x, y + 3, 10, 4, 2, c);
            }
            default -> { // hud: grid
                d.rounded(x, y, 4, 4, 1, c);
                d.rounded(x + 6, y, 4, 4, 1, c);
                d.rounded(x, y + 6, 4, 4, 1, c);
                d.rounded(x + 6, y + 6, 4, 4, 1, c);
            }
        }
    }

    private void drawHeader(Draw d, int mouseX, int mouseY, int accent, float e) {
        int sx = contentX, sy = py + 9, sw = contentW, sh = 24;
        boolean focused = searchFocused;
        d.rounded(sx, sy, sw, sh, 8, Draw.withAlpha(0xFF161B29, e));
        if (focused) d.rounded(sx, sy, sw, sh, 8, Draw.withAlpha(accent, 0.10f));
        if (focused) {
            // accent underline
            d.rounded(sx + 8, sy + sh - 2, sw - 16, 1, 1, Draw.withAlpha(accent, 0.9f));
        }
        // magnifier icon
        int ix = sx + 9, iy = sy + 8;
        d.rounded(ix, iy, 6, 6, 3, 0x00000000);
        d.fill(ix + 1, iy, ix + 5, iy + 1, 0xFF94A3B8);
        d.fill(ix + 1, iy + 5, ix + 5, iy + 6, 0xFF94A3B8);
        d.fill(ix, iy + 1, ix + 1, iy + 5, 0xFF94A3B8);
        d.fill(ix + 5, iy + 1, ix + 6, iy + 5, 0xFF94A3B8);
        d.fill(ix + 5, iy + 5, ix + 8, iy + 7, 0xFF94A3B8);
        if (search.isEmpty()) {
            d.text(focused ? "Type to search settings..." : "Search settings", sx + 22, sy + 8, 0xFF64748B, false);
        } else {
            d.text(search, sx + 22, sy + 8, 0xFFF1F5F9, false);
        }
        if (focused && (System.currentTimeMillis() / 500) % 2 == 0) {
            int cw = search.isEmpty() ? 0 : font.width(search);
            d.fill(sx + 22 + cw + 1, sy + 6, sx + 23 + cw, sy + 17, accent);
        }
        if (!search.isEmpty()) {
            int cx = sx + sw - 18;
            d.fill(cx + 3, sy + 8, cx + 4, sy + 16, 0xFF94A3B8);
            d.fill(cx + 8, sy + 8, cx + 9, sy + 16, 0xFF94A3B8);
            d.fill(cx + 4, sy + 9, cx + 8, sy + 10, 0xFF94A3B8);
            d.fill(cx + 4, sy + 14, cx + 8, sy + 15, 0xFF94A3B8);
        }
    }

    private void drawRows(Draw d, int mouseX, int mouseY, int accent, float e) {
        String q = search.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) {
            Schema.Category cat = categories().get(category);
            d.text(cat.subtitle, contentX, py + ph - 62, Draw.withAlpha(0xFF64748B, 0.0f), false);
        }
        d.scissor(contentX - 4, contentTop, previewX - 6, contentBottom);
        boolean anyShown = false;
        for (int i = 0; i < rows.size() && i < hoverAnim.length; i++) {
            Row r = rows.get(i);
            if (r.y + r.h < contentTop - 4 || r.y > contentBottom + 4) continue;
            anyShown = true;
            if (r.header != null) {
                d.text(r.header.toUpperCase(Locale.ROOT), r.x + 2, r.y + 6, Draw.withAlpha(accent, 0.9f), false);
                d.fill(r.x + 2 + font.width(r.header.toUpperCase(Locale.ROOT)) + 8, r.y + 11, r.x + r.w - 4, r.y + 12, Draw.withAlpha(0xFFFFFFFF, 0.06f));
                continue;
            }
            drawSettingRow(d, r, hoverAnim[i], accent, e, i);
        }
        if (!anyShown) {
            d.textCentered("No settings match \"" + search + "\"", contentX + contentW / 2, contentTop + 40, 0xFF64748B, false);
        }
        d.unscissor();

        // scrollbar
        float ms = maxScroll();
        if (ms > 0.5f) {
            int trackX = previewX - 12;
            int trackY = contentTop;
            int trackH = contentBottom - contentTop;
            d.rounded(trackX, trackY, 3, trackH, 2, Draw.withAlpha(0xFFFFFFFF, 0.05f));
            int thumbH = Math.max(24, Math.round(trackH * (trackH / (trackH + ms))));
            int thumbY = trackY + Math.round((trackH - thumbH) * (scroll / ms));
            d.rounded(trackX, thumbY, 3, thumbH, 2, Draw.withAlpha(accent, 0.8f));
        }

        // category summary at bottom of content area
        if (q.isEmpty()) {
            String sub = categories().get(category).subtitle;
            d.text(sub, contentX, contentBottom - 10, 0xFF64748B, false);
        }
    }

    private void drawSettingRow(Draw d, Row r, float hover, int accent, float e, int index) {
        Schema.Setting s = r.setting;
        boolean active = isActive(s);
        int bg = Draw.lerpColor(Draw.withAlpha(0xFF141926, 0.85f * e), Draw.withAlpha(0xFF1B2233, 0.95f * e), hover);
        d.rounded(r.x, r.y, r.w, r.h, 8, bg);
        if (hover > 0.01f) {
            d.rounded(r.x, r.y, r.w, r.h, 8, Draw.withAlpha(accent, 0.07f * hover));
        }
        if (!s.isDefault()) {
            // modified marker
            d.rounded(r.x + 1, r.y + 12, 2, 10, 1, Draw.withAlpha(accent, 0.9f));
            d.rounded(r.x + 1, r.y + 12, 2, 10, 1, Draw.withAlpha(accent, 0.9f * e));
        }
        int labelColor = active ? 0xFFF1F5F9 : 0xFFAEB8C7;
        d.text(s.label, r.x + 10, r.y + 5, labelColor, false);

        switch (s.type) {
            case TOGGLE -> {
                boolean on = (Boolean) s.value();
                int tw = 26, th = 14;
                int tx = r.x + r.w - tw - 8, ty = r.y + 10;
                d.rounded(tx, ty, tw, th, 7, on ? Draw.withAlpha(accent, 0.95f) : 0xFF2A3244);
                int kx = on ? tx + tw - 12 : tx + 2;
                d.rounded(kx, ty + 2, 10, 10, 5, on ? 0xFFFFFFFF : 0xFF94A3B8);
                d.rounded(tx, ty, tw, th, 7, Draw.withAlpha(accent, 0.25f * hover * (on ? 1f : 0.4f)));
            }
            case SLIDER -> {
                float v = (Float) s.value();
                float t = (s.max - s.min) < 1e-6f ? 0f : Mth.clamp((v - s.min) / (s.max - s.min), 0f, 1f);
                String val = formatValue(s, v);
                d.text(val, r.x + r.w - 10 - font.width(val), r.y + 5, 0xFFE2E8F0, false);
                int tx = r.x + 10, tw = r.w - 20, ty = r.y + 21;
                d.rounded(tx, ty, tw, 4, 2, 0xFF232B3D);
                int fw = Math.max(4, Math.round(tw * t));
                d.rounded(tx, ty, fw, 4, 2, Draw.withAlpha(accent, 0.95f));
                int kx = tx + Math.round(tw * t) - 4;
                boolean drag = draggingSlider == s;
                d.rounded(kx - 1, ty - 3, 10, 10, 5, drag ? 0xFFFFFFFF : 0xFFE2E8F0);
                d.rounded(kx, ty - 2, 8, 8, 4, accent);
                d.rounded(kx + 2, ty, 4, 4, 2, 0xFFFFFFFF);
            }
            case COLOR -> {
                int c = (Integer) s.value();
                int sw = 30, sh = 16;
                int sx = r.x + r.w - sw - 8, sy = r.y + 9;
                // checkerboard-ish border for alpha
                d.rounded(sx - 1, sy - 1, sw + 2, sh + 2, 5, 0xFF2A3244);
                d.rounded(sx, sy, sw, sh, 4, c | 0xFF000000);
                if ((c >>> 24) < 255) {
                    d.rounded(sx, sy, sw / 2, sh, 4, c);
                }
                d.rounded(sx, sy, sw, sh, 4, Draw.withAlpha(0xFFFFFFFF, 0.10f + 0.15f * hover));
                // shine
                d.fill(sx + 3, sy + 2, sx + sw - 3, sy + 3, Draw.withAlpha(0xFFFFFFFF, 0.25f));
            }
            case CHOICE -> {
                int idx = Math.round((Float) s.value());
                String lbl = s.optionLabels[Math.min(idx, s.optionLabels.length - 1)];
                int aw = 12;
                int rx = r.x + r.w - 8;
                int lx = rx - aw - font.width(lbl) - 6;
                d.text(lbl, lx, r.y + 5, 0xFFE2E8F0, false);
                // left arrow
                d.rounded(lx - aw - 4, r.y + 8, 4, 2, 1, hover > 0.3f ? accent : 0xFF64748B);
                d.rounded(lx - aw - 2, r.y + 6, 2, 2, 1, hover > 0.3f ? accent : 0xFF64748B);
                d.rounded(lx - aw - 2, r.y + 10, 2, 2, 1, hover > 0.3f ? accent : 0xFF64748B);
                // right arrow
                d.rounded(rx - 4, r.y + 8, 4, 2, 1, hover > 0.3f ? accent : 0xFF64748B);
                d.rounded(rx - 2, r.y + 6, 2, 2, 1, hover > 0.3f ? accent : 0xFF64748B);
                d.rounded(rx - 2, r.y + 10, 2, 2, 1, hover > 0.3f ? accent : 0xFF64748B);
            }
        }
    }

    private boolean isActive(Schema.Setting s) {
        // logical "feature on" state comes from the live derived state
        return switch (s.id) {
            case "sky.enabled", "sky.top", "sky.horizon", "sky.blend", "sky.starDensity", "sky.starColor", "sky.aurora",
                 "sky.sunScale", "sky.moonScale", "sky.timeOverride", "sky.timeOfDay" -> State.skyActive;
            case "vm.enabled" -> State.vmActive;
            case "fog.enabled", "fog.color", "fog.strength", "fog.start", "fog.end" -> State.fogActive;
            case "target.outlineEnabled", "target.outlineColor", "target.outlineWidth" -> State.outlineActive;
            case "target.crosshairEnabled", "target.crosshairStyle", "target.crosshairColor", "target.crosshairSize",
                 "target.crosshairGap", "target.crosshairThickness", "target.crosshairOutline" -> State.crosshairActive;
            case "target.hitEnabled", "target.hitColor", "target.hitCount", "target.hitSize" -> State.hitActive;
            case "fx.trailsEnabled", "fx.trailColor", "fx.trailIntensity" -> State.trailsActive;
            case "fx.ambientEnabled", "fx.ambientColor", "fx.ambientDensity" -> State.ambientActive;
            case "fx.gradeEnabled", "fx.gradeTint", "fx.gradeStrength", "fx.gradeVignette" -> State.gradeActive;
            case "fx.zoomFov", "fx.zoomEase" -> true;
            case "hud.fps" -> State.hudFps;
            case "hud.coords" -> State.hudCoords;
            case "hud.armor" -> State.hudArmor;
            case "hud.potions" -> State.hudPotions;
            case "hud.keystrokes" -> State.hudKeystrokes;
            default -> true;
        };
    }

    private String formatValue(Schema.Setting s, float v) {
        String num;
        if (s.step >= 1f) num = String.valueOf(Math.round(v));
        else num = String.format(Locale.ROOT, "%.2f", v);
        String suffix = s.suffix;
        if (suffix.equals("%")) {
            return Math.round(v * 100f) + "%";
        }
        return num + suffix;
    }

    private void drawFooter(Draw d, int mouseX, int mouseY, int accent, float e, float dt) {
        int fy = py + ph - 32;
        int bx = contentX;
        // Reset tab
        bx = drawButton(d, "Reset tab", bx, fy, mouseX, mouseY, accent, e, 0) + 6;
        bx = drawButton(d, "Reset all", bx, fy, mouseX, mouseY, accent, e, 1) + 6;
        bx = drawButton(d, "Presets", bx, fy, mouseX, mouseY, accent, e, 2) + 6;
        if (categories().get(category).hasHudEditor) {
            bx = drawButton(d, "Edit HUD layout", bx, fy, mouseX, mouseY, accent, e, 3) + 6;
        }

        // accent dots
        int total = ACCENTS.length * 18;
        int ax = px + pw - 14 - total;
        for (int i = 0; i < ACCENTS.length; i++) {
            int cx = ax + i * 18;
            boolean hov = mouseX >= cx && mouseX < cx + 16 && mouseY >= fy + 4 && mouseY < fy + 20;
            accentHover[i] += ((hov ? 1f : 0f) - accentHover[i]) * Math.min(1f, dt * 20f);
            int s = 12 + Math.round(accentHover[i] * 4f);
            int off = (16 - s) / 2;
            if (Config.get().accent == ACCENTS[i]) {
                d.rounded(cx - 2, fy + 2, 20, 20, 10, Draw.withAlpha(ACCENTS[i], 0.30f));
            }
            d.rounded(cx + off, fy + 4 + off, s, s, s / 2, ACCENTS[i]);
        }
    }

    private int drawButton(Draw d, String label, int x, int y, int mouseX, int mouseY, int accent, float e, int id) {
        int w = 20 + font.width(label);
        boolean hov = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + 22;
        d.rounded(x, y, w, 22, 7, hov ? Draw.withAlpha(accent, 0.28f) : Draw.withAlpha(0xFF1B2233, 0.9f * e));
        d.text(label, x + 10, y + 7, hov ? 0xFFFFFFFF : 0xFFCBD5E1, false);
        return x + w;
    }

    // ------------------------------------------------------------------ preview

    private void drawPreview(Draw d, int accent, float e) {
        int x = previewX, y = contentTop - 4, w = previewW, h = contentBottom - contentTop + 8;
        d.rounded(x, y, w, h, 10, Draw.withAlpha(0xFF0A0D14, 0.95f * e));
        d.rounded(x, y, w, h, 10, Draw.withAlpha(0xFFFFFFFF, 0.04f * e));
        d.text("LIVE PREVIEW", x + 10, y + 8, 0xFF64748B, false);

        int sx = x + 10, sy = y + 22, sw = w - 20, sh = Math.min(h - 34, Math.round(sw * 0.62f));
        // ---- mini sky scene, drawn clipped to the scene rectangle
        d.pushMatrix();
        d.scissor(sx, sy, sx + sw, sy + sh);
        // sky gradient
        int top, horizon;
        if (State.skyActive) {
            top = State.skyTop | 0xFF000000;
            horizon = State.skyHorizon | 0xFF000000;
        } else {
            top = 0xFF3B6FD4;
            horizon = 0xFF9CC4FF;
        }
        d.gradient(sx, sy, sx + sw, sy + sh, top, horizon);
        long t = System.currentTimeMillis();
        float time = (t % 12000) / 12000f;
        // stars
        if (State.skyActive) {
            int starCount = Math.round(26 * State.skyStarDensity);
            for (int i = 0; i < starCount; i++) {
                int hx = (i * 73 + 17) % 97;
                int hy = (i * 37 + 11) % 53;
                float tw = 0.55f + 0.45f * (float) Math.sin(time * 20f + i);
                int px = sx + 3 + (hx * (sw - 6)) / 97;
                int pyy = sy + 2 + (hy * (sh / 2)) / 53;
                d.fill(px, pyy, px + 1, pyy + 1, Draw.withAlpha(State.skyStarColor | 0xFF000000, 0.9f * tw * Math.min(1f, State.skyStarDensity)));
            }
        }
        // aurora bands
        if (State.skyActive && State.skyAurora > 0.01f) {
            for (int band = 0; band < 3; band++) {
                for (int i = 0; i < sw; i += 2) {
                    float ph = i * 0.06f + time * (6f + band) + band * 1.7f;
                    int bh = 10 + Math.round(8f * (float) Math.sin(ph) + 4f * (float) Math.sin(ph * 2.3f));
                    int by = sy + sh / 2 - 24 + band * 9 + Math.round(3f * (float) Math.sin(ph * 0.7f + 1.2f));
                    int col = band == 0 ? 0xFF3DF5C8 : (band == 1 ? 0xFF7C5CFF : 0xFFFF5CD6);
                    d.fill(sx + i, by - bh, sx + i + 2, by + 4, Draw.withAlpha(col, 0.26f * State.skyAurora));
                }
            }
        }
        // sun / moon
        float day = State.skyTimeOverride ? State.skyTime : 0.5f + 0.25f * (float) Math.sin(time * Math.PI * 2);
        int sunSize = Math.round(14 * (State.skyActive ? State.skySunScale : 1f));
        int sunX = sx + Math.round(sw * 0.2f + sw * 0.6f * day) - sunSize / 2;
        int sunY = sy + Math.round(sh * 0.42f - Math.abs((float) Math.sin(day * Math.PI)) * sh * 0.3f);
        d.rounded(sunX - 3, sunY - 3, sunSize + 6, sunSize + 6, (sunSize + 6) / 2, 0x33FFE08A);
        d.rounded(sunX, sunY, sunSize, sunSize, sunSize / 2, 0xFFFFE9A3);
        int moonSize = Math.round(11 * (State.skyActive ? State.skyMoonScale : 1f));
        int moonX = sx + sw - 14 - moonSize / 2;
        int moonY = sy + 10;
        d.rounded(moonX, moonY, moonSize, moonSize, moonSize / 2, 0xFFE2E8F0);
        d.rounded(moonX + moonSize / 3, moonY, moonSize, moonSize, moonSize / 2, top);

        // ground
        int gy = sy + Math.round(sh * 0.72f);
        d.gradient(sx, gy, sx + sw, sy + sh, Draw.withAlpha(horizon, 0.55f), 0xFF070A12);
        d.fill(sx, gy, sx + sw, gy + 1, Draw.withAlpha(horizon, 0.9f));

        // fog wash
        if (State.fogActive) {
            int fc = State.fogColor | 0xFF000000;
            d.gradient(sx, sy + sh / 2, sx + sw, sy + sh, Draw.withAlpha(fc, 0.0f), Draw.withAlpha(fc, 0.75f * State.fogStrength));
        }

        // hand view model indicator
        if (State.vmActive) {
            d.pushMatrix();
            d.translate(sx + sw - 34 - State.vmMainX * 24f, sy + sh - 20 + State.vmMainY * 24f);
            d.rotate((float) Math.toRadians(State.vmMainRotZ * 0.6f));
            d.scale(Math.max(0.4f, State.vmMainScale * 0.6f));
            d.rounded(-10, -22, 20, 34, 6, 0xFFF2C6A0);
            d.rounded(-10, -22, 20, 10, 6, 0xFF3B82F6);
            d.popMatrix();
        }

        // colour grade
        if (State.gradeActive) {
            d.fill(sx, sy, sx + sw, sy + sh, Draw.withAlpha(State.gradeTint | 0xFF000000, State.gradeStrength));
            int vg = Math.round(10 + 14 * State.gradeVignette);
            d.gradient(sx, sy, sx + sw, sy + vg, 0x66000000, 0x00000000);
            d.gradient(sx, sy + sh - vg, sx + sw, sy + sh, 0x00000000, 0x66000000);
        }

        // block outline
        if (State.outlineActive) {
            int obx = sx + 14, oby = gy - 26, ow = 26, oh = 26;
            d.rounded(obx, oby, ow, oh, 3, Draw.withAlpha(0xFF000000, 0.25f));
            int t2 = Math.max(1, Math.round(State.outlineWidth * 0.7f));
            int oc = State.outlineColor | 0xFF000000;
            d.fill(obx, oby, obx + ow, oby + t2, oc);
            d.fill(obx, oby + oh - t2, obx + ow, oby + oh, oc);
            d.fill(obx, oby, obx + t2, oby + oh, oc);
            d.fill(obx + ow - t2, oby, obx + ow, oby + oh, oc);
        }

        // crosshair in the centre of the scene
        if (State.crosshairActive) {
            Crosshair.draw(d, sx + sw / 2 + 22, sy + Math.round(sh * 0.42f));
        } else {
            vanillaCrosshair(d, sx + sw / 2 + 22, sy + Math.round(sh * 0.42f));
        }
        d.unscissor();
        d.popMatrix();

        // caption / chips
        int cy = sy + sh + 8;
        chip(d, State.skyActive ? "sky on" : "sky off", sx, cy, sw, State.skyActive, accent);
        cy += 16;
        chip(d, State.fogActive ? "fog on" : "fog off", sx, cy, sw, State.fogActive, accent);
        cy += 16;
        chip(d, State.crosshairActive ? "crosshair on" : "crosshair off", sx, cy, sw, State.crosshairActive, accent);
        cy += 16;
        if (cy + 14 < y + h) {
            chip(d, State.gradeActive ? "grade on" : "grade off", sx, cy, sw, State.gradeActive, accent);
        }
    }

    private void chip(Draw d, String text, int x, int y, int w, boolean on, int accent) {
        d.rounded(x, y, w, 13, 4, on ? Draw.withAlpha(accent, 0.22f) : Draw.withAlpha(0xFFFFFFFF, 0.04f));
        d.rounded(x + 4, y + 4, 5, 5, 3, on ? accent : 0xFF475569);
        d.text(text, x + 13, y + 3, on ? 0xFFF1F5F9 : 0xFF64748B, false);
    }

    private void vanillaCrosshair(Draw d, int cx, int cy) {
        for (int i = -5; i <= 5; i++) {
            if (Math.abs(i) < 2) continue;
            d.fill(cx + i, cy - 1, cx + i + 1, cy + 1, 0xE6FFFFFF);
            d.fill(cx - 1, cy + i, cx + 1, cy + i + 1, 0xE6FFFFFF);
        }
    }

    // ------------------------------------------------------------------ popups

    private void drawColorPopup(Draw d, int mouseX, int mouseY, int accent, float e) {
        int w = 204, h = 168;
        int x = popupX, y = popupY;
        int color = (Integer) openColor.value();
        d.rounded(x - 2, y - 2, w + 4, h + 4, 11, Draw.withAlpha(0xFF000000, 0.45f));
        d.rounded(x, y, w, h, 9, 0xFF121826);
        d.fill(x + 10, y, x + w - 10, y + 1, Draw.withAlpha(accent, 0.8f));
        d.text("Color: " + openColor.label, x + 10, y + 8, 0xFFE2E8F0, false);
        // preview swatch
        d.rounded(x + w - 42, y + 6, 32, 12, 4, color | 0xFF000000);

        // palette
        for (int i = 0; i < 20; i++) {
            int cx = x + 8 + (i % 8) * 23;
            int cy = y + 22 + (i / 8) * 20;
            boolean hov = mouseX >= cx && mouseX < cx + 20 && mouseY >= cy && mouseY < cy + 17;
            d.rounded(cx, cy, 20, 17, 3, PALETTE[i]);
            if (hov) d.rounded(cx, cy, 20, 17, 3, Draw.withAlpha(0xFFFFFFFF, 0.25f));
        }

        // RGBA sliders
        String[] names = {"R", "G", "B", "A"};
        int baseY = y + 92;
        for (int i = 0; i < 4; i++) {
            int sy = baseY + i * 15;
            int val = (color >> (24 - i * 8)) & 0xFF;
            int channel = i == 0 ? 0xFFFF0000 : (i == 1 ? 0xFF00FF00 : (i == 2 ? 0xFF0000FF : 0xFF808080));
            d.text(names[i], x + 8, sy, 0xFF94A3B8, false);
            int sx = x + 22, sw = 140;
            d.rounded(sx, sy, sw, 6, 3, 0xFF232B3D);
            int fw = Math.max(3, Math.round(sw * val / 255f));
            d.rounded(sx, sy, fw, 6, 3, channel);
            int kx = sx + Math.round(sw * val / 255f);
            d.rounded(kx - 2, sy - 2, 6, 10, 3, 0xFFFFFFFF);
            d.text(String.valueOf(val), x + 168, sy, 0xFFE2E8F0, false);
        }
        d.text("Click outside to close", x + 10, y + h - 11, 0xFF475569, false);
    }

    private void drawPresetPopup(Draw d, int mouseX, int mouseY, int accent, float e) {
        List<String> names = Config.presetNames();
        int w = 232;
        int h = 42 + names.size() * 20 + 28;
        int x = px + (pw - w) / 2;
        int y = py + (ph - h) / 2;
        d.rounded(x - 3, y - 3, w + 6, h + 6, 13, Draw.withAlpha(0xFF000000, 0.5f));
        d.rounded(x, y, w, h, 10, 0xFF121826);
        d.fill(x + 10, y, x + w - 10, y + 1, accent);
        d.text("Presets", x + 12, y + 10, 0xFFF1F5F9, false);
        d.text("Click a name to apply it", x + 12, y + 24, 0xFF64748B, false);
        for (int i = 0; i < names.size(); i++) {
            String name = names.get(i);
            int ry = y + 40 + i * 20;
            boolean hov = mouseX >= x + 8 && mouseX < x + w - 30 && mouseY >= ry && mouseY < ry + 18;
            boolean active = name.equals(Config.get().currentPreset);
            d.rounded(x + 8, ry, w - 16, 18, 5, hov ? Draw.withAlpha(accent, 0.25f) : Draw.withAlpha(0xFFFFFFFF, 0.04f));
            if (active) d.rounded(x + 11, ry + 6, 6, 6, 3, accent);
            d.text(name, x + 22, ry + 5, active ? 0xFFFFFFFF : 0xFFCBD5E1, false);
            boolean delHov = mouseX >= x + w - 26 && mouseX < x + w - 8 && mouseY >= ry && mouseY < ry + 18;
            d.text("x", x + w - 21, ry + 5, delHov ? 0xFFFF6B6B : 0xFF64748B, false);
        }
        int by = y + h - 26;
        boolean hov = mouseX >= x + 8 && mouseX < x + w - 8 && mouseY >= by && mouseY < by + 18;
        d.rounded(x + 8, by, w - 16, 18, 6, hov ? Draw.withAlpha(accent, 0.9f) : Draw.withAlpha(accent, 0.6f));
        d.textCentered("Save current as new preset", x + w / 2, by + 5, 0xFF0D1018, false);
    }
}
