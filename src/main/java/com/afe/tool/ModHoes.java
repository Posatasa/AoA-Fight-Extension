package com.afe.tool;

import com.afe.Afe;
import com.afe.ModTabs;
import net.minecraft.item.HoeItem;
import net.minecraft.item.IItemTier;
import net.minecraft.item.Item;
import net.minecraft.item.ItemTier;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The five AoA hoes. AoA3 itself ships no hoe for these materials, so these close the gap.
 *
 * <p>Stats mirror the vanilla hoe of the equivalent tier (iron for limonite/rosite, diamond for the
 * three gems): attack damage and speed come from the vanilla hoe values, durability and harvest
 * level from the material tier. AoA's own tools reuse the vanilla durability, so this matches them.</p>
 */
public final class ModHoes {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, Afe.MOD_ID);

    // vanilla hoe: iron = attackDamage 1, attackSpeed -3.0 ; diamond = attackDamage 1, attackSpeed -3.0
    public static final RegistryObject<Item> LIMONITE_HOE = hoe("limonite_hoe", new AoAHoeTier(250, 2, 14));
    public static final RegistryObject<Item> ROSITE_HOE = hoe("rosite_hoe", new AoAHoeTier(250, 2, 14));
    public static final RegistryObject<Item> AMETHYST_HOE = hoe("amethyst_hoe", new AoAHoeTier(1561, 3, 10));
    public static final RegistryObject<Item> JADE_HOE = hoe("jade_hoe", new AoAHoeTier(1561, 3, 10));
    public static final RegistryObject<Item> SAPPHIRE_HOE = hoe("sapphire_hoe", new AoAHoeTier(1561, 3, 10));

    private ModHoes() {
    }

    private static RegistryObject<Item> hoe(String name, IItemTier tier) {
        return ITEMS.register(name, () -> new HoeItem(tier, 1, -3.0F,
                new Item.Properties().tab(ModTabs.TOOLS)));
    }

    /** Minimal tier; {@code getSpeed()} is the hoe's mining speed. */
    private static final class AoAHoeTier implements IItemTier {
        private final int uses;
        private final int level;
        private final int enchantment;

        private AoAHoeTier(int uses, int level, int enchantment) {
            this.uses = uses;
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
            return 0.0F;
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
