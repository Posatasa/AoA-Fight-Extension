package com.afe.rune;

import java.util.HashMap;
import java.util.Map;

/**
 * Theme colour of every AoA3 rune, sampled from its own item texture. Used by the tooltip now and by
 * the future inscription particle effects.
 */
public final class RuneColors {
    private static final int DEFAULT = 0xC080FF;
    private static final Map<String, Integer> COLORS = new HashMap<>();

    static {
        put("unpowered_rune", 0xAAAAAF);
        put("charged_rune", 0xFFDC5A);
        put("compass_rune", 0xFF7832);
        put("distortion_rune", 0x5064FF);
        put("energy_rune", 0xF5D23C);
        put("fire_rune", 0xFF463C);
        put("kinetic_rune", 0xDC5AE6);
        put("life_rune", 0x6EE646);
        put("lunar_rune", 0xFF78AA);
        put("poison_rune", 0x46D264);
        put("power_rune", 0xFFC83C);
        put("storm_rune", 0xA064DC);
        put("strike_rune", 0x50F0D2);
        put("water_rune", 0x64BEFF);
        put("wind_rune", 0xD2E6F5);
        put("wither_rune", 0x8C6496);
    }

    private RuneColors() {
    }

    private static void put(String path, int rgb) {
        COLORS.put("aoa3:" + path, rgb);
    }

    public static int color(String runeId) {
        return COLORS.getOrDefault(runeId, DEFAULT);
    }
}
