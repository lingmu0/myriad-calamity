package net.xuwu.myriadcalamity.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class DebugProjectile extends Projectile {
    private static final int MAX_LIFETIME = 160;
    private static final double MAX_RANGE = 180.0;
    private static final float HIT_MARGIN = .3F;
    // Vanilla spawn and movement packets clamp velocity to 3.9 blocks/tick per axis.
    private static final EntityDataAccessor<Vector3fc> FLIGHT = SynchedEntityData.defineId(DebugProjectile.class, EntityDataSerializers.VECTOR3);
    private Vec3 origin;
    private Vec3 launchVelocity;
    private float damage;

    public DebugProjectile(EntityType<? extends DebugProjectile> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(FLIGHT, new Vector3f());
    }

    public void launch(Player owner, float speed, float damage) {
        Vec3 look = owner.getLookAngle().normalize();
        origin = owner.getEyePosition().add(look.scale(.6));
        this.damage = damage;
        setOwner(owner);
        setPos(origin);
        launchVelocity = look.scale(speed);
        setDeltaMovement(launchVelocity);
        entityData.set(FLIGHT, launchVelocity.toVector3f());
    }

    public Vec3 flightVelocity() {
        Vector3fc velocity = entityData.get(FLIGHT);
        return new Vec3(velocity.x(), velocity.y(), velocity.z());
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return entity != getOwner() && entity.isAlive() && entity.isPickable() && !entity.isSpectator();
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 from = position();
        if (!(level() instanceof ServerLevel server)) {
            setPos(from.add(flightVelocity()));
            return;
        }
        if (origin == null || launchVelocity == null || launchVelocity.lengthSqr() <= 1.0E-12) {
            discard();
            return;
        }
        setDeltaMovement(launchVelocity);
        Vec3 velocity = getDeltaMovement();
        double remaining = MAX_RANGE - from.distanceTo(origin);
        boolean finalStep = remaining <= velocity.length();
        Vec3 to = from.add(finalStep ? velocity.normalize().scale(Math.max(0, remaining)) : velocity);
        var blockHit = server.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        boolean hitBlock = blockHit.getType() == HitResult.Type.BLOCK;
        Vec3 hitEnd = hitBlock ? blockHit.getLocation() : to;
        // ProjectileUtil clips entry faces, so check for a target already overlapping the muzzle first.
        var overlaps = server.getEntities(this, new AABB(from, from).inflate(HIT_MARGIN),
            target -> canHitEntity(target) && target.getBoundingBox().inflate(HIT_MARGIN).contains(from));
        if (!overlaps.isEmpty()) {
            hitEntity(server, overlaps.getFirst(), from);
            return;
        }
        var hit = ProjectileUtil.getEntityHitResult(server, this, from, hitEnd,
            getBoundingBox().expandTowards(hitEnd.subtract(from)).inflate(.35), this::canHitEntity, HIT_MARGIN);
        if (hit != null) {
            Entity target = hit.getEntity();
            Vec3 contact = target.getBoundingBox().inflate(HIT_MARGIN).clip(from, hitEnd).orElse(hitEnd);
            hitEntity(server, target, contact);
        } else if (hitBlock) {
            impact(server, hitEnd);
        } else {
            setPos(to);
            if (finalStep || tickCount >= MAX_LIFETIME) discard();
        }
    }

    private void hitEntity(ServerLevel level, Entity target, Vec3 contact) {
        target.hurtServer(level, damageSources().thrown(this, getOwner()), damage);
        impact(level, contact);
    }

    private void impact(ServerLevel level, Vec3 contact) {
        level.sendParticles(ParticleTypes.END_ROD, contact.x, contact.y, contact.z, 8, .12, .12, .12, .08);
        level.playSound(null, contact.x, contact.y, contact.z, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, .8F, 1.5F);
        discard();
    }
}
