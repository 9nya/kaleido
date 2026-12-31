package dev.kaleido.ui;

import net.minecraft.client.input.KeyEvent;

/** Normalises the key event accessors that changed between Minecraft versions. */
public final class KeyCompat {
    private KeyCompat() {}

    public static boolean isEscape(KeyEvent event) {
        return event.isEscape();
    }

    public static boolean isBackspace(KeyEvent event) {
        //? if <26.3 {
        /*int key = event.input();
        *///?} else {
        int key = event.shortcutKey();
        //?}
        return key == 259 || key == 8 || key == 127;
    }

    public static boolean isEnter(KeyEvent event) {
        return event.isConfirmation();
    }
}
