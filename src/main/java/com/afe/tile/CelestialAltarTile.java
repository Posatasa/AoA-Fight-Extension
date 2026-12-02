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
import net.minecraft.util.SoundEvent;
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
 * Celestial Altar. Holds a single free slot; when powered by redstone during daytime it transmutes
 * an {@code aoa3:metal} ingot according to the altar's height:
 * <ul>
 *   <li>Y &gt;= 120 -&gt; Sunblaze Ingot (solar ritual)</li>
 *   <li>Y &lt;= 50  -&gt; Terravein Ingot (earth ritual)</li>
 * </ul>
 */
public class CelestialAltarTile extends TileEntity implements INamedContainerProvider, ITickableTileEntity {
    private static final ITag<Item> METAL = ItemTags.bind("aoa3:metal");

    private static final int TYPE_SUN = 0;
    private static final int TYPE_EARTH = 1;

    // ---- solar timeline ----
    private static final int RING_COUNT = 4;
    private static final int RING_SHRINK = 12;
    private static final int RING_SPARK = 4;
    private static final int SUN_TICKS = 20;
    private static final int SUN_PHASE = RING_SHRINK + RING_SPARK;
    private static final int SUN_TOTAL = RING_COUNT * SUN_PHASE + SUN_TICKS;

    // ---- earth timeline ----
    private static final int EARTH_STREAMS = 12;
    private static final int EARTH_STAGGER = 3;
    private static final int EARTH_TRAVEL = 12;
    private static final int EARTH_SPHERE = 24;
    private static final int EARTH_STREAMS_END = (EARTH_STREAMS - 1) * EARTH_STAGGER + EARTH_TRAVEL;
    private static final int EARTH_TOTAL = EARTH_STREAMS_END + EARTH_SPHERE;

    private static final float[][] RING_COLORS = {
            {1.00F, 0.30F, 0.05F},
            {1.00F, 0.55F, 0.10F},
            {1.00F, 0.85F, 0.20F},
            {1.00F, 1.00F, 0.90F},
    };

    /** Earth palette: green -> brown across the 12 incoming streams. */
    private static final float[][] EARTH_COLORS = {
            {0.22F, 0.80F, 0.20F},
            {0.27F, 0.77F, 0.19F},
            {0.33F, 0.73F, 0.17F},
            {0.39F, 0.69F, 0.16F},
            {0.45F, 0.65F, 0.15F},
            {0.51F, 0.61F, 0.14F},
            {0.56F, 0.57F, 0.13F},
            {0.61F, 0.53F, 0.12F},
            {0.66F, 0.49F, 0.11F},
            {0.70F, 0.45F, 0.10F},
            {0.74F, 0.41F, 0.09F},
            {0.78F, 0.37F, 0.08F},
    };

    // ---- moon timeline ----
    private static final int TYPE_MOON = 2;
    private static final int MOON_RINGS = 5;
    private static final int MOON_GROW = 8;
    private static final int MOON_HOLD = 8;
    private static final int MOON_SCATTER = 8;
    private static final int MOON_CRESCENT = 36;
    private static final int MOON_GROW_END = MOON_RINGS * MOON_GROW;
    private static final int MOON_HOLD_END = MOON_GROW_END + MOON_HOLD;
    private static final int MOON_SCATTER_END = MOON_HOLD_END + MOON_SCATTER;
    private static final int MOON_TOTAL = MOON_SCATTER_END + MOON_CRESCENT;

    private static final double[] MOON_RADII = {1.0D, 1.6D, 2.2D, 2.8D, 3.4D};

    /** Dreamy moon palette: pale blue, lavender, lilac, ice blue, rose. */
    private static final float[][] MOON_COLORS = {
            {0.72F, 0.80F, 1.00F},
            {0.82F, 0.74F, 1.00F},
            {0.95F, 0.78F, 0.98F},
            {0.70F, 0.88F, 1.00F},
            {1.00F, 0.82F, 0.95F},
    };

    // ---- star timeline ----
    private static final int TYPE_STAR = 3;
    private static final int STAR_APPEAR = 20;
    private static final int STAR_HOLD = 40;
    private static final int STAR_BURST = 12;
    private static final int STAR_HOLD_END = STAR_APPEAR + STAR_HOLD;
    private static final int STAR_TOTAL = STAR_HOLD_END + STAR_BURST;
    private static final double STAR_RADIUS = 2.4D;

    private final ItemStackHandler handler = new ItemStackHandler(1) {
        @Override
        protected void onContentsChanged(int slot) {
            CelestialAltarTile.this.setChanged();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            // The slot is emptied when a ritual starts and refilled when it ends; accepting an item
            // mid-ritual would let the completion overwrite (and delete) it.
            return !CelestialAltarTile.this.isRitualActive();
        }
    };

    private final LazyOptional<IItemHandler> cap = LazyOptional.of(() -> handler);

    private boolean lastPowered = false;
    private int ritualTicks = -1;
    private int ritualType = -1;
    /** Result of the running ritual; moved into the slot only once the animation is over. */
    private ItemStack pendingResult = ItemStack.EMPTY;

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
        if (ritualTicks >= 0 || !this.pendingResult.isEmpty()) {
            return;
        }
        int y = this.worldPosition.getY();
        int type;
        if (this.level.isDay()) {
            if (y >= 120) {
                type = TYPE_SUN;
            } else if (y <= 50) {
                type = TYPE_EARTH;
            } else {
                return;
            }
        } else if (this.level.canSeeSky(this.worldPosition.above())) {
            type = TYPE_MOON;
        } else {
            type = TYPE_STAR;
        }
        ItemStack stack = this.handler.getStackInSlot(0);
        if (stack.isEmpty() || !stack.getItem().is(METAL)) {
            return;
        }
        Item result;
        if (type == TYPE_SUN) {
            result = ModItems.SUNBLAZE_INGOT.get();
        } else if (type == TYPE_EARTH) {
            result = ModItems.TERRAVEIN_INGOT.get();
        } else if (type == TYPE_MOON) {
            result = ModItems.MOONBLOOM_INGOT.get();
        } else {
            result = ModItems.STARMARK_INGOT.get();
        }
        this.pendingResult = new ItemStack(result, stack.getCount());
        this.handler.setStackInSlot(0, ItemStack.EMPTY);
        this.ritualType = type;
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
            // Defensive: a server-only ticker should never land here, but the pending result must
            // still be delivered instead of silently dropped.
            finishRitual();
            return;
        }
        ServerWorld world = (ServerWorld) this.level;
        int t = this.ritualTicks;
        if (t >= totalTicks()) {
            finishRitual();
            return;
        }

        double cx = this.worldPosition.getX() + 0.5D;
        double cy = this.worldPosition.getY() + 0.5D;
        double cz = this.worldPosition.getZ() + 0.5D;

        if (this.ritualType == TYPE_SUN) {
            tickSun(world, cx, cy, cz, t);
        } else if (this.ritualType == TYPE_EARTH) {
            tickEarth(world, cx, cy, cz, t);
        } else if (this.ritualType == TYPE_MOON) {
            tickMoon(world, cx, cy, cz, t);
        } else {
            tickStar(world, cx, cy, cz, t);
        }

        this.ritualTicks++;
    }

    /** Total length of the running ritual in ticks. 0 means the type is invalid, so it ends at once. */
    private int totalTicks() {
        if (this.ritualType == TYPE_SUN) {
            return SUN_TOTAL;
        }
        if (this.ritualType == TYPE_EARTH) {
            return EARTH_TOTAL;
        }
        if (this.ritualType == TYPE_MOON) {
            return MOON_TOTAL;
        }
        if (this.ritualType == TYPE_STAR) {
            return STAR_TOTAL;
        }
        return 0;
    }

    /**
     * Ends the ritual and hands the result over. The ingot only appears in the slot once the
     * animation is over, so it cannot be taken out while the ritual is still playing.
     */
    private void finishRitual() {
        ItemStack result = this.pendingResult;
        this.pendingResult = ItemStack.EMPTY;
        this.ritualTicks = -1;
        this.ritualType = -1;
        if (!result.isEmpty()) {
            if (this.handler.getStackInSlot(0).isEmpty()) {
                this.handler.setStackInSlot(0, result);
            } else {
                // Only reachable through /data or a hand-edited save; never delete the result.
                spawnDrop(result);
            }
        }
        this.setChanged();
    }

    // ------------------------------------------------------------- solar ritual

    private void tickSun(ServerWorld world, double cx, double cy, double cz, int t) {
        if (t < RING_COUNT * SUN_PHASE) {
            int ring = t / SUN_PHASE;
            int local = t % SUN_PHASE;
            if (local < RING_SHRINK) {
                double progress = (double) local / RING_SHRINK;
                double radius = 3.5D * (1.0D - progress);
                spawnRing(world, cx, cy, cz, radius, ring);
            } else if (local == RING_SHRINK) {
                spawnSparks(world, cx, cy, cz, ring);
            }
        } else {
            int local = t - RING_COUNT * SUN_PHASE;
            if (local == 0) {
                spawnSun(world, cx, cy, cz);
                playRitualSound(world, SoundEvents.BEACON_ACTIVATE);
            }
        }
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

        double spin = this.ritualTicks * 0.35D;
        for (int k = 0; k < 3; k++) {
            double angle = spin + k * (Math.PI * 2.0D / 3.0D);
            double r = 0.8D + (this.ritualTicks % 18) * 0.03D;
            double h = 0.25D + (this.ritualTicks % 18) * 0.08D;
            world.sendParticles(ParticleTypes.END_ROD,
                    cx + Math.cos(angle) * r, cy + h, cz + Math.sin(angle) * r,
                    1, 0.0D, 0.01D, 0.0D, 0.0D);
        }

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
        world.sendParticles(ParticleTypes.END_ROD, cx, cy + 0.4D, cz, 64, 0.9D, 0.3D, 0.9D, 0.05D);
        world.sendParticles(ParticleTypes.FLAME, cx, cy + 0.4D, cz, 56, 0.8D, 0.3D, 0.8D, 0.1D);
        world.sendParticles(ParticleTypes.LAVA, cx, cy + 0.4D, cz, 12, 0.45D, 0.2D, 0.45D, 0.15D);
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2.0D * i / 12.0D;
            for (double r = 1.2D; r <= 2.4D; r += 0.4D) {
                world.sendParticles(ParticleTypes.END_ROD,
                        cx + Math.cos(a) * r, cy + 0.4D, cz + Math.sin(a) * r,
                        1, 0.0D, 0.02D, 0.0D, 0.0D);
            }
        }
    }

    // ------------------------------------------------------------- earth ritual

    private void tickEarth(ServerWorld world, double cx, double cy, double cz, int t) {
        if (t < EARTH_STREAMS_END) {
            // Twelve staggered streams converging on the centre, each with its own earth colour.
            for (int i = 0; i < EARTH_STREAMS; i++) {
                int local = t - i * EARTH_STAGGER;
                if (local < 0 || local > EARTH_TRAVEL) {
                    continue;
                }
                double progress = (double) local / EARTH_TRAVEL;
                double dist = 4.0D * (1.0D - progress);
                double angle = Math.PI * 2.0D * i / EARTH_STREAMS;
                float[] rgb = EARTH_COLORS[i];
                RedstoneParticleData data = new RedstoneParticleData(rgb[0], rgb[1], rgb[2], 1.2F);
                for (int k = 0; k < 3; k++) {
                    double d = dist + k * 0.35D;
                    world.sendParticles(data,
                            cx + Math.cos(angle) * d, cy, cz + Math.sin(angle) * d,
                            1, 0.0D, 0.0D, 0.0D, 0.0D);
                }
                if (local == 0) {
                    world.sendParticles(ParticleTypes.FLAME,
                            cx + Math.cos(angle) * 4.0D, cy, cz + Math.sin(angle) * 4.0D,
                            2, 0.1D, 0.05D, 0.1D, 0.02D);
                }
            }
        } else {
            int local = t - EARTH_STREAMS_END;
            if (local == 0) {
                spawnEarthSphere(world, cx, cy, cz);
                playRitualSound(world, SoundEvents.CONDUIT_ACTIVATE);
            } else if (local % 4 == 0) {
                // keep the globe alive while it dissipates
                world.sendParticles(ParticleTypes.END_ROD, cx, cy + 0.4D, cz, 10, 0.9D, 0.9D, 0.9D, 0.02D);
            }
        }
    }

    /** A blue/green particle globe (Earth) at the centre. */
    private void spawnEarthSphere(ServerWorld world, double cx, double cy, double cz) {
        double centerY = cy + 0.4D;
        int points = 96;
        double golden = Math.PI * (1.0D + Math.sqrt(5.0D));
        for (int i = 0; i < points; i++) {
            double phi = Math.acos(1.0D - 2.0D * (i + 0.5D) / points);
            double theta = golden * i;
            double r = 1.0D;
            double x = cx + r * Math.sin(phi) * Math.cos(theta);
            double y = centerY + r * Math.cos(phi);
            double z = cz + r * Math.sin(phi) * Math.sin(theta);
            if (i % 3 == 0) {
                // land
                world.sendParticles(new RedstoneParticleData(0.20F, 0.80F, 0.30F, 1.0F), x, y, z, 1, 0, 0, 0, 0);
            } else {
                // ocean
                world.sendParticles(new RedstoneParticleData(0.15F, 0.45F, 1.00F, 1.0F), x, y, z, 1, 0, 0, 0, 0);
            }
        }
        world.sendParticles(ParticleTypes.END_ROD, cx, centerY, cz, 16, 0.7D, 0.7D, 0.7D, 0.03D);
    }

    // -------------------------------------------------------------- moon ritual

    private void tickMoon(ServerWorld world, double cx, double cy, double cz, int t) {
        if (t < MOON_GROW_END) {
            int ring = t / MOON_GROW;
            int local = t % MOON_GROW;
            double radius = MOON_RADII[ring] * (local / (double) MOON_GROW);
            spawnMoonRing(world, cx, cy, cz, radius, ring);
            for (int i = 0; i < ring; i++) {
                spawnMoonRing(world, cx, cy, cz, MOON_RADII[i], i);
            }
        } else if (t < MOON_HOLD_END) {
            for (int i = 0; i < MOON_RINGS; i++) {
                spawnMoonRing(world, cx, cy, cz, MOON_RADII[i], i);
            }
        } else if (t < MOON_SCATTER_END) {
            scatterMoonRings(world, cx, cy, cz);
        } else {
            int local = t - MOON_SCATTER_END;
            if (local == 0 || local == MOON_CRESCENT / 2) {
                spawnCrescent(world, cx, cy, cz);
            }
            if (local == 0) {
                playRitualSound(world, SoundEvents.ENCHANTMENT_TABLE_USE);
            }
            if (local % 6 == 0) {
                world.sendParticles(ParticleTypes.END_ROD, cx, cy + 1.6D, cz, 3, 0.5D, 0.5D, 0.1D, 0.01D);
            }
        }
    }

    private void spawnMoonRing(ServerWorld world, double cx, double cy, double cz, double radius, int ring) {
        float[] rgb = MOON_COLORS[ring];
        RedstoneParticleData data = new RedstoneParticleData(rgb[0], rgb[1], rgb[2], 1.0F);
        int points = 24;
        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2.0D * i / points;
            world.sendParticles(data,
                    cx + Math.cos(angle) * radius, cy, cz + Math.sin(angle) * radius,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    private void scatterMoonRings(ServerWorld world, double cx, double cy, double cz) {
        for (int r = 0; r < MOON_RINGS; r++) {
            float[] rgb = MOON_COLORS[r];
            RedstoneParticleData data = new RedstoneParticleData(rgb[0], rgb[1], rgb[2], 1.0F);
            int points = 16;
            double radius = MOON_RADII[r];
            for (int i = 0; i < points; i++) {
                double angle = Math.PI * 2.0D * i / points;
                double x = cx + Math.cos(angle) * radius;
                double z = cz + Math.sin(angle) * radius;
                world.sendParticles(data, x, cy, z, 1,
                        Math.cos(angle) * 0.15D, 0.12D, Math.sin(angle) * 0.15D, 0.0D);
            }
        }
        world.sendParticles(ParticleTypes.END_ROD, cx, cy + 0.3D, cz, 12, 1.0D, 0.3D, 1.0D, 0.02D);
    }

    /** A pink-purple crescent in the XY plane, hovering above the altar. */
    private void spawnCrescent(ServerWorld world, double cx, double cy, double cz) {
        double baseY = cy + 1.6D;
        double r = 1.1D;
        double offset = 0.5D;
        double step = 0.1D;
        for (double gx = -r; gx <= r; gx += step) {
            for (double gy = -r; gy <= r; gy += step) {
                if (gx * gx + gy * gy > r * r) {
                    continue;
                }
                double dx = gx - offset;
                if (dx * dx + gy * gy < r * r) {
                    continue;
                }
                float[] rgb = (gx + gy > 0)
                        ? new float[]{1.00F, 0.75F, 0.95F}
                        : new float[]{0.95F, 0.60F, 1.00F};
                world.sendParticles(new RedstoneParticleData(rgb[0], rgb[1], rgb[2], 1.0F),
                        cx + gx, baseY + gy, cz, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    // -------------------------------------------------------------- star ritual

    private void tickStar(ServerWorld world, double cx, double cy, double cz, int t) {
        if (t < STAR_APPEAR) {
            double progress = (double) t / STAR_APPEAR;
            double radius = STAR_RADIUS * progress;
            spawnStarDome(world, cx, cy, cz, radius, (t * 0.02F) % 1.0F);
            spawnStarMotes(world, cx, cy, cz, radius, 3);
        } else if (t < STAR_HOLD_END) {
            spawnStarDome(world, cx, cy, cz, STAR_RADIUS, (t * 0.03F) % 1.0F);
            spawnStarMotes(world, cx, cy, cz, STAR_RADIUS, 4);
            if (t % 4 == 0) {
                spawnStarEject(world, cx, cy, cz, STAR_RADIUS);
            }
        } else {
            int local = t - STAR_HOLD_END;
            if (local == 0) {
                world.sendParticles(ParticleTypes.END_ROD, cx, cy + 0.6D, cz, 90, 1.0D, 0.8D, 1.0D, 0.5D);
                world.sendParticles(ParticleTypes.FIREWORK, cx, cy + 0.6D, cz, 40, 0.8D, 0.8D, 0.8D, 0.4D);
                playRitualSound(world, SoundEvents.ENDER_EYE_LAUNCH);
            }
            double shrink = 1.0D - local / (double) STAR_BURST;
            spawnStarDome(world, cx, cy, cz, STAR_RADIUS * Math.max(0.0D, shrink), 0.8F);
        }
    }

    /** A colour-cycling upper hemisphere centred on the altar. */
    private void spawnStarDome(ServerWorld world, double cx, double cy, double cz, double radius, float hue) {
        if (radius <= 0.05D) {
            return;
        }
        float[] rgb = hsv(hue, 0.55F, 1.0F);
        RedstoneParticleData data = new RedstoneParticleData(rgb[0], rgb[1], rgb[2], 1.0F);
        int bands = 4;
        int perBand = 10;
        for (int lat = 0; lat < bands; lat++) {
            double phi = (Math.PI / 2.0D) * (lat + 0.5D) / bands;
            double ringR = radius * Math.sin(phi);
            double ringY = radius * Math.cos(phi) * 0.7D;
            for (int lon = 0; lon < perBand; lon++) {
                double theta = Math.PI * 2.0D * lon / perBand + lat * 0.4D;
                world.sendParticles(data,
                        cx + Math.cos(theta) * ringR, cy + ringY, cz + Math.sin(theta) * ringR,
                        1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    /** Faint motes drifting inside the dome. */
    private void spawnStarMotes(ServerWorld world, double cx, double cy, double cz, double radius, int count) {
        for (int i = 0; i < count; i++) {
            double rx = (world.random.nextDouble() - 0.5D) * radius * 1.6D;
            double ry = world.random.nextDouble() * radius * 0.8D;
            double rz = (world.random.nextDouble() - 0.5D) * radius * 1.6D;
            world.sendParticles(ParticleTypes.END_ROD, cx + rx, cy + ry, cz + rz, 1,
                    (world.random.nextDouble() - 0.5D) * 0.02D,
                    (world.random.nextDouble() - 0.5D) * 0.02D,
                    (world.random.nextDouble() - 0.5D) * 0.02D, 0.0D);
        }
    }

    /** A single little star shooting out of the dome. */
    private void spawnStarEject(ServerWorld world, double cx, double cy, double cz, double radius) {
        double theta = world.random.nextDouble() * Math.PI * 2.0D;
        double phi = world.random.nextDouble() * Math.PI * 0.5D;
        double x = cx + Math.cos(theta) * Math.cos(phi) * radius;
        double y = cy + Math.sin(phi) * radius;
        double z = cz + Math.sin(theta) * Math.cos(phi) * radius;
        world.sendParticles(ParticleTypes.END_ROD, x, y, z, 1,
                (x - cx) * 0.06D, (y - cy) * 0.06D, (z - cz) * 0.06D, 0.0D);
    }

    private static float[] hsv(float hue, float sat, float val) {
        float h = (hue - (float) Math.floor(hue)) * 6.0F;
        int i = (int) Math.floor(h);
        float f = h - i;
        float p = val * (1.0F - sat);
        float q = val * (1.0F - sat * f);
        float t = val * (1.0F - sat * (1.0F - f));
        float r;
        float g;
        float b;
        switch (i % 6) {
            case 0: r = val; g = t; b = p; break;
            case 1: r = q; g = val; b = p; break;
            case 2: r = p; g = val; b = t; break;
            case 3: r = p; g = q; b = val; break;
            case 4: r = t; g = p; b = val; break;
            default: r = val; g = p; b = q; break;
        }
        return new float[]{r, g, b};
    }

    private void playRitualSound(ServerWorld world, SoundEvent sound) {
        world.playSound(null, this.worldPosition, sound, SoundCategory.BLOCKS, 1.0F, 1.0F);
    }

    // -------------------------------------------------------------- container

    public void dropContents() {
        if (this.level == null || this.level.isClientSide) {
            return;
        }
        // A ritual in progress has already consumed its input, so its result is dropped as well.
        ItemStack pending = this.pendingResult;
        this.pendingResult = ItemStack.EMPTY;
        spawnDrop(pending);
        spawnDrop(this.handler.getStackInSlot(0));
    }

    private void spawnDrop(ItemStack stack) {
        if (stack.isEmpty() || this.level == null) {
            return;
        }
        double x = this.worldPosition.getX() + 0.5D;
        double y = this.worldPosition.getY() + 0.5D;
        double z = this.worldPosition.getZ() + 0.5D;
        this.level.addFreshEntity(new ItemEntity(this.level, x, y, z, stack));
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
        tag.putInt("type", this.ritualType);
        tag.putBoolean("powered", this.lastPowered);
        if (!this.pendingResult.isEmpty()) {
            tag.put("pending", this.pendingResult.serializeNBT());
        }
        return tag;
    }

    @Override
    public void load(BlockState state, CompoundNBT tag) {
        super.load(state, tag);
        if (tag.contains("item")) {
            this.handler.deserializeNBT(tag.getCompound("item"));
        }
        this.ritualTicks = tag.contains("ritual") ? tag.getInt("ritual") : -1;
        this.ritualType = tag.contains("type") ? tag.getInt("type") : -1;
        this.lastPowered = tag.getBoolean("powered");
        this.pendingResult = tag.contains("pending")
                ? ItemStack.of(tag.getCompound("pending")) : ItemStack.EMPTY;
        if (this.ritualTicks < 0 && !this.pendingResult.isEmpty()
                && this.handler.getStackInSlot(0).isEmpty()) {
            // Defensive: never lose a result if the saved state is inconsistent.
            this.handler.setStackInSlot(0, this.pendingResult);
            this.pendingResult = ItemStack.EMPTY;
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
