package dev.kaleido.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Small helpers for the Minecraft accessors that moved between versions. */
public final class GameCompat {
    private GameCompat() {}

    public static Screen currentScreen(Minecraft mc) {
        //? if <26.2 {
        /*return mc.screen;
        *///?} else {
        return mc.gui.screen();
        //?}
    }

    public static void openScreen(Minecraft mc, Screen screen) {
        //? if <26.2 {
        /*mc.setScreen(screen);
        *///?} else {
        mc.gui.setScreen(screen);
        //?}
    }
}
