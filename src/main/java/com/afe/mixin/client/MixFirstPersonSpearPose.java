package com.afe.mixin.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.afe.spear.client.SpearAnimation;
import com.afe.spear.client.SpearsClient;
import com.afe.spear.items.SpearItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.client.renderer.FirstPersonRenderer;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.model.ItemCameraTransforms;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.vector.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * First-person charge + stab poses. Posing at {@code renderItem} HEAD is safe because
 * {@code renderArmWithItem} pushes/pops the same MatrixStack around each call.
 *
 * <p>Ported from the working 1.16.5 Backported-Spears project. Method names use the official
 * mappings only; the refmap rewrites them to SRG.</p>
 */
@Mixin(FirstPersonRenderer.class)
public abstract class MixFirstPersonSpearPose {

    // swingProgress is the 3rd float argument of renderArmWithItem (tickDelta, pitch, swing,
    // equipProgress). Zeroing it while a spear is held suppresses the vanilla sword swing; the
    // stab pose below reads the real value back through getAttackAnim().
    @ModifyVariable(
            method = "renderArmWithItem(Lnet/minecraft/client/entity/player/AbstractClientPlayerEntity;FFLnet/minecraft/util/Hand;FLnet/minecraft/item/ItemStack;FLcom/mojang/blaze3d/matrix/MatrixStack;Lnet/minecraft/client/renderer/IRenderTypeBuffer;I)V",
            at = @At("HEAD"), ordinal = 2, argsOnly = true, require = 0)
    private float afe$suppressSwordSwing(float swingProgress) {
        ClientPlayerEntity player = Minecraft.getInstance().player;
        if (player != null && (player.getMainHandItem().getItem() instanceof SpearItem
                || player.getItemInHand(Hand.OFF_HAND).getItem() instanceof SpearItem)) {
            return 0.0F;
        }
        return swingProgress;
    }

    @Inject(
            method = "renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/renderer/model/ItemCameraTransforms$TransformType;ZLcom/mojang/blaze3d/matrix/MatrixStack;Lnet/minecraft/client/renderer/IRenderTypeBuffer;I)V",
            at = @At("HEAD"), require = 0)
    private void afe$poseUsing(LivingEntity entity, ItemStack stack,
                               ItemCameraTransforms.TransformType transformType,
                               boolean leftHanded, MatrixStack matrixStack,
                               IRenderTypeBuffer buffers, int light, CallbackInfo ci) {
        if (!(stack.getItem() instanceof SpearItem)) {
            return;
        }
        if (transformType != ItemCameraTransforms.TransformType.FIRST_PERSON_RIGHT_HAND
                && transformType != ItemCameraTransforms.TransformType.FIRST_PERSON_LEFT_HAND) {
            return;
        }

        ItemStack active = SpearAnimation.activeSpear(entity);
        boolean charging = !active.isEmpty() && active.getItem() == stack.getItem();

        if (charging) {
            SpearItem spear = (SpearItem) stack.getItem();
            float partial = Minecraft.getInstance().getFrameTime();
            SpearsClient.HoldUpAnimation a = SpearAnimation.animation(
                    spear, SpearAnimation.usedTicks(entity, stack, partial));

            float side = transformType == ItemCameraTransforms.TransformType.FIRST_PERSON_LEFT_HAND
                    ? -1.0F : 1.0F;
            float raise = a.raiseProgress;
            float swaySlow = a.swayScaleSlow * a.swayIntensity;
            float swayFast = a.swayScaleFast * a.swayIntensity;

            matrixStack.translate(
                    side * (0.12F * raise - 0.05F * a.raiseProgressEnd + 0.006F * swaySlow),
                    -0.10F * raise + 0.075F * a.raiseProgressMiddle + 0.01F * swayFast,
                    -0.55F * raise + 0.05F * a.raiseProgressStart - 0.05F * a.lowerProgress
                            + 0.006F * swaySlow);
            matrixStack.mulPose(Vector3f.XP.rotationDegrees(
                    -70.0F * SpearAnimation.ease(raise)
                            - 25.0F * (1.0F - a.lowerProgress)
                            + 12.0F * a.raiseBackProgress
                            - 0.5F * swayFast));
            matrixStack.mulPose(Vector3f.YP.rotationDegrees(
                    side * (-8.0F * a.swayProgress + 2.0F * swaySlow)));
            return;
        }

        float swing = entity.getAttackAnim(Minecraft.getInstance().getFrameTime());
        if (swing <= 0.0F) {
            return;
        }
        SpearAnimation.Stab s = SpearAnimation.stab(swing);
        matrixStack.translate(
                (double) (s.i * 0.1F * (s.g - s.h)),
                (double) (-0.075F * (s.g - s.i)),
                (double) (0.65F * (s.g - s.h)));
        matrixStack.mulPose(Vector3f.XP.rotationDegrees(-70.0F * (s.g - s.i)));
        matrixStack.translate(0.0D, 0.0D, (double) (-0.25F * (s.i - s.h)));
    }
}
