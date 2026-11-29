package com.afe;

import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, Afe.MOD_ID);

    /** Dedicated creative tab for this mod, with the table itself as the icon. */
    public static final ItemGroup TAB = new ItemGroup("afe") {
        @Override
        public ItemStack makeIcon() {
            return new ItemStack(ModItems.ARMOR_TRANS_TABLE.get());
        }

        /** Explicit order: the work blocks first, then the four celestial ingots (day -> night). */
        @Override
        public void fillItemList(NonNullList<ItemStack> items) {
            items.add(new ItemStack(ModItems.ARMOR_TRANS_TABLE.get()));
            items.add(new ItemStack(ModItems.CELESTIAL_ALTAR.get()));
            items.add(new ItemStack(ModItems.INSCRIPTION_WORKBENCH.get()));
            items.add(new ItemStack(ModItems.SUNBLAZE_INGOT.get()));
            items.add(new ItemStack(ModItems.TERRAVEIN_INGOT.get()));
            items.add(new ItemStack(ModItems.MOONBLOOM_INGOT.get()));
            items.add(new ItemStack(ModItems.STARMARK_INGOT.get()));
        }
    };

    public static final RegistryObject<Item> ARMOR_TRANS_TABLE = ITEMS.register("armor_trans_table",
            () -> new BlockItem(ModBlocks.ARMOR_TRANS_TABLE.get(), new Item.Properties().tab(TAB)));

    public static final RegistryObject<Item> CELESTIAL_ALTAR = ITEMS.register("celestial_altar",
            () -> new BlockItem(ModBlocks.CELESTIAL_ALTAR.get(), new Item.Properties().tab(TAB)));

    public static final RegistryObject<Item> INSCRIPTION_WORKBENCH = ITEMS.register("inscription_workbench",
            () -> new BlockItem(ModBlocks.INSCRIPTION_WORKBENCH.get(), new Item.Properties().tab(TAB)));

    public static final RegistryObject<Item> STARMARK_INGOT = ITEMS.register("starmark_ingot",
            () -> new Item(new Item.Properties().tab(TAB)));

    public static final RegistryObject<Item> SUNBLAZE_INGOT = ITEMS.register("sunblaze_ingot",
            () -> new Item(new Item.Properties().tab(TAB)));

    public static final RegistryObject<Item> MOONBLOOM_INGOT = ITEMS.register("moonbloom_ingot",
            () -> new Item(new Item.Properties().tab(TAB)));

    public static final RegistryObject<Item> TERRAVEIN_INGOT = ITEMS.register("terravein_ingot",
            () -> new Item(new Item.Properties().tab(TAB)));

    private ModItems() {
    }
}
