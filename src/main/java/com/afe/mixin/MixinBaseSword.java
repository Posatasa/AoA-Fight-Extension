package com.afe.mixin;

import com.afe.rune.RuneInscription;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.tslat.aoa3.content.item.weapon.sword.BaseSword;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Adds the rune-inscription extension point to every AoA3 sword (all of them extend BaseSword).
 * The actual rune effects are not defined yet; this hook exists so future effects can be applied on
 * hit without another mixin, and it also exposes the per-stack slot count for other systems.
 */
@Mixin(BaseSword.class)
public abstract class MixinBaseSword {
    @Inject(method = "hurtEnemy(Lnet/minecraft/item/ItemStack;Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/entity/LivingEntity;)Z", at = @At("HEAD"))
    private void afe$onSwordHit(ItemStack stack, LivingEntity target, LivingEntity attacker,
                                CallbackInfoReturnable<Boolean> cir) {
        // Extension point: rune effects on hit will be applied from RuneInscription here.
        RuneInscription.onSwordHit(stack, target, attacker);
    }
}
