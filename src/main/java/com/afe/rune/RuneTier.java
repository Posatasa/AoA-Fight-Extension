package com.afe.rune;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Map;

/**
 * Which AoA3 swords may be inscribed, and how many rune slots each tier grants (tier + 1).
 */
public final class RuneTier {
    private static Map<Item, Integer> tiers;

    private RuneTier() {
    }

    private static synchronized Map<Item, Integer> tiers() {
        if (tiers == null) {
            Map<Item, Integer> map = new HashMap<>();
            add(map, 0, "limonite_sword", "jade_sword", "amethyst_sword", "rosite_sword",
                    "sapphire_sword", "void_sword", "troll_basher_axe", "coralstorm_sword", "holy_sword");
            add(map, 1, "emberstone_sword", "fireborne_sword", "nethengeic_sword", "legbone_sword",
                    "primal_sword", "skeletal_sword", "baron_sword", "creepified_sword", "rock_pick_sword");
            add(map, 2, "supremacy_sword", "bloodfury", "bloodstone_sword", "caramel_carver",
                    "crystallite_sword", "explochron_sword", "guardians_sword", "illusion_sword",
                    "rockbasher_sword", "rosidian_sword", "shroomus_sword", "sweet_sword");
            add(map, 3, "harvester_sword", "runic_sword", "shadow_sword", "ultraflame");
            add(map, 4, "candlefire_sword", "lights_way");
            tiers = map;
        }
        return tiers;
    }

    private static void add(Map<Item, Integer> map, int tier, String... ids) {
        for (String id : ids) {
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("aoa3", id));
            if (item != null) {
                map.put(item, tier);
            }
        }
    }

    /** @return the tier (0-4), or -1 when the item is not an inscribable AoA3 sword. */
    public static int tier(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return -1;
        }
        return tiers().getOrDefault(stack.getItem(), -1);
    }

    public static int slots(ItemStack stack) {
        int tier = tier(stack);
        return tier < 0 ? 0 : tier + 1;
    }

    public static boolean isRuneSword(ItemStack stack) {
        return tier(stack) >= 0;
    }
}
