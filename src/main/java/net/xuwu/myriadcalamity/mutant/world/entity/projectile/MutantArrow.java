/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Derived from Mutant Monsters 1.21.1, commit 15e00d5b8cacfffeafc484a28743897ba03cec13.
 * Copyright (c) the Mutant Monsters authors and contributors (shcott21, Chumbanotz, Fuzs, tdstress).
 * Modified for Myriad Calamity, 2026-12-01. See NOTICE.md and LICENSE.
 */
package net.xuwu.myriadcalamity.mutant.world.entity.projectile;

import net.xuwu.myriadcalamity.MyriadCalamity;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraftforge.network.NetworkHooks;
import net.xuwu.myriadcalamity.mutant.MutantCombat;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;

public class MutantArrow extends Arrow {
    private static final EntityDataAccessor<Integer> CLONES = SynchedEntityData.defineId(MutantArrow.class, EntityDataSerializers.INT);

    public MutantArrow(EntityType<? extends MutantArrow> type, Level level) {
        super(type, level);
    }

    public MutantArrow(Level level, LivingEntity shooter) {
        this(MyriadCalamity.MUTANT_ARROW.get(), level);
        this.setPos(shooter.getX(), shooter.getEyeY() - (double) 0.1F, shooter.getZ());
        this.setNoGravity(true);
        this.setOwner(shooter);
        MutantCombat.linkToEncounter(shooter, this);
//        this.setBaseDamage(3.0 + this.random.nextInt(3));
        this.setCritArrow(true);
    }

    public void shoot(LivingEntity target, float velocity, float randomization) {
        Vec3 attackLocation = this.getAttackLocation(target, randomization);
        Vec3 attackVector = attackLocation.subtract(this.position());
        double horizontalDistance = attackVector.horizontalDistance();
        double x = attackVector.x;
        double y = attackVector.y;
        double z = attackVector.z;
        this.shoot(x, y, z, velocity, 0.0F);
        this.setYRot(180.0F + (float) Math.toDegrees(Math.atan2(x, z)));
        while (this.getYRot() > 360.0F) {
            this.setYRot(this.getYRot() - 360.0F);
        }
        this.setXRot((float) Math.toDegrees(Math.atan2(y, horizontalDistance)));
    }

    private Vec3 getAttackLocation(LivingEntity target, float randomization) {
        double x = target.getX() + (this.random.nextFloat() - 0.5F) * randomization * 2.0F;
        double y = target.getY(0.8) + (this.random.nextFloat() - 0.5F) * randomization * 2.0F;
        double z = target.getZ() + (this.random.nextFloat() - 0.5F) * randomization * 2.0F;
        return new Vec3(x, y, z);
    }

    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(CLONES, 1);
    }

    public int getClones() {
        return this.entityData.get(CLONES);
    }

    public void setClones(int clones) {
        this.entityData.set(CLONES, clones);
    }

    @Override
    public void tick() {
        float xRot = this.getXRot();
        float xRotO = this.xRotO;
        float yRot = this.getYRot();
        float yRotO = this.yRotO;
        super.tick();
        this.setXRot(xRot);
        this.xRotO = xRotO;
        this.setYRot(yRot);
        this.yRotO = yRotO;
        if (!this.isRemoved() && this.tickCount > 200) {
            this.discard();
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (result.getType() != HitResult.Type.MISS) {
            this.discard();
        }
    }

    @Override
    protected float getWaterInertia() {
        return 0.99F;
    }

    @Override
    protected void tickDespawn() {
        this.discard();
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return MutantCombat.canHarm(this, target) && super.canHitEntity(target);
    }

    @Nullable
    protected EntityHitResult findHitEntity(Vec3 startVec, Vec3 endVec) {
        return ProjectileUtil.getEntityHitResult(this.level(), this, startVec, endVec, this.getBoundingBox().expandTowards(this.getDeltaMovement()).inflate(1.0D), this::canHitEntity, 1.0F);
    }

    @Override
    protected void doPostHurtEffects(LivingEntity target) {
        super.doPostHurtEffects(target);
        if (!this.isSilent()) {
            this.level().playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.CROSSBOW_HIT, this.getSoundSource(), 1.0F, 1.2F / (this.random.nextFloat() * 0.2F + 0.9F));
        }
    }
}
