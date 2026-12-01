package com.afe.spear;

import com.afe.Afe;
import com.afe.spear.items.SpearItem;
import net.minecraft.item.IItemTier;
import net.minecraft.item.Item;
import net.minecraft.item.ItemTier;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Registers the eleven spears: the six vanilla materials (copper omitted, 1.16.5 has none) plus the
 * five AoA materials. Numbers are copied from the working 1.16.5 port, which in turn mirrors the
 * 1.20.1 source.
 */
public final class ModSpears {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, Afe.MOD_ID);

    public static final RegistryObject<Item> WOODEN_SPEAR = ITEMS.register("wooden_spear",
            () -> Spears.createSpear(ItemTier.WOOD, 0.65F, 0.7F, 0.75F, 5.0F, 14.0F, 6.0F, 5.1F, 15.0F, 4.6F,
                    Spears.SPEAR_WOOD_HIT, Spears.SPEAR_WOOD_ATTACK, Spears.SPEAR_WOOD_USE, false));

    public static final RegistryObject<Item> STONE_SPEAR = ITEMS.register("stone_spear",
            () -> Spears.createSpear(ItemTier.STONE, 0.75F, 0.82F, 0.7F, 4.5F, 10.0F, 5.5F, 5.1F, 13.75F, 4.6F,
                    Spears.SPEAR_HIT, Spears.SPEAR_ATTACK, Spears.SPEAR_USE, false));

    public static final RegistryObject<Item> IRON_SPEAR = ITEMS.register("iron_spear",
            () -> Spears.createSpear(ItemTier.IRON, 0.95F, 0.95F, 0.6F, 2.5F, 8.0F, 4.5F, 5.1F, 11.25F, 4.6F,
                    Spears.SPEAR_HIT, Spears.SPEAR_ATTACK, Spears.SPEAR_USE, false));

    public static final RegistryObject<Item> GOLDEN_SPEAR = ITEMS.register("golden_spear",
            () -> Spears.createSpear(ItemTier.GOLD, 0.95F, 0.7F, 0.7F, 3.5F, 10.0F, 5.5F, 5.1F, 13.75F, 4.6F,
                    Spears.SPEAR_HIT, Spears.SPEAR_ATTACK, Spears.SPEAR_USE, false));

    public static final RegistryObject<Item> DIAMOND_SPEAR = ITEMS.register("diamond_spear",
            () -> Spears.createSpear(ItemTier.DIAMOND, 1.05F, 1.075F, 0.5F, 3.0F, 7.5F, 4.0F, 5.1F, 10.0F, 4.6F,
                    Spears.SPEAR_HIT, Spears.SPEAR_ATTACK, Spears.SPEAR_USE, false));

    public static final RegistryObject<Item> NETHERITE_SPEAR = ITEMS.register("netherite_spear",
            () -> Spears.createSpear(ItemTier.NETHERITE, 1.15F, 1.2F, 0.4F, 2.5F, 7.0F, 3.5F, 5.1F, 8.75F, 4.6F,
                    Spears.SPEAR_HIT, Spears.SPEAR_ATTACK, Spears.SPEAR_USE, true));

    // ---- AoA materials: iron profile for limonite/rosite, diamond profile for the three gems ----

    public static final RegistryObject<Item> LIMONITE_SPEAR = ITEMS.register("limonite_spear",
            () -> Spears.createSpear(new AoATier(250, 2.0F, 2, 14), 0.95F, 0.95F, 0.6F, 2.5F, 8.0F, 4.5F, 5.1F, 11.25F, 4.6F,
                    Spears.SPEAR_HIT, Spears.SPEAR_ATTACK, Spears.SPEAR_USE, false));

    public static final RegistryObject<Item> ROSITE_SPEAR = ITEMS.register("rosite_spear",
            () -> Spears.createSpear(new AoATier(250, 2.0F, 2, 14), 0.95F, 0.95F, 0.6F, 2.5F, 8.0F, 4.5F, 5.1F, 11.25F, 4.6F,
                    Spears.SPEAR_HIT, Spears.SPEAR_ATTACK, Spears.SPEAR_USE, false));

    public static final RegistryObject<Item> AMETHYST_SPEAR = ITEMS.register("amethyst_spear",
            () -> Spears.createSpear(new AoATier(1561, 3.0F, 3, 10), 1.05F, 1.075F, 0.5F, 3.0F, 7.5F, 4.0F, 5.1F, 10.0F, 4.6F,
                    Spears.SPEAR_HIT, Spears.SPEAR_ATTACK, Spears.SPEAR_USE, false));

    public static final RegistryObject<Item> JADE_SPEAR = ITEMS.register("jade_spear",
            () -> Spears.createSpear(new AoATier(1561, 3.0F, 3, 10), 1.05F, 1.075F, 0.5F, 3.0F, 7.5F, 4.0F, 5.1F, 10.0F, 4.6F,
                    Spears.SPEAR_HIT, Spears.SPEAR_ATTACK, Spears.SPEAR_USE, false));

    public static final RegistryObject<Item> SAPPHIRE_SPEAR = ITEMS.register("sapphire_spear",
            () -> Spears.createSpear(new AoATier(1561, 3.0F, 3, 10), 1.05F, 1.075F, 0.5F, 3.0F, 7.5F, 4.0F, 5.1F, 10.0F, 4.6F,
                    Spears.SPEAR_HIT, Spears.SPEAR_ATTACK, Spears.SPEAR_USE, false));

    private ModSpears() {
    }

    /** Minimal tier used by the AoA spears. */
    private static final class AoATier implements IItemTier {
        private final int uses;
        private final float damageBonus;
        private final int level;
        private final int enchantment;

        private AoATier(int uses, float damageBonus, int level, int enchantment) {
            this.uses = uses;
            this.damageBonus = damageBonus;
            this.level = level;
            this.enchantment = enchantment;
        }

        @Override
        public int getUses() {
            return this.uses;
        }

        @Override
        public float getSpeed() {
            return 4.0F;
        }

        @Override
        public float getAttackDamageBonus() {
            return this.damageBonus;
        }

        @Override
        public int getLevel() {
            return this.level;
        }

        @Override
        public int getEnchantmentValue() {
            return this.enchantment;
        }

        @Override
        public net.minecraft.item.crafting.Ingredient getRepairIngredient() {
            return net.minecraft.item.crafting.Ingredient.EMPTY;
        }
    }
}
