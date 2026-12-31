package dev.kaleido.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.kaleido.State;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * First person view model: per-hand position, rotation and scale, swing speed and style,
 * and optional reduced eating animation.
 */
//? if <26.3 {
/*@Mixin(net.minecraft.client.renderer.ItemInHandRenderer.class)
*///?} else {
@Mixin(net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer.class)
//?}
public class ViewModelMixin {
    @Inject(method = "applyItemArmTransform", at = @At("TAIL"))
    private void kaleido$viewModel(PoseStack poseStack, HumanoidArm arm, float inverseArmHeight, CallbackInfo ci) {
        if (!State.vmActive) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        boolean main = arm == mc.player.getMainArm();
        float x = main ? State.vmMainX : State.vmOffX;
        float y = main ? State.vmMainY : State.vmOffY;
        float z = main ? State.vmMainZ : State.vmOffZ;
        float rx = main ? State.vmMainRotX : State.vmOffRotX;
        float ry = main ? State.vmMainRotY : State.vmOffRotY;
        float rz = main ? State.vmMainRotZ : State.vmOffRotZ;
        float scale = main ? State.vmMainScale : State.vmOffScale;
        int invert = arm == HumanoidArm.RIGHT ? 1 : -1;
        poseStack.translate(invert * x, y, z);
        if (ry != 0.0f) kaleido$rotate(poseStack, Axis.YP, ry);
        if (rx != 0.0f) kaleido$rotate(poseStack, Axis.XP, rx);
        if (rz != 0.0f) kaleido$rotate(poseStack, Axis.ZP, rz);
        if (scale != 1.0f) poseStack.scale(scale, scale, scale);
    }

    private static void kaleido$rotate(PoseStack poseStack, Axis axis, float degrees) {
        //? if <26.3 {
        /*poseStack.mulPose(axis.rotationDegrees(degrees));
        *///?} else {
        poseStack.rotateDegrees(axis, degrees);
        //?}
    }

    //? if <26.3 {
    /*@Inject(method = "applyEatTransform", at = @At("HEAD"), cancellable = true)
    private void kaleido$eat(PoseStack poseStack, float partialTicks, HumanoidArm arm, ItemStack itemStack, net.minecraft.world.entity.player.Player player, CallbackInfo ci) {
        if (State.reduceEat) ci.cancel();
    }
    *///?} else {
    @Inject(method = "applyEatTransform", at = @At("HEAD"), cancellable = true)
    private void kaleido$eat(PoseStack poseStack, float partialTicks, HumanoidArm arm, float useItemRemainingTicks, int useDuration, CallbackInfo ci) {
        if (State.reduceEat) ci.cancel();
    }
    //?}

    @ModifyVariable(method = "swingArm", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float kaleido$swingSpeed(float animation) {
        if (!State.vmActive) return animation;
        return Mth.clamp(animation * State.swingSpeed, 0.0f, 1.0f);
    }

    @Inject(method = "swingArm", at = @At("TAIL"))
    private void kaleido$swingStyle(float animation, PoseStack poseStack, int invert, HumanoidArm arm, CallbackInfo ci) {
        if (!State.vmActive) return;
        float wave = Mth.sin(Mth.clamp(animation, 0.0f, 1.0f) * (float) Math.PI);
        switch (State.swingStyle) {
            case 1 -> kaleido$rotate(poseStack, Axis.ZP, invert * wave * 22.0f); // Slash
            case 2 -> kaleido$rotate(poseStack, Axis.YP, invert * wave * 38.0f); // Spin
            case 3 -> kaleido$rotate(poseStack, Axis.XP, -wave * 28.0f);          // Reverse
            default -> { }
        }
    }
}
