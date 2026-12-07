package net.xuwu.myriadcalamity.world;

import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.entity.CelestialChampion;
import net.xuwu.myriadcalamity.world.PixelFx.Kind;

/**
 * Progressive, compact Lunar Ground Arena Builder triggered when summoning Celestial Champion.
 *
 * Inspired by Confluence: Otherworld's Wall of Flesh sweeping arena creation — carves headroom and
 * materializes a Don't Starve Moon-Island regolith floor slice-by-slice sweeping from the boss
 * directly toward & underneath the summoning player over `SWEEP_TICKS` (1.6s), kept compact (`RADIUS = 17`)
 * and strictly protecting unbreakable blocks and all `BlockEntity` containers (chests, furnaces, etc.).
 */
public final class CelestialLunarPlatform {
    public static final int RADIUS = 17;            // Compact 35-block diameter circular lunar platform
    public static final int CLEAR_HEIGHT = 12;      // Clean headroom above platform floor for all 3 phases
    public static final int SWEEP_TICKS = 32;       // 1.6s progressive wave sweeping from boss toward player
    public static final double BARRIER_HEIGHT = 14.0D;
    public static final double BARRIER_INNER_RADIUS = RADIUS - 0.65D;
    public static final double BARRIER_ENTRY_RADIUS = BARRIER_INNER_RADIUS - 0.35D;
    private static final double BARRIER_TELEPORT_DROP_RADIUS = 96.0D;

    private CelestialLunarPlatform() {}

    /**
     * Pure one-way ("enter freely, cannot leave until fight ends") confinement rule:
     * returns true once an entity steps inside `BARRIER_ENTRY_RADIUS`, and keeps it confined
     * unless it respawned/left beyond `BARRIER_TELEPORT_DROP_RADIUS` (e.g. died & respawned at bed).
     */
    public static boolean nextConfinedState(double distSqr, boolean wasConfined) {
        if (!wasConfined) {
            return distSqr <= BARRIER_ENTRY_RADIUS * BARRIER_ENTRY_RADIUS;
        }
        return distSqr <= BARRIER_TELEPORT_DROP_RADIUS * BARRIER_TELEPORT_DROP_RADIUS;
    }

    /** Pure radial clamp pulling an escaping entity back inside `innerRadius` of `(centerX, centerZ)`. */
    public static double[] clampInsideBarrier(double centerX, double centerZ, double x, double z, double innerRadius) {
        double dx = x - centerX;
        double dz = z - centerZ;
        double dist = Math.hypot(dx, dz);
        if (dist <= innerRadius || dist < 1.0E-6) return new double[]{ x, z };
        double scale = innerRadius / dist;
        return new double[]{ centerX + dx * scale, centerZ + dz * scale };
    }

    /**
     * Enforces the one-way lunar arena barrier until Celestial Champion is defeated:
     * - Players outside may walk in freely at any time.
     * - Once inside (and for the boss & any confined enemy boss target), attempting to exit
     *   horizontally or pillar/fly past the barrier ceiling smoothly rebounds them back inside!
     */
    public static void enforceOneWayBarrier(ServerLevel level, int centerX, int floorY, int centerZ,
                                            Set<UUID> confined, @Nullable CelestialChampion boss) {
        double cx = centerX + 0.5D;
        double cz = centerZ + 0.5D;
        double minY = floorY - 3.0D;
        double maxY = floorY + 1.0D + BARRIER_HEIGHT;

        // 1. Players: free entry from outside; once inside, strictly confined until fight ends (spectators exempt)
        for (ServerPlayer player : level.players()) {
            if (!player.isAlive() || player.isSpectator()) {
                confined.remove(player.getUUID());
                continue;
            }
            double dx = player.getX() - cx;
            double dz = player.getZ() - cz;
            double distSqr = dx * dx + dz * dz;
            boolean was = confined.contains(player.getUUID());
            boolean now = nextConfinedState(distSqr, was);
            if (!was && now && player.getY() >= minY && player.getY() <= maxY + 2.0D) {
                confined.add(player.getUUID());
                continue;
            }
            if (was && !now) {
                confined.remove(player.getUUID());
                continue;
            }
            if (was) {
                reboundIfOutside(level, player, cx, cz, floorY + 1.0D, maxY, BARRIER_INNER_RADIUS, true);
            }
        }

        // 2. Boss & any confined non-player enemy target (e.g., Boss-vs-Boss battle inside the lunar arena)
        if (boss != null && boss.isAlive()) {
            reboundIfOutside(level, boss, cx, cz, floorY + 1.0D, maxY - 1.0D, BARRIER_INNER_RADIUS - 1.1D, false);
            LivingEntity target = boss.getTarget();
            if (target != null && target.isAlive() && !(target instanceof ServerPlayer)) {
                double dx = target.getX() - cx;
                double dz = target.getZ() - cz;
                double distSqr = dx * dx + dz * dz;
                boolean was = confined.contains(target.getUUID());
                boolean now = nextConfinedState(distSqr, was);
                if (!was && now && target.getY() >= minY && target.getY() <= maxY + 2.0D) {
                    confined.add(target.getUUID());
                } else if (was && !now) {
                    confined.remove(target.getUUID());
                } else if (was) {
                    reboundIfOutside(level, target, cx, cz, floorY + 1.0D, maxY, BARRIER_INNER_RADIUS - 0.5D, false);
                }
            }
        }
    }

    private static void reboundIfOutside(ServerLevel level, LivingEntity entity, double cx, double cz,
                                         double floorTopY, double maxY, double limitR, boolean showRipple) {
        double dx = entity.getX() - cx;
        double dz = entity.getZ() - cz;
        double dist = Math.hypot(dx, dz);
        boolean overHoriz = dist > limitR;
        boolean overCeiling = entity.getY() > maxY;
        if (!overHoriz && !overCeiling) return;

        double safeX = entity.getX();
        double safeZ = entity.getZ();
        double safeY = overCeiling ? maxY - 0.15D : Math.max(floorTopY, entity.getY());
        double nx = dist > 1.0E-5 ? dx / dist : 1.0D;
        double nz = dist > 1.0E-5 ? dz / dist : 0.0D;

        if (overHoriz) {
            double[] clamped = clampInsideBarrier(cx, cz, entity.getX(), entity.getZ(), limitR - 0.18D);
            safeX = clamped[0];
            safeZ = clamped[1];
        }

        Vec3 vel = entity.getDeltaMovement();
        double outDot = vel.x * nx + vel.z * nz;
        double vx = overHoriz ? (vel.x - Math.max(0.0D, outDot) * nx - nx * 0.24D) : vel.x;
        double vz = overHoriz ? (vel.z - Math.max(0.0D, outDot) * nz - nz * 0.24D) : vel.z;
        double vy = overCeiling ? Math.min(-0.18D, vel.y) : vel.y;

        if (dist > limitR + 0.55D || overCeiling) {
            entity.teleportTo(safeX, safeY, safeZ);
        } else {
            entity.setPos(safeX, safeY, safeZ);
        }
        entity.setDeltaMovement(vx, vy, vz);
        entity.hurtMarked = true;

        if (showRipple && entity.tickCount % 3 == 0) {
            level.sendParticles(ParticleTypes.GLOW,
                cx + nx * RADIUS, entity.getY() + 1.0D, cz + nz * RADIUS,
                8, 0.35, 0.65, 0.35, 0.03);
            level.sendParticles(ParticleTypes.END_ROD,
                cx + nx * RADIUS, entity.getY() + 1.1D, cz + nz * RADIUS,
                4, 0.25, 0.55, 0.25, 0.03);
            if (entity.tickCount % 9 == 0) {
                level.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                    SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 0.75F, 1.35F);
            }
        }
    }

    /**
     * Pure deterministic mapping from a platform column `(dx, dz)` to its progressive sweep slice `[0, SWEEP_TICKS - 1]`.
     * Columns behind the boss build first (`slice 0`), sweeping smoothly along `(dirX, dirZ)` toward the player (`slice SWEEP_TICKS - 1`).
     */
    public static int sliceIndexForColumn(int dx, int dz, double dirX, double dirZ) {
        double len = Math.hypot(dirX, dirZ);
        double ux = len > 1.0E-5 ? dirX / len : 0.0D;
        double uz = len > 1.0E-5 ? dirZ / len : 1.0D;
        double proj = dx * ux + dz * uz;
        double frac = (proj + RADIUS) / (2.0D * RADIUS);
        return Mth.clamp((int) Math.floor(frac * SWEEP_TICKS), 0, SWEEP_TICKS - 1);
    }

    public static boolean isInsidePlatform(int dx, int dz) {
        return dx * dx + dz * dz <= RADIUS * RADIUS;
    }

    /** Executes one progressive sweep slice (`sliceTick` in `0 .. SWEEP_TICKS - 1`) centered at `(centerX, floorY, centerZ)`. */
    public static void buildSlice(ServerLevel level, int centerX, int floorY, int centerZ,
                                  double dirX, double dirZ, int sliceTick) {
        if (sliceTick < 0 || sliceTick >= SWEEP_TICKS) return;
        double len = Math.hypot(dirX, dirZ);
        double ux = len > 1.0E-5 ? dirX / len : 0.0D;
        double uz = len > 1.0E-5 ? dirZ / len : 1.0D;

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int placedCols = 0;
        double waveSumX = 0.0D;
        double waveSumZ = 0.0D;
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
        int minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;

        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                if (!isInsidePlatform(dx, dz)) continue;
                if (sliceIndexForColumn(dx, dz, ux, uz) != sliceTick) continue;

                int wx = centerX + dx;
                int wz = centerZ + dz;
                if (!level.hasChunkAt(cursor.set(wx, floorY, wz))) continue;

                buildColumn(level, cursor, wx, floorY, wz, dx, dz);
                placedCols++;
                waveSumX += wx + 0.5D;
                waveSumZ += wz + 0.5D;
                if (wx < minX) minX = wx;
                if (wx > maxX) maxX = wx;
                if (wz < minZ) minZ = wz;
                if (wz > maxZ) maxZ = wz;
            }
        }

        if (placedCols <= 0) return;

        // Gently lift any living entity standing below the newly formed lunar surface in this slice
        AABB liftBox = new AABB(minX - 0.5, floorY - 3.5, minZ - 0.5, maxX + 1.5, floorY + 1.2, maxZ + 1.5);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, liftBox, LivingEntity::isAlive)) {
            if (entity.getY() < floorY + 1.02D) {
                entity.teleportTo(entity.getX(), floorY + 1.05D, entity.getZ());
                entity.setDeltaMovement(entity.getDeltaMovement().x, Math.max(0.08D, entity.getDeltaMovement().y), entity.getDeltaMovement().z);
                entity.hurtMarked = true;
            }
        }

        // Dramatic sweeping lunar formation particles & crystalline resonance along the advancing wavefront
        double cx = waveSumX / placedCols;
        double cz = waveSumZ / placedCols;
        double perpX = -uz;
        double perpZ = ux;
        for (int i = -3; i <= 3; i++) {
            double px = cx + perpX * (i * 2.4);
            double pz = cz + perpZ * (i * 2.4);
            if ((px - centerX) * (px - centerX) + (pz - centerZ) * (pz - centerZ) > (RADIUS + 0.5) * (RADIUS + 0.5)) continue;
            level.sendParticles(ParticleTypes.END_ROD, px, floorY + 1.35, pz, 2, 0.45, 0.35, 0.45, 0.05);
            level.sendParticles(ParticleTypes.GLOW, px, floorY + 1.15, pz, 3, 0.55, 0.25, 0.55, 0.04);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CALCITE.defaultBlockState()),
                px, floorY + 1.15, pz, 4, 0.65, 0.25, 0.65, 0.12);
        }

        if (sliceTick % 3 == 0) {
            float progress = sliceTick / (float) Math.max(1, SWEEP_TICKS - 1);
            level.playSound(null, cx, floorY + 1.0, cz, SoundEvents.CALCITE_PLACE, SoundSource.BLOCKS, 1.15F, 0.85F + progress * 0.35F);
            level.playSound(null, cx, floorY + 1.0, cz, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.72F, 0.90F + progress * 0.50F);
        }
        if (sliceTick == SWEEP_TICKS - 1) {
            PixelFx.groundRing(level, Kind.SHOCKWAVE_RING, new Vec3(centerX + 0.5, floorY + 1.08, centerZ + 0.5),
                2.0F, RADIUS, 18, 0x8CF6FF, true);
        }
    }

    private static void buildColumn(ServerLevel level, BlockPos.MutableBlockPos cursor,
                                    int wx, int floorY, int wz, int dx, int dz) {
        double dist = Math.hypot(dx, dz);
        boolean outerRim = dist >= RADIUS - 1.25D;
        boolean cardinalNode = isCardinalRuneNode(dx, dz);

        // 1. Clear obstructive headroom above the lunar floor (without touching chests/bedrock!)
        for (int dy = 1; dy <= CLEAR_HEIGHT; dy++) {
            cursor.set(wx, floorY + dy, wz);
            if (!canReplace(level, cursor)) continue;
            BlockState existing = level.getBlockState(cursor);
            if (!existing.isAir()) {
                level.setBlock(cursor, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }

        // 2. Top lunar regolith floor block at floorY
        BlockState topBlock = pickSurfaceBlock(wx, wz, dx, dz, dist, outerRim, cardinalNode);
        setSafe(level, cursor.set(wx, floorY, wz), topBlock);

        // 3. Solid sub-foundation so platform stands cleanly over oceans, ravines, or hills
        BlockState sub1 = (cardinalNode || topBlock.is(Blocks.CYAN_STAINED_GLASS))
            ? Blocks.SEA_LANTERN.defaultBlockState()
            : ((hash(wx, wz, 3) & 3) == 0 ? Blocks.SMOOTH_BASALT.defaultBlockState() : Blocks.TUFF.defaultBlockState());
        setSafe(level, cursor.set(wx, floorY - 1, wz), sub1);
        if (dist <= RADIUS - 2.2D) {
            BlockState sub2 = (hash(wx, wz, 7) & 1) == 0
                ? Blocks.DEEPSLATE.defaultBlockState()
                : Blocks.TUFF.defaultBlockState();
            setSafe(level, cursor.set(wx, floorY - 2, wz), sub2);
        }

        // 4. Sculpted crater lip & 8 lunar perimeter markers on outer edge
        if (cardinalNode) {
            setSafe(level, cursor.set(wx, floorY + 1, wz), Blocks.POLISHED_DIORITE.defaultBlockState());
            setSafe(level, cursor.set(wx, floorY + 2, wz), Blocks.PRISMARINE_WALL.defaultBlockState());
        } else if (outerRim && dist >= RADIUS - 0.85D) {
            BlockState slab = Blocks.POLISHED_DIORITE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
            setSafe(level, cursor.set(wx, floorY + 1, wz), slab);
        }
    }

    private static BlockState pickSurfaceBlock(int wx, int wz, int dx, int dz, double dist,
                                               boolean outerRim, boolean cardinalNode) {
        if (cardinalNode) return Blocks.SEA_LANTERN.defaultBlockState();
        if (outerRim) {
            return ((dx + dz) & 1) == 0
                ? Blocks.POLISHED_DEEPSLATE.defaultBlockState()
                : Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        }
        // Subtle geometric moon-glass rune ring at r ≈ 9 & 8 radial lunar veins (glows softly through cyan glass!)
        boolean innerRing = Math.abs(dist - 9.0D) < 0.48D;
        boolean spoke = (Math.abs(dx) <= 0 || Math.abs(dz) <= 0 || Math.abs(Math.abs(dx) - Math.abs(dz)) <= 0)
            && dist > 3.5D && dist < RADIUS - 2.0D && ((Math.abs(dx) + Math.abs(dz)) % 3 == 0);
        if (innerRing && ((dx * 3 + dz * 5) & 3) == 0) {
            return Blocks.CYAN_STAINED_GLASS.defaultBlockState(); // backlit by SEA_LANTERN directly underneath!
        }
        if (innerRing || spoke) {
            return Blocks.PRISMARINE.defaultBlockState();
        }
        // Center lunar crater core sigil
        if (dist <= 2.3D) {
            return dist <= 1.1D ? Blocks.CYAN_STAINED_GLASS.defaultBlockState() : Blocks.POLISHED_DIORITE.defaultBlockState();
        }
        // Organic Don't Starve Moon-Island regolith noise palette (pale calcite + speckled diorite + cool tuff/basalt)
        int h = hash(wx, wz, 11) & 15;
        if (h <= 6) return Blocks.CALCITE.defaultBlockState();
        if (h <= 10) return Blocks.DIORITE.defaultBlockState();
        if (h <= 13) return Blocks.TUFF.defaultBlockState();
        return Blocks.SMOOTH_BASALT.defaultBlockState();
    }

    private static boolean isCardinalRuneNode(int dx, int dz) {
        int r = RADIUS - 1;
        if ((Math.abs(dx) == r && dz == 0) || (Math.abs(dz) == r && dx == 0)) return true;
        int diag = Math.round(r * 0.7071F);
        return Math.abs(dx) == diag && Math.abs(dz) == diag;
    }

    private static void setSafe(ServerLevel level, BlockPos pos, BlockState state) {
        if (!canReplace(level, pos)) return;
        level.setBlock(pos, state, Block.UPDATE_CLIENTS);
    }

    private static boolean canReplace(ServerLevel level, BlockPos pos) {
        if (level.isOutsideBuildHeight(pos)) return false;
        BlockState cur = level.getBlockState(pos);
        if (cur.getDestroySpeed(level, pos) < 0.0F) return false; // Never overwrite bedrock / barriers / portals
        return level.getBlockEntity(pos) == null;                 // Never wipe player chests, furnaces, beacons, etc.
    }

    private static int hash(int x, int z, int salt) {
        int n = x * 374761393 + z * 668265263 + salt * 1442695041;
        n = (n ^ (n >>> 13)) * 1274126177;
        return n ^ (n >>> 16);
    }
}
