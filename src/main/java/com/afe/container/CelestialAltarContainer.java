package com.afe.container;

import com.afe.ModBlocks;
import com.afe.ModContainers;
import com.afe.tile.CelestialAltarTile;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.container.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;

public class CelestialAltarContainer extends Container {
    // Single free input/output slot, centered in the altar graphic
    // (texture fill centre 109,76 -> x/y = centre - 8 because items render at slot.x).
    private static final int SLOT_X = 101;
    private static final int SLOT_Y = 68;

    // Measured per-slot centres of the (irregular, AI-generated) texture, minus 8.
    private static final int[] PLAYER_X = {15, 37, 58, 80, 101, 123, 144, 166, 187};
    private static final int[] PLAYER_Y = {132, 157, 180, 211};

    private final CelestialAltarTile tile;

    public CelestialAltarContainer(int windowId, PlayerInventory playerInv) {
        this(windowId, playerInv, new CelestialAltarTile());
    }

    public CelestialAltarContainer(int windowId, PlayerInventory playerInv, CelestialAltarTile tile) {
        super(ModContainers.CELESTIAL_ALTAR.get(), windowId);
        this.tile = tile;

        this.addSlot(new SlotItemHandler(tile.getHandler(), 0, SLOT_X, SLOT_Y));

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
        return this.tile.getLevel().getBlockState(this.tile.getBlockPos()).getBlock() == ModBlocks.CELESTIAL_ALTAR.get();
    }

    @Override
    public ItemStack quickMoveStack(PlayerEntity player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();

            if (index == 0) {
                if (!this.moveItemStackTo(stack, 1, 37, true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (!this.moveItemStackTo(stack, 0, 1, false)) {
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
        }
        return result;
    }
}
