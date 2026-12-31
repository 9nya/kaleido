package dev.kaleido.mixin.client;

import dev.kaleido.State;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Item physics: dropped items rest still on the ground instead of spinning and bobbing.
 * The spin and bob are both driven by the render state's age and bob offset, so freezing those
 * two values settles the item.
 */
@Mixin(ItemEntityRenderer.class)
public class ItemPhysicsMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void kaleido$physics(ItemEntity entity, ItemEntityRenderState state, float partialTicks, CallbackInfo ci) {
        if (!State.itemPhysics) return;
        state.ageInTicks = 0.0f;
        state.bobOffset = 0.0f;
    }
}
