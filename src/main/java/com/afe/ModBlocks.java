package com.afe;

import com.afe.block.ArmorTransTableBlock;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, Afe.MOD_ID);

    // Same base properties as the vanilla blast furnace: stone material/sound, 3.5 hardness and
    // resistance, and requires the correct tool (pickaxe) to drop.
    public static final RegistryObject<Block> ARMOR_TRANS_TABLE = BLOCKS.register("armor_trans_table",
            () -> new ArmorTransTableBlock(Block.Properties.of(Material.STONE)
                    .requiresCorrectToolForDrops()
                    .strength(3.5F)));

    private ModBlocks() {
    }
}
