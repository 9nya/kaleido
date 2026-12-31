package dev.kaleido.mixin.client;

import dev.kaleido.State;
import net.minecraft.client.gui.components.BossHealthOverlay;
//? if <26.1 {
/*import net.minecraft.client.gui.GuiGraphics;
*///?} else {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Boss bar tweaks: hide the boss bars or scale them about the top centre of the screen. */
@Mixin(BossHealthOverlay.class)
public class BossBarMixin {
    //? if <26.1 {
    /*@Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void kaleido$bossIn(GuiGraphics graphics, CallbackInfo ci) {
        if (State.bossHide) {
            ci.cancel();
            return;
        }
        if (State.bossScale != 1.0f) {
            float cx = graphics.guiWidth() / 2f;
            graphics.pose().pushMatrix();
            graphics.pose().translate(cx, 12.0f);
            graphics.pose().scale(State.bossScale, State.bossScale);
            graphics.pose().translate(-cx, -12.0f);
        }
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void kaleido$bossOut(GuiGraphics graphics, CallbackInfo ci) {
        if (!State.bossHide && State.bossScale != 1.0f) graphics.pose().popMatrix();
    }
    *///?} else {
    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void kaleido$bossIn(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (State.bossHide) {
            ci.cancel();
            return;
        }
        if (State.bossScale != 1.0f) {
            float cx = graphics.guiWidth() / 2f;
            graphics.pose().pushMatrix();
            graphics.pose().translate(cx, 12.0f);
            graphics.pose().scale(State.bossScale, State.bossScale);
            graphics.pose().translate(-cx, -12.0f);
        }
    }

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void kaleido$bossOut(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (!State.bossHide && State.bossScale != 1.0f) graphics.pose().popMatrix();
    }
    //?}
}
