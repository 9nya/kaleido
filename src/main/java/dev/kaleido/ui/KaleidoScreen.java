package dev.kaleido.ui;

import dev.kaleido.Config;
import dev.kaleido.HudData;
import dev.kaleido.KaleidoClient;
import dev.kaleido.Screenshots;
import dev.kaleido.Schema;
import dev.kaleido.State;
import dev.kaleido.license.License;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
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
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The Kaleido menu: a flat, hand-built client panel. Category sidebar, search, mod cards with
 * on/off switches, a settings panel for the selected mod and a live preview canvas.
 * Square corners, 1px borders, 4px spacing grid, one accent colour, short 120-180 ms animations.
 */
public class KaleidoScreen extends Screen {
    // palette (flat, no gradients)
    private static final int WINDOW_BG = 0xFF0D0F13;
    private static final int HEADER_BG = 0xFF12151A;
    private static final int SIDEBAR_BG = 0xFF101216;
    private static final int CARD_BG = 0xFF15181E;
    private static final int CARD_ON = 0xFF1A1E26;
    private static final int HOVER_BG = 0xFF1C2029;
    private static final int ROW_BG = 0xFF12151B;
    private static final int INPUT_BG = 0xFF0A0C10;
    private static final int BORDER = 0xFF23272F;
    private static final int BORDER_HI = 0xFF3A404D;
    private static final int TRACK = 0xFF262B34;
    private static final int TEXT = 0xFFE7E9EE;
    private static final int TEXT_DIM = 0xFF8B929E;
    private static final int TEXT_MUTE = 0xFF5C6270;

    private static final int[] PALETTE = {
            0xFFFFFFFF, 0xFFC9D1DB, 0xFF8B929E, 0xFF3A404D, 0xFF111318,
            0xFFFF5A5A, 0xFFFF8A3D, 0xFFFFD23F, 0xFF9BE564, 0xFF4ADE80,
            0xFF2ED3B7, 0xFF38BDF8, 0xFF3F8CFF, 0xFF6366F1, 0xFFA855F7,
            0xFFFF5CC8, 0xFFFF8FB1, 0xFFC9A27E, 0xFF7C5CFF, 0xFF00E5FF
    };
    private static final String[] CAT_ICONS = {"fx", "star", "aura", "hud", "sky", "move"};

    private static final float ANIM_SECONDS = 0.15f;

    // layout (rebuilt every frame)
    private int wx, wy, ww, wh, headerH, sidebarW, mainX, mainW, previewX = -1, previewW;
    private int cardsY, cardsH, settingsY, listY, listH;
    private int searchX, searchY, searchW, presetsX, presetsW, closeX, previewToggleX;
    private boolean narrow, narrowPreview;
    private int cvX, cvY, cvW, cvH;
    private int pItemX, pItemW, pNightX, pNightW, pCmpX, pCmpW, pResetX, pResetY;
    private int presetPopX, presetPopY, presetPopW, presetPopH;
    private int colorPopX, colorPopY;
    private int licBtnX, licBtnY, licBtnW = 1, licBtnH = 1;
    private int licChipX, licChipW = 1, licToggleX = -100;
    private int undoX, undoW = 1;
    private final List<Config> undoStack = new ArrayList<>();
    private int dragSplit = -1;

    // state
    private int cat;
    private String selectedMod = "aura";
    private String search = "";
    private boolean searchFocused;
    private double settingsScroll, settingsTarget, gridScroll, gridTarget;
    private float tabY = -1f;
    private long lastFrame = System.nanoTime();
    private long openedAt = System.nanoTime();
    private String toast = "";
    private long toastUntil;
    private Schema.Setting dragSlider;
    private int dragSliderX, dragSliderW;
    private int dragPreview = -1;
    private double dragPrevX;
    private Schema.Setting colorOpen;
    private boolean presetOpen;
    private String presetInput = "";
    private boolean presetNameFocused;
    private int presetHover = -1;

    private final Preview preview = new Preview();
    private final List<Card> cards = new ArrayList<>();
    private final List<Row> rows = new ArrayList<>();
    private final Map<Integer, float[]> animStates = new HashMap<>();
    private int cardCols = 2;
    private int cardFullH;

    private static final class Card {
        Schema.Mod mod;
        int x, y, w, h;
    }

    private static final class Row {
        Schema.Setting setting;
        int x, y, w, h;
    }

    public KaleidoScreen() {
        super(Component.literal("Kaleido"));
    }

    /** Opens the menu (from the HUD editor or a key). */
    public static void openNow() {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        GameCompat.openScreen(mc, new KaleidoScreen());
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
    protected void init() {
        lastFrame = System.nanoTime();
        openedAt = lastFrame;
        if (Schema.mod(selectedMod) == null) selectedMod = Schema.mods().get(0).id;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        Config.save();
        if (minecraft != null) {
            if (minecraft.player == null) {
                GameCompat.openScreen(minecraft, new TitleScreen());
            } else {
                GameCompat.openScreen(minecraft, null);
            }
        }
    }

    private void toast(String text) {
        toast = text;
        toastUntil = System.nanoTime() + 1_900_000_000L;
    }

    /** Remembers the config before a change so Undo can go back. */
    private void pushUndo() {
        undoStack.add(Config.copyOf(Config.get()));
        if (undoStack.size() > 32) undoStack.remove(0);
    }

    private void undo() {
        if (undoStack.isEmpty()) {
            toast("Nothing to undo");
            return;
        }
        Config.replace(undoStack.remove(undoStack.size() - 1));
        toast("Undone");
    }

    // ------------------------------------------------------------------ animation helpers

    /** Frame delta in seconds, clamped. */
    private float frameDt = 0.016f;

    private float dt() {
        long now = System.nanoTime();
        float d = Math.min(0.1f, (now - lastFrame) / 1_000_000_000f);
        lastFrame = now;
        frameDt = Math.max(d, 0.0001f);
        return frameDt;
    }

    /**
     * Stored hover/toggle state. The animation itself is time based: each value remembers the
     * time of its last change and the draw code asks for the eased value, so it finishes in
     * about 150 ms no matter how many frames are rendered.
     */
    private float anim(int key, boolean on) {
        return anim(key, on, 1f);
    }

    private float anim(int key, boolean on, float weight) {
        float[] a = animStates.computeIfAbsent(key, k -> new float[]{on ? 1f : 0f, on ? 1f : 0f});
        float target = on ? 1f : 0f;
        if (a[1] != target) {
            a[1] = target;
        }
        float t = Math.min(1f, frameDt / ANIM_SECONDS) * weight;
        if (a[0] < target) a[0] = Math.min(target, a[0] + t);
        else if (a[0] > target) a[0] = Math.max(target, a[0] - t);
        float e = a[0];
        return e * e * (3f - 2f * e);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static int mix(int a, int b, float t) {
        return Draw.lerpColor(a, b, t);
    }

    // ------------------------------------------------------------------ layout

    private Schema.Mod selected() {
        Schema.Mod m = Schema.mod(selectedMod);
        return m != null ? m : Schema.mods().get(0);
    }

    private List<Schema.Mod> visibleMods() {
        String q = search.trim().toLowerCase(Locale.ROOT);
        String catId = Schema.categories().get(cat).id;
        List<Schema.Mod> out = new ArrayList<>();
        for (Schema.Mod m : Schema.mods()) {
            if (catId.equals("favorites")) {
                if (!Config.isFavorite(m.id)) continue;
            } else if (!catId.equals("all") && !m.category.equals(catId)) continue;
            if (!q.isEmpty() && !modMatches(m, q)) continue;
            out.add(m);
        }
        return out;
    }

    private static boolean modMatches(Schema.Mod m, String q) {
        if (m.name.toLowerCase(Locale.ROOT).contains(q)) return true;
        for (Schema.Setting s : m.settings) {
            if (s.label.toLowerCase(Locale.ROOT).contains(q)) return true;
        }
        return false;
    }

    private void layout() {
        ww = Math.min(width - 8, 900);
        wh = Math.min(height - 8, 560);
        wx = (width - ww) / 2;
        wy = (height - wh) / 2;
        headerH = 28;
        narrow = ww < 560;
        sidebarW = narrow ? 92 : 112;
        if (narrow) {
            previewW = 0;
            previewX = -1;
        } else {
            previewW = Mth.clamp(ww / 3, 180, 260);
            previewX = wx + ww - previewW;
        }
        mainX = wx + sidebarW;
        mainW = previewX > 0 ? previewX - mainX : wx + ww - mainX;

        closeX = wx + ww - 4 - 20;
        presetsW = 14 + font.width("Presets") + 10;
        presetsX = closeX - 4 - presetsW;
        searchW = Mth.clamp(mainW - 150, 70, 150);
        searchX = presetsX - 6 - searchW;
        searchY = wy + 4;
        previewToggleX = narrow ? searchX - 4 - 20 : -1;
        licToggleX = narrow ? previewToggleX - 4 - 20 : -100;
        undoW = 10 + font.width("Undo");
        undoX = (narrow ? licToggleX - 4 : searchX - 4) - undoW;
    }

    private void buildCards() {
        cards.clear();
        List<Schema.Mod> mods = visibleMods();
        int px = mainX + 10;
        int pw = mainW - 20;
        int top = wy + headerH + 1;
        cardsY = top + 6 + (License.isLicensed() ? 0 : 26);
        int cols = pw < 170 ? 1 : 2;
        cardCols = cols;
        int gap = 4;
        int cw = (pw - gap * (cols - 1)) / cols;
        int chh = 36;
        int n = mods.size();
        int fullH = n == 0 ? 0 : (int) Math.ceil(n / (double) cols) * (chh + gap) - gap;
        cardFullH = fullH;
        int avail = Math.max(40, Math.round((wy + wh - top - 14) * 0.46f));
        int wholeRows = Math.max(1, avail / (chh + gap));
        cardsH = Math.min(fullH, wholeRows * (chh + gap) - gap);
        float maxScroll = Math.max(0f, fullH - cardsH);
        gridTarget = Mth.clamp((float) gridTarget, 0f, maxScroll);
        gridScroll += (gridTarget - gridScroll) * Math.min(1f, 0.35f);
        for (int i = 0; i < n; i++) {
            Card c = new Card();
            c.mod = mods.get(i);
            c.x = px + (i % cols) * (cw + gap);
            c.y = cardsY + (i / cols) * (chh + gap) - Math.round((float) gridScroll);
            c.w = cw;
            c.h = chh;
            cards.add(c);
        }
    }

    private void buildRows() {
        rows.clear();
        Schema.Mod mod = selected();
        settingsY = cardsY + cardsH + 8;
        listY = settingsY + 16;
        listH = Math.max(0, wy + wh - 6 - listY);
        String q = search.trim().toLowerCase(Locale.ROOT);
        int rowH = 20;
        int y = listY;
        int full = 0;
        for (Schema.Setting s : mod.settings) {
            if (!q.isEmpty() && !s.label.toLowerCase(Locale.ROOT).contains(q)) continue;
            full += rowH;
        }
        float maxScroll = Math.max(0f, full - listH + 2);
        settingsTarget = Mth.clamp((float) settingsTarget, 0f, maxScroll);
        settingsScroll += (settingsTarget - settingsScroll) * Math.min(1f, 0.35f);
        for (Schema.Setting s : mod.settings) {
            if (!q.isEmpty() && !s.label.toLowerCase(Locale.ROOT).contains(q)) continue;
            Row r = new Row();
            r.setting = s;
            r.x = mainX + 10;
            r.w = mainW - 20;
            r.y = y - Math.round((float) settingsScroll);
            r.h = rowH;
            rows.add(r);
            y += rowH;
        }
    }

    // ------------------------------------------------------------------ render

    private void renderScreen(Draw d, int mx, int my) {
        float frameDt = dt();
        layout();
        buildCards();
        buildRows();
        int accent = State.accent;
        long now = System.nanoTime();
        float ease = 1f - (float) Math.exp(-(now - openedAt) / 1_000_000_000f / 0.07f);

        d.fill(0, 0, d.width(), d.height(), 0xC0060709);
        d.fill(wx, wy, wx + ww, wy + wh, WINDOW_BG);
        d.frame(wx, wy, ww, wh, BORDER);

        renderHeader(d, mx, my, accent);
        renderSidebar(d, mx, my, accent, frameDt);
        if (narrow && narrowPreview) {
            renderPreviewPanel(d, mx, my, mainX, wy + headerH + 1, mainW, wy + wh - 1 - (wy + headerH + 1), accent, true);
        } else {
            renderMain(d, mx, my, accent);
            if (previewW > 0) renderPreviewPanel(d, mx, my, previewX, wy + headerH + 1, previewW, wy + wh - 1 - (wy + headerH + 1), accent, false);
        }
        renderPopups(d, mx, my, accent);
        renderToast(d, now);
    }

    private void renderHeader(Draw d, int mx, int my, int accent) {
        d.fill(wx + 1, wy + 1, wx + ww - 1, wy + headerH, HEADER_BG);
        d.fill(wx + 1, wy + headerH, wx + ww - 1, wy + headerH + 1, BORDER);
        int ty = wy + (headerH - 8) / 2;
        // accent chip + wordmark + version
        d.fill(wx + 10, wy + 10, wx + 18, wy + 18, accent);
        d.text("KALEIDO", wx + 22, ty, TEXT);
        int verX = wx + 22 + d.textWidth("KALEIDO") + 6;
        if (verX + d.textWidth(KaleidoClient.VERSION) + 4 <= undoX) {
            d.text(KaleidoClient.VERSION, verX, ty + 1, TEXT_MUTE);
        }

        // license chip (wide layout only)
        if (!narrow) {
            int lx = wx + 22 + d.textWidth("KALEIDO") + 6 + d.textWidth(KaleidoClient.VERSION) + 10;
            licChipW = 16 + d.textWidth("License");
            licChipX = lx;
            boolean lh = inside(mx, my, lx, wy + 4, licChipW, 20);
            float la = anim(15, lh);
            int border = License.isLicensed() ? mix(BORDER, BORDER_HI, la) : mix(0xFF4A3A1C, 0xFFFFB020, la);
            d.fill(lx, wy + 4, lx + licChipW, wy + 24, mix(HEADER_BG, HOVER_BG, la));
            d.frame(lx, wy + 4, licChipW, 20, border);
            d.fill(lx + 6, wy + 11, lx + 10, wy + 15, License.isLicensed() ? accent : 0xFFFFB020);
            d.text("License", lx + 13, ty + 1, mix(TEXT_DIM, TEXT, la));
        } else {
            licChipW = 1;
            licChipX = -100;
        }

        // close button
        boolean closeHover = inside(mx, my, closeX, wy + 4, 20, 20);
        float ch = anim(11, closeHover);
        d.fill(closeX, wy + 4, closeX + 20, wy + 24, mix(HEADER_BG, HOVER_BG, ch));
        d.frame(closeX, wy + 4, 20, 20, mix(BORDER, BORDER_HI, ch));
        Icons.draw(d, "close", closeX + 6, wy + 10, 1, mix(TEXT_DIM, TEXT, ch));

        // presets button
        boolean presetsHover = inside(mx, my, presetsX, wy + 4, presetsW, 20) || presetOpen;
        float ph = anim(12, presetsHover);
        d.fill(presetsX, wy + 4, presetsX + presetsW, wy + 24, mix(HEADER_BG, HOVER_BG, ph));
        d.frame(presetsX, wy + 4, presetsW, 20, mix(BORDER, accent, Math.max(ph, presetOpen ? 1f : 0f)));
        d.text("Presets", presetsX + 7, ty + 1, mix(TEXT_DIM, TEXT, ph));

        // undo button
        boolean undoHover = inside(mx, my, undoX, wy + 4, undoW, 20);
        float uh = anim(18, undoHover);
        d.fill(undoX, wy + 4, undoX + undoW, wy + 24, mix(HEADER_BG, HOVER_BG, uh));
        d.frame(undoX, wy + 4, undoW, 20, mix(BORDER, BORDER_HI, uh));
        d.textCentered("Undo", undoX + undoW / 2, ty + 1, mix(TEXT_DIM, TEXT, uh));

        // search box
        boolean focusAnim = searchFocused;
        d.fill(searchX, searchY, searchX + searchW, searchY + 20, INPUT_BG);
        d.frame(searchX, searchY, searchW, 20, focusAnim ? accent : mix(BORDER, BORDER_HI, anim(13, inside(mx, my, searchX, searchY, searchW, 20))));
        Icons.draw(d, "search", searchX + 5, searchY + 6, 1, focusAnim ? TEXT_DIM : TEXT_MUTE);
        String shown = search.isEmpty() ? "Search" : d.fit(search, searchW - 26);
        d.text(shown, searchX + 17, searchY + 6, search.isEmpty() ? TEXT_MUTE : TEXT);
        if (searchFocused && ((System.currentTimeMillis() / 500L) % 2 == 0)) {
            int cx = searchX + 17 + d.textWidth(search);
            d.fill(cx, searchY + 4, cx + 1, searchY + 16, accent);
        }

        if (narrow) {
            boolean hov = inside(mx, my, previewToggleX, wy + 4, 20, 20);
            float hv = anim(14, hov || narrowPreview);
            d.fill(previewToggleX, wy + 4, previewToggleX + 20, wy + 24, narrowPreview ? CARD_ON : mix(HEADER_BG, HOVER_BG, hv));
            d.frame(previewToggleX, wy + 4, 20, 20, narrowPreview ? accent : mix(BORDER, BORDER_HI, hv));
            Icons.draw(d, "sky", previewToggleX + 4, wy + 10, 1, narrowPreview ? accent : mix(TEXT_DIM, TEXT, hv));

            boolean licHov = inside(mx, my, licToggleX, wy + 4, 20, 20);
            float lv = anim(16, licHov);
            boolean licOn = License.isLicensed();
            d.fill(licToggleX, wy + 4, licToggleX + 20, wy + 24, mix(HEADER_BG, HOVER_BG, lv));
            d.frame(licToggleX, wy + 4, 20, 20, licOn ? mix(BORDER, BORDER_HI, lv) : mix(0xFF4A3A1C, 0xFFFFB020, lv));
            Icons.draw(d, "tag", licToggleX + 4, wy + 10, 1, licOn ? mix(TEXT_DIM, TEXT, lv) : mix(0xFFD8A040, 0xFFFFD89A, lv));
        }
    }

    private void renderLicenseBanner(Draw d, int mx, int my, int accent, int px, int pw, int top) {
        if (License.isLicensed()) {
            licBtnW = 1;
            licBtnH = 1;
            return;
        }
        int bx = px, by = top + 6, bw = pw, bh = 20;
        d.fill(bx, by, bx + bw, by + bh, 0xFF1A1610);
        d.frame(bx, by, bw, bh, 0xFF4A3A1C);
        d.fill(bx, by, bx + 2, by + bh, 0xFFFFB020);
        licBtnW = 12 + d.textWidth("Activate") + 10;
        licBtnH = 14;
        licBtnX = bx + bw - 4 - licBtnW;
        licBtnY = by + 3;
        d.text(d.fit("Not activated - all features are off", bw - licBtnW - 16), bx + 8, by + 6, 0xFFFFD89A);
        boolean hov = inside(mx, my, licBtnX, licBtnY, licBtnW, licBtnH);
        float a = anim(9001, hov);
        d.fill(licBtnX, licBtnY, licBtnX + licBtnW, licBtnY + licBtnH, mix(0xFF2A2114, accent, a));
        d.frame(licBtnX, licBtnY, licBtnW, licBtnH, accent);
        d.textCentered("Activate", licBtnX + licBtnW / 2, licBtnY + 4, mix(0xFFFFD89A, 0xFFFFFFFF, a));
    }

    private void renderSidebar(Draw d, int mx, int my, int accent, float frameDt) {
        int x0 = wx + 1, x1 = wx + sidebarW;
        int top = wy + headerH + 1, bottom = wy + wh - 1;
        d.fill(x0, top, x1, bottom, SIDEBAR_BG);
        d.fill(x1 - 1, top, x1, bottom, BORDER);
        List<Schema.Category> cats = Schema.categories();
        int y0 = top + 6;
        float targetY = y0 + cat * 24;
        if (tabY < 0) tabY = targetY;
        float k = Math.min(1f, frameDt / ANIM_SECONDS);
        tabY += (targetY - tabY) * k;
        // sliding active block
        d.fill(x0, Math.round(tabY), x1 - 1, Math.round(tabY) + 22, HOVER_BG);
        d.fill(x0, Math.round(tabY), x0 + 2, Math.round(tabY) + 22, accent);
        for (int i = 0; i < cats.size(); i++) {
            int iy = y0 + i * 24;
            boolean active = i == cat;
            float hov = anim(100 + i, inside(mx, my, x0, iy, sidebarW - 1, 22) && !active);
            if (!active && hov > 0.01f) {
                d.fill(x0, iy, x1 - 1, iy + 22, mix(SIDEBAR_BG, HOVER_BG, hov));
            }
            int col = active ? TEXT : mix(TEXT_DIM, TEXT, hov);
            Icons.draw(d, CAT_ICONS[Math.min(i, CAT_ICONS.length - 1)], x0 + 8, iy + 5, 1, active ? accent : col);
            d.text(cats.get(i).name, x0 + 26, iy + 7, col);
        }
    }

    private void renderMain(Draw d, int mx, int my, int accent) {
        int px = mainX + 10;
        int pw = mainW - 20;
        int top = wy + headerH + 1;
        renderLicenseBanner(d, mx, my, accent, px, pw, top);

        // ---- mod cards grid
        List<Schema.Mod> visible = visibleMods();
        if (visible.isEmpty()) {
            d.text("No mods match", px, cardsY + 8, TEXT_DIM);
        }
        d.scissor(px, cardsY, px + pw, cardsY + Math.max(1, cardsH));
        for (Card c : cards) {
            if (c.y + c.h < cardsY - 1 || c.y > cardsY + cardsH) continue;
            boolean on = c.mod.isEnabled();
            boolean sel = c.mod.id.equals(selected().id);
            boolean hov = inside(mx, my, c.x, c.y, c.w, c.h);
            float h = anim(200 + c.mod.id.hashCode() % 1000, hov);
            float kon = anim(300 + c.mod.id.hashCode() % 1000, on);
            int bg = mix(sel ? CARD_ON : CARD_BG, HOVER_BG, h);
            d.fill(c.x, c.y, c.x + c.w, c.y + c.h, bg);
            d.frame(c.x, c.y, c.w, c.h, sel ? accent : mix(BORDER, BORDER_HI, h));
            int icol = mix(TEXT_MUTE, accent, Math.max(kon, sel ? 0.4f : 0f));
            Icons.draw(d, c.mod.icon, c.x + 6, c.y + 6, 1, icol);
            boolean fav = Config.isFavorite(c.mod.id);
            boolean favHov = inside(mx, my, c.x + c.w - 46, c.y + 4, 14, 14);
            float favA = anim(400 + c.mod.id.hashCode() % 1000, favHov);
            Icons.draw(d, "star", c.x + c.w - 42, c.y + 7, 1, fav ? accent : mix(TEXT_MUTE, TEXT, favA));
            String name = d.fit(c.mod.name, c.w - 24);
            d.text(name, c.x + 6, c.y + 22, mix(TEXT_DIM, TEXT, kon));
            drawSwitch(d, c.x + c.w - 6 - 22, c.y + 6, 22, 10, kon, accent, CARD_BG);
        }
        d.unscissor();
        // grid scroll indicator
        if (cardFullH > cardsH) {
            drawScrollbar(d, px + pw - 2, cardsY, cardsH, cardFullH, cardsH, (float) gridScroll, accent, false);
        }

        // ---- settings panel header
        Schema.Mod mod = selected();
        Icons.draw(d, mod.icon, px, settingsY + 2, 1, accent);
        d.text(d.fit(mod.name, pw - 56), px + 18, settingsY + 4, TEXT);
        int rw = 8 + d.textWidth("Reset") + 8;
        int rx = px + pw - rw;
        boolean rHov = inside(mx, my, rx, settingsY, rw, 13);
        float rh = anim(41, rHov);
        d.fill(rx, settingsY, rx + rw, settingsY + 13, mix(WINDOW_BG, HOVER_BG, rh));
        d.frame(rx, settingsY, rw, 13, mix(BORDER, BORDER_HI, rh));
        d.text("Reset", rx + 8, settingsY + 3, mix(TEXT_DIM, TEXT, rh));

        // ---- settings rows
        if (listH < 8) return;
        d.scissor(px, listY, px + pw, listY + listH);
        int rowIndex = 0;
        for (Row r : rows) {
            Schema.Setting s = r.setting;
            if (r.y + r.h < listY || r.y > listY + listH) {
                rowIndex++;
                continue;
            }
            boolean hov = inside(mx, my, r.x, r.y, r.w, r.h - 1) && my >= listY && my < listY + listH;
            float hv = anim(1000 + (s.id.hashCode() % 5000), hov);
            if (hv > 0.01f) d.fill(r.x, r.y, r.x + r.w, r.y + r.h - 1, mix(WINDOW_BG, ROW_BG, hv));
            int ctrlW = controlWidth(d, s);
            String label = d.fit(s.label, r.w - ctrlW - 12);
            d.text(label, r.x + 4, r.y + 6, mix(TEXT_DIM, TEXT, Math.max(hv, 0.55f)));
            renderControl(d, s, r.x + 4, r.y, r.w - 8, r.h, mx, my, accent, rowIndex);
            rowIndex++;
        }
        d.unscissor();
        int full = rows.size() * 20;
        if (full > listH) {
            drawScrollbar(d, px + pw - 2, listY, listH, full, listH, (float) settingsScroll, accent, false);
        }
    }

    private void drawSwitch(Draw d, int x, int y, int w, int h, float k, int accent, int under) {
        int bg = mix(TRACK, accent, k);
        d.fill(x, y, x + w, y + h, bg);
        d.frame(x, y, w, h, mix(BORDER_HI, accent, k));
        int kx = x + 1 + Math.round(k * (w - 2 - 8));
        d.fill(kx, y + 2, kx + 8, y + h - 2, mix(TEXT_DIM, 0xFF0B0D11, k));
    }

    private void drawScrollbar(Draw d, int x, int y, int viewH, int contentH, int realView, float scroll, int accent, boolean right) {
        if (contentH <= viewH || viewH <= 4) return;
        d.fill(x, y, x + 2, y + viewH, WINDOW_BG);
        int thumbH = Math.max(10, Math.round(viewH * (viewH / (float) contentH)));
        float t = scroll / Math.max(1f, contentH - realView);
        int ty = y + Math.round((viewH - thumbH) * Mth.clamp(t, 0f, 1f));
        d.fill(x, ty, x + 2, ty + thumbH, mix(TRACK, accent, 0.75f));
    }

    private int controlWidth(Draw d, Schema.Setting s) {
        return switch (s.type) {
            case TOGGLE -> 22;
            case SLIDER -> 8 + 56 + 4 + 34;
            case COLOR -> 16;
            case CHOICE -> 78;
            case ACTION -> 36;
        };
    }

    private String formatValue(Schema.Setting s) {
        Object v = s.value();
        if (!(v instanceof Float f)) return String.valueOf(v);
        String suf = s.suffix;
        if (suf.equals("%")) return Math.round(f * 100f) + "%";
        if (suf.equals("x")) return String.format(Locale.ROOT, "%.2f", f) + "x";
        if (suf.equals("\u00b0")) return Math.round(f) + "\u00b0";
        if (suf.equals("px")) return Math.round(f) + "px";
        if (suf.equals(" blocks")) return Math.round(f) + "b";
        if (s.step >= 1f) return String.valueOf(Math.round(f));
        return String.format(Locale.ROOT, "%.2f", f);
    }

    private float quantize(Schema.Setting s, float raw) {
        float step = s.step <= 0f ? 0.01f : s.step;
        float q = Math.round((raw - s.min) / step) * step + s.min;
        return Mth.clamp(q, s.min, s.max);
    }

    private void renderControl(Draw d, Schema.Setting s, int rx, int ry, int rw, int rh, int mx, int my, int accent, int rowIndex) {
        int right = rx + rw;
        switch (s.type) {
            case TOGGLE -> {
                boolean on = Boolean.TRUE.equals(s.value());
                float k = anim(5000 + (s.id.hashCode() % 5000), on);
                drawSwitch(d, right - 22, ry + 5, 22, 10, k, accent, WINDOW_BG);
            }
            case SLIDER -> {
                float f = ((Number) s.value()).floatValue();
                String val = formatValue(s);
                int vw = d.textWidth(val);
                d.text(val, right - vw, ry + 6, TEXT);
                int tw = 56;
                int tx = right - vw - 6 - tw;
                int ty = ry + 9;
                float t = Mth.clamp((f - s.min) / (s.max - s.min), 0f, 1f);
                d.fill(tx, ty, tx + tw, ty + 2, TRACK);
                d.fill(tx, ty, tx + Math.round(tw * t), ty + 2, accent);
                int kx = tx + Math.round((tw - 3) * t);
                d.fill(kx, ry + 5, kx + 3, ry + 15, TEXT);
            }
            case COLOR -> {
                int col = (Integer) s.value() | 0xFF000000;
                int cxp = right - 16;
                boolean hov = inside(mx, my, cxp, ry + 5, 16, 10);
                d.fill(cxp, ry + 5, cxp + 16, ry + 15, col);
                d.frame(cxp, ry + 5, 16, 10, hov ? accent : BORDER_HI);
            }
            case CHOICE -> {
                int cx = right - 78;
                int idx = Math.round(((Number) s.value()).floatValue());
                int n = s.optionLabels.length;
                boolean leftHov = inside(mx, my, cx, ry + 4, 12, 12);
                boolean rightHov = inside(mx, my, cx + 66, ry + 4, 12, 12);
                float lh = anim(6000 + (s.id.hashCode() % 4000), leftHov);
                float rh2 = anim(6500 + (s.id.hashCode() % 4000), rightHov);
                d.fill(cx, ry + 4, cx + 12, ry + 16, mix(WINDOW_BG, HOVER_BG, lh));
                Icons.draw(d, "left", cx + 2, ry + 6, 1, mix(TEXT_DIM, TEXT, lh));
                d.fill(cx + 66, ry + 4, cx + 78, ry + 16, mix(WINDOW_BG, HOVER_BG, rh2));
                Icons.draw(d, "right", cx + 68, ry + 6, 1, mix(TEXT_DIM, TEXT, rh2));
                String lbl = s.optionLabels[Mth.clamp(idx, 0, n - 1)];
                d.textCentered(d.fit(lbl, 52), cx + 39, ry + 6, TEXT);
            }
            case ACTION -> {
                int bw = 36;
                int bx = right - bw;
                boolean hov = inside(mx, my, bx, ry + 2, bw, 16);
                float hv = anim(7000 + (s.id.hashCode() % 3000), hov);
                d.fill(bx, ry + 2, bx + bw, ry + 18, mix(CARD_BG, HOVER_BG, hv));
                d.frame(bx, ry + 2, bw, 16, mix(BORDER, accent, hv));
                d.textCentered("Run", bx + bw / 2, ry + 6, mix(TEXT_DIM, TEXT, hv));
            }
        }
    }

    // ------------------------------------------------------------------ preview panel

    private void renderPreviewPanel(Draw d, int mx, int my, int x, int top, int w, int h, int accent, boolean narrowMode) {
        if (!narrowMode) {
            d.fill(x, top, x + w - 1, top + h, SIDEBAR_BG);
            d.fill(x, top, x + 1, top + h, BORDER);
        }
        int pad = 8;
        int cx = x + (narrowMode ? 10 : pad);
        int cw = w - (narrowMode ? 20 : pad * 2);
        d.text("LIVE PREVIEW", cx, top + 8, TEXT_MUTE);
        String modName = d.fit(selected().name, cw);
        d.textRight(modName, cx + cw, top + 8, TEXT_DIM);
        cvX = cx;
        cvY = top + 20;
        cvW = cw;
        cvH = Math.round(cw * 9f / 16f);
        if (narrowMode) cvH = Math.min(cvH, Math.max(60, h - 96));
        preview.render(d, selected().id, cvX, cvY, cvW, cvH);
        d.frame(cvX, cvY, cvW, cvH, BORDER);

        int by = cvY + cvH + 6;
        int gap = 4;
        int wItem = Math.round((cw - gap * 2) * 0.44f);
        int wNight = Math.round((cw - gap * 2) * 0.24f);
        int wCmp = cw - gap * 2 - wItem - wNight;
        pItemX = cx; pItemW = wItem;
        pNightX = cx + wItem + gap; pNightW = wNight;
        pCmpX = pNightX + wNight + gap; pCmpW = wCmp;
        previewButton(d, pItemX, by, pItemW, 16, Preview.ITEM_NAMES[preview.item], inside(mx, my, pItemX, by, pItemW, 16), false, accent);
        previewButton(d, pNightX, by, pNightW, 16, preview.night ? "Night" : "Day", inside(mx, my, pNightX, by, pNightW, 16), preview.night, accent);
        previewButton(d, pCmpX, by, pCmpW, 16, "Compare", inside(mx, my, pCmpX, by, pCmpW, 16), preview.compare, accent);

        int ry = by + 20;
        pResetX = cx;
        pResetY = ry;
        previewButton(d, pResetX, ry, 46, 14, "Reset", inside(mx, my, pResetX, ry, 46, 14), false, accent);
        String sid = selected().id;
        boolean rotatable = !("hud".equals(sid) || "chat".equals(sid) || "overlay".equals(sid) || "nameTags".equals(sid));
        String hint = preview.compare ? "Drag: slider   Scroll: zoom"
                : preview.showingWorld(minecraft, sid) ? "Drag: pan   Scroll: zoom"
                : rotatable ? "Drag: rotate   Scroll: zoom" : null;
        if (hint != null) {
            d.text(d.fit(hint, cw - 54), cx + 52, ry + 3, TEXT_MUTE);
        }

        int ny = ry + 20;
        if (State.irisShaders) {
            d.text(d.fit("Iris shaders: sky paused", cw), cx, ny, TEXT_DIM);
            ny += 11;
        }
        if ("hud".equals(selected().id) && !HudData.inWorld()) {
            d.text(d.fit("Sample values (not in a world)", cw), cx, ny, TEXT_MUTE);
            ny += 11;
        }
        if (!"hud".equals(selected().id) && selected().settings.isEmpty()) {
            // nothing extra to show for toggle-only mods
        }
    }

    private void previewButton(Draw d, int x, int y, int w, int h, String label, boolean hover, boolean active, int accent) {
        float hv = anim(8000 + x * 31 + y * 7, hover);
        int bg = mix(CARD_BG, HOVER_BG, hv);
        if (active) bg = CARD_ON;
        d.fill(x, y, x + w, y + h, bg);
        d.frame(x, y, w, h, active ? accent : mix(BORDER, BORDER_HI, hv));
        d.textCentered(d.fit(label, w - 6), x + w / 2, y + (h - 8) / 2, active ? accent : mix(TEXT_DIM, TEXT, hv));
    }

    // ------------------------------------------------------------------ popups

    private void renderPopups(Draw d, int mx, int my, int accent) {
        if (colorOpen != null) {
            int pw = 5 * 14 + 6;
            int ph = 4 * 14 + 6;
            d.fill(colorPopX, colorPopY, colorPopX + pw, colorPopY + ph, HEADER_BG);
            d.frame(colorPopX, colorPopY, pw, ph, BORDER_HI);
            int cur = (Integer) colorOpen.value() | 0xFF000000;
            for (int i = 0; i < PALETTE.length; i++) {
                int scx = colorPopX + 5 + (i % 5) * 14;
                int scy = colorPopY + 5 + (i / 5) * 14;
                d.fill(scx, scy, scx + 12, scy + 12, PALETTE[i]);
                d.frame(scx, scy, 12, 12, (PALETTE[i] | 0xFF000000) == cur ? accent : BORDER_HI);
            }
            return;
        }
        if (presetOpen) {
            List<String> names = Config.presetNames();
            presetPopW = 176;
            presetPopH = 8 + names.size() * 16 + 6 + 18 + 8;
            presetPopX = Math.max(wx + 4, presetsX + presetsW - presetPopW);
            presetPopY = wy + headerH + 4;
            d.fill(presetPopX, presetPopY, presetPopX + presetPopW, presetPopY + presetPopH, HEADER_BG);
            d.frame(presetPopX, presetPopY, presetPopW, presetPopH, BORDER_HI);
            int y = presetPopY + 6;
            presetHover = -1;
            for (int i = 0; i < names.size(); i++) {
                int rx = presetPopX + 4, rw = presetPopW - 8;
                boolean hov = inside(mx, my, rx, y, rw, 15);
                if (hov) presetHover = i;
                if (hov) d.fill(rx, y, rx + rw, y + 15, HOVER_BG);
                boolean isCur = names.get(i).equals(Config.get().currentPreset);
                d.text(d.fit(names.get(i), rw - 20), rx + 4, y + 4, isCur ? accent : TEXT);
                boolean delHov = inside(mx, my, rx + rw - 14, y + 3, 10, 10);
                Icons.draw(d, "trash", rx + rw - 13, y + 4, 1, delHov ? TEXT : TEXT_MUTE);
                y += 16;
            }
            y += 4;
            int inX = presetPopX + 6, inW = presetPopW - 12 - 38;
            d.fill(inX, y, inX + inW, y + 16, INPUT_BG);
            d.frame(inX, y, inW, 16, presetNameFocused ? accent : BORDER);
            String txt = presetInput.isEmpty() ? "Preset name" : d.fit(presetInput, inW - 8);
            d.text(txt, inX + 4, y + 4, presetInput.isEmpty() ? TEXT_MUTE : TEXT);
            int svX = inX + inW + 4, svW = 34;
            boolean svHov = inside(mx, my, svX, y, svW, 16);
            float svh = anim(77, svHov);
            d.fill(svX, y, svX + svW, y + 16, mix(CARD_BG, HOVER_BG, svh));
            d.frame(svX, y, svW, 16, mix(BORDER, accent, svh));
            d.textCentered("Save", svX + svW / 2, y + 4, mix(TEXT_DIM, TEXT, svh));
        }
    }

    private void renderToast(Draw d, long now) {
        if (toast.isEmpty() || now > toastUntil) return;
        int tw = d.textWidth(toast);
        int w = tw + 16;
        int x = wx + (ww - w) / 2;
        int y = wy + wh - 22;
        d.fill(x, y, x + w, y + 16, 0xF0161A21);
        d.frame(x, y, w, 16, BORDER_HI);
        d.text(toast, x + 8, y + 4, TEXT);
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        int button = event.button();
        if (colorOpen != null) {
            if (handleColorClick(mx, my)) return true;
            colorOpen = null;
            return true;
        }
        if (presetOpen) {
            if (handlePresetClick(mx, my, button)) return true;
            presetOpen = false;
            presetNameFocused = false;
            return true;
        }
        // header
        if (inside(mx, my, closeX, wy + 4, 20, 20)) {
            onClose();
            return true;
        }
        if (inside(mx, my, presetsX, wy + 4, presetsW, 20)) {
            presetOpen = true;
            presetInput = "";
            presetNameFocused = false;
            searchFocused = false;
            return true;
        }
        if (inside(mx, my, undoX, wy + 4, undoW, 20)) {
            undo();
            return true;
        }
        if (narrow && inside(mx, my, previewToggleX, wy + 4, 20, 20)) {
            narrowPreview = !narrowPreview;
            return true;
        }
        if (inside(mx, my, licChipX, wy + 4, licChipW, 20) || inside(mx, my, licToggleX, wy + 4, 20, 20)) {
            GameCompat.openScreen(minecraft, new LicenseScreen());
            return true;
        }
        if (!License.isLicensed() && inside(mx, my, licBtnX, licBtnY, licBtnW, licBtnH)) {
            GameCompat.openScreen(minecraft, new LicenseScreen());
            return true;
        }
        if (inside(mx, my, searchX, searchY, searchW, 20)) {
            searchFocused = true;
            dragSlider = null;
            return true;
        }
        searchFocused = false;

        // preview controls
        if (previewVisible()) {
            if (inside(mx, my, cvX, cvY, cvW, cvH)) {
                if (preview.compare && button == 0) {
                    dragSplit = 0;
                    preview.setSplitFromX(mx, cvX, cvW);
                } else {
                    dragPreview = button == 0 ? 0 : -1;
                    dragPrevX = mx;
                }
                return true;
            }
            if (inside(mx, my, pItemX, cvY + cvH + 6, pItemW, 16)) {
                preview.cycleItem(button == 1 ? -1 : 1);
                return true;
            }
            if (inside(mx, my, pNightX, cvY + cvH + 6, pNightW, 16)) {
                preview.night = !preview.night;
                return true;
            }
            if (inside(mx, my, pCmpX, cvY + cvH + 6, pCmpW, 16)) {
                preview.compare = !preview.compare;
                return true;
            }
            if (inside(mx, my, pResetX, pResetY, 46, 14)) {
                preview.resetView();
                return true;
            }
        }
        if (narrow && narrowPreview) return true;

        // sidebar
        int x0 = wx + 1, y0 = wy + headerH + 7;
        for (int i = 0; i < Schema.categories().size(); i++) {
            if (inside(mx, my, x0, y0 + i * 24, sidebarW - 1, 22)) {
                if (cat != i) {
                    cat = i;
                    gridTarget = 0;
                    gridScroll = 0;
                    settingsTarget = 0;
                    settingsScroll = 0;
                }
                return true;
            }
        }

        // cards
        if (inside(mx, my, mainX + 10, cardsY, mainW - 20, cardsH)) {
            for (Card c : cards) {
                if (!inside(mx, my, c.x, c.y, c.w, c.h)) continue;
                if (my >= cardsY && my <= cardsY + cardsH) {
                    if (mx >= c.x + c.w - 46 && mx < c.x + c.w - 32 && my >= c.y + 4 && my <= c.y + 18) {
                        Config.toggleFavorite(c.mod.id);
                        toast(Config.isFavorite(c.mod.id) ? "Pinned " + c.mod.name : "Unpinned " + c.mod.name);
                        return true;
                    }
                    boolean onToggle = mx >= c.x + c.w - 32 && my <= c.y + 18;
                    if (onToggle) {
                        if (!License.isLicensed()) {
                            toast("Activate Kaleido to turn features on");
                            return true;
                        }
                        pushUndo();
                        boolean now = c.mod.toggle();
                        Config.save();
                        toast(c.mod.name + (now ? " on" : " off"));
                        return true;
                    }
                    if (button == 0) {
                        selectedMod = c.mod.id;
                        settingsTarget = 0;
                        settingsScroll = 0;
                        return true;
                    }
                }
            }
            return true;
        }

        // settings reset
        Schema.Mod mod = selected();
        int px = mainX + 10, pw = mainW - 20;
        int rw = 8 + font.width("Reset") + 8;
        if (inside(mx, my, px + pw - rw, settingsY, rw, 13)) {
            pushUndo();
            mod.resetAll.run();
            Config.save();
            toast(mod.name + " reset");
            return true;
        }

        // settings rows
        if (inside(mx, my, px, listY, pw, listH)) {
            for (Row r : rows) {
                if (!inside(mx, my, r.x, r.y, r.w, r.h - 1)) continue;
                Schema.Setting s = r.setting;
                if (!License.isLicensed()) {
                    toast("Not activated - all features are off");
                    return true;
                }
                int right = r.x + r.w - 4;
                switch (s.type) {
                    case TOGGLE:
                        pushUndo();
                        s.set(!Boolean.TRUE.equals(s.value()));
                        Config.save();
                        return true;
                    case SLIDER: {
                        int tw = 56;
                        String val = formatValue(s);
                        int tx = right - font.width(val) - 6 - tw;
                        if (button == 0 && mx >= tx - 3) {
                            pushUndo();
                            dragSlider = s;
                            dragSliderX = tx;
                            dragSliderW = tw;
                            applySlider(s, mx, tx, tw);
                        }
                        return true;
                    }
                    case COLOR: {
                        colorOpen = s;
                        colorPopX = Math.min(mx < 0 ? 0 : right - 76, wx + ww - 82);
                        colorPopX = Math.max(wx + 4, right - 76);
                        colorPopY = Math.min(r.y, wy + wh - 70);
                        return true;
                    }
                    case CHOICE: {
                        int cx = right - 78;
                        int idx = Math.round(((Number) s.value()).floatValue());
                        int n = s.optionLabels.length;
                        if (inside(mx, my, cx, r.y + 4, 12, 12)) {
                            pushUndo();
                            s.set((float) ((idx - 1 + n) % n));
                            Config.save();
                        } else if (inside(mx, my, cx + 66, r.y + 4, 12, 12)) {
                            pushUndo();
                            s.set((float) ((idx + 1) % n));
                            Config.save();
                        }
                        return true;
                    }
                    case ACTION: {
                        s.run();
                        if (Screenshots.lastMessage != null) {
                            toast(Screenshots.lastMessage);
                            Screenshots.lastMessage = null;
                        }
                        return true;
                    }
                }
            }
            return true;
        }
        return true;
    }

    boolean previewVisible() {
        return previewW > 0 || narrowPreview;
    }

    /** True when the preview panel is on screen and its mod wants the real game frame. */
    boolean wantsWorldPreview() {
        return previewVisible() && preview.worldWanted(selected().id);
    }

    private void applySlider(Schema.Setting s, double mx, int tx, int tw) {
        float t = Mth.clamp((float) ((mx - tx) / tw), 0f, 1f);
        s.set(quantize(s, s.min + t * (s.max - s.min)));
    }

    private boolean handleColorClick(double mx, double my) {
        int pw = 5 * 14 + 6;
        int ph = 4 * 14 + 6;
        if (!inside(mx, my, colorPopX, colorPopY, pw, ph)) return false;
        int c = (int) ((mx - colorPopX - 5) / 14);
        int r = (int) ((my - colorPopY - 5) / 14);
        if (c < 0 || c >= 5 || r < 0 || r >= 4) return true;
        int i = r * 5 + c;
        if (i >= 0 && i < PALETTE.length) {
            pushUndo();
            colorOpen.set(PALETTE[i]);
            Config.save();
            toast("Color set");
        }
        return true;
    }

    private boolean handlePresetClick(double mx, double my, int button) {
        List<String> names = Config.presetNames();
        int y = presetPopY + 6;
        for (int i = 0; i < names.size(); i++) {
            int rx = presetPopX + 4, rw = presetPopW - 8;
            if (inside(mx, my, rx, y, rw, 15)) {
                if (inside(mx, my, rx + rw - 14, y + 3, 10, 10)) {
                    if (Config.presetNames().size() > 1) {
                        Config.deletePreset(names.get(i));
                        toast("Deleted preset");
                    }
                    return true;
                }
                pushUndo();
                if (Config.applyPreset(names.get(i))) {
                    toast("Loaded " + names.get(i));
                    presetOpen = false;
                    presetNameFocused = false;
                }
                return true;
            }
            y += 16;
        }
        y += 4;
        int inX = presetPopX + 6, inW = presetPopW - 12 - 38;
        if (inside(mx, my, inX, y, inW, 16)) {
            presetNameFocused = true;
            searchFocused = false;
            return true;
        }
        int svX = inX + inW + 4, svW = 34;
        if (inside(mx, my, svX, y, svW, 16)) {
            String name = presetInput.trim();
            if (name.isEmpty()) {
                int n = 1;
                while (Config.presetNames().contains("Preset " + n)) n++;
                name = "Preset " + n;
            }
            Config.savePreset(name);
            toast("Saved preset " + name);
            presetInput = "";
            presetNameFocused = false;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragSlider != null) {
            applySlider(dragSlider, event.x(), dragSliderX, dragSliderW);
            return true;
        }
        if (dragSplit >= 0) {
            preview.setSplitFromX(event.x(), cvX, cvW);
            return true;
        }
        if (dragPreview >= 0) {
            preview.drag((float) (event.x() - dragPrevX));
            dragPrevX = event.x();
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragSlider != null) {
            dragSlider = null;
            Config.save();
            return true;
        }
        if (dragSplit >= 0) {
            dragSplit = -1;
            return true;
        }
        if (dragPreview >= 0) {
            dragPreview = -1;
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        if (previewVisible() && inside(mx, my, cvX, cvY, cvW, cvH)) {
            preview.scroll(scrollY);
            return true;
        }
        if (inside(mx, my, mainX + 10, cardsY, mainW - 20, cardsH)) {
            gridTarget -= (float) scrollY * 24f;
            return true;
        }
        if (previewW > 0 && inside(mx, my, mainX + 10, listY, mainW - 20, listH)) {
            settingsTarget -= (float) scrollY * 24f;
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (KeyCompat.isEscape(event)) {
            if (colorOpen != null) {
                colorOpen = null;
                return true;
            }
            if (presetOpen) {
                presetOpen = false;
                presetNameFocused = false;
                return true;
            }
            if (searchFocused) {
                searchFocused = false;
                return true;
            }
            onClose();
            return true;
        }
        if (searchFocused) {
            if (KeyCompat.isBackspace(event)) {
                if (!search.isEmpty()) {
                    search = search.substring(0, search.length() - 1);
                    gridTarget = 0;
                }
                return true;
            }
            if (KeyCompat.isEnter(event)) {
                searchFocused = false;
                return true;
            }
        }
        if (presetOpen && presetNameFocused) {
            if (KeyCompat.isBackspace(event)) {
                if (!presetInput.isEmpty()) presetInput = presetInput.substring(0, presetInput.length() - 1);
                return true;
            }
            if (KeyCompat.isEnter(event)) {
                presetNameFocused = false;
                return true;
            }
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        int cp = event.codepoint();
        if (cp < 32 || cp >= 127) return super.charTyped(event);
        if (searchFocused && search.length() < 28) {
            search += (char) cp;
            gridTarget = 0;
            return true;
        }
        if (presetOpen && presetNameFocused && presetInput.length() < 24) {
            presetInput += (char) cp;
            return true;
        }
        return super.charTyped(event);
    }
}
