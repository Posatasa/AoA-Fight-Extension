package com.afe.rune;

import com.afe.Afe;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.tslat.aoa3.common.registration.custom.AoAResources;
import net.tslat.aoa3.content.capability.adventplayer.AdventPlayerCapabilityHandles;
import net.tslat.aoa3.content.capability.adventplayer.AdventPlayerCapabilityProvider;
import net.tslat.aoa3.player.resource.AoAResource;
import net.tslat.aoa3.player.resource.EnergyResource;

import java.util.List;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = Afe.MOD_ID)
public final class RuneCombatHandler {
    private RuneCombatHandler() {
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof PlayerEntity)) {
            return;
        }
        PlayerEntity player = (PlayerEntity) event.getSource().getEntity();
        LivingEntity target = event.getEntityLiving();
        ItemStack sword = player.getMainHandItem();
        if (!RuneTier.isRuneSword(sword)) {
            return;
        }
        List<String> runes = RuneInscription.getRunes(sword);
        float damage = event.getAmount();
        for (int i = 0; i < runes.size(); i++) {
            String rune = runes.get(i);
            if (rune.isEmpty()) {
                continue;
            }
            float s = RuneEffects.strength(i);
            if ("aoa3:compass_rune".equals(rune)) {
                if (RuneEffects.isSameTarget(player, target)) {
                    damage *= 1.0F + 0.1F * s;
                }
            } else if ("aoa3:energy_rune".equals(rune)) {
                if (consumeEnergy(player, (int) (15 * s))) {
                    damage += 10.0F * s;
                }
            } else if ("aoa3:distortion_rune".equals(rune)) {
                damage *= 1.5F;
            }
        }
        event.setAmount(damage);
        RuneEffects.recordTarget(player, target);
    }

    @SubscribeEvent
    public static void onItemAttribute(ItemAttributeModifierEvent event) {
        if (event.getSlotType() != EquipmentSlotType.MAINHAND) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (!RuneTier.isRuneSword(stack)) {
            return;
        }
        List<String> runes = RuneInscription.getRunes(stack);
        for (int i = 0; i < runes.size(); i++) {
            String rune = runes.get(i);
            if ("aoa3:power_rune".equals(rune)) {
                event.addModifier(Attributes.ATTACK_DAMAGE, new AttributeModifier(
                        UUID.nameUUIDFromBytes(("afe_power_" + i).getBytes()),
                        "afe_power", 2.0D * (i + 1), AttributeModifier.Operation.ADDITION));
            } else if ("aoa3:storm_rune".equals(rune)) {
                event.addModifier(Attributes.ATTACK_SPEED, new AttributeModifier(
                        UUID.nameUUIDFromBytes(("afe_storm_" + i).getBytes()),
                        "afe_storm", 0.05D * (i + 1), AttributeModifier.Operation.ADDITION));
            }
        }
    }

    private static boolean consumeEnergy(PlayerEntity player, int amount) {
        AdventPlayerCapabilityHandles data =
                player.getCapability(AdventPlayerCapabilityProvider.INSTANCE).orElse(null);
        if (data == null) {
            return false;
        }
        AoAResource.Instance resource = data.getPlayerData().getResource(AoAResources.ENERGY.get());
        if (resource instanceof EnergyResource) {
            return ((EnergyResource) resource).consume(amount, false);
        }
        return false;
    }
}
