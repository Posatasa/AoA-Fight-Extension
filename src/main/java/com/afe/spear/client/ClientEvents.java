package com.afe.spear.client;

import com.afe.spear.PacketHandler;
import com.afe.spear.Spears;
import com.afe.spear.ModSpears;
import com.afe.spear.items.SpearItem;
import com.afe.spear.packets.PlayerStabC2SPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemModelsProperties;
import net.minecraft.util.Hand;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Client-side hooks that replace the 1.20.1 client mixins:
 * <ul>
 *   <li>MinecraftClientMixin#spearAttack -&gt; InputEvent.ClickInputEvent</li>
 *   <li>ClientPlayerEntityMixin#removeMovementSpeedPenalty -&gt; ClientTickEvent</li>
 *   <li>ModelPredicateProviderRegistryMixin -&gt; ItemModelsProperties.register</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = Spears.MOD_ID, value = Dist.CLIENT)
public class ClientEvents {

    @SubscribeEvent
    public static void onClickInput(InputEvent.ClickInputEvent event) {
        if (!event.isAttack()) {
            return;
        }
        ClientPlayerEntity player = Minecraft.getInstance().player;
        if (player == null || !(player.getMainHandItem().getItem() instanceof SpearItem)) {
            return;
        }
        event.setCanceled(true);
        if (player.getAttackStrengthScale(0.0F) < 1.0F) {
            return;
        }
        PacketHandler.sendToServer(new PlayerStabC2SPacket(player.getId()));
        player.swing(Hand.MAIN_HAND);
        player.resetAttackStrengthTicker();
    }

    /** Undo the vanilla "using an item slows you to 20%" penalty while charging a spear. */
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientPlayerEntity player = mc.player;
        if (player == null || !player.isUsingItem()) {
            return;
        }
        if (!(player.getUseItem().getItem() instanceof SpearItem)) {
            return;
        }
        player.input.leftImpulse *= 5.0F;
        player.input.forwardImpulse *= 5.0F;
        if (mc.options.keySprint.isDown()) {
            player.setSprinting(true);
        }
    }

    @Mod.EventBusSubscriber(modid = Spears.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ModEvents {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                ResourceLocation inGui = new ResourceLocation(Spears.MOD_ID, "in_gui");
                for (RegistryObject<Item> entry : ModSpears.ITEMS.getEntries()) {
                    Item item = entry.get();
                    if (item instanceof SpearItem) {
                        // 1.16.5 GUI item rendering (renderGuiItem / renderItemIntoGUI) passes a
                        // NON-null LivingEntity (the client player) but ALWAYS a null ClientWorld.
                        // The world is therefore the only reliable "is this a GUI" signal here;
                        // using entity == null leaves the inventory showing the 32x in-hand model.
                        ItemModelsProperties.register(item, inGui,
                                (stack, world, entity) -> world == null ? 0.0F : 1.0F);
                    }
                }
            });
        }
    }
}
