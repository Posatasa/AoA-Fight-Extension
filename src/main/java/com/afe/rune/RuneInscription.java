package com.afe.rune;

import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.nbt.StringNBT;
import net.minecraft.util.ResourceLocation;

/**
 * Per-stack rune inscription data, stored in the sword's item NBT so it survives and syncs with the
 * stack. Layout: {@code afe_runes} = ListNBT of "aoa3:xxx_rune" strings (one entry per slot, an
 * empty string meaning an empty slot).
 */
public final class RuneInscription {
    private static final String KEY = "afe_runes";

    private RuneInscription() {
    }

    public static int slots(ItemStack stack) {
        return RuneTier.slots(stack);
    }

    /** The rune inscribed in {@code slot}, or EMPTY. */
    public static String getRuneId(ItemStack stack, int slot) {
        ListNBT list = list(stack);
        if (list == null || slot < 0 || slot >= list.size()) {
            return "";
        }
        return list.getString(slot);
    }

    public static void setRuneId(ItemStack stack, int slot, String runeId) {
        int slots = slots(stack);
        if (slot < 0 || slot >= slots) {
            return;
        }
        ListNBT list = list(stack);
        if (list == null) {
            list = new ListNBT();
        }
        while (list.size() <= slot) {
            list.add(StringNBT.valueOf(""));
        }
        list.set(slot, StringNBT.valueOf(runeId == null ? "" : runeId));
        stack.getOrCreateTag().put(KEY, list);
    }

    public static void clear(ItemStack stack) {
        if (stack.getTag() != null) {
            stack.getTag().remove(KEY);
        }
    }

    private static ListNBT list(ItemStack stack) {
        CompoundNBT tag = stack.getTag();
        if (tag == null || !tag.contains(KEY, 9)) {
            return null;
        }
        // The element type is 8 (StringNBT); passing 9 here makes getList reject the list.
        return tag.getList(KEY, 8);
    }

    /** Extension point called from the sword mixin on every successful melee hit. */
    public static void onSwordHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        RuneEffects.onHit(attacker, target, getRunes(stack));
    }

    /**
     * The registered rune ids inscribed on the stack, one per slot (empty string = empty slot).
     */
    public static java.util.List<String> getRunes(ItemStack stack) {
        java.util.List<String> out = new java.util.ArrayList<>();
        int slots = slots(stack);
        for (int i = 0; i < slots; i++) {
            out.add(getRuneId(stack, i));
        }
        return out;
    }
}
