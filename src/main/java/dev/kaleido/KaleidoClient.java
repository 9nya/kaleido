package dev.kaleido;

import dev.kaleido.license.License;
import dev.kaleido.ui.GameCompat;
import dev.kaleido.ui.KaleidoScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KaleidoClient implements ClientModInitializer {
    public static final String MOD_ID = "kaleido";
    public static final Logger LOGGER = LoggerFactory.getLogger("kaleido");
    public static final String VERSION = /*$ mod_version*/"1.1.0";
    public static final String MINECRAFT = /*$ minecraft*/"26.3";

    /** Optional compatibility flags, set by the compat checker at startup. */
    public static boolean irisPresent;
    public static boolean sodiumPresent;

    private static boolean forcingSprint;
    private static boolean forcingSneak;

    @Override
    public void onInitializeClient() {
        irisPresent = isLoaded("iris");
        sodiumPresent = isLoaded("sodium");

        License.load();
        Config.load();
        Keys.register();
        ClientTickEvents.END_CLIENT_TICK.register(KaleidoClient::onTick);
        LOGGER.info("Kaleido {} loaded for Minecraft {} (Iris: {}, Sodium: {})", VERSION, MINECRAFT, irisPresent, sodiumPresent);
    }

    private static boolean isLoaded(String id) {
        return net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded(id);
    }

    private static int compatTimer;

    /**
     * Iris support is optional: its API is only touched when the mod is present, and every call is guarded.
     * While a shader pack is in use, Kaleido pauses its sky and fog mixins so both mods render cleanly.
     */
    private static void updateIrisState() {
        boolean active = false;
        if (irisPresent) {
            try {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                Object instance = api.getMethod("getInstance").invoke(null);
                active = Boolean.TRUE.equals(api.getMethod("isShaderPackInUse").invoke(instance));
            } catch (Throwable ignored) {
                active = false;
            }
        }
        if (active != State.irisShaders) {
            State.irisShaders = active;
            State.recompute();
            LOGGER.info("Kaleido: Iris shader pack {} - sky/fog tweaks are {}", active ? "detected" : "cleared", active ? "paused" : "active again");
        }
    }

    private static void onTick(Minecraft mc) {
        License.tick();
        if (++compatTimer >= 20) {
            compatTimer = 0;
            updateIrisState();
        }
        while (Keys.MENU.consumeClick()) {
            Screen current = GameCompat.currentScreen(mc);
            if (current == null) {
                if (mc.player != null) {
                    GameCompat.openScreen(mc, new KaleidoScreen());
                }
            } else if (current instanceof KaleidoScreen) {
                GameCompat.openScreen(mc, null);
            } else if (current instanceof TitleScreen) {
                // the menu and its preview also work from the title screen
                GameCompat.openScreen(mc, new KaleidoScreen());
            }
        }
        Screen current = GameCompat.currentScreen(mc);
        State.zoomHeld = current == null && mc.player != null && State.zoomKeyEnabled && Keys.ZOOM.isDown();
        State.updateZoom();

        // Utility: sprint / sneak toggle. Works by holding the vanilla key mappings, so it is
        // the same input as holding the keys and gives no movement or gameplay advantage.
        boolean inGame = mc.player != null && current == null;
        boolean sprintOn = inGame && State.toggleSprint;
        boolean sneakOn = inGame && State.toggleSneak;
        if (sprintOn) mc.options.keySprint.setDown(true);
        else if (forcingSprint) mc.options.keySprint.setDown(false);
        forcingSprint = sprintOn;
        if (sneakOn) mc.options.keyShift.setDown(true);
        else if (forcingSneak) mc.options.keyShift.setDown(false);
        forcingSneak = sneakOn;

        HudData.tick(mc);
        Effects.tick(mc);
        dev.kaleido.render.SkyLayers.tick();
    }
}
