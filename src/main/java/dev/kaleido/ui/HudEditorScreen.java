package dev.kaleido.ui;

import dev.kaleido.Config;
import dev.kaleido.State;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
//? if <26.1 {
/*import net.minecraft.client.gui.GuiGraphics;
*///?} else {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?}
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.KeyEvent;

/** Drag the HUD widgets to new positions. Positions are saved to kaleido.json. */
public class HudEditorScreen extends Screen {
    private final Screen parent;
    private int dragId = -1;
    private float dragOffX, dragOffY;
    private int hoverId = -1;

    public HudEditorScreen(Screen parent) {
        super(Component.literal("Kaleido HUD layout"));
        this.parent = parent;
    }

    //? if <26.1 {
    /*@Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        renderEditor(new Draw(g), mouseX, mouseY);
    }
    *///?} else {
    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        renderEditor(new Draw(g), mouseX, mouseY);
    }
    //?}

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        Draw d = currentDraw();
        if (d == null) return true;
        // Done button
        int bw = 60, bx = d.width() / 2 - 30, by = d.height() - 28;
        if (event.button() == 0 && mx >= bx && mx < bx + bw && my >= by && my < by + 20) {
            onClose();
            return true;
        }
        for (int i = HudRenderer.ELEMENT_COUNT - 1; i >= 0; i--) {
            int[] r = HudRenderer.rect(minecraft, d, i, d.width(), d.height());
            if (mx >= r[0] - 3 && mx <= r[0] + r[2] + 3 && my >= r[1] - 3 && my <= r[1] + r[3] + 3) {
                if (event.button() == 1) {
                    HudRenderer.toggleElement(i);
                    Config.save();
                    return true;
                }
                if (event.button() == 0) {
                    dragId = i;
                    dragOffX = (float) mx - r[0];
                    dragOffY = (float) my - r[1];
                }
                return true;
            }
        }
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragId < 0) return false;
        Draw d = currentDraw();
        if (d == null) return true;
        int id = dragId;
        float nx = (float) event.x() - dragOffX;
        float ny = (float) event.y() - dragOffY;
        int[] r = HudRenderer.rect(minecraft, d, id, d.width(), d.height());
        float ox = HudRenderer.elementX(id);
        if (ox < 0) {
            nx = nx - d.width(); // keep the offset-from-right convention
            nx = Math.min(-r[2] + 8f, nx);
        } else {
            nx = Math.max(0f, Math.min(d.width() - r[2], nx));
        }
        ny = Math.max(0f, Math.min(d.height() - r[3], ny));
        HudRenderer.setElementPos(id, nx, ny);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragId >= 0) {
            dragId = -1;
            Config.save();
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (KeyCompat.isEscape(event) || KeyCompat.isEnter(event)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        Config.save();
        if (minecraft != null) GameCompat.openScreen(minecraft, parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private Draw lastDraw;

    private Draw currentDraw() {
        return lastDraw;
    }

    private void renderEditor(Draw d, int mouseX, int mouseY) {
        lastDraw = d;
        d.fill(0, 0, d.width(), d.height(), 0x9905060A);
        d.textCentered("HUD LAYOUT", d.width() / 2, 10, 0xFFF1F5F9, false);
        d.textCentered("Drag any widget to move it. Right-click a widget to toggle it. ESC to finish.", d.width() / 2, 24, 0xFF94A3B8, false);

        hoverId = -1;
        for (int i = HudRenderer.ELEMENT_COUNT - 1; i >= 0; i--) {
            int[] r = HudRenderer.rect(minecraft, d, i, d.width(), d.height());
            if (mouseX >= r[0] - 3 && mouseX <= r[0] + r[2] + 3 && mouseY >= r[1] - 3 && mouseY <= r[1] + r[3] + 3) {
                hoverId = i;
                break;
            }
        }
        for (int i = HudRenderer.ELEMENT_COUNT - 1; i >= 0; i--) {
            boolean hov = i == hoverId;
            HudRenderer.renderEditorElement(d, minecraft, i, hov, i == dragId);
        }

        // Done button
        int bw = 60, bx = d.width() / 2 - 30, by = d.height() - 28;
        boolean hov = mouseX >= bx && mouseX < bx + bw && mouseY >= by && mouseY < by + 20;
        d.rounded(bx, by, bw, 20, 6, hov ? State.accent : 0xCC1B2233);
        d.textCentered("Done", d.width() / 2, by + 6, hov ? 0xFF0D1018 : 0xFFE2E8F0, false);
    }
}
