package com.afe.container;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.SlotItemHandler;

/**
 * A slot on the inscription workbench. Carries the geometry of its cell so the screen can render the
 * item scaled and centred. Rune slots cannot be interacted with while no sword is present.
 */
public class InscriptionSlot extends SlotItemHandler {
    private final int cellCenterX;
    private final int cellCenterY;
    private final float itemScale;
    private final boolean runeSlot;
    private final IItemHandler handler;

    public boolean suppressRender = false;

    public InscriptionSlot(IItemHandler handler, int index, int cellCenterX, int cellCenterY,
                           float itemScale, boolean runeSlot) {
        super(handler, index, cellCenterX - 8, cellCenterY - 8);
        this.handler = handler;
        this.cellCenterX = cellCenterX;
        this.cellCenterY = cellCenterY;
        this.itemScale = itemScale;
        this.runeSlot = runeSlot;
    }

    @Override
    public ItemStack getItem() {
        return suppressRender ? ItemStack.EMPTY : super.getItem();
    }

    @Override
    public boolean mayPickup(PlayerEntity player) {
        if (runeSlot) {
            return !handler.getStackInSlot(0).isEmpty();
        }
        return true;
    }

    public int getCellCenterX() {
        return cellCenterX;
    }

    public int getCellCenterY() {
        return cellCenterY;
    }

    public float getItemScale() {
        return itemScale;
    }
}
