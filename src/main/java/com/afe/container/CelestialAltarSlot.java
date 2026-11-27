package com.afe.container;

import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.SlotItemHandler;

/**
 * The single input/output slot of the Celestial Altar. It carries the geometry of the larger cell
 * it sits in so the screen can render the item scaled up and centred, instead of as a 16px icon.
 */
public class CelestialAltarSlot extends SlotItemHandler {
    private final int cellCenterX;
    private final int cellCenterY;
    private final float itemScale;

    /** Set only for the duration of the standard render pass, so it draws nothing for this slot. */
    public boolean suppressRender = false;

    public CelestialAltarSlot(IItemHandler handler, int index, int cellCenterX, int cellCenterY, float itemScale) {
        super(handler, index, cellCenterX - 8, cellCenterY - 8);
        this.cellCenterX = cellCenterX;
        this.cellCenterY = cellCenterY;
        this.itemScale = itemScale;
    }

    @Override
    public ItemStack getItem() {
        return suppressRender ? ItemStack.EMPTY : super.getItem();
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
