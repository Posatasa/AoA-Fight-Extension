package com.afe;

import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraftforge.fml.RegistryObject;

/**
 * Four creative tabs: functional blocks, materials, armor and tools.
 *
 * <p>Each tab has an explicit fill order so related items always sit together. Tabs are declared
 * before the items reference them, and the fill methods only run at tab-population time, after all
 * {@link ModItems} fields are initialised.</p>
 */
public final class ModTabs {
    public static final ItemGroup BLOCKS = new ItemGroup("afe.blocks") {
        @Override
        public ItemStack makeIcon() {
            return new ItemStack(ModItems.ARMOR_TRANS_TABLE.get());
        }

        @Override
        public void fillItemList(NonNullList<ItemStack> items) {
            items.add(new ItemStack(ModItems.ARMOR_TRANS_TABLE.get()));
            items.add(new ItemStack(ModItems.CELESTIAL_ALTAR.get()));
            items.add(new ItemStack(ModItems.INSCRIPTION_WORKBENCH.get()));
        }
    };

    public static final ItemGroup MATERIALS = new ItemGroup("afe.materials") {
        @Override
        public ItemStack makeIcon() {
            return new ItemStack(ModItems.STARMARK_INGOT.get());
        }

        @Override
        public void fillItemList(NonNullList<ItemStack> items) {
            items.add(new ItemStack(ModItems.SUNBLAZE_INGOT.get()));
            items.add(new ItemStack(ModItems.TERRAVEIN_INGOT.get()));
            items.add(new ItemStack(ModItems.MOONBLOOM_INGOT.get()));
            items.add(new ItemStack(ModItems.STARMARK_INGOT.get()));
        }
    };

    public static final ItemGroup ARMOR = new ItemGroup("afe.armor") {
        @Override
        public ItemStack makeIcon() {
            return new ItemStack(ModItems.JADE_CHESTPLATE.get());
        }

        @Override
        public void fillItemList(NonNullList<ItemStack> items) {
            addSet(items, ModItems.LIMONITE_HELMET, ModItems.LIMONITE_CHESTPLATE,
                    ModItems.LIMONITE_LEGGINGS, ModItems.LIMONITE_BOOTS);
            addSet(items, ModItems.ROSITE_HELMET, ModItems.ROSITE_CHESTPLATE,
                    ModItems.ROSITE_LEGGINGS, ModItems.ROSITE_BOOTS);
            addSet(items, ModItems.JADE_HELMET, ModItems.JADE_CHESTPLATE,
                    ModItems.JADE_LEGGINGS, ModItems.JADE_BOOTS);
            addSet(items, ModItems.AMETHYST_HELMET, ModItems.AMETHYST_CHESTPLATE,
                    ModItems.AMETHYST_LEGGINGS, ModItems.AMETHYST_BOOTS);
            addSet(items, ModItems.SAPPHIRE_HELMET, ModItems.SAPPHIRE_CHESTPLATE,
                    ModItems.SAPPHIRE_LEGGINGS, ModItems.SAPPHIRE_BOOTS);
        }
    };

    public static final ItemGroup TOOLS = new ItemGroup("afe.tools") {
        @Override
        public ItemStack makeIcon() {
            return new ItemStack(com.afe.spear.ModSpears.DIAMOND_SPEAR.get());
        }

        @Override
        public void fillItemList(NonNullList<ItemStack> items) {
            for (net.minecraftforge.fml.RegistryObject<net.minecraft.item.Item> spear
                    : com.afe.spear.ModSpears.ITEMS.getEntries()) {
                items.add(new ItemStack(spear.get()));
            }
            for (net.minecraftforge.fml.RegistryObject<net.minecraft.item.Item> hoe
                    : com.afe.tool.ModHoes.ITEMS.getEntries()) {
                items.add(new ItemStack(hoe.get()));
            }
        }
    };

    private ModTabs() {
    }

    private static void addSet(NonNullList<ItemStack> items, RegistryObject<Item> helmet,
                               RegistryObject<Item> chest, RegistryObject<Item> legs,
                               RegistryObject<Item> boots) {
        items.add(new ItemStack(helmet.get()));
        items.add(new ItemStack(chest.get()));
        items.add(new ItemStack(legs.get()));
        items.add(new ItemStack(boots.get()));
    }
}
