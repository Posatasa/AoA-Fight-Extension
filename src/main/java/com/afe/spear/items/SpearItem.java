package com.afe.spear.items;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.afe.spear.SpearCombat;
import com.afe.spear.SpearState;
import com.afe.spear.Spears;
import com.afe.spear.advancement.SpearMobsTrigger;
import net.minecraft.block.BlockState;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.attributes.Attribute;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.IItemTier;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.EntityRayTraceResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;

import java.util.List;
import java.util.UUID;

/**
 * The spear item itself.
 *
 * <p>Extending {@link SwordItem} is deliberate: in 1.16.5 EnchantmentType.WEAPON#canEnchant is
 * literally {@code item instanceof SwordItem}. That single inheritance gives spears Sharpness,
 * Knockback, Fire Aspect and Looting at the enchanting table without the four enchantment mixins
 * the 1.20.1 mod needed. The attribute modifiers are overridden so the spear keeps its own
 * material damage / custom swing speed instead of the sword's values.</p>
 */
public class SpearItem extends SwordItem {
    private static final UUID ATTACK_DAMAGE_MODIFIER_ID = UUID.fromString("CB3F55D3-645C-4F38-A497-9C13A33DB5CF");
    private static final UUID ATTACK_SPEED_MODIFIER_ID = UUID.fromString("FA233E1C-4180-4865-B01B-BCCE9785ACA3");

    public final int swingAnimationTicks;
    public final float chargeDamageMultiplier;
    public final float chargeDelaySeconds;
    public final float maxDurationForDismountSeconds;
    public final float minSpeedForDismount;
    public final float maxDurationForChargeKnockbackInSeconds;
    public final float minSpeedForChargeKnockback;
    public final float maxDurationForChargeDamageInSeconds;
    public final float minRelativeSpeedForChargeDamage;
    public final SoundEvent hitSound;
    public final SoundEvent attackSound;
    public final SoundEvent useSound;

    private final Multimap<Attribute, AttributeModifier> attributeModifiers;

    public SpearItem(IItemTier material, int swingAnimationTicks,
                     float chargeDamageMultiplier, float chargeDelaySeconds,
                     float maxDurationForDismountSeconds, float minSpeedForDismount,
                     float maxDurationForChargeKnockbackInSeconds, float minSpeedForChargeKnockback,
                     float maxDurationForChargeDamageInSeconds, float minRelativeSpeedForChargeDamage,
                     SoundEvent hitSound, SoundEvent attackSound, SoundEvent useSound,
                     Item.Properties settings) {
        super(material, 0, 0.0F, settings);
        this.swingAnimationTicks = swingAnimationTicks;
        this.chargeDamageMultiplier = chargeDamageMultiplier;
        this.chargeDelaySeconds = chargeDelaySeconds;
        this.maxDurationForDismountSeconds = maxDurationForDismountSeconds;
        this.minSpeedForDismount = minSpeedForDismount;
        this.maxDurationForChargeKnockbackInSeconds = maxDurationForChargeKnockbackInSeconds;
        this.minSpeedForChargeKnockback = minSpeedForChargeKnockback;
        this.maxDurationForChargeDamageInSeconds = maxDurationForChargeDamageInSeconds;
        this.minRelativeSpeedForChargeDamage = minRelativeSpeedForChargeDamage;
        this.hitSound = hitSound;
        this.attackSound = attackSound;
        this.useSound = useSound;

        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(ATTACK_DAMAGE_MODIFIER_ID,
                "Tool modifier", material.getAttackDamageBonus(), AttributeModifier.Operation.ADDITION));
        builder.put(Attributes.ATTACK_SPEED, new AttributeModifier(ATTACK_SPEED_MODIFIER_ID,
                "Tool modifier", 1.0 / (swingAnimationTicks * 0.05) - 4.0,
                AttributeModifier.Operation.ADDITION));
        this.attributeModifiers = builder.build();
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlotType slot) {
        return slot == EquipmentSlotType.MAINHAND ? attributeModifiers : super.getDefaultAttributeModifiers(slot);
    }

    @Override
    public boolean canAttackBlock(BlockState state, World world, BlockPos pos, PlayerEntity miner) {
        return false;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, e -> e.broadcastBreakEvent(EquipmentSlotType.MAINHAND));
        return true;
    }

    @Override
    public ActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getItemInHand(hand);
        user.startUsingItem(hand);
        SpearState.get(user).onStartUsing();
        if (!world.isClientSide) {
            world.playSound(null, user.getX(), user.getY(), user.getZ(),
                    useSound, user.getSoundSource(), 1.0F, 1.0F);
        }
        return ActionResult.consume(stack);
    }

    @Override
    public void onUseTick(World world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        super.onUseTick(world, user, stack, remainingUseTicks);
        if (world.isClientSide) {
            return;
        }
        int elapsed = stack.getUseDuration() - remainingUseTicks;
        if (elapsed < delayTicks()) {
            return;
        }
        elapsed -= delayTicks();

        Vector3d look = user.getLookAngle();
        double speed = look.dot(SpearCombat.getAmplifiedMovement(user));
        float playerFactor = user instanceof PlayerEntity ? 1.0F : 0.2F;
        float reachFactor = user instanceof PlayerEntity ? 1.0F : 0.5F;
        double baseDamage = user.getAttributeBaseValue(Attributes.ATTACK_DAMAGE);

        SpearState state = SpearState.get(user);
        long now = world.getGameTime();
        state.tickCooldowns(now);

        boolean hitAny = false;
        List<EntityRayTraceResult> hits = SpearCombat.collectPiercingCollisions(user,
                0.0F, reachFactor * 4.5F, 0.25F,
                target -> SpearCombat.canHit(user, target));
        EquipmentSlotType slot = user.getUsedItemHand() == Hand.MAIN_HAND
                ? EquipmentSlotType.MAINHAND : EquipmentSlotType.OFFHAND;

        for (EntityRayTraceResult hitResult : hits) {
            Entity target = hitResult.getEntity();
            if (state.isInPiercingCooldown(target, 10, now)) {
                continue;
            }
            state.startPiercingCooldown(target, now);
            double relativeSpeed = Math.max(0.0,
                    speed - look.dot(SpearCombat.getAmplifiedMovement(target)));
            boolean doDismount = canDismount(elapsed, speed, playerFactor);
            boolean doKnockback = canKnockback(elapsed, speed, playerFactor);
            boolean doDamage = canDamage(elapsed, relativeSpeed, playerFactor);
            if (!doDismount && !doKnockback && !doDamage) {
                continue;
            }
            float damage = (float) baseDamage + MathHelper.floor(relativeSpeed * chargeDamageMultiplier);
            if (SpearCombat.pierce(user, slot, target, damage, doDamage, doKnockback, doDismount)) {
                hitAny = true;
            }
            if (user instanceof ServerPlayerEntity) {
                SpearMobsTrigger.INSTANCE.trigger((ServerPlayerEntity) user, state.countSpearedMobs());
            }
        }

        if (hitAny) {
            world.playSound(null, user.getX(), user.getY(), user.getZ(),
                    hitSound, user.getSoundSource(), 1.0F, 1.0F);
            // NOTE: the 1.20.1 mod sends entity status (byte)2 here and LivingEntityMixin#handleStatus
            // turns it into a "kinetic attack" timestamp for the client animation. On 1.16.5 status 2
            // is the vanilla HURT status (sets hurtTime / invulnerableTime on the attacker), so it
            // must NOT be sent without that mixin. Only the local timestamp is kept.
            state.onKineticAttack(now);
        }
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    public boolean canDismount(int durationTicks, double speed, double minSpeedMultiplier) {
        return durationTicks <= getMaxDurationForDismountInTicks()
                && speed >= minSpeedForDismount * minSpeedMultiplier;
    }

    public boolean canKnockback(int durationTicks, double speed, double minSpeedMultiplier) {
        return durationTicks <= getMaxDurationForChargeKnockbackInTicks()
                && speed >= minSpeedForChargeKnockback * minSpeedMultiplier;
    }

    public boolean canDamage(int durationTicks, double relativeSpeed, double minSpeedMultiplier) {
        return durationTicks <= getMaxDurationForChargeDamageInTicks()
                && relativeSpeed >= minRelativeSpeedForChargeDamage * minSpeedMultiplier;
    }

    public int swingTicks() {
        return swingAnimationTicks;
    }

    public int delayTicks() {
        return (int) (chargeDelaySeconds * 20);
    }

    public int getUseTicks() {
        return delayTicks() + (int) (Math.max(
                Math.max(maxDurationForChargeDamageInSeconds, maxDurationForChargeKnockbackInSeconds),
                maxDurationForDismountSeconds) * 20);
    }

    public int getMaxDurationForDismountInTicks() {
        return (int) (maxDurationForDismountSeconds * 20);
    }

    public int getMaxDurationForChargeDamageInTicks() {
        return (int) (maxDurationForChargeDamageInSeconds * 20);
    }

    public int getMaxDurationForChargeKnockbackInTicks() {
        return (int) (maxDurationForChargeKnockbackInSeconds * 20);
    }

    /** Left-click "stab": a short piercing attack plus the Lunge enchantment propulsion. */
    public boolean stab(LivingEntity attacker, EquipmentSlotType slot) {
        float damage = (float) attacker.getAttributeValue(Attributes.ATTACK_DAMAGE);
        boolean hitAny = false;
        List<EntityRayTraceResult> hits = SpearCombat.collectPiercingCollisions(attacker,
                0.0F, 4.5F, 0.25F, target -> SpearCombat.canHit(attacker, target));
        for (EntityRayTraceResult hit : hits) {
            if (SpearCombat.pierce(attacker, slot, hit.getEntity(), damage, true, true, false)) {
                hitAny = true;
            }
        }

        ItemStack stack = attacker.getItemBySlot(slot);
        int lunge = Spears.LUNGE == null ? 0
                : EnchantmentHelper.getItemEnchantmentLevel(Spears.LUNGE, stack);
        World world = attacker.getCommandSenderWorld();
        if (!attacker.isFallFlying() && !attacker.isInWater()
                && (!(attacker instanceof PlayerEntity)
                    || ((PlayerEntity) attacker).getFoodData().getFoodLevel() > 5)
                && lunge > 0) {
            Vector3d push = SpearCombat.transformLocalPos(
                    SpearCombat.getYawAndPitch(attacker.getLookAngle()), new Vector3d(0.0, 0.0, 1.0))
                    .multiply(1.0, 0.0, 1.0).scale(lunge * 0.458);
            attacker.push(push.x, push.y, push.z);
            attacker.hurtMarked = true;
            attacker.hasImpulse = true;
            if (!world.isClientSide) {
                world.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(),
                        Spears.SPEAR_LUNGE, attacker.getSoundSource(), 1.0F, 1.0F);
            }
            if (attacker instanceof PlayerEntity && !((PlayerEntity) attacker).isCreative()) {
                ((PlayerEntity) attacker).causeFoodExhaustion(lunge * 4.0F);
            }
            stack.hurtAndBreak(1, attacker, e -> e.broadcastBreakEvent(slot));
        }

        if (!world.isClientSide) {
            if (hitAny) {
                world.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(),
                        hitSound, attacker.getSoundSource(), 1.0F, 1.0F);
            }
            world.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(),
                    attackSound, attacker.getSoundSource(), 1.0F, 1.0F);
        }
        attacker.swing(Hand.MAIN_HAND);
        return hitAny;
    }
}
