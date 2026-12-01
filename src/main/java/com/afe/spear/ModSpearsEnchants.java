package com.afe.spear;

import com.afe.spear.enchantments.Lunge;
import net.minecraft.enchantment.Enchantment;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/** Registers {@code minecraft:lunge}. */
public final class ModSpearsEnchants {
    public static final DeferredRegister<Enchantment> ENCHANTMENTS =
            DeferredRegister.create(ForgeRegistries.ENCHANTMENTS, "minecraft");

    public static final RegistryObject<Enchantment> LUNGE =
            ENCHANTMENTS.register("lunge", () -> Spears.LUNGE = new Lunge());

    private ModSpearsEnchants() {
    }
}
