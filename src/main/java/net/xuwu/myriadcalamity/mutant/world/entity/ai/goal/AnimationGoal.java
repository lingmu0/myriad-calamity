/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Derived from Mutant Monsters 1.21.1, commit 15e00d5b8cacfffeafc484a28743897ba03cec13.
 * Copyright (c) the Mutant Monsters authors and contributors (shcott21, Chumbanotz, Fuzs, tdstress).
 * Modified for Myriad Calamity, 2026-12-01. See NOTICE.md and LICENSE.
 */
package net.xuwu.myriadcalamity.mutant.world.entity.ai.goal;

import net.xuwu.myriadcalamity.mutant.world.entity.EntityAnimation;
import net.xuwu.myriadcalamity.mutant.world.entity.AnimatedEntity;
import net.xuwu.myriadcalamity.mutant.world.entity.mutant.AbstractMutantMonster;
import net.minecraft.world.entity.ai.goal.Goal;

public abstract class AnimationGoal<T extends AbstractMutantMonster> extends Goal {
    protected final T mob;

    public AnimationGoal(T mob) {
        this.mob = mob;
    }

    @Override
    public boolean isInterruptable() {
        return false;
    }

    protected abstract EntityAnimation getAnimation();

    @Override
    public boolean canUse() {
        return this.mob.getAnimation() == this.getAnimation();
    }

    @Override
    public void start() {
        AnimatedEntity.playAnimation(this.mob, this.getAnimation());
    }

    @Override
    public boolean canContinueToUse() {
        return this.mob.getAnimation() == this.getAnimation() && this.mob.getAnimationTick() < this.getAnimation().duration();
    }

    @Override
    public void stop() {
        AnimatedEntity.playAnimation(this.mob, EntityAnimation.NONE);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }
}
