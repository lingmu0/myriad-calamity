package net.xuwu.myriadcalamity.entity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.config.MyriadConfig;
import net.xuwu.myriadcalamity.mutant.MutantCombat;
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
    private Zomboss boss;
    private boolean enteredRoom;
    private Vec3 lerpPosition;
    private int lerpSteps;
    private float roll, previousRoll;

    public ZombossProjectile(EntityType<? extends ZombossProjectile> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(FIRE, false);
        this.entityData.define(STRENGTH, 1F);
    }

    public boolean isRv() { return getType() == MyriadCalamity.ZOMBOSS_RV.get(); }
    public boolean isFireBall() { return entityData.get(FIRE); }
    boolean isElementalBallOf(Zomboss owner) { return boss == owner && !isRv() && isAlive(); }
    public float strength() { return entityData.get(STRENGTH); }
    public float roll(float partialTick) { return Mth.lerp(partialTick, previousRoll, roll); }

    @Override public boolean isPickable() { return !isRemoved() && !isRv(); }
    @Override public boolean isAttackable() { return isPickable(); }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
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
        moveTo(pos.x, pos.y, pos.z, yaw(velocity), 0);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        lerpPosition = new Vec3(x, y, z);
        lerpSteps = 2;
        setYRot(yaw);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            previousRoll = roll;
            Vec3 previousPosition = position();
            if (lerpSteps > 0) {
                Vec3 next = previousPosition.lerp(lerpPosition, 1.0 / lerpSteps--);
                roll += (float) Math.toDegrees(next.subtract(previousPosition).horizontalDistance() / (getBbWidth() * .5));
                setPos(next);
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
        DamageSource source = MutantCombat.damage(level(), DamageTypes.MOB_PROJECTILE, this, boss);
        float damage = MyriadConfig.scaleZombossDamage(16F);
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
        AABB swept = new AABB(from, to);
        for (Vec3 point : step.path()) swept = swept.minmax(new AABB(point, point));
        swept = swept.inflate(radius + 1.0E-6);
        boolean fire = isFireBall();
        for (ZombossProjectile other : level.getEntitiesOfClass(ZombossProjectile.class, swept,
                projectile -> projectile.isElementalBallOf(boss) && projectile.isFireBall() != fire)) {
            Vec3 otherCenter = other.getBoundingBox().getCenter();
            if (step.intersectsSphere(otherCenter, radius, other.getBbWidth() * .5)) {
                discard();
                other.discard();
                iceFireExplosion(level, to, other);
                return;
            }
        }
        setPos(to.subtract(0, radius, 0));
        setDeltaMovement(step.velocity());
        if (step.bounced()) {
            setYRot(yaw(step.velocity()));
            playSound(MyriadCalamity.ZOMBOSS_BALL_BOUNCE.get(), 1.25F, isFireBall() ? .9F : 1.12F);
            Vec3 reflection = step.velocity().subtract(velocity);
            Vec3 contact = to.subtract(reflection.normalize().scale(radius * .8));
            PixelFx.burst(level, ballFx(), contact, 8, radius * .55, radius * .55, .15, .7F, 1.35F, 11, NATIVE, true);
        }
        DamageSource elemSource = MutantCombat.damage(level, fire ? DamageTypes.IN_FIRE : DamageTypes.FREEZE, this, boss);
        DamageSource physSource = MutantCombat.damage(level, DamageTypes.MOB_PROJECTILE, this, boss);
        float elemDamage = MyriadConfig.scaleZombossDamage(8.0F) * strength();
        float physDamage = MyriadConfig.scaleZombossDamage(6.0F) * strength();
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, swept, boss::canHit)) {
            if (tickCount < nextHit.getOrDefault(victim.getUUID(), 0) || !step.intersects(victim.getBoundingBox(), radius)) continue;
            nextHit.put(victim.getUUID(), tickCount + 16);
            victim.invulnerableTime = 0;
            boolean elementalHit = Zomboss.impact(victim, to, elemSource, elemDamage, .75);
            if (elementalHit) {
                if (fire) victim.setSecondsOnFire(2);
                else victim.setTicksFrozen(Math.max(victim.getTicksFrozen(), 100));
            }
            if (victim.isAlive()) {
                victim.invulnerableTime = 0;
                if (elementalHit) victim.hurt(physSource, physDamage);
                else Zomboss.impact(victim, to, physSource, physDamage, .75);
            }
        }
    }

    private void iceFireExplosion(ServerLevel level, Vec3 ballCenter, ZombossProjectile other) {
        Vec3 center = ballCenter.lerp(other.getBoundingBox().getCenter(), .5);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, getSoundSource(), 4F, .72F);
        level.playSound(null, center.x, center.y, center.z, MyriadCalamity.ZOMBOSS_RV_CRASH.get(), getSoundSource(), 3F, .85F);
        level.playSound(null, center.x, center.y, center.z, MyriadCalamity.ZOMBOSS_BALL_COUNTER.get(), getSoundSource(), 2.8F, 1.12F);
        boss.triggerCameraShake(level, true);
        PixelFx.emit(level, Kind.EXPLOSION, center, Vec3.ZERO, 8F, 14F, 22, NATIVE, true);
        PixelFx.emit(level, Kind.STEAM_CLASH, center, new Vec3(0, .07, 0), 7F, 13F, 26, NATIVE, true);
        PixelFx.burst(level, Kind.FIRE_BURST, center, 8, 5, 2.2, .32, 1.1F, 2.8F, 20, NATIVE, true);
        PixelFx.burst(level, Kind.ICE_SHATTER, center, 8, 5, 2.2, .32, 1.1F, 2.8F, 20, NATIVE, true);
        PixelFx.burst(level, Kind.ELECTRIC_SPARK, center, 6, 4.3, 2, .3, .7F, 1.5F, 15, NATIVE, true);
        PixelFx.burst(level, Kind.SMOKE_PUFF, center, 6, 5.5, 2.4, .16, 1.1F, 3.4F, 32, NATIVE, false);
        iceFireRoomBursts(level);

        DamageSource blast = damageSources().explosion(this, boss);
        DamageSource fire = MutantCombat.damage(level, DamageTypes.IN_FIRE, this, boss);
        DamageSource freeze = MutantCombat.damage(level, DamageTypes.FREEZE, this, boss);
        float blastDamage = MyriadConfig.scaleZombossDamage(8F);
        float elementalDamage = MyriadConfig.scaleZombossDamage(6F);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, ZombossArena.ROOM.inflate(.5),
                target -> boss.canHit(target) && ZombossCombat.iceFireExplosionHits(target.position()))) {
            victim.invulnerableTime = 0;
            Zomboss.impact(victim, center, blast, blastDamage, 1.25);
            if (!victim.isAlive()) continue;
            victim.invulnerableTime = 0;
            if (victim.hurt(fire, elementalDamage)) victim.setSecondsOnFire(3);
            if (!victim.isAlive()) continue;
            victim.invulnerableTime = 0;
            if (victim.hurt(freeze, elementalDamage)) victim.setTicksFrozen(Math.max(victim.getTicksFrozen(), 140));
        }
    }

    private static void iceFireRoomBursts(ServerLevel level) {
        int[] xPositions = {-15, -5, 5, 15};
        int[] zPositions = {-11, 0, 11};
        double[] heights = {1.8, 6.2, 10.6};
        for (int x = 0; x < xPositions.length; x++) {
            for (int z = 0; z < zPositions.length; z++) {
                for (int h = 0; h < heights.length; h++) {
                    boolean fire = (x + z + h) % 2 == 0;
                    Vec3 origin = new Vec3(xPositions[x], ZombossArena.FLOOR + heights[h], zPositions[z]);
                    PixelFx.emit(level, fire ? Kind.FIRE_BURST : Kind.ICE_SHATTER, origin,
                        new Vec3(0, .14, 0), 3.4F, 6.8F, 22, NATIVE, true);
                    PixelFx.emit(level, fire ? Kind.EXPLOSION : Kind.STEAM_CLASH, origin,
                        Vec3.ZERO, 2.6F, 5.8F, 25, NATIVE, true);
                    PixelFx.burst(level, fire ? Kind.ELECTRIC_SPARK : Kind.SMOKE_PUFF, origin,
                        1, 2.4, 1.2, .18, 1.2F, 2.6F, 24, NATIVE, fire);
                }
            }
        }
    }

    @Override
    public boolean hurt(DamageSource damage, float amount) {
        if (!(level() instanceof ServerLevel level) || !isPickable()) return false;
        Entity direct = damage.getDirectEntity();
        // Snowballs normally deal zero damage and a flaming arrow still reports an arrow source.
        // Convert these delivered hits into their vanilla elemental damage types for this target.
        if (direct instanceof Snowball && !damage.is(DamageTypeTags.IS_FREEZING) && !damage.is(DamageTypeTags.IS_FIRE)) {
            damage = MutantCombat.damage(level(), DamageTypes.FREEZE, direct, damage.getEntity());
            amount = 2.5F;
        } else if (!damage.is(DamageTypeTags.IS_FIRE) && !damage.is(DamageTypeTags.IS_FREEZING)
                && (direct instanceof AbstractArrow arrow && arrow.isOnFire() || hasFireAspect(damage))) {
            damage = MutantCombat.damage(level(), DamageTypes.IN_FIRE, direct, damage.getEntity());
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
        return EnchantmentHelper.getItemEnchantmentLevel(Enchantments.FIRE_ASPECT, attacker.getMainHandItem()) > 0;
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
