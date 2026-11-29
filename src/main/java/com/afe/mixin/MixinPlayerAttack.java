package com.afe.mixin;

import com.afe.rune.RuneEffects;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.entity.player.CriticalHitEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Distortion rune: forces every melee attack to be a critical hit. Because the vanilla sweep and
 * sprint-knockback paths are gated on "not a critical hit", forcing the crit also removes both.
 */
@Mixin(PlayerEntity.class)
public abstract class MixinPlayerAttack {
    @Redirect(
            method = "attack(Lnet/minecraft/entity/Entity;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraftforge/common/ForgeHooks;getCriticalHit(Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/entity/Entity;ZF)Lnet/minecraftforge/event/entity/player/CriticalHitEvent;"
            )
    )
    private CriticalHitEvent afe$forceCritical(PlayerEntity player, Entity target, boolean isCritical,
                                               float damageModifier) {
        if (RuneEffects.hasRune(player.getMainHandItem(), "aoa3:distortion_rune")) {
            return ForgeHooks.getCriticalHit(player, target, true, 1.5F);
        }
        return ForgeHooks.getCriticalHit(player, target, isCritical, damageModifier);
    }
}
