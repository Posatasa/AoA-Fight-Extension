package com.afe.spear;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Server-side state maintenance for the spear module.
 *
 * <p>This is the {@code SpearsForge.onPlayerTick} logic from the working 1.16.5 port, which
 * replaces the 1.20.1 {@code MovementFixer} / piercing-cooldown mixins. It is essential for charge
 * damage: {@link SpearCombat#getAmplifiedMovement} reads {@link SpearState#movement}, and if nothing
 * records it the player's speed is always zero, so a charge would only ever work when the *target*
 * happens to close the distance.</p>
 */
@Mod.EventBusSubscriber(modid = com.afe.Afe.MOD_ID)
public final class SpearServerEvents {
    private SpearServerEvents() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.START) {
            return;
        }
        PlayerEntity player = event.player;
        if (player.level.isClientSide) {
            return;
        }
        SpearState state = SpearState.get(player);
        Vector3d pos = player.position();
        Entity vehicle = player.getRootVehicle();
        if (vehicle != null && vehicle != player) {
            state.movement = vehicle.position().add(vehicle.getDeltaMovement())
                    .subtract(vehicle.xo, vehicle.yo, vehicle.zo);
        } else if (state.lastPosition != null) {
            state.movement = pos.subtract(state.lastPosition);
        }
        state.lastPosition = pos;
        long now = player.level.getGameTime();
        state.tickCooldowns(now);
        if (!player.isUsingItem()) {
            state.onStopUsing();
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SpearState.remove(event.getPlayer());
    }
}
