package com.afe.rune;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.potion.EffectInstance;
import net.minecraft.potion.Effects;
import net.minecraft.util.math.vector.Vector3d;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Implements the per-slot rune effects. Each inscribed rune acts independently; the inscription
 * level of slot i (1-based) is i, and the effect strength is sqrt(level).
 */
public final class RuneEffects {
    /** player UUID -> the UUID of the last entity they hit with a compass-rune sword. */
    private static final Map<UUID, UUID> LAST_TARGET = new HashMap<>();

    private RuneEffects() {
    }

    public static float strength(int slotIndex) {
        return (float) Math.sqrt(slotIndex + 1);
    }

    /** Called from the sword mixin after a successful melee hit. */
    public static void onHit(LivingEntity attacker, LivingEntity target, java.util.List<String> runes) {
        if (!(attacker instanceof PlayerEntity)) {
            return;
        }
        PlayerEntity player = (PlayerEntity) attacker;
        for (int i = 0; i < runes.size(); i++) {
            String rune = runes.get(i);
            if (rune.isEmpty()) {
                continue;
            }
            int level = i + 1;
            float s = strength(i);
            onHitEffect(rune, level, s, target, player);
        }
    }

    private static void onHitEffect(String rune, int level, float s, LivingEntity target, PlayerEntity player) {
        switch (rune) {
            case "aoa3:fire_rune":
                target.setRemainingFireTicks((int) (20 * 1.5F * s));
                break;
            case "aoa3:life_rune":
                if (player.getRandom().nextFloat() < Math.min(1.0F, 0.2F * s)) {
                    player.heal(2.0F);
                }
                break;
            case "aoa3:lunar_rune":
                target.addEffect(new EffectInstance(Effects.LEVITATION, 30 * level, level - 1));
                break;
            case "aoa3:poison_rune":
                target.addEffect(new EffectInstance(Effects.POISON, 30 * level, level - 1));
                break;
            case "aoa3:water_rune":
                target.addEffect(new EffectInstance(Effects.MOVEMENT_SLOWDOWN, 30 * level, level - 1));
                break;
            case "aoa3:wither_rune":
                target.addEffect(new EffectInstance(Effects.WITHER, 30 * level, level - 1));
                break;
            case "aoa3:strike_rune":
                target.addEffect(new EffectInstance(Effects.WEAKNESS, 30 * level, level - 1));
                break;
            case "aoa3:wind_rune":
                knockback(target, player, 1.0F * s);
                break;
            case "aoa3:kinetic_rune":
                lunge(player);
                break;
            default:
                break;
        }
    }

    private static int amp(float s) {
        return Math.max(0, (int) s - 1);
    }

    private static void knockback(LivingEntity target, PlayerEntity player, double power) {
        double dx = target.getX() - player.getX();
        double dz = target.getZ() - player.getZ();
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len > 1.0E-4D) {
            target.push(dx / len * power, 0.1D, dz / len * power);
            target.hurtMarked = true;
        }
    }

    private static void lunge(PlayerEntity player) {
        Vector3d look = player.getLookAngle();
        player.push(look.x * 0.55D, 0.12D, look.z * 0.55D);
        player.hurtMarked = true;
    }

    /**
     * Whether {@code target} is the same entity this player hit last with a compass-rune sword.
     */
    public static boolean isSameTarget(PlayerEntity player, LivingEntity target) {
        UUID last = LAST_TARGET.get(player.getUUID());
        return last != null && last.equals(target.getUUID());
    }

    /** Whether the given rune is inscribed anywhere on the stack. */
    public static boolean hasRune(net.minecraft.item.ItemStack stack, String rune) {
        return RuneInscription.getRunes(stack).contains(rune);
    }

    /** Records the last target for the compass rune. */
    public static void recordTarget(PlayerEntity player, LivingEntity target) {
        LAST_TARGET.put(player.getUUID(), target.getUUID());
    }
}
