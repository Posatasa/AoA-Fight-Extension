package com.afe.compat;

import com.afe.ModItems;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

/**
 * Optional JEI integration. This class is only ever loaded by JEI's own plugin loader, so the mod
 * still starts (and the class is never touched) when JEI is not installed.
 */
@JeiPlugin
public class AfeJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID = new ResourceLocation("afe", "jei_plugin");

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addIngredientInfo(new ItemStack(ModItems.STARMARK_INGOT.get()), VanillaTypes.ITEM,
                "description.jei.afe.starmark_ingot");
        registration.addIngredientInfo(new ItemStack(ModItems.SUNBLAZE_INGOT.get()), VanillaTypes.ITEM,
                "description.jei.afe.sunblaze_ingot");
        registration.addIngredientInfo(new ItemStack(ModItems.MOONBLOOM_INGOT.get()), VanillaTypes.ITEM,
                "description.jei.afe.moonbloom_ingot");
        registration.addIngredientInfo(new ItemStack(ModItems.TERRAVEIN_INGOT.get()), VanillaTypes.ITEM,
                "description.jei.afe.terravein_ingot");
    }
}
