package com.afe;

import com.afe.armor.ModArmorMaterials;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.BlockItem;
import net.minecraft.item.IArmorMaterial;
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
            addArmor(items, LIMONITE_HELMET, LIMONITE_CHESTPLATE, LIMONITE_LEGGINGS, LIMONITE_BOOTS);
            addArmor(items, ROSITE_HELMET, ROSITE_CHESTPLATE, ROSITE_LEGGINGS, ROSITE_BOOTS);
            addArmor(items, JADE_HELMET, JADE_CHESTPLATE, JADE_LEGGINGS, JADE_BOOTS);
            addArmor(items, AMETHYST_HELMET, AMETHYST_CHESTPLATE, AMETHYST_LEGGINGS, AMETHYST_BOOTS);
            addArmor(items, SAPPHIRE_HELMET, SAPPHIRE_CHESTPLATE, SAPPHIRE_LEGGINGS, SAPPHIRE_BOOTS);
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

    public static final RegistryObject<Item> LIMONITE_HELMET = armor("limonite_helmet", ModArmorMaterials.LIMONITE, EquipmentSlotType.HEAD);
    public static final RegistryObject<Item> LIMONITE_CHESTPLATE = armor("limonite_chestplate", ModArmorMaterials.LIMONITE, EquipmentSlotType.CHEST);
    public static final RegistryObject<Item> LIMONITE_LEGGINGS = armor("limonite_leggings", ModArmorMaterials.LIMONITE, EquipmentSlotType.LEGS);
    public static final RegistryObject<Item> LIMONITE_BOOTS = armor("limonite_boots", ModArmorMaterials.LIMONITE, EquipmentSlotType.FEET);

    public static final RegistryObject<Item> ROSITE_HELMET = armor("rosite_helmet", ModArmorMaterials.ROSITE, EquipmentSlotType.HEAD);
    public static final RegistryObject<Item> ROSITE_CHESTPLATE = armor("rosite_chestplate", ModArmorMaterials.ROSITE, EquipmentSlotType.CHEST);
    public static final RegistryObject<Item> ROSITE_LEGGINGS = armor("rosite_leggings", ModArmorMaterials.ROSITE, EquipmentSlotType.LEGS);
    public static final RegistryObject<Item> ROSITE_BOOTS = armor("rosite_boots", ModArmorMaterials.ROSITE, EquipmentSlotType.FEET);

    public static final RegistryObject<Item> JADE_HELMET = armor("jade_helmet", ModArmorMaterials.JADE, EquipmentSlotType.HEAD);
    public static final RegistryObject<Item> JADE_CHESTPLATE = armor("jade_chestplate", ModArmorMaterials.JADE, EquipmentSlotType.CHEST);
    public static final RegistryObject<Item> JADE_LEGGINGS = armor("jade_leggings", ModArmorMaterials.JADE, EquipmentSlotType.LEGS);
    public static final RegistryObject<Item> JADE_BOOTS = armor("jade_boots", ModArmorMaterials.JADE, EquipmentSlotType.FEET);

    public static final RegistryObject<Item> AMETHYST_HELMET = armor("amethyst_helmet", ModArmorMaterials.AMETHYST, EquipmentSlotType.HEAD);
    public static final RegistryObject<Item> AMETHYST_CHESTPLATE = armor("amethyst_chestplate", ModArmorMaterials.AMETHYST, EquipmentSlotType.CHEST);
    public static final RegistryObject<Item> AMETHYST_LEGGINGS = armor("amethyst_leggings", ModArmorMaterials.AMETHYST, EquipmentSlotType.LEGS);
    public static final RegistryObject<Item> AMETHYST_BOOTS = armor("amethyst_boots", ModArmorMaterials.AMETHYST, EquipmentSlotType.FEET);

    public static final RegistryObject<Item> SAPPHIRE_HELMET = armor("sapphire_helmet", ModArmorMaterials.SAPPHIRE, EquipmentSlotType.HEAD);
    public static final RegistryObject<Item> SAPPHIRE_CHESTPLATE = armor("sapphire_chestplate", ModArmorMaterials.SAPPHIRE, EquipmentSlotType.CHEST);
    public static final RegistryObject<Item> SAPPHIRE_LEGGINGS = armor("sapphire_leggings", ModArmorMaterials.SAPPHIRE, EquipmentSlotType.LEGS);
    public static final RegistryObject<Item> SAPPHIRE_BOOTS = armor("sapphire_boots", ModArmorMaterials.SAPPHIRE, EquipmentSlotType.FEET);

    private ModItems() {
    }

    private static RegistryObject<Item> armor(String name, IArmorMaterial material, EquipmentSlotType slot) {
        return ITEMS.register(name, () -> new com.afe.armor.ModArmorItem(material, slot,
                name.substring(0, name.lastIndexOf('_')), new Item.Properties().tab(TAB)));
    }

    @SafeVarargs
    private static void addArmor(NonNullList<ItemStack> items, RegistryObject<Item>... pieces) {
        for (RegistryObject<Item> piece : pieces) {
            items.add(new ItemStack(piece.get()));
        }
    }
}
