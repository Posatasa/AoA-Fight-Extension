package com.afe.tile;

import com.afe.ModTileEntities;
import com.afe.container.InscriptionWorkbenchContainer;
import com.afe.rune.RuneInscription;
import com.afe.rune.RuneTier;
import net.minecraft.block.BlockState;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.container.INamedContainerProvider;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tags.ITag;
import net.minecraft.tags.ItemTags;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Inscription workbench. Slot 0 holds the sword; slots 1..5 mirror the runes inscribed on it.
 * The mirror is bidirectional: placing runes writes them onto the sword, and taking a rune off the
 * bench removes that inscription from the sword. Removing the sword clears the mirror (the sword
 * already carries the inscriptions).
 */
public class InscriptionWorkbenchTile extends TileEntity implements INamedContainerProvider {
    private static final ITag<Item> RUNE_TAG = ItemTags.bind("aoa3:runes");
    public static final int SWORD_SLOT = 0;
    public static final int RUNE_SLOTS = 5;
    private static final int SIZE = 1 + RUNE_SLOTS;

    private final ItemStackHandler handler = new ItemStackHandler(SIZE) {
        @Override
        protected void onContentsChanged(int slot) {
            InscriptionWorkbenchTile.this.onChanged(slot);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot == SWORD_SLOT) {
                return RuneTier.isRuneSword(stack);
            }
            ItemStack sword = this.getStackInSlot(SWORD_SLOT);
            if (sword.isEmpty()) {
                return false;
            }
            int slots = RuneTier.slots(sword);
            return slot - 1 < slots && stack.getItem().is(RUNE_TAG);
        }
    };

    private final LazyOptional<IItemHandler> cap = LazyOptional.of(() -> handler);
    private boolean syncing = false;

    public InscriptionWorkbenchTile() {
        super(ModTileEntities.INSCRIPTION_WORKBENCH.get());
    }

    public IItemHandler getHandler() {
        return handler;
    }

    private void onChanged(int slot) {
        if (syncing) {
            return;
        }
        if (slot == SWORD_SLOT) {
            onSwordChanged();
        } else {
            onRuneChanged(slot - 1);
        }
        this.setChanged();
    }

    private void onSwordChanged() {
        syncing = true;
        try {
            ItemStack sword = handler.getStackInSlot(SWORD_SLOT);
            for (int i = 0; i < RUNE_SLOTS; i++) {
                ItemStack display;
                if (sword.isEmpty()) {
                    display = ItemStack.EMPTY;
                } else {
                    String id = RuneInscription.getRuneId(sword, i);
                    display = id.isEmpty() ? ItemStack.EMPTY : stackOf(id);
                }
                handler.setStackInSlot(i + 1, display);
            }
        } finally {
            syncing = false;
        }
    }

    private void onRuneChanged(int index) {
        ItemStack sword = handler.getStackInSlot(SWORD_SLOT);
        if (sword.isEmpty()) {
            syncing = true;
            handler.setStackInSlot(index + 1, ItemStack.EMPTY);
            syncing = false;
            return;
        }
        ItemStack rune = handler.getStackInSlot(index + 1);
        RuneInscription.setRuneId(sword, index, rune.isEmpty() ? "" : nameOf(rune));
    }

    private static String nameOf(ItemStack stack) {
        ResourceLocation rl = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return rl == null ? "" : rl.toString();
    }

    private static ItemStack stackOf(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null) {
            return ItemStack.EMPTY;
        }
        Item item = ForgeRegistries.ITEMS.getValue(rl);
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    /**
     * Only the sword drops. The five rune slots are a mirror of the sword's own inscription NBT, so
     * dropping them as well would duplicate the runes.
     */
    public void dropContents() {
        if (this.level != null && !this.level.isClientSide) {
            ItemStack sword = handler.getStackInSlot(SWORD_SLOT);
            if (!sword.isEmpty()) {
                this.level.addFreshEntity(new ItemEntity(this.level,
                        this.worldPosition.getX() + 0.5D,
                        this.worldPosition.getY() + 0.5D,
                        this.worldPosition.getZ() + 0.5D, sword));
            }
        }
    }

    @Override
    public ITextComponent getDisplayName() {
        return new TranslationTextComponent("gui.afe.inscription_workbench");
    }

    @Override
    public Container createMenu(int windowId, PlayerInventory playerInv, PlayerEntity player) {
        return new InscriptionWorkbenchContainer(windowId, playerInv, this);
    }

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        super.save(tag);
        tag.put("items", handler.serializeNBT());
        return tag;
    }

    @Override
    public void load(BlockState state, CompoundNBT tag) {
        super.load(state, tag);
        if (tag.contains("items")) {
            handler.deserializeNBT(tag.getCompound("items"));
        }
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return this.cap.cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    protected void invalidateCaps() {
        super.invalidateCaps();
        this.cap.invalidate();
    }
}
