/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Derived from Mutant Monsters 1.21.1, commit 15e00d5b8cacfffeafc484a28743897ba03cec13.
 * Copyright (c) the Mutant Monsters authors and contributors (shcott21, Chumbanotz, Fuzs, tdstress).
 * Modified for Myriad Calamity, 2026-12-01. See NOTICE.md and LICENSE.
 */
package net.xuwu.myriadcalamity.mutant.world.entity;

import net.minecraft.util.Mth;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.xuwu.myriadcalamity.mutant.world.entity.mutant.AbstractMutantMonster;

public interface AnimatedEntity extends IEntityAdditionalSpawnData {
    EntityAnimation getAnimation();
    void setAnimation(EntityAnimation animation);
    EntityAnimation[] getAnimations();
    int getAnimationTick();
    void setAnimationTick(int tick);

    default boolean isAnimationPlaying() { return getAnimation() != EntityAnimation.NONE; }

    default int animationIndex() {
        EntityAnimation[] animations = getAnimations();
        for (int i = 0; i < animations.length; i++) {
            if (animations[i] == getAnimation()) return i;
        }
        return -1;
    }

    default void applyAnimation(int index, int tick) {
        EntityAnimation[] animations = getAnimations();
        EntityAnimation animation = index >= 0 && index < animations.length ? animations[index] : EntityAnimation.NONE;
        setAnimation(animation);
        setAnimationTick(Mth.clamp(tick, 0, animation.duration()));
    }

    @Override
    default void writeSpawnData(FriendlyByteBuf buffer) {
        buffer.writeInt(animationIndex());
        buffer.writeVarInt(getAnimationTick());
    }

    @Override
    default void readSpawnData(FriendlyByteBuf buffer) { applyAnimation(buffer.readInt(), buffer.readVarInt()); }

    static void playAnimation(AbstractMutantMonster entity, EntityAnimation animation) {
        entity.playTrackedAnimation(animation);
    }
}
