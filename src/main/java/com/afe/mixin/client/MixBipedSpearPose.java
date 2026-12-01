package com.afe.mixin.client;

import com.afe.spear.client.SpearAnimation;
import com.afe.spear.client.SpearsClient;
import com.afe.spear.items.SpearItem;
import net.minecraft.client.renderer.entity.model.BipedModel;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.HandSide;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Third-person spear pose. {@code PlayerModel#setupAnim} calls {@code super.setupAnim()}, so hooking
 * the parent {@link BipedModel#setupAnim} covers players and any other biped holding a spear.
 *
 * <p>Ported from the working 1.16.5 Backported-Spears project. Method names use the official
 * mappings only; this project ships a refmap ({@code afe.refmap.json}) that rewrites them to SRG.</p>
 */
@Mixin(BipedModel.class)
public abstract class MixBipedSpearPose {

    @Inject(method = "setupAnim(Lnet/minecraft/entity/LivingEntity;FFFFF)V",
            at = @At("RETURN"), require = 0)
    private void afe$poseArms(LivingEntity entity, float limbSwing, float limbSwingAmount,
                              float ageInTicks, float netHeadYaw, float headPitch,
                              CallbackInfo ci) {
        ItemStack main = entity.getMainHandItem();
        ItemStack off = entity.getItemInHand(Hand.OFF_HAND);
        boolean mainSpear = main.getItem() instanceof SpearItem;
        boolean offSpear = off.getItem() instanceof SpearItem;
        if (!mainSpear && !offSpear) {
            return;
        }

        BipedModel<?> model = (BipedModel<?>) (Object) this;
        ModelRenderer right = model.rightArm;
        ModelRenderer left = model.leftArm;
        ModelRenderer head = model.head;
        ItemStack active = SpearAnimation.activeSpear(entity);
        boolean using = !active.isEmpty();

        HandSide mainSide = entity.getMainArm();
        boolean activeRight;
        if (using) {
            boolean activeMain = entity.getUsedItemHand() == Hand.MAIN_HAND;
            activeRight = (activeMain && mainSide == HandSide.RIGHT)
                    || (!activeMain && mainSide == HandSide.LEFT);
        } else {
            activeRight = mainSpear ? mainSide == HandSide.RIGHT : mainSide == HandSide.LEFT;
        }
        ModelRenderer arm = activeRight ? right : left;
        ModelRenderer other = activeRight ? left : right;

        float partial = ageInTicks - (float) Math.floor(ageInTicks);
        float pitchRad = headPitch * (float) (Math.PI / 180.0F);
        float raise = 0.0F;
        float lower = 0.0F;
        float swaySlow = 0.0F;
        float back = 0.0F;
        if (using) {
            SpearItem spear = (SpearItem) active.getItem();
            SpearsClient.HoldUpAnimation a = SpearAnimation.animation(
                    spear, SpearAnimation.usedTicks(entity, active, partial));
            raise = a.raiseProgress;
            lower = a.lowerProgress;
            swaySlow = a.swayScaleSlow * a.swayIntensity;
            back = a.raiseBackProgress;
        }

        // A held spear keeps the arm lifted; charging raises / thrusts it.
        float basePitch = -1.20F + pitchRad * 0.35F + 0.25F * raise - 0.20F * lower
                + 0.012F * swaySlow + 0.10F * back;
        float stabPitch = 0.0F;
        float stabYaw = 0.0F;
        if (!using) {
            float swing = entity.getAttackAnim(partial);
            if (swing > 0.0F) {
                SpearAnimation.Stab s = SpearAnimation.stab(swing);
                stabPitch = (90.0F * s.g - 120.0F * s.h + 30.0F * s.i)
                        * (float) (Math.PI / 180.0F);
                float trueYaw = head.yRot;
                while (trueYaw >= (float) Math.PI * 2.0F) {
                    trueYaw -= (float) Math.PI * 2.0F;
                }
                while (trueYaw <= -(float) Math.PI * 2.0F) {
                    trueYaw += (float) Math.PI * 2.0F;
                }
                stabYaw = trueYaw * (s.h - s.i);
            }
        }
        arm.xRot = basePitch + stabPitch;
        arm.yRot = -0.1F * head.yRot + 0.02F * swaySlow + stabYaw;
        arm.zRot = 0.0F;

        other.xRot = -0.85F + 0.15F * raise + pitchRad * 0.15F;
        other.yRot = 0.12F;
        other.zRot = 0.0F;
    }
}
