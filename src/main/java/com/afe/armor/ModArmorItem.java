package com.afe.armor;

import net.minecraft.entity.Entity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.IArmorMaterial;
import net.minecraft.item.ItemStack;

/**
 * Plain armor item whose layer texture is looked up under the mod's namespace. In 1.16.5 the armor
 * texture is provided by the item (via {@code IForgeItem#getArmorTexture}), not the material.
 */
public class ModArmorItem extends ArmorItem {
    private final String textureName;

    public ModArmorItem(IArmorMaterial material, EquipmentSlotType slot, String textureName, Properties properties) {
        super(material, slot, properties);
        this.textureName = textureName;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlotType slot, String type) {
        return "afe:textures/models/armor/" + this.textureName + "_layer_"
                + (slot == EquipmentSlotType.LEGS ? 2 : 1) + ".png";
    }
}
