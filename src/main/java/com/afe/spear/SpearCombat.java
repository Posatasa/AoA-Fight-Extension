package com.afe.spear;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.CreatureAttribute;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.entity.item.TNTEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.ItemStack;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.stats.Stats;
import net.minecraft.util.DamageSource;
import net.minecraft.util.Direction;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.EntityRayTraceResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import net.minecraft.world.border.WorldBorder;
import net.minecraft.world.server.ServerWorld;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Gameplay helpers ported from SpearItem's static collision code and from LivingEntityMixin#pierce.
 * Everything here is plain Forge 1.16.5 API - no mixins are required for the core mechanics.
 */
public final class SpearCombat {
    private SpearCombat() {
    }

    /** Replaces Yarn's Vec2f-based yaw/pitch holder (Java 8 friendly). */
    public static final class Rotation {
        public final float pitch;
        public final float yaw;

        public Rotation(float pitch, float yaw) {
            this.pitch = pitch;
            this.yaw = yaw;
        }
    }

    public static Rotation getYawAndPitch(Vector3d vec) {
        float yaw = (float) Math.atan2(-vec.x, vec.z) * (180.0F / (float) Math.PI);
        float pitch = (float) Math.asin(-vec.y / Math.sqrt(vec.x * vec.x + vec.y * vec.y + vec.z * vec.z))
                * (180.0F / (float) Math.PI);
        return new Rotation(pitch, yaw);
    }

    public static Vector3d transformLocalPos(Rotation rotation, Vector3d vec) {
        float f = MathHelper.cos((rotation.yaw + 90.0F) * (float) (Math.PI / 180.0));
        float g = MathHelper.sin((rotation.yaw + 90.0F) * (float) (Math.PI / 180.0));
        float h = MathHelper.cos(-rotation.pitch * (float) (Math.PI / 180.0));
        float i = MathHelper.sin(-rotation.pitch * (float) (Math.PI / 180.0));
        float j = MathHelper.cos((-rotation.pitch + 90.0F) * (float) (Math.PI / 180.0));
        float k = MathHelper.sin((-rotation.pitch + 90.0F) * (float) (Math.PI / 180.0));
        Vector3d a = new Vector3d(f * h, i, g * h);
        Vector3d b = new Vector3d(f * j, k, g * j);
        Vector3d c = a.cross(b).scale(-1.0);
        return new Vector3d(
                a.x * vec.z + b.x * vec.y + c.x * vec.x,
                a.y * vec.z + b.y * vec.y + c.y * vec.x,
                a.z * vec.z + b.z * vec.y + c.z * vec.x);
    }

    /** Equivalent of Entity#getRotationVector(pitch, yaw) in the 1.20.1 source. */
    public static Vector3d getRotationVector(float pitch, float yaw) {
        float f = pitch * (float) (Math.PI / 180.0);
        float g = -yaw * (float) (Math.PI / 180.0);
        float h = MathHelper.cos(g);
        float i = MathHelper.sin(g);
        float j = MathHelper.cos(f);
        float k = MathHelper.sin(f);
        return new Vector3d(i * j, -k, h * j);
    }

    public static boolean canHit(Entity attacker, Entity target) {
        if (!target.isAttackable() || target.isInvulnerable() || !target.isAlive()) {
            return false;
        }
        if (target instanceof PlayerEntity && attacker instanceof PlayerEntity
                && !((PlayerEntity) attacker).canHarmPlayer((PlayerEntity) target)) {
            return false;
        }
        return !attacker.isPassengerOfSameVehicle(target);
    }

    /**
     * Port of SpearItem#getAmplifiedMovement. Player/vehicle movement is recorded by the server
     * tick handler instead of the original EntityMixin + ServerPlayerEntityMixin duck typing.
     */
    public static Vector3d getAmplifiedMovement(Entity entity) {
        Entity e = entity;
        if (!(e instanceof PlayerEntity) && e.isPassenger()) {
            e = e.getRootVehicle();
        }
        Vector3d delta;
        if (e instanceof PlayerEntity) {
            delta = SpearState.get(e).movement;
        } else {
            delta = e.position().add(e.getDeltaMovement()).subtract(e.xo, e.yo, e.zo);
        }
        return delta == null ? Vector3d.ZERO : delta.scale(20.0);
    }

    public static List<EntityRayTraceResult> collectPiercingCollisions(LivingEntity entity,
            float minReach, float maxReach, float hitboxMargin, Predicate<Entity> hitPredicate) {
        Vector3d look = entity.getLookAngle();
        World world = entity.getCommandSenderWorld();
        Vector3d eye = entity.getEyePosition(1.0F);
        Vector3d from = eye.add(look.scale(minReach));
        double alongLook = entity.getDeltaMovement().dot(look);
        Vector3d to = eye.add(look.scale(maxReach + Math.max(0.0, alongLook)));

        BlockRayTraceResult blockHit = getCollisionsIncludingWorldBorder(world,
                new RayTraceContext(eye, to, RayTraceContext.BlockMode.COLLIDER,
                        RayTraceContext.FluidMode.NONE, entity));
        if (blockHit.getType() != RayTraceResult.Type.MISS) {
            to = blockHit.getLocation();
            if (eye.distanceToSqr(to) < eye.distanceToSqr(from)) {
                return Collections.emptyList();
            }
        }

        AxisAlignedBB box = new AxisAlignedBB(
                from.subtract(hitboxMargin, hitboxMargin, hitboxMargin),
                to.add(hitboxMargin, hitboxMargin, hitboxMargin)).inflate(1.0);
        List<EntityRayTraceResult> results = new ArrayList<EntityRayTraceResult>();
        for (Entity candidate : world.getEntities(entity, box, hitPredicate)) {
            AxisAlignedBB bb = candidate.getBoundingBox();
            if (bb.contains(from)) {
                results.add(new EntityRayTraceResult(candidate, from));
                continue;
            }
            Optional<Vector3d> hit = bb.clip(from, to);
            if (hit.isPresent()) {
                results.add(new EntityRayTraceResult(candidate, hit.get()));
                continue;
            }
            if (hitboxMargin > 0.0F) {
                Optional<Vector3d> expandedHit = bb.inflate(hitboxMargin).clip(from, to);
                if (expandedHit.isPresent()) {
                    Vector3d edge = expandedHit.get();
                    Vector3d center = bb.getCenter();
                    BlockRayTraceResult obstruction = getCollisionsIncludingWorldBorder(world,
                            new RayTraceContext(edge, center, RayTraceContext.BlockMode.COLLIDER,
                                    RayTraceContext.FluidMode.NONE, entity));
                    if (obstruction.getType() != RayTraceResult.Type.MISS) {
                        center = obstruction.getLocation();
                    }
                    Optional<Vector3d> finalHit = bb.clip(edge, center);
                    if (finalHit.isPresent()) {
                        results.add(new EntityRayTraceResult(candidate, finalHit.get()));
                    }
                }
            }
        }
        return results;
    }

    private static BlockRayTraceResult getCollisionsIncludingWorldBorder(World world, RayTraceContext context) {
        BlockRayTraceResult result = world.clip(context);
        WorldBorder border = world.getWorldBorder();
        Vector3d start = context.getFrom();
        if (border.isWithinBounds(new BlockPos(start)) && !border.isWithinBounds(result.getBlockPos())) {
            Vector3d delta = result.getLocation().subtract(start);
            Direction direction = Direction.getNearest(delta.x, delta.y, delta.z);
            Vector3d clamped = new Vector3d(
                    MathHelper.clamp(result.getLocation().x, border.getMinX(), border.getMaxX() - 1.0E-5),
                    result.getLocation().y,
                    MathHelper.clamp(result.getLocation().z, border.getMinZ(), border.getMaxZ() - 1.0E-5));
            return new BlockRayTraceResult(clamped, direction, new BlockPos(clamped), false);
        }
        return result;
    }

    /** Port of LivingEntityMixin#pierce, rewritten with 1.16.5 API names and without mixin state. */
    public static boolean pierce(LivingEntity attacker, EquipmentSlotType slot, Entity target,
                                 float damage, boolean dealDamage, boolean knockback, boolean dismount) {
        World world = attacker.getCommandSenderWorld();
        if (!(world instanceof ServerWorld)) {
            return false;
        }
        ServerWorld server = (ServerWorld) world;
        ItemStack stack = attacker.getItemBySlot(slot);

        if (attacker instanceof PlayerEntity) {
            PlayerEntity player = (PlayerEntity) attacker;
            DamageSource source = DamageSource.playerAttack(player);
            boolean using = attacker.isUsingItem();
            float cooldown = using ? 1.0F : player.getAttackStrengthScale(0.5F);
            CreatureAttribute mobType = target instanceof LivingEntity
                    ? ((LivingEntity) target).getMobType() : CreatureAttribute.UNDEFINED;
            float enchantBonus = EnchantmentHelper.getDamageBonus(stack, mobType);
            float total = cooldown * (enchantBonus + damage);
            float healthBefore = target instanceof LivingEntity ? ((LivingEntity) target).getHealth() : 0.0F;

            boolean hurt = dealDamage && target.hurt(source, total);
            float kb = knockbackStrength(attacker);
            if (knockback) {
                if (target instanceof LivingEntity) {
                    ((LivingEntity) target).knockback(kb,
                            attacker.getX() - target.getX(), attacker.getZ() - target.getZ());
                } else if (target instanceof TNTEntity) {
                    kickTnt(target, attacker, kb);
                }
            }
            boolean dismounted = false;
            if (dismount && target.isPassenger()) {
                target.stopRiding();
                dismounted = true;
            }
            if (!hurt && !knockback && !dismounted) {
                return false;
            }

            if (enchantBonus > 0.0F) {
                player.magicCrit(target);
            }
            player.setLastHurtMob(target);
            if (hurt) {
                EnchantmentHelper.doPostDamageEffects(player, target);
                if (EnchantmentHelper.getFireAspect(player) > 0 && !target.isOnFire()) {
                    target.setSecondsOnFire(1);
                }
            }
            if (target instanceof LivingEntity) {
                stack.hurtEnemy((LivingEntity) target, player);
                float dealt = healthBefore - ((LivingEntity) target).getHealth();
                player.awardStat(Stats.DAMAGE_DEALT, Math.round(dealt * 10.0F));
                if (dealt > 2.0F) {
                    server.sendParticles(ParticleTypes.DAMAGE_INDICATOR, target.getX(),
                            target.getY() + target.getBbHeight() * 0.5D, target.getZ(),
                            (int) (dealt * 0.5F), 0.1D, 0.0D, 0.1D, 0.2D);
                }
            }
            player.causeFoodExhaustion(0.1F);
            return true;
        }

        // Non-player attacker (mobs holding a spear): simplified mirror of the original else-branch.
        DamageSource source = DamageSource.mobAttack(attacker);
        CreatureAttribute mobType = target instanceof LivingEntity
                ? ((LivingEntity) target).getMobType() : CreatureAttribute.UNDEFINED;
        float bonus = EnchantmentHelper.getDamageBonus(stack, mobType);
        boolean hurt = dealDamage && target.hurt(source, damage + bonus);
        if (knockback && target instanceof LivingEntity) {
            ((LivingEntity) target).knockback(knockbackStrength(attacker),
                    attacker.getX() - target.getX(), attacker.getZ() - target.getZ());
        }
        boolean dismounted = false;
        if (dismount && target.isPassenger()) {
            target.stopRiding();
            dismounted = true;
        }
        if (!hurt && !knockback && !dismounted) {
            return false;
        }
        if (hurt) {
            EnchantmentHelper.doPostDamageEffects(attacker, target);
            if (EnchantmentHelper.getFireAspect(attacker) > 0 && !target.isOnFire()) {
                target.setSecondsOnFire(1);
            }
        }
        attacker.setLastHurtMob(target);
        return true;
    }

    private static float knockbackStrength(LivingEntity attacker) {
        return EnchantmentHelper.getKnockbackBonus(attacker)
                + (attacker.getAttributes().hasAttribute(Attributes.ATTACK_KNOCKBACK)
                    ? (float) attacker.getAttributeValue(Attributes.ATTACK_KNOCKBACK) : 0.0F)
                + 0.4F;
    }

    private static void kickTnt(Entity target, Entity attacker, float strength) {
        double x = attacker.getX() - target.getX();
        double z = attacker.getZ() - target.getZ();
        target.hurtMarked = true;
        Vector3d velocity = target.getDeltaMovement();
        while (x * x + z * z < 1.0E-5) {
            x = (Math.random() - Math.random()) * 0.01D;
            z = (Math.random() - Math.random()) * 0.01D;
        }
        Vector3d kick = new Vector3d(x, 0.0, z).normalize().scale(strength);
        target.setDeltaMovement(velocity.x / 2.0 - kick.x,
                target.isOnGround() ? Math.min(0.4D, velocity.y / 2.0 + strength) : velocity.y,
                velocity.z / 2.0 - kick.z);
    }
}
