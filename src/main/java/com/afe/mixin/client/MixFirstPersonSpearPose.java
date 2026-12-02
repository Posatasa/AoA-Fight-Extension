package com.afe.mixin.client;

import com.afe.spear.client.SpearAnimation;
import com.afe.spear.client.SpearsClient;
import com.afe.spear.items.SpearItem;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.client.renderer.FirstPersonRenderer;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.model.ItemCameraTransforms;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.HandSide;
import net.minecraft.util.math.vector.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * First-person charge + stab poses.
 *
 * <p>Ported from the working 1.16.5 Backported-Spears project. Posing at {@code renderItem} HEAD is
 * safe because {@code renderArmWithItem} pushes/pops the same MatrixStack around each call.</p>
 *
 * <p>Method names use the official mappings only; {@code afe.refmap.json} rewrites them to SRG.</p>
 */
@Mixin(FirstPersonRenderer.class)
public abstract class MixFirstPersonSpearPose {

    /**
     * Cancel the vanilla sword-swing transform at its source.
     *
     * <p>Overwriting {@code renderArmWithItem}'s {@code swingProgress} local was not reliable: the
     * attack transform could still win over the spear's thrust pose for the first few frames, which
     * is the bug the reference project fixed on 2026-12-02. Cancelling
     * {@code applyItemArmAttackTransform} removes the transform entirely instead.</p>
     */
    @Inject(
            method = "applyItemArmAttackTransform(Lcom/mojang/blaze3d/matrix/MatrixStack;Lnet/minecraft/util/HandSide;F)V",
            at = @At("HEAD"), cancellable = true, require = 1)
    private void afe$cancelVanillaSwordSwing(MatrixStack matrixStack, HandSide handSide,
                                             float swingProgress, CallbackInfo ci) {
        ClientPlayerEntity player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        Hand hand = handSide == player.getMainArm() ? Hand.MAIN_HAND : Hand.OFF_HAND;
        if (player.getItemInHand(hand).getItem() instanceof SpearItem) {
            ci.cancel();
        }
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

        // Left-click stab: replay the 1.20.1 thrust curve using the real swing progress.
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
