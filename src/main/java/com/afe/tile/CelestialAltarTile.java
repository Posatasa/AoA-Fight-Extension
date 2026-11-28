package com.afe.tile;

import com.afe.ModItems;
import com.afe.ModTileEntities;
import com.afe.container.CelestialAltarContainer;
import net.minecraft.block.BlockState;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.container.INamedContainerProvider;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.particles.RedstoneParticleData;
import net.minecraft.tags.ITag;
import net.minecraft.tags.ItemTags;
import net.minecraft.tileentity.ITickableTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

/**
 * Celestial Altar. Holds a single free slot; when powered by redstone during daytime at Y >= 120 it
 * transmutes an {@code aoa3:metal} ingot into a Sunblaze Ingot and plays the solar ritual effect.
 */
public class CelestialAltarTile extends TileEntity implements INamedContainerProvider, ITickableTileEntity {
    private static final ITag<Item> METAL = ItemTags.bind("aoa3:metal");

    /** Ritual timeline: 4 shrinking rings (each shrink + spark burst), then a dissipating sun. */
    private static final int RING_COUNT = 4;
    private static final int RING_SHRINK = 12;
    private static final int RING_SPARK = 4;
    private static final int SUN_TICKS = 20;
    private static final int PHASE = RING_SHRINK + RING_SPARK;
    private static final int TOTAL_TICKS = RING_COUNT * PHASE + SUN_TICKS;

    private static final float[][] RING_COLORS = {
            {1.00F, 0.30F, 0.05F}, // deep red
            {1.00F, 0.55F, 0.10F}, // orange
            {1.00F, 0.85F, 0.20F}, // yellow
            {1.00F, 1.00F, 0.90F}, // white hot
    };

    private final ItemStackHandler handler = new ItemStackHandler(1) {
        @Override
        protected void onContentsChanged(int slot) {
            CelestialAltarTile.this.setChanged();
        }
    };

    private final LazyOptional<IItemHandler> cap = LazyOptional.of(() -> handler);

    private boolean lastPowered = false;
    private int ritualTicks = -1;

    public CelestialAltarTile() {
        super(ModTileEntities.CELESTIAL_ALTAR.get());
    }

    public IItemHandler getHandler() {
        return handler;
    }

    public boolean isRitualActive() {
        return ritualTicks >= 0;
    }

    // ---------------------------------------------------------------- redstone

    public void onRedstoneChanged(boolean powered) {
        if (this.level == null || this.level.isClientSide) {
            return;
        }
        if (powered && !this.lastPowered) {
            tryStartRitual();
        }
        this.lastPowered = powered;
    }

    private void tryStartRitual() {
        if (ritualTicks >= 0) {
            return; // already running
        }
        if (!this.level.isDay()) {
            return;
        }
        if (this.worldPosition.getY() < 120) {
            return;
        }
        ItemStack stack = this.handler.getStackInSlot(0);
        if (stack.isEmpty() || !stack.getItem().is(METAL)) {
            return;
        }
        // Transmute the input stack into a Sunblaze Ingot (count preserved).
        this.handler.setStackInSlot(0, new ItemStack(ModItems.SUNBLAZE_INGOT.get(), stack.getCount()));
        this.ritualTicks = 0;
        this.setChanged();
    }

    // ------------------------------------------------------------------- tick

    @Override
    public void tick() {
        if (this.level == null || this.level.isClientSide || this.ritualTicks < 0) {
            return;
        }
        if (!(this.level instanceof ServerWorld)) {
            this.ritualTicks = -1;
            return;
        }
        ServerWorld world = (ServerWorld) this.level;
        int t = this.ritualTicks;
        if (t >= TOTAL_TICKS) {
            this.ritualTicks = -1;
            return;
        }

        double cx = this.worldPosition.getX() + 0.5D;
        double cy = this.worldPosition.getY() + 0.5D;
        double cz = this.worldPosition.getZ() + 0.5D;

        if (t < RING_COUNT * PHASE) {
            int ring = t / PHASE;
            int local = t % PHASE;
            if (local < RING_SHRINK) {
                double progress = (double) local / RING_SHRINK;
                double radius = 3.5D * (1.0D - progress);
                spawnRing(world, cx, cy, cz, radius, ring);
            } else if (local == RING_SHRINK) {
                spawnSparks(world, cx, cy, cz, ring);
            }
        } else {
            int local = t - RING_COUNT * PHASE;
            if (local == 0) {
                spawnSun(world, cx, cy, cz);
                world.playSound(null, this.worldPosition, SoundEvents.BEACON_ACTIVATE,
                        SoundCategory.BLOCKS, 1.0F, 1.0F);
            }
        }

        this.ritualTicks++;
    }

    private void spawnRing(ServerWorld world, double cx, double cy, double cz, double radius, int ring) {
        float[] rgb = RING_COLORS[ring];
        RedstoneParticleData data = new RedstoneParticleData(rgb[0], rgb[1], rgb[2], 1.2F);
        int points = 28;
        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2.0D * i / points;
            double x = cx + Math.cos(angle) * radius;
            double z = cz + Math.sin(angle) * radius;
            world.sendParticles(data, x, cy, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }

        // Three rotating light arms spiralling upward from the altar.
        double spin = this.ritualTicks * 0.35D;
        for (int k = 0; k < 3; k++) {
            double angle = spin + k * (Math.PI * 2.0D / 3.0D);
            double r = 0.8D + (this.ritualTicks % 18) * 0.03D;
            double h = 0.25D + (this.ritualTicks % 18) * 0.08D;
            world.sendParticles(ParticleTypes.END_ROD,
                    cx + Math.cos(angle) * r, cy + h, cz + Math.sin(angle) * r,
                    1, 0.0D, 0.01D, 0.0D, 0.0D);
        }

        // Thin column rising straight up in the centre.
        world.sendParticles(ParticleTypes.FLAME, cx, cy + 0.2D, cz, 2, 0.06D, 0.5D, 0.06D, 0.02D);
    }

    private void spawnSparks(ServerWorld world, double cx, double cy, double cz, int ring) {
        float[] rgb = RING_COLORS[ring];
        RedstoneParticleData data = new RedstoneParticleData(rgb[0], rgb[1], rgb[2], 1.2F);
        world.sendParticles(data, cx, cy, cz, 40, 0.4D, 0.1D, 0.4D, 0.5D);
        world.sendParticles(ParticleTypes.FLAME, cx, cy, cz, 24, 0.35D, 0.1D, 0.35D, 0.4D);
        world.sendParticles(ParticleTypes.LAVA, cx, cy, cz, 6, 0.25D, 0.05D, 0.25D, 0.25D);
    }

    private void spawnSun(ServerWorld world, double cx, double cy, double cz) {
        // Bright core.
        world.sendParticles(ParticleTypes.END_ROD, cx, cy + 0.4D, cz, 64, 0.9D, 0.3D, 0.9D, 0.05D);
        world.sendParticles(ParticleTypes.FLAME, cx, cy + 0.4D, cz, 56, 0.8D, 0.3D, 0.8D, 0.1D);
        world.sendParticles(ParticleTypes.LAVA, cx, cy + 0.4D, cz, 12, 0.45D, 0.2D, 0.45D, 0.15D);
        // Corona rays.
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2.0D * i / 12.0D;
            for (double r = 1.2D; r <= 2.4D; r += 0.4D) {
                world.sendParticles(ParticleTypes.END_ROD,
                        cx + Math.cos(a) * r, cy + 0.4D, cz + Math.sin(a) * r,
                        1, 0.0D, 0.02D, 0.0D, 0.0D);
            }
        }
    }

    // -------------------------------------------------------------- container

    public void dropContents() {
        if (this.level != null && !this.level.isClientSide) {
            ItemStack stack = this.handler.getStackInSlot(0);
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

    // ------------------------------------------------------------------ state

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        super.save(tag);
        tag.put("item", this.handler.serializeNBT());
        tag.putInt("ritual", this.ritualTicks);
        tag.putBoolean("powered", this.lastPowered);
        return tag;
    }

    @Override
    public void load(BlockState state, CompoundNBT tag) {
        super.load(state, tag);
        if (tag.contains("item")) {
            this.handler.deserializeNBT(tag.getCompound("item"));
        }
        this.ritualTicks = tag.contains("ritual") ? tag.getInt("ritual") : -1;
        this.lastPowered = tag.getBoolean("powered");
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
