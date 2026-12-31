package dev.kaleido.mixin.client;

import dev.kaleido.State;
import dev.kaleido.ui.Draw;
import dev.kaleido.ui.HudRenderer;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
//? if <26.2 {
import net.minecraft.client.gui.Gui;
//?}
//? if <26.1 {
/*import net.minecraft.client.gui.GuiGraphics;
*///?} else {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?}
import org.spongepowered.asm.mixin.Mixin;
//? if >=26.2 {
import org.spongepowered.asm.mixin.Shadow;
//?}
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hooks into the HUD pass:
 *  - draws Kaleido's HUD widgets and the colour-grade overlay after the vanilla HUD
 *  - replaces the vanilla crosshair when a custom crosshair is enabled
 */
//? if <26.2 {
/*@Mixin(Gui.class)
*///?} else {
@Mixin(net.minecraft.client.gui.Hud.class)
//?}
public abstract class HudMixin {
    //? if >=26.2 {
    @Shadow
    public abstract boolean isHidden();
    //?}

    //? if <26.1 {
    /*@Inject(method = "render", at = @At("TAIL"))
    private void kaleido$hud(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        HudRenderer.renderHud(new Draw(graphics), Minecraft.getInstance());
    }

    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void kaleido$crosshair(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (State.crosshairActive && mc.player != null && mc.options.getCameraType().isFirstPerson()) {
            HudRenderer.renderCrosshair(new Draw(graphics), mc);
            ci.cancel();
        }
    }
    *///?} else {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void kaleido$hud(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        //? if <26.2 {
        /*boolean hidden = mc.options.hideGui;
        *///?} else {
        boolean hidden = this.isHidden();
        //?}
        if (hidden && !(dev.kaleido.ui.GameCompat.currentScreen(mc) instanceof dev.kaleido.ui.HudEditorScreen)) return;
        HudRenderer.renderHud(new Draw(graphics), mc);
    }

    @Inject(method = "extractCrosshair", at = @At("HEAD"), cancellable = true)
    private void kaleido$crosshair(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (State.crosshairActive && mc.player != null && mc.options.getCameraType().isFirstPerson()) {
            graphics.nextStratum();
            HudRenderer.renderCrosshair(new Draw(graphics), mc);
            ci.cancel();
        }
    }
    //?}
}
