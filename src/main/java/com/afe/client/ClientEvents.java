package com.afe.client;

import com.afe.Afe;
import com.afe.ModContainers;
import com.afe.client.screen.ArmorTransTableScreen;
import com.afe.client.screen.CelestialAltarScreen;
import com.afe.client.screen.InscriptionWorkbenchScreen;
import net.minecraft.client.gui.ScreenManager;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = Afe.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientEvents {
    private ClientEvents() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ScreenManager.register(ModContainers.ARMOR_TRANS_TABLE.get(), ArmorTransTableScreen::new);
            ScreenManager.register(ModContainers.CELESTIAL_ALTAR.get(), CelestialAltarScreen::new);
            ScreenManager.register(ModContainers.INSCRIPTION_WORKBENCH.get(), InscriptionWorkbenchScreen::new);
        });
    }
}
