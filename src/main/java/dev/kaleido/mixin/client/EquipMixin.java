package dev.kaleido.mixin.client;

import dev.kaleido.State;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Option to skip the item equip (swap down/up) animation of the first person hands. */
//? if <26.3 {
/*@Mixin(net.minecraft.client.renderer.ItemInHandRenderer.class)
*///?} else {
@Mixin(net.minecraft.client.player.FirstPersonHandsAndItems.class)
//?}
public class EquipMixin {
    @Shadow private float mainHandHeight;
    @Shadow private float oMainHandHeight;
    @Shadow private float offHandHeight;
    @Shadow private float oOffHandHeight;

    //? if <26.3 {
    /*@Inject(method = "tick", at = @At("TAIL"))
    private void kaleido$equip(CallbackInfo ci) {
        kaleido$snap();
    }
    *///?} else {
    @Inject(method = "tick", at = @At("TAIL"))
    private void kaleido$equip(LocalPlayer player, CallbackInfo ci) {
        kaleido$snap();
    }
    //?}

    private void kaleido$snap() {
        if (!State.reduceEquip) return;
        this.mainHandHeight = 1.0f;
        this.oMainHandHeight = 1.0f;
        this.offHandHeight = 1.0f;
        this.oOffHandHeight = 1.0f;
    }
}
