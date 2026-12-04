package net.xuwu.myriadcalamity.entity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.config.MyriadConfig;
import net.xuwu.myriadcalamity.world.PixelFx;
import net.xuwu.myriadcalamity.world.PixelFx.Kind;
import net.xuwu.myriadcalamity.world.PixelFx.Mode;
import net.xuwu.myriadcalamity.world.ZombossArena;

import static net.xuwu.myriadcalamity.world.PixelFx.NATIVE;

/** The RV lobs into the target area. Elemental spheres retain their velocity except at the room's faces. */
public final class ZombossProjectile extends Entity {
    public static final float BALL_DIAMETER = 6.4F;
    public static final float RV_WIDTH = 3.8F, RV_HEIGHT = 2.5F;
    static final double RV_IMPACT_RADIUS = 5.5;
    private static final EntityDataAccessor<Boolean> FIRE = SynchedEntityData.defineId(ZombossProjectile.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> STRENGTH = SynchedEntityData.defineId(ZombossProjectile.class, EntityDataSerializers.FLOAT);

    private final Map<UUID, Integer> nextHit = new HashMap<>();
    private final InterpolationHandler interpolation = new InterpolationHandler(this, 2);
    private Zomboss boss;
    private boolean enteredRoom;
    private float roll, previousRoll;

    public ZombossProjectile(EntityType<? extends ZombossProjectile> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(FIRE, false);
        builder.define(STRENGTH, 1F);
    }

    public boolean isRv() { return getType() == MyriadCalamity.ZOMBOSS_RV.get(); }
    public boolean isFireBall() { return entityData.get(FIRE); }
    boolean isOwnedBy(Zomboss owner) { return boss == owner; }
    public float strength() { return entityData.get(STRENGTH); }
    public float roll(float partialTick) { return Mth.lerp(partialTick, previousRoll, roll); }

    @Override public InterpolationHandler getInterpolation() { return interpolation; }
    @Override public boolean isPickable() { return !isRemoved() && !isRv(); }
    @Override public boolean isAttackable() { return isPickable(); }
    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}
    @Override public boolean isInWall() { return false; }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        if (entityData == null || isRv()) return super.getDimensions(pose);
        return super.getDimensions(pose).scale(strength());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (key.equals(STRENGTH)) refreshDimensions();
    }

    void launchBall(Zomboss owner, Vec3 muzzle, Vec3 forward, boolean fire) {
        boss = owner;
        entityData.set(FIRE, fire);
        double radius = BALL_DIAMETER * .5;
        Vec3 center = ZombossArena.clamp(muzzle, radius, radius, radius);
        launch(center.subtract(0, radius, 0), ZombossBallMotion.launchVelocity(forward));
    }

    void launchRv(Zomboss owner, Vec3 from, Vec3 target) {
        boss = owner;
        enteredRoom = ZombossRvMotion.insideRoom(from);
        launch(from, ZombossRvMotion.launchVelocity(from, target));
    }

    private void launch(Vec3 pos, Vec3 velocity) {
        setDeltaMovement(velocity);
        snapTo(pos.x, pos.y, pos.z, yaw(velocity), 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            previousRoll = roll;
            Vec3 previousPosition = position();
            interpolation.interpolate();
            double moved = position().subtract(previousPosition).horizontalDistance();
            if (moved > 0 && getBbWidth() > 0) {
                roll += (float) Math.toDegrees(moved / (getBbWidth() * .5));
            }
            if (tickCount % 2 == 0) flightTrail(position().subtract(previousPosition));
            return;
        }
        if (!(level() instanceof ServerLevel level) || boss == null || !boss.isAlive() || boss.isDying() || !ZombossArena.inRealm(level)) {
            discard();
            return;
        }
        if (isRv()) tickRv(level);
        else tickBall(level);
    }

    private void flightTrail(Vec3 displacement) {
        Vec3 direction = displacement.lengthSqr() > 1.0E-6
            ? displacement.normalize() : Vec3.directionFromRotation(0, getYRot());
        Vec3 center = getBoundingBox().getCenter().subtract(direction.scale(getBbWidth() * .34))
            .add((random.nextDouble() - .5) * 1.2, (random.nextDouble() - .5) * .8, (random.nextDouble() - .5) * 1.2);
        Vec3 drift = direction.scale(-.08).add(0, .08, 0);
        if (isRv()) {
            PixelFx.spawnLocal(Kind.SMOKE_PUFF, Mode.BILLBOARD, center, drift, .9F, 2.3F, 22, NATIVE, false);
            PixelFx.spawnLocal(Kind.FIRE_BURST, Mode.BILLBOARD, center, drift, .8F, 1.5F, 12, NATIVE, true);
            PixelFx.spawnLocal(Kind.ELECTRIC_SPARK, Mode.BILLBOARD, center.add(0, .35, 0), drift.add(.10, .04, 0),
                .45F, .85F, 9, NATIVE, true);
        } else {
            PixelFx.spawnLocal(ballFx(), Mode.BILLBOARD, center, drift, strength() * 1.2F, strength() * 1.8F,
                12, NATIVE, true);
        }
    }

    private void tickRv(ServerLevel level) {
        Vec3 velocity = getDeltaMovement();
        Vec3 from = position();
        ZombossRvMotion.Step step = ZombossRvMotion.advance(from, velocity, enteredRoom);
        Vec3 to = step.position();
        AABB swept = getBoundingBox().expandTowards(to.subtract(from));
        Vec3 center = from.add(0, getBbHeight() * .5, 0);
        Vec3 end = to.add(0, getBbHeight() * .5, 0);
        boolean impact = step.impact() || tickCount >= 65;
        double earliest = center.distanceToSqr(end);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, swept, boss::canHit)) {
            AABB inflated = victim.getBoundingBox().inflate(getBbWidth() * .5, getBbHeight() * .5, getBbWidth() * .5);
            Vec3 contact = inflated.contains(center) ? center : inflated.clip(center, end).orElse(null);
            if (contact != null && center.distanceToSqr(contact) <= earliest) {
                earliest = center.distanceToSqr(contact);
                to = contact.subtract(0, getBbHeight() * .5, 0);
                impact = true;
            }
        }
        setPos(to);
        if (!enteredRoom && ZombossRvMotion.insideRoom(to)) {
            enteredRoom = true;
            Vec3 crossing = ZombossRvMotion.northWallCrossing(from, to);
            if (crossing != null) {
                Vec3 breach = crossing.add(0, RV_HEIGHT * .5, 0);
                PixelFx.wallRift(level, breach, new Vec3(0, 0, 1), 5.7F, 24);
                PixelFx.burst(level, Kind.SMOKE_PUFF, breach.add(0, 0, .5), 9, 1.3, .75, .11, .75F, 1.4F, 23, NATIVE, false);
            }
        }
        if (impact) {
            crashRv(level);
        } else {
            setDeltaMovement(velocity.add(0, -ZombossRvMotion.GRAVITY, 0));
        }
    }

    private void crashRv(ServerLevel level) {
        playSound(MyriadCalamity.ZOMBOSS_RV_CRASH.get(), 2.8F, .96F);
        if (boss != null) boss.triggerCameraShake(level, true);
        Vec3 center = getBoundingBox().getCenter();
        PixelFx.emit(level, Kind.EXPLOSION, center, Vec3.ZERO, 5.5F, 6.4F, 19, NATIVE, true);
        PixelFx.burst(level, Kind.EXPLOSION, center, 4, 2.5, .9, .03, 2.5F, 3.6F, 15, NATIVE, true);
        PixelFx.burst(level, Kind.FIRE_BURST, center, 10, 2.1, 1, .2, .9F, 1.9F, 17, NATIVE, true);
        PixelFx.burst(level, Kind.SMOKE_PUFF, center, 12, 2.4, .8, .13, .85F, 2.1F, 27, NATIVE, false);
        PixelFx.groundRing(level, Kind.SHOCKWAVE_RING, new Vec3(center.x, ZombossArena.FLOOR, center.z),
            1F, (float) RV_IMPACT_RADIUS, 16, 0xFF7E20, true);
        double radiusSquared = RV_IMPACT_RADIUS * RV_IMPACT_RADIUS;
        DamageSource source = damageSources().source(DamageTypes.MOB_PROJECTILE, this, boss);
        float damage = MyriadConfig.scaleZombossDamage(16.0F);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(RV_IMPACT_RADIUS), boss::canHit)) {
            if (victim.getBoundingBox().distanceToSqr(center) <= radiusSquared) Zomboss.impact(victim, center, source, damage, 1.35);
        }
        discard();
    }

    private void tickBall(ServerLevel level) {
        double radius = getBbWidth() * .5;
        Vec3 from = getBoundingBox().getCenter();
        Vec3 velocity = getDeltaMovement();
        ZombossBallMotion step = ZombossBallMotion.advance(from, velocity, radius);
        Vec3 to = step.center();
        setPos(to.subtract(0, radius, 0));
        setDeltaMovement(step.velocity());
        for (ZombossProjectile other : level.getEntitiesOfClass(ZombossProjectile.class, ZombossArena.ROOM,
                ball -> ball != this && ball.isAlive() && !ball.isRv() && ball.isOwnedBy(boss) && ball.isFireBall() != isFireBall())) {
            Vec3 center = other.getBoundingBox().getCenter();
            if (step.intersectsSphere(center, radius, other.getBbWidth() * .5)) {
                iceFireExplosion(level, to.lerp(center, .5), other);
                return;
            }
        }
        if (step.bounced()) {
            setYRot(yaw(step.velocity()));
            playSound(MyriadCalamity.ZOMBOSS_BALL_BOUNCE.get(), 1.25F, isFireBall() ? .9F : 1.12F);
            Vec3 reflection = step.velocity().subtract(velocity);
            Vec3 contact = to.subtract(reflection.normalize().scale(radius * .8));
            PixelFx.burst(level, ballFx(), contact, 8, radius * .55, radius * .55, .15, .7F, 1.35F, 11, NATIVE, true);
        }
        DamageSource elemental = damageSources().source(isFireBall() ? DamageTypes.IN_FIRE : DamageTypes.FREEZE, this, boss);
        DamageSource physical = damageSources().source(DamageTypes.MOB_PROJECTILE, this, boss);
        float elementalDamage = MyriadConfig.scaleZombossDamage(8.0F) * strength();
        float physicalDamage = MyriadConfig.scaleZombossDamage(6.0F) * strength();
        AABB swept = new AABB(from, to);
        for (Vec3 point : step.path()) swept = swept.minmax(new AABB(point, point));
        swept = swept.inflate(radius);
        nextHit.values().removeIf(until -> tickCount >= until);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, swept, boss::canHit)) {
            if (nextHit.containsKey(victim.getUUID()) || !step.intersects(victim.getBoundingBox(), radius)) continue;
            nextHit.put(victim.getUUID(), tickCount + 16);
            victim.invulnerableTime = 0;
            boolean hitElemental = Zomboss.impact(victim, to, elemental, elementalDamage, .75);
            if (hitElemental) {
                if (isFireBall()) victim.igniteForSeconds(2);
                else victim.setTicksFrozen(Math.max(victim.getTicksFrozen(), 100));
            }
            if (victim.isAlive()) {
                victim.invulnerableTime = 0;
                if (hitElemental) victim.hurtServer(level, physical, physicalDamage);
                else Zomboss.impact(victim, to, physical, physicalDamage, .75);
            }
        }
    }

    private void iceFireExplosion(ServerLevel level, Vec3 center, ZombossProjectile other) {
        other.discard();
        discard();
        boss.triggerCameraShake(level, true);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(), getSoundSource(), 3.2F, .72F);
        level.playSound(null, center.x, center.y, center.z, MyriadCalamity.ZOMBOSS_RV_CRASH.get(), getSoundSource(), 2.8F, .85F);
        level.playSound(null, center.x, center.y, center.z, MyriadCalamity.ZOMBOSS_BALL_COUNTER.get(), getSoundSource(), 2.6F, .9F);
        PixelFx.emit(level, Kind.EXPLOSION, center, Vec3.ZERO, 8.5F, 12.5F, 22, NATIVE, true);
        PixelFx.emit(level, Kind.STEAM_CLASH, center, new Vec3(0, .06, 0), 7.5F, 12.0F, 24, NATIVE, true);
        PixelFx.burst(level, Kind.FIRE_BURST, center, 14, 2.6, 1.4, .24, .95F, 2F, 17, NATIVE, true);
        PixelFx.burst(level, Kind.ICE_SHATTER, center, 14, 2.6, 1.4, .24, .95F, 2F, 17, NATIVE, true);
        PixelFx.burst(level, Kind.ELECTRIC_SPARK, center, 5, 2.5, 1.5, .20, .55F, 1.3F, 14, NATIVE, true);
        PixelFx.burst(level, Kind.SMOKE_PUFF, center, 5, 2.7, 1.1, .13, .85F, 2.1F, 27, NATIVE, false);
        emitIceFireEruptions(level);

        DamageSource blast = damageSources().explosion(this, boss);
        DamageSource fire = damageSources().source(DamageTypes.IN_FIRE, this, boss);
        DamageSource ice = damageSources().source(DamageTypes.FREEZE, this, boss);
        float blastDamage = MyriadConfig.scaleZombossDamage(8.0F);
        float fireDamage = MyriadConfig.scaleZombossDamage(6.0F);
        float iceDamage = MyriadConfig.scaleZombossDamage(6.0F);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, ZombossArena.ROOM.inflate(.5),
                target -> boss.canHit(target) && ZombossCombat.iceFireExplosionHits(target.position()))) {
            victim.invulnerableTime = 0;
            Zomboss.impact(victim, center, blast, blastDamage, 1.25);
            if (victim.isAlive()) {
                victim.invulnerableTime = 0;
                if (victim.hurtServer(level, fire, fireDamage)) victim.igniteForSeconds(3);
            }
            if (victim.isAlive()) {
                victim.invulnerableTime = 0;
                if (victim.hurtServer(level, ice, iceDamage)) victim.setTicksFrozen(Math.max(victim.getTicksFrozen(), 140));
            }
        }
    }

    private static void emitIceFireEruptions(ServerLevel level) {
        int[] columnsX = {-15, -5, 5, 15};
        int[] columnsZ = {-11, 0, 11};
        double[] heights = {1.8, 6.2, 10.6};
        Kind[] eruptions = {Kind.FIRE_BURST, Kind.ICE_SHATTER, Kind.EXPLOSION, Kind.STEAM_CLASH};
        // Three effects per eruption point yield 108 effects across the room and 148 with the central blast.
        for (int x = 0; x < columnsX.length; x++) {
            for (int z = 0; z < columnsZ.length; z++) {
                Vec3 outward = new Vec3(columnsX[x], 0, columnsZ[z]).normalize();
                for (int tier = 0; tier < heights.length; tier++) {
                    Vec3 point = new Vec3(columnsX[x], ZombossArena.FLOOR + heights[tier], columnsZ[z]);
                    Kind eruption = eruptions[(x + z + tier) % eruptions.length];
                    PixelFx.emit(level, eruption, point, outward.scale(.10).add(0, .12, 0), 2.1F, 4.0F, 19, NATIVE, true);
                    PixelFx.emit(level, Kind.ELECTRIC_SPARK, point, outward.scale(.22).add(0, .26, 0),
                        .65F, 1.45F, 14, NATIVE, true);
                    PixelFx.emit(level, Kind.SMOKE_PUFF, point.add(0, .45, 0), outward.scale(.14).add(0, .09, 0),
                        1.0F, 3.4F, 27, NATIVE, false);
                }
            }
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource damage, float amount) {
        if (!isPickable()) return false;
        Entity direct = damage.getDirectEntity();
        // Snowballs normally deal zero damage and a flaming arrow still reports an arrow source.
        // Convert these delivered hits into their vanilla elemental damage types for this target.
        if (direct instanceof Snowball && !damage.is(DamageTypeTags.IS_FREEZING) && !damage.is(DamageTypeTags.IS_FIRE)) {
            damage = damageSources().source(DamageTypes.FREEZE, direct, damage.getEntity());
            amount = 2.5F;
        } else if (!damage.is(DamageTypeTags.IS_FIRE) && !damage.is(DamageTypeTags.IS_FREEZING)
                && (direct instanceof AbstractArrow arrow && arrow.isOnFire() || hasFireAspect(damage))) {
            damage = damageSources().source(DamageTypes.IN_FIRE, direct, damage.getEntity());
        }
        if (!damage.is(isFireBall() ? DamageTypeTags.IS_FREEZING : DamageTypeTags.IS_FIRE)
                || !(amount > 0) || !Float.isFinite(amount)) return false;
        Vec3 center = getBoundingBox().getCenter();
        PixelFx.emit(level, Kind.STEAM_CLASH, center, new Vec3(0, .06, 0), 3F, 4.8F, 16, NATIVE, true);
        PixelFx.burst(level, Kind.ELECTRIC_SPARK, center, 7, .9, .8, .15, .55F, 1.1F, 10, NATIVE, true);
        PixelFx.burst(level, Kind.SMOKE_PUFF, center, 5, .7, .65, .09, .65F, 1.25F, 18, NATIVE, false);
        float residual = ZombossBallMotion.weakenedStrength(strength(), amount);
        if (residual == 0) burst(level);
        else {
            entityData.set(STRENGTH, residual);
            playSound(MyriadCalamity.ZOMBOSS_BALL_COUNTER.get(), 1.6F, isFireBall() ? 1.0F : 1.2F);
        }
        return true;
    }

    private boolean hasFireAspect(DamageSource source) {
        if (!(source.getDirectEntity() instanceof LivingEntity attacker)
                || !(source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK))) return false;
        var fireAspect = registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FIRE_ASPECT);
        return EnchantmentHelper.getItemEnchantmentLevel(fireAspect, attacker.getWeaponItem()) > 0;
    }

    private Kind ballFx() { return isFireBall() ? Kind.FIRE_BURST : Kind.ICE_SHATTER; }

    private void burst(ServerLevel level) {
        Vec3 center = getBoundingBox().getCenter();
        PixelFx.emit(level, ballFx(), center, Vec3.ZERO, 5.2F, 7.2F, 17, NATIVE, true);
        PixelFx.burst(level, ballFx(), center, 11, 1.25, 1.2, .22, .8F, 1.7F, 13, NATIVE, true);
        PixelFx.groundRing(level, Kind.SHOCKWAVE_RING, new Vec3(center.x, ZombossArena.FLOOR, center.z),
            1F, 6.1F, 16, isFireBall() ? 0xFF7824 : 0x72E4FF, true);
        playSound(MyriadCalamity.ZOMBOSS_BALL_COUNTER.get(), 2.0F, isFireBall() ? .85F : 1.05F);
        discard();
    }

    private static float yaw(Vec3 motion) { return (float) Math.toDegrees(Mth.atan2(-motion.x, motion.z)); }
}
