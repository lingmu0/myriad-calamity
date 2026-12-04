/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Derived from Mutant Monsters 1.21.1, commit 15e00d5b8cacfffeafc484a28743897ba03cec13.
 * Copyright (c) the Mutant Monsters authors and contributors (shcott21, Chumbanotz, Fuzs, tdstress).
 * Modified for Myriad Calamity, 2026-12-01. See NOTICE.md and LICENSE.
 */
package net.xuwu.myriadcalamity.mutant.world.entity.mutant;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.EventHooks;
import net.xuwu.myriadcalamity.mutant.MutantCombat;
import net.xuwu.myriadcalamity.mutant.world.entity.AnimatedEntity;
import net.xuwu.myriadcalamity.mutant.world.entity.EntityAnimation;
import net.xuwu.myriadcalamity.world.ZombossArena;

public abstract class AbstractMutantMonster extends Monster implements AnimatedEntity {
    private static final EntityDataAccessor<Long> ANIMATION = SynchedEntityData.defineId(AbstractMutantMonster.class, EntityDataSerializers.LONG);

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ANIMATION, 0L);
    }

    public void playTrackedAnimation(EntityAnimation animation) {
        if (level().isClientSide()) return;
        setAnimation(animation);
        setAnimationTick(0);
        entityData.set(ANIMATION, (level().getGameTime() << 8) | (animationIndex() + 1));
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (level().isClientSide() && key.equals(ANIMATION)) {
            long state = entityData.get(ANIMATION);
            applyAnimation((int) (state & 255) - 1, (int) Math.max(0, level().getGameTime() - (state >>> 8)));
        }
    }

    @Override
    public void setTarget(LivingEntity target) {
        super.setTarget(target != null && !MutantCombat.canHarm(this, target) ? null : target);
    }

    protected AbstractMutantMonster(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.getNavigation().setCanFloat(true);
        this.setPathfindingMalus(PathType.UNPASSABLE_RAIL, 0.0F);
        this.setPathfindingMalus(PathType.DAMAGING, 8.0F);
        this.setPathfindingMalus(PathType.POWDER_SNOW, 8.0F);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new GroundPathNavigation(this, level) {
            @Override
            protected PathFinder createPathFinder(int maxVisitedNodes) {
                this.nodeEvaluator = new WalkNodeEvaluator();
                this.nodeEvaluator.setCanPassDoors(true);
                return new PathFinder(this.nodeEvaluator, maxVisitedNodes) {
                    @Override
                    protected float distance(Node first, Node second) {
                        return first.distanceToXZ(second);
                    }
                };
            }
        };
    }

    @Override
    public float getPathfindingMalus(PathType nodeType) {
        if (nodeType == PathType.LEAVES && this.getTarget() != null) {
            return 0.0F;
        } else {
            return super.getPathfindingMalus(nodeType);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.isAlive() && this.getTarget() != null) {
            if (this.level() instanceof ServerLevel serverLevel && this.horizontalCollision
                    && !ZombossArena.inRealm(serverLevel) && EventHooks.canEntityGrief(serverLevel, this)) {
                boolean hasDestroyedBlock = false;
                AABB aabb = this.getBoundingBox().inflate(0.2D);

                for (BlockPos blockpos : BlockPos.betweenClosed(Mth.floor(aabb.minX), Mth.floor(aabb.minY),
                        Mth.floor(aabb.minZ), Mth.floor(aabb.maxX), Mth.floor(aabb.maxY), Mth.floor(aabb.maxZ)
                )) {
                    if (serverLevel.getBlockState(blockpos).getBlock() instanceof LeavesBlock) {
                        hasDestroyedBlock |= serverLevel.destroyBlock(blockpos, true, this);
                    }
                }

                if (!hasDestroyedBlock && this.onGround()) {
                    this.jumpFromGround();
                }
            }
        }
    }
}
