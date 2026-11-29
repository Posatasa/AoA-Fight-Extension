package com.afe.container;

import com.afe.ModBlocks;
import com.afe.ModContainers;
import com.afe.tile.InscriptionWorkbenchTile;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.container.Slot;
import net.minecraft.item.ItemStack;

public class InscriptionWorkbenchContainer extends Container {
    // Measured from slot_coordinates.txt, divided by the 5x texture scale.
    private static final int[][] RUNE_CELLS = {
            {101, 16},
            {52, 41},
            {150, 41},
            {60, 91},
            {141, 91},
    };
    private static final float RUNE_SCALE = 1.1F;
    private static final int SWORD_CX = 101;
    private static final int SWORD_CY = 61;
    private static final float SWORD_SCALE = 2.4F;

    private static final int[] PLAYER_X = {9, 30, 51, 72, 93, 113, 134, 155, 176};
    private static final int[] PLAYER_Y = {115, 136, 157, 178};

    private final InscriptionWorkbenchTile tile;

    public InscriptionWorkbenchContainer(int windowId, PlayerInventory playerInv) {
        this(windowId, playerInv, new InscriptionWorkbenchTile());
    }

    public InscriptionWorkbenchContainer(int windowId, PlayerInventory playerInv, InscriptionWorkbenchTile tile) {
        super(ModContainers.INSCRIPTION_WORKBENCH.get(), windowId);
        this.tile = tile;

        this.addSlot(new InscriptionSlot(tile.getHandler(), 0, SWORD_CX, SWORD_CY, SWORD_SCALE, false));
        for (int i = 0; i < 5; i++) {
            this.addSlot(new InscriptionSlot(tile.getHandler(), i + 1, RUNE_CELLS[i][0], RUNE_CELLS[i][1],
                    RUNE_SCALE, true));
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInv, col + row * 9 + 9, PLAYER_X[col], PLAYER_Y[row]));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInv, col, PLAYER_X[col], PLAYER_Y[3]));
        }
    }

    @Override
    public boolean stillValid(PlayerEntity player) {
        if (this.tile == null || this.tile.getLevel() == null) {
            return true;
        }
        return this.tile.getLevel().getBlockState(this.tile.getBlockPos())
                .getBlock() == ModBlocks.INSCRIPTION_WORKBENCH.get();
    }

    @Override
    public ItemStack quickMoveStack(PlayerEntity player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return result;
        }
        ItemStack stack = slot.getItem();
        result = stack.copy();

        if (index < 6) {
            if (!this.moveItemStackTo(stack, 6, 42, true)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (!this.moveItemStackTo(stack, 0, 1, false)
                    && !this.moveItemStackTo(stack, 1, 6, false)) {
                return ItemStack.EMPTY;
            }
        }

        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == result.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return result;
    }
}
