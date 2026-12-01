package com.afe.spear.client;

import com.afe.spear.items.SpearItem;
import net.minecraft.util.math.MathHelper;

/**
 * The charge/swing animation curves from the 1.20.1 client, preserved in a Java 8 compatible form.
 * FirstPersonRendererMixin and BipedModelMixin consume these values to pose the hand-held spear.
 */
public final class SpearsClient {
    private SpearsClient() {
    }

    /** 1.16.5 has MathHelper.lerp but not MathHelper.getLerpProgress. */
    public static float lerpProgress(float value, float start, float end) {
        return start == end ? 0.0F : MathHelper.clamp((value - start) / (end - start), 0.0F, 1.0F);
    }

    public static final class HoldUpAnimation {
        public final float raiseProgress;
        public final float raiseProgressStart;
        public final float raiseProgressMiddle;
        public final float raiseProgressEnd;
        public final float swayProgress;
        public final float lowerProgress;
        public final float raiseBackProgress;
        public final float swayIntensity;
        public final float swayScaleSlow;
        public final float swayScaleFast;

        private HoldUpAnimation(float raiseProgress, float raiseProgressStart,
                                float raiseProgressMiddle, float raiseProgressEnd,
                                float swayProgress, float lowerProgress, float raiseBackProgress,
                                float swayIntensity, float swayScaleSlow, float swayScaleFast) {
            this.raiseProgress = raiseProgress;
            this.raiseProgressStart = raiseProgressStart;
            this.raiseProgressMiddle = raiseProgressMiddle;
            this.raiseProgressEnd = raiseProgressEnd;
            this.swayProgress = swayProgress;
            this.lowerProgress = lowerProgress;
            this.raiseBackProgress = raiseBackProgress;
            this.swayIntensity = swayIntensity;
            this.swayScaleSlow = swayScaleSlow;
            this.swayScaleFast = swayScaleFast;
        }

        public static HoldUpAnimation play(SpearItem spear, float f) {
            int i = spear.delayTicks();
            int j = i + spear.getMaxDurationForDismountInTicks();
            int k = i + spear.getMaxDurationForChargeKnockbackInTicks();
            int l = i + spear.getMaxDurationForChargeDamageInTicks();
            float g = MathHelper.clamp(lerpProgress(f, 0.0F, i), 0.0F, 1.0F);
            float h = MathHelper.clamp(lerpProgress(g, 0.0F, 0.5F), 0.0F, 1.0F);
            float m = MathHelper.clamp(lerpProgress(g, 0.5F, 0.8F), 0.0F, 1.0F);
            float n = MathHelper.clamp(lerpProgress(g, 0.8F, 1.0F), 0.0F, 1.0F);
            float o = MathHelper.clamp(lerpProgress(f, j, k), 0.0F, 1.0F);
            float p = MathHelper.clamp(lerpProgress(f, k, l - 5), 0.0F, 1.0F);
            if (p < 0.0F) {
                p = 0.0F;
            } else if (p > 1.0F) {
                p = 1.0F;
            } else {
                double d = Math.sin((20.0 * p - 11.125) * Math.PI * 4.0 / 9.0);
                p = p < 0.5F
                        ? (float) (-(Math.pow(2.0, 20.0 * p - 10.0) * d) / 2.0)
                        : (float) (Math.pow(2.0, -20.0 * p + 10.0) * d / 2.0 + 1.0);
            }
            p = 1.0F - p * p * p;
            float q = MathHelper.clamp(lerpProgress(f, l - 5, l), 0.0F, 1.0F);
            float r = 2.0F * (float) Math.sqrt(1.0F + MathHelper.square(1.0F - o))
                    - 2.0F * (float) (-Math.sqrt(1.0F - o * o) + 1.0F);
            float s = MathHelper.sin(f * 19.0F * (float) (Math.PI / 180.0));
            float t = MathHelper.sin(f * 30.0F * (float) (Math.PI / 180.0));
            float u = MathHelper.clamp((1.0F - f / Math.max(Math.max(j, k), l)) * 20.0F, 0.0F, 1.0F)
                    * (2.9F - r);
            return new HoldUpAnimation(g, h, m, n, o, p, q, r, s * u, t * u);
        }
    }
}
