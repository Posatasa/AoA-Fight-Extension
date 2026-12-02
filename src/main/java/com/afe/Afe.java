package com.afe;

import com.afe.spear.PacketHandler;
import com.afe.spear.ModSpears;
import com.afe.spear.ModSpearsEnchants;
import com.afe.spear.ModSpearsSounds;
import com.afe.spear.Spears;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(Afe.MOD_ID)
public final class Afe {
    public static final String MOD_ID = "afe";

    public Afe() {
        ModBlocks.BLOCKS.register(FMLJavaModLoadingContext.get().getModEventBus());
        ModItems.ITEMS.register(FMLJavaModLoadingContext.get().getModEventBus());
        ModTileEntities.TILES.register(FMLJavaModLoadingContext.get().getModEventBus());
        ModContainers.CONTAINERS.register(FMLJavaModLoadingContext.get().getModEventBus());

        com.afe.tool.ModHoes.ITEMS.register(FMLJavaModLoadingContext.get().getModEventBus());
        ModSpears.ITEMS.register(FMLJavaModLoadingContext.get().getModEventBus());
        ModSpearsEnchants.ENCHANTMENTS.register(FMLJavaModLoadingContext.get().getModEventBus());
        ModSpearsSounds.SOUNDS.register(FMLJavaModLoadingContext.get().getModEventBus());

        Spears.init();
        PacketHandler.register();
        // Force the advancement criterion to exist before datapacks load.
        com.afe.spear.advancement.SpearMobsTrigger.INSTANCE.getId();
    }
}
