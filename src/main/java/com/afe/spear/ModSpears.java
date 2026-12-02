package com.afe.spear;

import com.afe.Afe;
import com.afe.spear.items.SpearItem;
import net.minecraft.item.IItemTier;
import net.minecraft.item.Item;
import net.minecraft.item.ItemTier;
import net.minecraft.item.Items;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.util.ResourceLocation;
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
            () -> Spears.createSpear(new AoATier(250, 2.0F, 2, 14, "aoa3:limonite_ingot"), 0.95F, 0.95F, 0.6F, 2.5F, 8.0F, 4.5F, 5.1F, 11.25F, 4.6F,
                    Spears.SPEAR_HIT, Spears.SPEAR_ATTACK, Spears.SPEAR_USE, false));

    public static final RegistryObject<Item> ROSITE_SPEAR = ITEMS.register("rosite_spear",
            () -> Spears.createSpear(new AoATier(250, 2.0F, 2, 14, "aoa3:rosite_ingot"), 0.95F, 0.95F, 0.6F, 2.5F, 8.0F, 4.5F, 5.1F, 11.25F, 4.6F,
                    Spears.SPEAR_HIT, Spears.SPEAR_ATTACK, Spears.SPEAR_USE, false));

    public static final RegistryObject<Item> AMETHYST_SPEAR = ITEMS.register("amethyst_spear",
            () -> Spears.createSpear(new AoATier(1561, 3.0F, 3, 10, "aoa3:amethyst"), 1.05F, 1.075F, 0.5F, 3.0F, 7.5F, 4.0F, 5.1F, 10.0F, 4.6F,
                    Spears.SPEAR_HIT, Spears.SPEAR_ATTACK, Spears.SPEAR_USE, false));

    public static final RegistryObject<Item> JADE_SPEAR = ITEMS.register("jade_spear",
            () -> Spears.createSpear(new AoATier(1561, 3.0F, 3, 10, "aoa3:jade"), 1.05F, 1.075F, 0.5F, 3.0F, 7.5F, 4.0F, 5.1F, 10.0F, 4.6F,
                    Spears.SPEAR_HIT, Spears.SPEAR_ATTACK, Spears.SPEAR_USE, false));

    public static final RegistryObject<Item> SAPPHIRE_SPEAR = ITEMS.register("sapphire_spear",
            () -> Spears.createSpear(new AoATier(1561, 3.0F, 3, 10, "aoa3:sapphire"), 1.05F, 1.075F, 0.5F, 3.0F, 7.5F, 4.0F, 5.1F, 10.0F, 4.6F,
                    Spears.SPEAR_HIT, Spears.SPEAR_ATTACK, Spears.SPEAR_USE, false));

    private ModSpears() {
    }

    /** Minimal tier used by the AoA spears. */
    private static final class AoATier implements IItemTier {
        private final int uses;
        private final float damageBonus;
        private final int level;
        private final int enchantment;
        /** Registry id of the item that repairs this spear (e.g. {@code aoa3:jade}). */
        private final String repairItemId;
        /** Resolved on first use; see {@link #getRepairIngredient()}. */
        private Ingredient repairIngredient;

        private AoATier(int uses, float damageBonus, int level, int enchantment, String repairItemId) {
            this.uses = uses;
            this.damageBonus = damageBonus;
            this.level = level;
            this.enchantment = enchantment;
            this.repairItemId = repairItemId;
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

        /**
         * The item that repairs this spear in an anvil. {@code TieredItem#isValidRepairItem} delegates
         * to the tier, so {@link Ingredient#EMPTY} would silently disable anvil repair.
         *
         * <p>Lazy for the same reason as {@code ModArmorMaterial}: the tier is built while the item
         * registry is still being filled, when another mod's item may not be queryable yet.</p>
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
    }
}
