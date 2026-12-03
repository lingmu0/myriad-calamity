/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Adapted from Mutant Monsters EntityUtil (1.21.1, commit 15e00d5b8cacfffeafc484a28743897ba03cec13).
 * Copyright (c) the Mutant Monsters authors and contributors (shcott21, Chumbanotz, Fuzs, tdstress).
 * Modified for Myriad Calamity, 2026-12-01. See NOTICE.md and LICENSE.
 */
package net.xuwu.myriadcalamity.mutant;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.entity.Zomboss;
import net.xuwu.myriadcalamity.world.ZombossArena;

public final class MutantCombat {
    private MutantCombat() {}

    public static boolean canHarm(Entity source, Entity target) { return !Zomboss.friendlySummonDamage(source, target); }
    public static void linkToEncounter(Entity owner, Entity effect) { Zomboss.copyEncounterOwner(owner, effect); }

    public static boolean waveInsideRoom(Level level, BlockPos pos) {
        return !ZombossArena.inRealm(level) || ZombossArena.ROOM.contains(Vec3.atBottomCenterOf(pos.above()));
    }

    public static DamageSource damage(Level level, ResourceKey<DamageType> type, Entity source) {
        return damage(level, type, source, source);
    }

    public static DamageSource damage(Level level, ResourceKey<DamageType> type, Entity direct, Entity owner) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type), direct, owner);
    }

    public static float getHeadAngle(LivingEntity entity, double x, double z) {
        return Mth.degreesDifferenceAbs((float) Math.toDegrees(Math.atan2(z, x)) + 90F, entity.yHeadRot);
    }

    public static void disableShield(LivingEntity entity, int ticks) {
        if (entity instanceof Player player && entity.isBlocking()) {
            player.getCooldowns().addCooldown(entity.getUseItem().getItem(), ticks);
            entity.stopUsingItem();
            entity.level().broadcastEntityEvent(entity, (byte) 30);
        }
    }

    public static void stunRavager(LivingEntity entity) {
        if (entity instanceof Ravager ravager && ravager.getStunnedTick() == 0) {
            ravager.handleEntityEvent((byte) 39);
            ravager.playSound(SoundEvents.RAVAGER_STUNNED, 1, 1);
            ravager.level().broadcastEntityEvent(ravager, (byte) 39);
        }
    }

    public static void sendPlayerVelocityPacket(Entity entity) {
        if (entity instanceof ServerPlayer player) player.connection.send(new ClientboundSetEntityMotionPacket(entity));
    }
}
