package dev.kaleido.mixin.client;

import dev.kaleido.State;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Client-side weather override. The rain and thunder levels the client renders come from these
 * methods on the client level, so overriding them changes the look only. Server weather is untouched.
 */
@Mixin(Level.class)
public class WeatherMixin {
    @Inject(method = "getRainLevel", at = @At("HEAD"), cancellable = true)
    private void kaleido$rain(float partialTicks, CallbackInfoReturnable<Float> cir) {
        if (State.weather == 1) cir.setReturnValue(0.0f);
        else if (State.weather >= 2) cir.setReturnValue(1.0f);
    }

    @Inject(method = "getThunderLevel", at = @At("HEAD"), cancellable = true)
    private void kaleido$thunder(float partialTicks, CallbackInfoReturnable<Float> cir) {
        if (State.weather == 3) cir.setReturnValue(1.0f);
        else if (State.weather >= 1) cir.setReturnValue(0.0f);
    }

    @Inject(method = "isRaining", at = @At("HEAD"), cancellable = true)
    private void kaleido$isRaining(CallbackInfoReturnable<Boolean> cir) {
        if (State.weather == 1) cir.setReturnValue(false);
        else if (State.weather >= 2) cir.setReturnValue(true);
    }

    @Inject(method = "isThundering", at = @At("HEAD"), cancellable = true)
    private void kaleido$isThundering(CallbackInfoReturnable<Boolean> cir) {
        if (State.weather == 3) cir.setReturnValue(true);
        else if (State.weather >= 1) cir.setReturnValue(false);
    }
}
