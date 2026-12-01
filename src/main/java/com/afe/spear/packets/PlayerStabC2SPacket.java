package com.afe.spear.packets;

import com.afe.spear.items.SpearItem;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

/** Client -> server: the player left-clicked while holding a spear. */
public class PlayerStabC2SPacket {
    private final int playerId;

    public PlayerStabC2SPacket(int playerId) {
        this.playerId = playerId;
    }

    public PlayerStabC2SPacket(PacketBuffer buffer) {
        this(buffer.readInt());
    }

    public void encode(PacketBuffer buffer) {
        buffer.writeInt(playerId);
    }

    public void handle(Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayerEntity player = context.getSender();
            if (player != null && player.getId() == playerId) {
                if (player.getMainHandItem().getItem() instanceof SpearItem) {
                    ((SpearItem) player.getMainHandItem().getItem()).stab(player, EquipmentSlotType.MAINHAND);
                }
                player.resetAttackStrengthTicker();
            }
        });
        context.setPacketHandled(true);
    }
}
