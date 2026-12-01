package com.afe.spear;

import com.afe.Afe;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The spear sound events live in the minecraft namespace (matching the original mod), so they are
 * registered here and the {@code Spears} constants point at the same {@link SoundEvent}s.
 */
public final class ModSpearsSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, "minecraft");

    static {
        SOUNDS.register("item.spear.attack", () -> Spears.SPEAR_ATTACK);
        SOUNDS.register("item.spear.hit", () -> Spears.SPEAR_HIT);
        SOUNDS.register("item.spear.use", () -> Spears.SPEAR_USE);
        SOUNDS.register("item.spear_wood.attack", () -> Spears.SPEAR_WOOD_ATTACK);
        SOUNDS.register("item.spear_wood.hit", () -> Spears.SPEAR_WOOD_HIT);
        SOUNDS.register("item.spear_wood.use", () -> Spears.SPEAR_WOOD_USE);
        SOUNDS.register("item.spear.lunge", () -> Spears.SPEAR_LUNGE);
    }

    private ModSpearsSounds() {
    }
}
