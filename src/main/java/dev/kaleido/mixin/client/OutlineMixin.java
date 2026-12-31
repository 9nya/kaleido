package dev.kaleido.mixin.client;

import dev.kaleido.State;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Custom colour and width for the block selection outline. */
@Mixin(LevelRenderer.class)
public class OutlineMixin {
    //? if <26.2 {
    /*@ModifyVariable(method = "renderHitOutline", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int kaleido$outlineColor(int color) {
        return State.outlineActive ? (State.outlineColor | 0xFF000000) : color;
    }

    @ModifyVariable(method = "renderHitOutline", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float kaleido$outlineWidth(float width) {
        return State.outlineActive ? State.outlineWidth : width;
    }
    *///?} else {
    @ModifyVariable(method = "submitHitOutline", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int kaleido$outlineColor(int color) {
        return State.outlineActive ? (State.outlineColor | 0xFF000000) : color;
    }

    @ModifyVariable(method = "submitHitOutline", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float kaleido$outlineWidth(float width) {
        return State.outlineActive ? State.outlineWidth : width;
    }
    //?}
}
