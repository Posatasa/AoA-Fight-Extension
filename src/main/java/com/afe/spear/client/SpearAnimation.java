package com.afe.spear.client;

import com.afe.spear.items.SpearItem;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;

/**
 * Shared charge / stab animation state used by the client-side rendering mixins.
 *
 * <p>This helper must NOT live in the package declared by {@code spears.mixins.json}. Mixin 0.8
 * forbids a transformed target class from directly referencing any class inside a "defined mixin
 * package" and throws {@code IllegalClassLoadError} the first time an injected handler triggers
 * such a load. Keeping non-mixin helpers outside that package is the fix.</p>
 */
public final class SpearAnimation {
    private SpearAnimation() {
    }

    /** Returns the spear currently being charged, or EMPTY when the entity is not using one. */
    public static ItemStack activeSpear(LivingEntity entity) {
        if (!entity.isUsingItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = entity.getUseItem();
        return stack.getItem() instanceof SpearItem ? stack : ItemStack.EMPTY;
    }

    public static float usedTicks(LivingEntity entity, ItemStack stack, float partialTick) {
        return Math.max(0.0F, stack.getUseDuration() - entity.getUseItemRemainingTicks() + partialTick);
    }

    public static SpearsClient.HoldUpAnimation animation(SpearItem spear, float usedTicks) {
        return SpearsClient.HoldUpAnimation.play(spear, usedTicks);
    }

    /** Ease-in-out used by the 1.20.1 first-person mixin. */
    public static float ease(float f) {
        if (f < 0.5F) {
            return 4.0F * f * f * (7.189819F * f - 2.5949094F) / 2.0F;
        }
        float g = 2.0F * f - 2.0F;
        return (g * g * (3.5949094F * g + 2.5949094F) + 2.0F) / 2.0F;
    }

    /**
     * The 1.20.1 spear stab curve (HeldItemRendererMixin#spearAnimation /
     * BipedEntityModelMixin#addSpearAnimation), driven by {@code LivingEntity#getAttackAnim}.
     * Replaces the vanilla sword swing with a forward thrust.
     */
    public static Stab stab(float swingProgress) {
        float g = -(MathHelper.cos((float) Math.PI
                * MathHelper.clamp(SpearsClient.lerpProgress(swingProgress, 0.0F, 0.05F), 0.0F, 1.0F))
                - 1.0F) / 2.0F;
        float h = MathHelper.clamp(SpearsClient.lerpProgress(swingProgress, 0.05F, 0.2F), 0.0F, 1.0F);
        h *= h;
        float i = MathHelper.clamp(SpearsClient.lerpProgress(swingProgress, 0.4F, 1.0F), 0.0F, 1.0F);
        if (i < 0.5F) {
            i = i == 0.0F ? 0.0F : (float) (Math.pow(2.0, 20.0 * i - 10.0) / 2.0);
        } else {
            i = i == 1.0F ? 1.0F : (float) ((2.0 - Math.pow(2.0, -20.0 * i + 10.0)) / 2.0);
        }
        return new Stab(g, h, i);
    }

    public static final class Stab {
        public final float g;
        public final float h;
        public final float i;

        private Stab(float g, float h, float i) {
            this.g = g;
            this.h = h;
            this.i = i;
        }
    }
}
