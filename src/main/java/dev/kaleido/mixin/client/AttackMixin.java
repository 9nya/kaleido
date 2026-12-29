package dev.kaleido.mixin.client;

import dev.kaleido.Effects;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Spawns purely visual hit particles when the local player attacks an entity. */
@Mixin(MultiPlayerGameMode.class)
public class AttackMixin {
    @Inject(method = "attack", at = @At("TAIL"))
    private void kaleido$attack(Player player, Entity target, CallbackInfo ci) {
        if (target != null) {
            Effects.hit(target);
        }
    }
}
