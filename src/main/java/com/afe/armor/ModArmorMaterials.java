package com.afe.armor;

import net.minecraft.item.IArmorMaterial;

public final class ModArmorMaterials {
    // Iron tier: base durability 15, defense {feet, legs, chest, head} = {2, 5, 6, 2}, enchant 9.
    public static final IArmorMaterial LIMONITE = new ModArmorMaterial("limonite", 15, new int[]{2, 5, 6, 2}, 9, 0.0F);
    public static final IArmorMaterial ROSITE = new ModArmorMaterial("rosite", 15, new int[]{2, 5, 6, 2}, 9, 0.0F);

    // Diamond tier: base durability 33, defense {3, 6, 8, 3}, enchant 10, toughness 2.
    public static final IArmorMaterial JADE = new ModArmorMaterial("jade", 33, new int[]{3, 6, 8, 3}, 10, 2.0F);
    public static final IArmorMaterial AMETHYST = new ModArmorMaterial("amethyst", 33, new int[]{3, 6, 8, 3}, 10, 2.0F);
    public static final IArmorMaterial SAPPHIRE = new ModArmorMaterial("sapphire", 33, new int[]{3, 6, 8, 3}, 10, 2.0F);

    private ModArmorMaterials() {
    }
}
