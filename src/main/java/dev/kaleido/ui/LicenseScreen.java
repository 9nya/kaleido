package dev.kaleido.ui;

import dev.kaleido.KaleidoClient;
import dev.kaleido.State;
import dev.kaleido.license.License;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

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

/**
 * Activation screen: shows the license status, takes a key and activates this installation.
 * Same flat style as the main menu: dark surfaces, 1px borders, one accent, 4px grid, no gradients.
 */
public class LicenseScreen extends Screen {
    private static final int WINDOW_BG = 0xFF0D0F13;
    private static final int HEADER_BG = 0xFF12151A;
    private static final int INPUT_BG = 0xFF0A0C10;
    private static final int BORDER = 0xFF23272F;
    private static final int BORDER_HI = 0xFF3A404D;
    private static final int TEXT = 0xFFE7E9EE;
    private static final int TEXT_DIM = 0xFF8B929E;
    private static final int TEXT_MUTE = 0xFF5C6270;
    private static final int WARN = 0xFFFFB020;
    private static final int BAD = 0xFFFF6B6B;

    private int wx, wy, ww, wh;
    private int closeX;
    private int fieldX, fieldY, fieldW, fieldH, pasteX, pasteW;
    private int actX, actY, actW, actH;
    private int statusY;
    private String keyInput = "";
    private boolean focused = true;
    private long openedAt = System.nanoTime();
    private long lastFrame = System.nanoTime();
    private final java.util.Map<Integer, float[]> anims = new java.util.HashMap<>();

    public LicenseScreen() {
        super(Component.literal("Kaleido License"));
    }

    public static void openNow() {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        GameCompat.openScreen(mc, new LicenseScreen());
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
        openedAt = System.nanoTime();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        if (minecraft == null) return;
        if (minecraft.player == null) GameCompat.openScreen(minecraft, new TitleScreen());
        else GameCompat.openScreen(minecraft, null);
    }

    // ------------------------------------------------------------------ helpers

    private float anim(int key, boolean on) {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastFrame) / 1_000_000_000f);
        lastFrame = now;
        float[] a = anims.computeIfAbsent(key, k -> new float[]{on ? 1f : 0f});
        float target = on ? 1f : 0f;
        float step = Math.max(0.0001f, dt) / 0.15f;
        if (a[0] < target) a[0] = Math.min(target, a[0] + step);
        else if (a[0] > target) a[0] = Math.max(target, a[0] - step);
        float e = a[0];
        return e * e * (3f - 2f * e);
    }

    private static int mix(int a, int b, float t) {
        return Draw.lerpColor(a, b, t);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static List<String> wrap(Draw d, String text, int maxW) {
        List<String> lines = new ArrayList<>();
        if (text == null || text.isEmpty()) return lines;
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String tryLine = line.length() == 0 ? word : line + " " + word;
            if (d.textWidth(tryLine) > maxW && line.length() > 0) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(tryLine);
            }
        }
        if (line.length() > 0) lines.add(line.toString());
        return lines;
    }

    // ------------------------------------------------------------------ render

    private void layout() {
        ww = Math.min(width - 16, 420);
        wh = 212;
        wx = (width - ww) / 2;
        wy = (height - wh) / 2;
        closeX = wx + ww - 4 - 20;
        statusY = wy + 28 + 12;
        int keyLabelY = wy + 28 + 68;
        fieldX = wx + 16;
        fieldY = keyLabelY + 10;
        fieldH = 20;
        pasteW = 46;
        pasteX = wx + ww - 16 - pasteW;
        fieldW = pasteX - 4 - fieldX;
        actX = wx + 16;
        actY = fieldY + fieldH + 12;
        actW = ww - 32;
        actH = 20;
    }

    private void renderScreen(Draw d, int mx, int my) {
        layout();
        int accent = State.accent;
        long now = System.nanoTime();
        float ease = 1f - (float) Math.exp(-(now - openedAt) / 1_000_000_000f / 0.08f);

        d.fill(0, 0, d.width(), d.height(), 0xC0060709);
        d.pushMatrix();
        d.translate(0f, Math.round((1f - ease) * 10f));
        d.fill(wx, wy, wx + ww, wy + wh, WINDOW_BG);
        d.frame(wx, wy, ww, wh, BORDER);

        // header
        d.fill(wx + 1, wy + 1, wx + ww - 1, wy + 28, HEADER_BG);
        d.fill(wx + 1, wy + 28, wx + ww - 1, wy + 29, BORDER);
        d.fill(wx + 10, wy + 10, wx + 18, wy + 18, accent);
        d.text("KALEIDO", wx + 22, wy + 10, TEXT);
        d.text("LICENSE", wx + 22 + d.textWidth("KALEIDO") + 6, wy + 11, TEXT_DIM);
        d.text(KaleidoClient.VERSION, wx + ww - 28 - d.textWidth(KaleidoClient.VERSION) - 4, wy + 11, TEXT_MUTE);

        boolean closeHover = inside(mx, my, closeX, wy + 4, 20, 20);
        float ch = anim(11, closeHover);
        d.fill(closeX, wy + 4, closeX + 20, wy + 24, mix(HEADER_BG, 0xFF1C2029, ch));
        d.frame(closeX, wy + 4, 20, 20, mix(BORDER, BORDER_HI, ch));
        Icons.draw(d, "close", closeX + 6, wy + 10, 1, mix(TEXT_DIM, TEXT, ch));

        // status
        License.Status st = License.status();
        boolean on = License.isLicensed();
        int dot = on ? accent : st == License.Status.CHECKING ? WARN : BAD;
        boolean pulse = st == License.Status.CHECKING;
        float dotAlpha = pulse ? 0.55f + 0.45f * (float) Math.abs(Math.sin((now % 900_000_000L) / 900_000_000.0 * Math.PI)) : 1f;
        d.fill(wx + 16, statusY + 2, wx + 24, statusY + 10, Draw.withAlpha(dot, dotAlpha));
        d.text(License.statusTitle(), wx + 30, statusY + 2, on ? TEXT : TEXT);
        List<String> lines = wrap(d, License.statusDetail(), ww - 32);
        int ly = statusY + 16;
        for (int i = 0; i < Math.min(3, lines.size()); i++) {
            d.text(lines.get(i), wx + 16, ly, TEXT_DIM);
            ly += 10;
        }

        // key label
        int keyLabelY = fieldY - 10;
        d.text("LICENSE KEY", wx + 16, keyLabelY, TEXT_MUTE);

        // key field
        boolean fieldHover = inside(mx, my, fieldX, fieldY, fieldW, fieldH);
        float fh = anim(20, fieldHover);
        boolean showAccent = focused || License.status() == License.Status.CHECKING;
        d.fill(fieldX, fieldY, fieldX + fieldW, fieldY + fieldH, INPUT_BG);
        d.frame(fieldX, fieldY, fieldW, fieldH, showAccent ? accent : mix(BORDER, BORDER_HI, fh));
        if (keyInput.isEmpty()) {
            d.text("KLD-XXXX-XXXX-XXXX-XXXX", fieldX + 6, fieldY + 6, TEXT_MUTE);
        } else {
            d.text(d.fit(keyInput, fieldW - 12), fieldX + 6, fieldY + 6, TEXT);
        }
        if (focused && !License.isBusy() && ((System.currentTimeMillis() / 500L) % 2 == 0)) {
            int cx = fieldX + 6 + Math.min(d.textWidth(keyInput), fieldW - 14);
            d.fill(cx, fieldY + 4, cx + 1, fieldY + 16, accent);
        }

        // paste button
        boolean pasteHover = inside(mx, my, pasteX, fieldY, pasteW, fieldH);
        float ph = anim(21, pasteHover);
        d.fill(pasteX, fieldY, pasteX + pasteW, fieldY + fieldH, mix(HEADER_BG, 0xFF1C2029, ph));
        d.frame(pasteX, fieldY, pasteW, fieldH, mix(BORDER, BORDER_HI, ph));
        d.textCentered("Paste", pasteX + pasteW / 2, fieldY + 6, mix(TEXT_DIM, TEXT, ph));

        // activate button
        boolean actHover = inside(mx, my, actX, actY, actW, actH) && !License.isBusy() && !keyInput.isBlank();
        float ah = anim(22, actHover);
        boolean busy = License.isBusy();
        d.fill(actX, actY, actX + actW, actY + actH, busy ? 0xFF171B22 : mix(0xFF171B22, accent, ah));
        d.frame(actX, actY, actW, actH, accent);
        String actLabel = busy ? "Activating..." : on ? "Check license now" : "Activate";
        int actText = busy ? TEXT_DIM : mix(TEXT, 0xFF0B0D11, ah);
        d.textCentered(actLabel, actX + actW / 2, actY + 6, actText);

        // footer note
        String note = "2 devices per key   |   Offline use: 3 days after the last check";
        String note2 = "Only the key, the token and this install ID are sent.";
        d.textCentered(note, wx + ww / 2, wy + wh - 26, TEXT_MUTE);
        d.textCentered(note2, wx + ww / 2, wy + wh - 15, TEXT_MUTE);
        d.popMatrix();
    }

    // ------------------------------------------------------------------ input

    private void activate() {
        if (License.isBusy()) return;
        if (keyInput.isBlank()) {
            License.activateAsync("");
            return;
        }
        License.activateAsync(keyInput);
    }

    private void pasteFromClipboard() {
        try {
            if (minecraft != null && minecraft.keyboardHandler != null) {
                String clip = minecraft.keyboardHandler.getClipboard();
                if (clip != null) {
                    String cleaned = clean(clip.trim());
                    if (!cleaned.isEmpty()) {
                        keyInput = cleaned;
                        focused = true;
                    }
                }
            }
        } catch (Throwable ignored) {
            // clipboard unavailable: the user can type the key
        }
    }

    private static String clean(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length() && sb.length() < 23; i++) {
            char c = Character.toUpperCase(s.charAt(i));
            if ((c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '-') sb.append(c);
        }
        return sb.toString();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        if (inside(mx, my, closeX, wy + 4, 20, 20)) {
            onClose();
            return true;
        }
        if (inside(mx, my, fieldX, fieldY, fieldW, fieldH)) {
            focused = true;
            return true;
        }
        if (inside(mx, my, pasteX, fieldY, pasteW, fieldH)) {
            pasteFromClipboard();
            return true;
        }
        if (inside(mx, my, actX, actY, actW, actH)) {
            activate();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (KeyCompat.isEscape(event)) {
            onClose();
            return true;
        }
        if (KeyCompat.isBackspace(event)) {
            if (!keyInput.isEmpty()) keyInput = keyInput.substring(0, keyInput.length() - 1);
            focused = true;
            return true;
        }
        if (KeyCompat.isEnter(event)) {
            activate();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        int cp = event.codepoint();
        if (cp < 32 || cp >= 127) return super.charTyped(event);
        char c = Character.toUpperCase((char) cp);
        if ((c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '-') {
            if (keyInput.length() < 23) keyInput += c;
            focused = true;
            return true;
        }
        return super.charTyped(event);
    }
}
