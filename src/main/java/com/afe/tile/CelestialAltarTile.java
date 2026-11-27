package com.afe.tile;

import com.afe.ModTileEntities;
import com.afe.container.CelestialAltarContainer;
import net.minecraft.block.BlockState;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.container.INamedContainerProvider;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

/**
 * Celestial Altar. For now it is a shell with a single free input/output slot; the celestial
 * transformation logic is not wired up yet.
 */
public class CelestialAltarTile extends TileEntity implements INamedContainerProvider {
    private final ItemStackHandler handler = new ItemStackHandler(1) {
        @Override
        protected void onContentsChanged(int slot) {
            CelestialAltarTile.this.setChanged();
        }
    };

    private final LazyOptional<IItemHandler> cap = LazyOptional.of(() -> handler);

    public CelestialAltarTile() {
        super(ModTileEntities.CELESTIAL_ALTAR.get());
    }

    public IItemHandler getHandler() {
        return handler;
    }

    public void dropContents() {
        if (this.level != null && !this.level.isClientSide) {
            ItemStack stack = handler.getStackInSlot(0);
            if (!stack.isEmpty()) {
                double x = this.worldPosition.getX() + 0.5D;
                double y = this.worldPosition.getY() + 0.5D;
                double z = this.worldPosition.getZ() + 0.5D;
                this.level.addFreshEntity(new ItemEntity(this.level, x, y, z, stack));
            }
        }
    }

    @Override
    public ITextComponent getDisplayName() {
        return new TranslationTextComponent("gui.afe.celestial_altar");
    }

    @Override
    public Container createMenu(int windowId, PlayerInventory playerInv, PlayerEntity player) {
        return new CelestialAltarContainer(windowId, playerInv, this);
    }

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        super.save(tag);
        tag.put("item", handler.serializeNBT());
        return tag;
    }

    @Override
    public void load(BlockState state, CompoundNBT tag) {
        super.load(state, tag);
        if (tag.contains("item")) {
            handler.deserializeNBT(tag.getCompound("item"));
        }
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        if (cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return this.cap.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    protected void invalidateCaps() {
        super.invalidateCaps();
        this.cap.invalidate();
    }
}
