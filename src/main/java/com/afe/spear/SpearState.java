package com.afe.spear;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.vector.Vector3d;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Per-entity state that the 1.20.1 mod injected into LivingEntity / Entity / ServerPlayerEntity
 * with mixins (SpearUser and MovementFixer). Forge 1.16.5 has no duck-typing here, so the state is
 * held in a UUID-keyed map instead and maintained from Forge tick events.
 */
public final class SpearState {
    private static final Map<UUID, SpearState> STATES = new HashMap<UUID, SpearState>();

    public static SpearState get(Entity entity) {
        UUID key = entity.getUUID();
        SpearState state = STATES.get(key);
        if (state == null) {
            state = new SpearState();
            STATES.put(key, state);
        }
        return state;
    }

    public static void remove(Entity entity) {
        STATES.remove(entity.getUUID());
    }

    private final Map<Entity, Long> piercingCooldowns = new HashMap<Entity, Long>();
    private long lastKineticAttackTime = Long.MIN_VALUE;

    /** Server-side movement of the player (or of the vehicle they ride) during the last tick. */
    public Vector3d movement = Vector3d.ZERO;
    public Vector3d lastPosition = null;

    private SpearState() {
    }

    public void onStartUsing() {
        piercingCooldowns.clear();
    }

    public void onStopUsing() {
        piercingCooldowns.clear();
    }

    public void tickCooldowns(long gameTime) {
        Iterator<Map.Entry<Entity, Long>> it = piercingCooldowns.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Entity, Long> entry = it.next();
            Entity target = entry.getKey();
            if (!target.isAlive() || gameTime - entry.getValue() >= 10L) {
                it.remove();
            }
        }
    }

    public boolean isInPiercingCooldown(Entity target, int cooldownTicks, long gameTime) {
        Long started = piercingCooldowns.get(target);
        return started != null && gameTime - started < cooldownTicks;
    }

    public void startPiercingCooldown(Entity target, long gameTime) {
        piercingCooldowns.put(target, gameTime);
    }

    public int countSpearedMobs() {
        return piercingCooldowns.size();
    }

    public void onKineticAttack(long gameTime) {
        lastKineticAttackTime = gameTime;
    }

    /** Kept for the (optional) client animation code; mirrors SpearUser#getTimeSinceLastKineticAttack. */
    public float getTimeSinceLastKineticAttack(float partialTicks, long gameTime) {
        return lastKineticAttackTime == Long.MIN_VALUE ? 0.0F
                : (float) (gameTime - lastKineticAttackTime) + partialTicks;
    }
}
