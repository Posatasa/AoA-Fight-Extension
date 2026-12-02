package com.afe.armor;

import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.IArmorMaterial;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.SoundEvents;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * A plain (no special effect) armor material whose layer texture lives under the mod's namespace.
 * The vanilla slot multipliers are reused so the durability matches iron/diamond tiers exactly.
 */
public class ModArmorMaterial implements IArmorMaterial {
    /** Vanilla per-slot durability multipliers, indexed by {@link EquipmentSlotType#getIndex()}. */
    private static final int[] HEALTH_PER_SLOT = {13, 15, 16, 11};

    private final String name;
    private final int durability;
    private final int[] defense;
    private final int enchantment;
    private final float toughness;
    /** Registry id of the item that repairs this armor (e.g. {@code aoa3:limonite_ingot}). */
    private final String repairItemId;
    /** Resolved on first use; see {@link #getRepairIngredient()}. */
    private Ingredient repairIngredient;

    public ModArmorMaterial(String name, int durability, int[] defense, int enchantment, float toughness,
                            String repairItemId) {
        this.name = name;
        this.durability = durability;
        this.defense = defense;
        this.enchantment = enchantment;
        this.toughness = toughness;
        this.repairItemId = repairItemId;
    }

    @Override
    public int getDurabilityForSlot(EquipmentSlotType slot) {
        return HEALTH_PER_SLOT[slot.getIndex()] * this.durability;
    }

    @Override
    public int getDefenseForSlot(EquipmentSlotType slot) {
        return this.defense[slot.getIndex()];
    }

    @Override
    public int getEnchantmentValue() {
        return this.enchantment;
    }

    @Override
    public SoundEvent getEquipSound() {
        return SoundEvents.ARMOR_EQUIP_GENERIC;
    }

    /**
     * The item that repairs this armor in an anvil. {@code ArmorItem#isValidRepairItem} delegates to
     * the material, so returning {@link Ingredient#EMPTY} silently disables anvil repair.
     *
     * <p>The lookup has to stay lazy: these materials are constructed in the mod constructor, before
     * the item registry events fire, so an eager {@link ForgeRegistries} query would see {@code null}
     * and poison the cached ingredient.</p>
     */
    @Override
    public Ingredient getRepairIngredient() {
        if (this.repairIngredient == null) {
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(this.repairItemId));
            if (item != null && item != Items.AIR) {
                this.repairIngredient = Ingredient.of(item);
            }
        }
        return this.repairIngredient == null ? Ingredient.EMPTY : this.repairIngredient;
    }

    @Override
    public String getName() {
        return this.name;
    }

    @Override
    public float getToughness() {
        return this.toughness;
    }

    @Override
    public float getKnockbackResistance() {
        return 0.0F;
    }
}
