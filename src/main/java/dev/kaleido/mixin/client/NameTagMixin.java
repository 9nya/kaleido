package dev.kaleido.mixin.client;

import dev.kaleido.State;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Name tag styling: hide name tags or draw them in one custom colour. */
@Mixin(EntityRenderer.class)
public class NameTagMixin {
    @Inject(method = "getNameTag", at = @At("RETURN"), cancellable = true)
    private void kaleido$nameTag(Entity entity, CallbackInfoReturnable<Component> cir) {
        if (State.nameTagHide) {
            cir.setReturnValue(null);
            return;
        }
        Component name = cir.getReturnValue();
        if (State.nameTagColorEnabled && name != null) {
            cir.setReturnValue(name.copy().withColor(State.nameTagColor & 0xFFFFFF));
        }
    }
}
