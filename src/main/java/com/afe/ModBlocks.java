package com.afe;

import com.afe.block.ArmorTransTableBlock;
import com.afe.block.CelestialAltarBlock;
import com.afe.block.InscriptionWorkbenchBlock;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraftforge.common.ToolType;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, Afe.MOD_ID);

    // Same base properties as the vanilla blast furnace (stone, 3.5 hardness/resistance, requires
    // the correct tool). Forge 1.16.5 decides the "correct tool" from ToolType/level, so set the
    // pickaxe explicitly (vanilla blocks get this from Forge's internal tool registration).
    public static final RegistryObject<Block> ARMOR_TRANS_TABLE = BLOCKS.register("armor_trans_table",
            () -> new ArmorTransTableBlock(Block.Properties.of(Material.STONE)
                    .harvestTool(ToolType.PICKAXE)
                    .harvestLevel(0)
                    .requiresCorrectToolForDrops()
                    .strength(3.5F)));

    // Wooden altar: same block stats as the crafting table, axe preferred but any tool can mine it
    // (no requiresCorrectToolForDrops), and it is not added to the flammable registry.
    public static final RegistryObject<Block> CELESTIAL_ALTAR = BLOCKS.register("celestial_altar",
            () -> new CelestialAltarBlock(Block.Properties.of(Material.WOOD)
                    .harvestTool(ToolType.AXE)
                    .strength(2.5F)
                    .sound(SoundType.WOOD)));

    public static final RegistryObject<Block> INSCRIPTION_WORKBENCH = BLOCKS.register("inscription_workbench",
            () -> new InscriptionWorkbenchBlock(Block.Properties.of(Material.STONE)
                    .harvestTool(ToolType.PICKAXE)
                    .harvestLevel(0)
                    .requiresCorrectToolForDrops()
                    .strength(3.5F)));

    private ModBlocks() {
    }
}
