package com.afe.rune;

import com.afe.Afe;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.Color;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Shows the rune inscription slots on every inscribable AoA3 sword. Each inscribed rune is coloured
 * with its own rune theme colour. This is the verification path until the inscription workbench
 * particles exist.
 */
@Mod.EventBusSubscriber(modid = Afe.MOD_ID)
public final class RuneTooltipHandler {
    private RuneTooltipHandler() {
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        int slots = RuneTier.slots(stack);
        if (slots <= 0) {
            return;
        }
        event.getToolTip().add(new StringTextComponent(""));
        event.getToolTip().add(new TranslationTextComponent("gui.afe.rune_slots", slots)
                .withStyle(TextFormatting.AQUA));
        for (int i = 0; i < slots; i++) {
            String runeId = RuneInscription.getRuneId(stack, i);
            if (runeId.isEmpty()) {
                event.getToolTip().add(new StringTextComponent("  - ")
                        .append(new TranslationTextComponent("gui.afe.rune_empty"))
                        .withStyle(TextFormatting.DARK_GRAY));
            } else {
                ITextComponent name = runeName(runeId);
                ITextComponent colored = new StringTextComponent(name.getString())
                        .withStyle(Style.EMPTY.withColor(Color.fromRgb(RuneColors.color(runeId))));
                event.getToolTip().add(new StringTextComponent("  - ")
                        .withStyle(TextFormatting.DARK_GRAY)
                        .append(colored));
            }
        }
    }

    private static ITextComponent runeName(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl != null) {
            Item item = ForgeRegistries.ITEMS.getValue(rl);
            if (item != null) {
                return item.getDefaultInstance().getHoverName();
            }
        }
        return new StringTextComponent(id);
    }
}
