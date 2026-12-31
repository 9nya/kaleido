package dev.kaleido.mixin.client;

import dev.kaleido.State;
import net.minecraft.client.DeltaTracker;
//? if <26.2 {
import net.minecraft.client.gui.Gui;
//?}
//? if <26.1 {
/*import net.minecraft.client.gui.GuiGraphics;
*///?} else {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Scoreboard tweak: hides the sidebar when asked. */
//? if <26.2 {
/*@Mixin(Gui.class)
*///?} else {
@Mixin(net.minecraft.client.gui.Hud.class)
//?}
public class ScoreboardMixin {
    //? if <26.1 {
    /*@Inject(method = "renderScoreboardSidebar", at = @At("HEAD"), cancellable = true)
    private void kaleido$scoreboard(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        if (State.scoreboardHide) ci.cancel();
    }
    *///?} else {
    @Inject(method = "extractScoreboardSidebar", at = @At("HEAD"), cancellable = true)
    private void kaleido$scoreboard(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        if (State.scoreboardHide) ci.cancel();
    }
    //?}
}
