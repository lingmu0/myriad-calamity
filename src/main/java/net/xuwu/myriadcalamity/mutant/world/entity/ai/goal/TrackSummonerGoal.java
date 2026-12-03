/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Derived from Mutant Monsters 1.21.1, commit 15e00d5b8cacfffeafc484a28743897ba03cec13.
 * Copyright (c) the Mutant Monsters authors and contributors (shcott21, Chumbanotz, Fuzs, tdstress).
 * Modified for Myriad Calamity, 2026-12-01. See NOTICE.md and LICENSE.
 */
package net.xuwu.myriadcalamity.mutant.world.entity.ai.goal;

import net.xuwu.myriadcalamity.entity.MutantZombie;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Zombie;

public class TrackSummonerGoal extends Goal {
    private final Zombie zombie;
    private MutantZombie mutantZombie;

    public TrackSummonerGoal(Zombie zombie, MutantZombie mutantZombie) {
        this.zombie = zombie;
        this.mutantZombie = mutantZombie;
    }

    @Override
    public boolean canUse() {
        return this.mutantZombie != null && !this.mutantZombie.isRemoved() && this.mutantZombie.level() == this.zombie.level();
    }

    @Override
    public void tick() {
        if (this.zombie.getLastHurtByMob() == null && this.mutantZombie.getTarget() != null && this.zombie.getTarget() != this.mutantZombie.getTarget()) {
            this.zombie.setTarget(this.mutantZombie.getTarget());
        }

        this.zombie.restrictTo(this.mutantZombie.blockPosition(), this.zombie.getTarget() == null ? 8 : 16);
    }

    @Override
    public void stop() {
        this.mutantZombie = null;
        this.zombie.restrictTo(BlockPos.ZERO, -1);
    }
}
