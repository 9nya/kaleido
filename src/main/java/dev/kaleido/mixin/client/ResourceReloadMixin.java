package dev.kaleido.mixin.client;

import dev.kaleido.render.SkyLayers;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Closes the custom sky GPU buffers when resource packs reload; the next frame rebuilds them. */
@Mixin(Minecraft.class)
public class ResourceReloadMixin {
    @Inject(method = "reloadResourcePacks", at = @At("HEAD"))
    private void kaleido$reloadResources(CallbackInfoReturnable<CompletableFuture<Void>> cir) {
        SkyLayers.invalidate();
    }
}
