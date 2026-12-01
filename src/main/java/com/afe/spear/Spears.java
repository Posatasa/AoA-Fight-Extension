package com.afe.spear;

import com.afe.Afe;
import com.afe.spear.items.SpearItem;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.IItemTier;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Shared constants and the spear factory, ported from the working 1.16.5 Backported-Spears project.
 * The per-material numbers are the same ones the 1.20.1 source uses.
 */
public final class Spears {
    public static final String MOD_ID = Afe.MOD_ID;
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    public static final SoundEvent SPEAR_ATTACK = sound("item.spear.attack");
    public static final SoundEvent SPEAR_HIT = sound("item.spear.hit");
    public static final SoundEvent SPEAR_USE = sound("item.spear.use");
    public static final SoundEvent SPEAR_WOOD_ATTACK = sound("item.spear_wood.attack");
    public static final SoundEvent SPEAR_WOOD_HIT = sound("item.spear_wood.hit");
    public static final SoundEvent SPEAR_WOOD_USE = sound("item.spear_wood.use");
    public static final SoundEvent SPEAR_LUNGE = sound("item.spear.lunge");

    private static SoundEvent sound(String id) {
        return new SoundEvent(new ResourceLocation(Afe.MOD_ID, id));
    }

    public static Enchantment LUNGE;

    private Spears() {
    }

    /** Mirrors {@code SpearsForge}'s registration helper from the working port. */
    public static SpearItem createSpear(IItemTier tier, float swingSeconds,
                                        float chargeDamageMultiplier, float chargeDelaySeconds,
                                        float maxDurationForDismountSeconds, float minSpeedForDismount,
                                        float maxDurationForChargeKnockbackInSeconds,
                                        float minSpeedForChargeKnockback,
                                        float maxDurationForChargeDamageInSeconds,
                                        float minRelativeSpeedForChargeDamage,
                                        SoundEvent hitSound, SoundEvent attackSound, SoundEvent useSound,
                                        boolean fireproof) {
        Item.Properties props = new Item.Properties().tab(com.afe.ModTabs.TOOLS);
        if (fireproof) {
            props.fireResistant();
        }
        return new SpearItem(tier, (int) (swingSeconds * 20),
                chargeDamageMultiplier, chargeDelaySeconds,
                maxDurationForDismountSeconds, minSpeedForDismount,
                maxDurationForChargeKnockbackInSeconds, minSpeedForChargeKnockback,
                maxDurationForChargeDamageInSeconds, minRelativeSpeedForChargeDamage,
                hitSound, attackSound, useSound, props);
    }

    public static void init() {
        LOGGER.info("AoA Fight Extension - spear module initialised");
    }
}
