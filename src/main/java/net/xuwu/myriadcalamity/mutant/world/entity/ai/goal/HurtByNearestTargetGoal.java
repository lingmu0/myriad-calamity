/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Derived from Mutant Monsters 1.21.1, commit 15e00d5b8cacfffeafc484a28743897ba03cec13.
 * Copyright (c) the Mutant Monsters authors and contributors (shcott21, Chumbanotz, Fuzs, tdstress).
 * Modified for Myriad Calamity, 2026-12-01. See NOTICE.md and LICENSE.
 */
package net.xuwu.myriadcalamity.mutant.world.entity.ai.goal;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;

public class HurtByNearestTargetGoal extends HurtByTargetGoal {
    public HurtByNearestTargetGoal(PathfinderMob creatureIn, Class<?>... excludeReinforcementTypes) {
        super(creatureIn, excludeReinforcementTypes);
    }

    @Override
    public boolean canUse() {
        if (!super.canUse()) {
            LivingEntity lastTarget = this.mob.getLastHurtMob();
            if (lastTarget != null && this.mob.getLastHurtByMob() == null) {
                this.mob.setLastHurtByMob(lastTarget);
            }

            return false;
        } else {
            return true;
        }
    }

    @Override
    public boolean canContinueToUse() {
        if (!super.canContinueToUse()) {
            return false;
        } else {
            LivingEntity revengeTarget = this.mob.getLastHurtByMob();
            if (super.canUse() && revengeTarget != this.targetMob && this.mob.distanceToSqr(revengeTarget) < this.mob.distanceToSqr(this.targetMob)) {
                this.mob.setLastHurtMob(this.targetMob);
                return false;
            } else {
                return true;
            }
        }
    }

    @Override
    protected boolean canAttack(LivingEntity potentialTarget, TargetingConditions targetPredicate) {
        return (!(potentialTarget instanceof TamableAnimal) || !(this.mob instanceof TamableAnimal) || !((TamableAnimal) potentialTarget).isOwnedBy(((TamableAnimal) this.mob).getOwner())) && super.canAttack(potentialTarget, targetPredicate);
    }
}
