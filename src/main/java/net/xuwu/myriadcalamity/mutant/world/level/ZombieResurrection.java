/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Derived from Mutant Monsters 1.21.1, commit 15e00d5b8cacfffeafc484a28743897ba03cec13.
 * Copyright (c) the Mutant Monsters authors and contributors (shcott21, Chumbanotz, Fuzs, tdstress).
 * Modified for Myriad Calamity, 2026-12-01. See NOTICE.md and LICENSE.
 */
package net.xuwu.myriadcalamity.mutant.world.level;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.scores.Scoreboard;
import net.xuwu.myriadcalamity.entity.MutantZombie;
import net.xuwu.myriadcalamity.mutant.world.entity.ai.goal.TrackSummonerGoal;
import net.xuwu.myriadcalamity.world.ZombossArena;

public class ZombieResurrection extends BlockPos {
    private int tick;

    public ZombieResurrection(Level level, int x, int y, int z) {
        super(x, y, z);
        this.tick = 100 + level.getRandom().nextInt(40);
    }

    public ZombieResurrection(BlockPos pos, int tick) {
        super(pos);
        this.tick = tick;
    }

    public static int getSuitableGround(Level world, int x, int y, int z) {
        return getSuitableGround(world, x, y, z, 4, true);
    }

    public static int getSuitableGround(Level world, int x, int y, int z, int range, boolean checkDay) {
        int i = y;

        while (true) {
            if (Math.abs(y - i) > range) {
                return -1;
            }

            BlockPos startPos = new BlockPos(x, i, z);
            BlockPos posUp = startPos.above();
            BlockState blockState = world.getBlockState(startPos);
            if (blockState.is(BlockTags.FIRE)) {
                return -1;
            }

            if ((!checkDay || world.getFluidState(startPos).is(FluidTags.LAVA)) && !world.getFluidState(startPos).isEmpty()) {
                break;
            }

            if (world.isEmptyBlock(startPos)) {
                --i;
            } else {
                if (!world.isEmptyBlock(startPos) && world.isEmptyBlock(posUp) && blockState.getCollisionShape(world, startPos).isEmpty()) {
                    --i;
                    break;
                }

                if (world.isEmptyBlock(startPos) || world.isEmptyBlock(posUp) || world.getBlockState(posUp).getCollisionShape(world, posUp).isEmpty()) {
                    break;
                }

                ++i;
            }
        }

        if (checkDay && world.isBrightOutside()) {
            BlockPos lightPos = new BlockPos(x, y + 1, z);
            float f = world.getPathfindingCostFromLightLevels(lightPos);
            if (f > 0.0F && world.canSeeSkyFromBelowWater(lightPos) && world.getRandom().nextInt(3) != 0) {
                return -1;
            }
        }

        return i;
    }

    public static EntityType<? extends Zombie> getZombieByLocation(Level level, BlockPos pos) {
        if ((level.getBiome(pos).is(BiomeTags.IS_OCEAN) || level.getBiome(pos).is(BiomeTags.IS_RIVER)) && level.isWaterAt(pos)) {
            return EntityType.DROWNED;
        } else if (level.isBrightOutside() && level.canSeeSky(pos)) {
            return EntityType.HUSK;
        } else {
            return level.getRandom().nextFloat() < 0.05F ? EntityType.ZOMBIE_VILLAGER : EntityType.ZOMBIE;
        }
    }

    public int getTick() {
        return this.tick;
    }

    public boolean update(MutantZombie mutantZombie) {
        Level level = mutantZombie.level();
        if (!(level instanceof ServerLevel server)) return false;
        BlockPos abovePos = this.above();
        if (!level.isEmptyBlock(this) && level.isEmptyBlock(abovePos)) {
            if (mutantZombie.getRandom().nextInt(15) == 0) {
                level.levelEvent(2001, abovePos, Block.getId(level.getBlockState(this)));
            }

            if (--this.tick <= 0) {
                if (ZombossArena.inRealm(level)) {
                    Zombie ally = EntityType.ZOMBIE.create(level, EntitySpawnReason.MOB_SUMMONED);
                    if (ally != null) {
                        ally.snapTo(abovePos, mutantZombie.getYRot(), 0);
                        ally.goalSelector.addGoal(0, new TrackSummonerGoal(ally, mutantZombie));
                        if (ZombossArena.addResurrectedSummon(server, mutantZombie, ally)) {
                            level.levelEvent(2001, abovePos, Block.getId(level.getBlockState(this)));
                            ally.playAmbientSound();
                        }
                    }
                    return false;
                }
                Zombie zombieEntity = getZombieByLocation(level, abovePos).create(level, EntitySpawnReason.MOB_SUMMONED);
                if (zombieEntity == null) return false;
                SpawnGroupData spawnData = zombieEntity.finalizeSpawn(server, server.getCurrentDifficultyAt(this), EntitySpawnReason.MOB_SUMMONED, null);
                if (spawnData instanceof Zombie.ZombieGroupData zombieData) {
                    new Zombie.ZombieGroupData(zombieData.isBaby, false);
                }

                zombieEntity.setHealth(zombieEntity.getMaxHealth() * (0.6F + 0.4F * zombieEntity.getRandom().nextFloat()));
                zombieEntity.playAmbientSound();
                level.levelEvent(2001, abovePos, Block.getId(level.getBlockState(this)));
                zombieEntity.snapTo(abovePos, mutantZombie.getYRot(), 0.0F);
                zombieEntity.goalSelector.addGoal(0, new TrackSummonerGoal(zombieEntity, mutantZombie));
                zombieEntity.goalSelector.addGoal(3, new MoveTowardsRestrictionGoal(zombieEntity, 1.0));
                level.addFreshEntity(zombieEntity);

                if (mutantZombie.getTeam() != null) {
                    Scoreboard scoreboard = level.getScoreboard();
                    scoreboard.addPlayerToTeam(zombieEntity.getScoreboardName(), scoreboard.getPlayerTeam(mutantZombie.getTeam().getName()));
                }

                return false;
            } else {
                return true;
            }
        } else {
            return false;
        }
    }
}
