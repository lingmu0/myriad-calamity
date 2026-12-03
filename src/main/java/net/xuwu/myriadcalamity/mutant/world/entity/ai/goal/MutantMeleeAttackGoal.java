/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Derived from Mutant Monsters 1.21.1, commit 15e00d5b8cacfffeafc484a28743897ba03cec13.
 * Copyright (c) the Mutant Monsters authors and contributors (shcott21, Chumbanotz, Fuzs, tdstress).
 * Modified for Myriad Calamity, 2026-12-01. See NOTICE.md and LICENSE.
 */
package net.xuwu.myriadcalamity.mutant.world.entity.ai.goal;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;

public class MutantMeleeAttackGoal extends MeleeAttackGoal {
    protected int maxAttackTick = 20;
    protected final double moveSpeed;
    protected int ticksUntilNextPathRecalculation;
    protected int attackTick;

    public MutantMeleeAttackGoal(PathfinderMob creatureEntity, double moveSpeed) {
        super(creatureEntity, moveSpeed, true);
        this.moveSpeed = moveSpeed;
    }

    @Override
    public boolean canUse() {
        LivingEntity livingentity = this.mob.getTarget();
        if (livingentity == null) {
            return false;
        } else if (!livingentity.isAlive()) {
            this.mob.setTarget(null);
            return false;
        } else {
            return true;
        }
    }

    @Override
    public void start() {
        this.mob.setAggressive(true);
        this.ticksUntilNextPathRecalculation = 0;
    }

    @Override
    public void tick() {
        LivingEntity livingentity = this.mob.getTarget();
        if (livingentity != null) {
            this.mob.getLookControl().setLookAt(livingentity, 30.0F, 30.0F);
            if (--this.ticksUntilNextPathRecalculation <= 0) {
                this.ticksUntilNextPathRecalculation = 4 + this.mob.getRandom().nextInt(7);
                this.mob.getNavigation().moveTo(livingentity, this.moveSpeed);
            }

            this.attackTick = Math.max(this.attackTick - 1, 0);
            this.checkAndPerformAttack(livingentity, this.mob.distanceToSqr(livingentity));
        }
    }

    @Override
    protected void resetAttackCooldown() {
        this.attackTick = this.maxAttackTick;
    }

    @Override
    protected boolean isTimeToAttack() {
        return this.attackTick <= 0;
    }

    @Override
    protected void checkAndPerformAttack(LivingEntity target, double distanceSquared) {
        if ((distanceSquared <= this.getAttackReachSqr(target) || this.mob.getBoundingBox().intersects(target.getBoundingBox()))
                && this.isTimeToAttack() && this.mob.getSensing().hasLineOfSight(target)) {
            this.resetAttackCooldown();
            this.mob.swing(InteractionHand.MAIN_HAND);
            this.mob.doHurtTarget(target);
        }
    }

    @Override
    public void stop() {
        this.mob.getNavigation().stop();
        if (this.mob.getTarget() == null) {
            this.mob.setAggressive(false);
        }
    }

    public MutantMeleeAttackGoal setMaxAttackTick(int max) {
        this.maxAttackTick = max;
        return this;
    }
}
