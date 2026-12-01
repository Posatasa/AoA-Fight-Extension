package com.afe.spear;

import com.afe.spear.packets.PlayerStabC2SPacket;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.simple.SimpleChannel;

/** Forge 1.16.5 SimpleChannel - the 1.20.1 ChannelBuilder#messageBuilder API differs in this version. */
public final class PacketHandler {
    private static final String PROTOCOL_VERSION = "1";

    public static final SimpleChannel INSTANCE = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Spears.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals);

    private static boolean registered = false;

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        INSTANCE.registerMessage(0, PlayerStabC2SPacket.class,
                PlayerStabC2SPacket::encode,
                PlayerStabC2SPacket::new,
                PlayerStabC2SPacket::handle);
    }

    public static void sendToServer(Object message) {
        INSTANCE.sendToServer(message);
    }

    private PacketHandler() {
    }
}
