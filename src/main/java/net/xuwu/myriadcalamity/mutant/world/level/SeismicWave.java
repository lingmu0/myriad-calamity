/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Derived from Mutant Monsters 1.21.1, commit 15e00d5b8cacfffeafc484a28743897ba03cec13.
 * Copyright (c) the Mutant Monsters authors and contributors (shcott21, Chumbanotz, Fuzs, tdstress).
 * Modified for Myriad Calamity, 2026-12-01. See NOTICE.md and LICENSE.
 */
package net.xuwu.myriadcalamity.mutant.world.level;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.xuwu.myriadcalamity.world.ZombossArena;

public class SeismicWave extends BlockPos {
    private final boolean first;
    private final boolean affectsTerrain;

    public SeismicWave(int x, int y, int z, boolean first, boolean affectsTerrain) {
        super(x, y, z);
        this.first = first;
        this.affectsTerrain = affectsTerrain;
    }

    public boolean isFirst() {
        return this.first;
    }

    public boolean affectsTerrain() {
        return this.affectsTerrain;
    }

    public static void createWaves(Level world, List<SeismicWave> list, int x1, int z1, int x2, int z2, int y) {
        int deltaX = x2 - x1;
        int deltaZ = z2 - z1;
        int xStep = deltaX < 0 ? -1 : 1;
        int zStep = deltaZ < 0 ? -1 : 1;
        deltaX = Math.abs(deltaX);
        deltaZ = Math.abs(deltaZ);
        int x = x1;
        int z = z1;
        int deltaX2 = deltaX * 2;
        int deltaZ2 = deltaZ * 2;
        int firstY = ZombieResurrection.getSuitableGround(world, x1, y, z1, 3, false);
        SeismicWave wave = new SeismicWave(x1, y, z1, true, true);
        if (firstY != -1) {
            wave = new SeismicWave(x1, firstY, z1, true, true);
        }

        list.add(wave);
        int error;
        int i;
        if (deltaX2 >= deltaZ2) {
            error = deltaX;

            for (i = 0; i < deltaX; ++i) {
                x += xStep;
                error += deltaZ2;
                if (error > deltaX2) {
                    z += zStep;
                    error -= deltaX2;
                }

                addWave(world, list, x, y, z);
            }
        } else {
            error = deltaZ;

            for (i = 0; i < deltaZ; ++i) {
                z += zStep;
                error += deltaX2;
                if (error > deltaZ2) {
                    x += xStep;
                    error -= deltaZ2;
                }

                addWave(world, list, x, y, z);
            }
        }
    }

    @Nullable
    public static SeismicWave addWave(Level world, List<SeismicWave> list, int x, int y, int z) {
        y = ZombieResurrection.getSuitableGround(world, x, y, z, 3, false);
        SeismicWave wave = null;
        if (y != -1) {
            list.add(wave = new SeismicWave(x, y, z, false, true));
        }

        if (world.getRandom().nextInt(2) == 0) {
            list.add(new SeismicWave(x, y + 1, z, false, false));
        }

        return wave;
    }

    public void affectBlocks(Level level, Entity entity) {
        if (this.affectsTerrain) {
            BlockPos posAbove = this.above();
            BlockState blockstate = level.getBlockState(this);
            Block block = blockstate.getBlock();
            Player playerEntity = entity instanceof Player ? (Player) entity : null;
            boolean canGrief = !ZombossArena.inRealm(level)
                    && (playerEntity != null && playerEntity.mayBuild()
                    || (level instanceof ServerLevel serverLevel && EventHooks.canEntityGrief(serverLevel, entity)));
            if (canGrief) {
                if (blockstate.is(Blocks.GRASS_BLOCK) || blockstate.is(Blocks.DIRT_PATH) || blockstate.is(
                        Blocks.FARMLAND) || blockstate.is(Blocks.PODZOL) || blockstate.is(Blocks.MYCELIUM)) {
                    level.setBlockAndUpdate(this, Blocks.DIRT.defaultBlockState());
                }

                BlockState blockstateAbove = level.getBlockState(posAbove);
                float hardness = blockstateAbove.getDestroySpeed(level, posAbove);
                if (blockstateAbove.getCollisionShape(level, posAbove).isEmpty() && hardness > -1.0F &&
                        hardness <= 1.0F) {
                    level.destroyBlock(posAbove, playerEntity != null);
                }

                if (block instanceof DoorBlock) {
                    if (DoorBlock.isWoodenDoor(blockstate)) {
                        level.levelEvent(LevelEvent.SOUND_ZOMBIE_WOODEN_DOOR, this, 0);
                    } else {
                        level.levelEvent(LevelEvent.SOUND_ZOMBIE_IRON_DOOR, this, 0);
                    }
                }

                if (block instanceof TntBlock) {
                    blockstate.onCaughtFire(level, this, null, entity instanceof LivingEntity living ? living : null);
                    level.removeBlock(this, false);
                }
            }

            if (!ZombossArena.inRealm(level) && block instanceof BellBlock bellBlock) {
                bellBlock.onHit(level, blockstate,
                        new BlockHitResult(Vec3.atLowerCornerOf(this), entity.getDirection(), this, false),
                        playerEntity, true
                );
            }

            if (!ZombossArena.inRealm(level) && blockstate.is(Blocks.REDSTONE_ORE)) {
                block.stepOn(level, this, blockstate, entity);
            }

            if (blockstate.getFluidState().isEmpty()) {
                level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, posAbove, Block.getId(blockstate));
            } else if (level instanceof ServerLevel server) {
                var particle = blockstate.getFluidState().is(FluidTags.LAVA) ? ParticleTypes.LAVA : ParticleTypes.SPLASH;
                server.sendParticles(particle, getX() + .5, getY() + .9, getZ() + .5, 10, .35, .12, .35, .10);
            }
        }
    }
}
