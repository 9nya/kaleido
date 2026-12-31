package dev.kaleido.mixin.client;

import dev.kaleido.State;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
//? if <26.1 {
/*import net.minecraft.client.gui.GuiGraphics;
*///?} else {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Chat customisation: text colour for incoming messages and a chat scale factor. */
@Mixin(ChatComponent.class)
public class ChatMixin {
    @ModifyVariable(method = "addMessage", at = @At("HEAD"), argsOnly = true)
    private Component kaleido$chatColor(Component contents) {
        if (contents == null || !State.chatColorEnabled) return contents;
        return contents.copy().withColor(State.chatColor & 0xFFFFFF);
    }

    //? if <26.1 {
    /*@Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;IIIZZ)V", at = @At("HEAD"))
    private void kaleido$scaleIn(GuiGraphics graphics, Font font, int ticks, int mouseX, int mouseY, boolean focused, boolean changeCursor, CallbackInfo ci) {
        if (!State.chatActive || State.chatScale == 1.0f) return;
        float h = graphics.guiHeight();
        graphics.pose().pushMatrix();
        graphics.pose().translate(0.0f, h);
        graphics.pose().scale(State.chatScale, State.chatScale);
        graphics.pose().translate(0.0f, -h);
    }

    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;IIIZZ)V", at = @At("RETURN"))
    private void kaleido$scaleOut(GuiGraphics graphics, Font font, int ticks, int mouseX, int mouseY, boolean focused, boolean changeCursor, CallbackInfo ci) {
        if (!State.chatActive || State.chatScale == 1.0f) return;
        graphics.pose().popMatrix();
    }
    *///?} else {
    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IIILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V", at = @At("HEAD"))
    private void kaleido$scaleIn(GuiGraphicsExtractor graphics, Font font, int ticks, int mouseX, int mouseY, ChatComponent.DisplayMode displayMode, boolean changeCursorOnInsertions, CallbackInfo ci) {
        if (!State.chatActive || State.chatScale == 1.0f) return;
        float h = graphics.guiHeight();
        graphics.pose().pushMatrix();
        graphics.pose().translate(0.0f, h);
        graphics.pose().scale(State.chatScale, State.chatScale);
        graphics.pose().translate(0.0f, -h);
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IIILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V", at = @At("RETURN"))
    private void kaleido$scaleOut(GuiGraphicsExtractor graphics, Font font, int ticks, int mouseX, int mouseY, ChatComponent.DisplayMode displayMode, boolean changeCursorOnInsertions, CallbackInfo ci) {
        if (!State.chatActive || State.chatScale == 1.0f) return;
        graphics.pose().popMatrix();
    }
    //?}
}
