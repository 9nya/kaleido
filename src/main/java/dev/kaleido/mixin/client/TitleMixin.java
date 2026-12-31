package dev.kaleido.mixin.client;

import dev.kaleido.license.License;
import dev.kaleido.ui.GameCompat;
import dev.kaleido.ui.KaleidoScreen;
import dev.kaleido.ui.LicenseScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds a Kaleido button to the title screen, so the menu and its live preview open from the main menu too. */
@Mixin(TitleScreen.class)
public abstract class TitleMixin extends Screen {
    protected TitleMixin() {
        super(Component.empty());
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void kaleido$titleButton(CallbackInfo ci) {
        this.addRenderableWidget(Button.builder(Component.literal("Kaleido"), b -> GameCompat.openScreen(this.minecraft,
                        License.isLicensed() ? new KaleidoScreen() : new LicenseScreen()))
                .bounds(this.width - 66, 4, 62, 20).build());
    }
}
