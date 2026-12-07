package net.xuwu.myriadcalamity.entity;

import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.effect.LunarDrowsinessEffect;
import org.joml.Vector3f;

/**
 * Celestial Gestalt spirit entity covering all 4 DST variants:
 * - VARIANT_NORMAL_SLEEP (0): 0 HP dmg, inflicts Lunar Drowsiness stack (blocked cleanly by Shield!)
 * - VARIANT_SMALL_GUARD  (1): Phase 2 V-wedge rapid dart dealing lunar magic damage
 * - VARIANT_LARGE_GUARD  (2): Phase 3 Ritual Storm heavy Greater Gestalt Guard
 * - VARIANT_CROWN_ALLY   (3): Player's Enlightened Crown ally mini-gestalt (6.0 armor-piercing lunar magic dmg — works on mobs AND players!)
 *
 * Uses mirrored client+server velocity integration with a smooth 5-tick ease-in lunge ramp and soft
 * `lerpTo` drift correction so lunges glide at native 120+ FPS with zero packet-step stutter!
 */
public final class CelestialGestaltEntity extends Entity {
    public static final int VARIANT_NORMAL_SLEEP = 0;
    public static final int VARIANT_SMALL_GUARD = 1;
    public static final int VARIANT_LARGE_GUARD = 2;
    public static final int VARIANT_CROWN_ALLY = 3;

    public static final int TRAIL_CAPACITY = 9;

    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(CelestialGestaltEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_WINDUP = SynchedEntityData.defineId(CelestialGestaltEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> DATA_SPAWN_TICK = SynchedEntityData.defineId(CelestialGestaltEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Vector3f> DATA_DASH_DIR = SynchedEntityData.defineId(CelestialGestaltEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> DATA_DASH_SPEED = SynchedEntityData.defineId(CelestialGestaltEntity.class, EntityDataSerializers.FLOAT);

    @Nullable private UUID ownerUuid;
    @Nullable private UUID focusTargetUuid;
    private Vec3 dashDir = new Vec3(0, 0, 1);
    private float damage;
    private int windupTicks = 12;
    private int maxAgeTicks = 44;

    // Client-side smooth position history for curving ectoplasm comet ribbon
    private final Vec3[] trailPoints = new Vec3[TRAIL_CAPACITY];
    private int trailCount = 0;

    public CelestialGestaltEntity(EntityType<? extends CelestialGestaltEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
        entityData.set(DATA_SPAWN_TICK, level.getGameTime());
    }

    public static CelestialGestaltEntity create(Level level, double x, double y, double z, Vec3 dir,
                                                int variant, @Nullable LivingEntity owner, float damage) {
        CelestialGestaltEntity g = new CelestialGestaltEntity(MyriadCalamity.CELESTIAL_GESTALT.get(), level);
        g.setPos(x, y, z);
        g.xo = x;
        g.yo = y;
        g.zo = z;
        Vec3 norm = dir.lengthSqr() > 1.0E-5 ? dir.normalize() : new Vec3(0, 0, 1);
        g.setDashDirection(norm);
        g.entityData.set(DATA_VARIANT, variant);
        g.entityData.set(DATA_SPAWN_TICK, level.getGameTime());
        g.entityData.set(DATA_DASH_SPEED, baseSpeedForVariant(variant));
        g.ownerUuid = owner != null ? owner.getUUID() : null;
        g.damage = damage;
        g.windupTicks = switch (variant) {
            case VARIANT_CROWN_ALLY -> 4;
            case VARIANT_SMALL_GUARD -> 10;
            default -> 14;
        };
        g.entityData.set(DATA_WINDUP, g.windupTicks);
        g.maxAgeTicks = variant == VARIANT_CROWN_ALLY ? 30 : 50;
        return g;
    }

    private static float baseSpeedForVariant(int variant) {
        return switch (variant) {
            case VARIANT_CROWN_ALLY -> 0.96F;
            case VARIANT_SMALL_GUARD -> 0.86F;
            case VARIANT_LARGE_GUARD -> 0.76F;
            default -> 0.72F;
        };
    }

    private void setDashDirection(Vec3 norm) {
        this.dashDir = norm;
        float yaw = (float) (Math.toDegrees(Math.atan2(-norm.x, norm.z)));
        float pitch = (float) (-Math.toDegrees(Math.asin(Mth.clamp(norm.y, -1.0, 1.0))));
        setYRot(yaw);
        setXRot(pitch);
        entityData.set(DATA_DASH_DIR, new Vector3f((float) norm.x, (float) norm.y, (float) norm.z));
    }

    public void setFocusTarget(@Nullable LivingEntity target) {
        this.focusTargetUuid = target != null ? target.getUUID() : null;
    }

    public void setTiming(int windupTicks, int maxAgeTicks) {
        this.windupTicks = Math.max(2, windupTicks);
        this.maxAgeTicks = Math.max(this.windupTicks + 14, maxAgeTicks);
        this.entityData.set(DATA_WINDUP, this.windupTicks);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_VARIANT, VARIANT_NORMAL_SLEEP);
        builder.define(DATA_WINDUP, 12);
        builder.define(DATA_SPAWN_TICK, 0L);
        builder.define(DATA_DASH_DIR, new Vector3f(0.0F, 0.0F, 1.0F));
        builder.define(DATA_DASH_SPEED, 0.72F);
    }

    public int variant() { return entityData.get(DATA_VARIANT); }
    public int windupTicks() { return entityData.get(DATA_WINDUP); }
    public float clientAge(float partialTick) {
        return Math.max(0.0F, (level().getGameTime() - entityData.get(DATA_SPAWN_TICK)) + partialTick);
    }
    public Vec3 syncedDashDir() {
        Vector3f v = entityData.get(DATA_DASH_DIR);
        double len = Math.sqrt(v.x * v.x + v.y * v.y + v.z * v.z);
        return len > 1.0E-4 ? new Vec3(v.x / len, v.y / len, v.z / len) : new Vec3(0, 0, 1);
    }
    public boolean isLunging() { return (level().getGameTime() - entityData.get(DATA_SPAWN_TICK)) >= windupTicks(); }
    public boolean isGuardVisual() { return variant() == VARIANT_SMALL_GUARD || variant() == VARIANT_LARGE_GUARD; }
    public float visualScale() {
        return switch (variant()) {
            case VARIANT_SMALL_GUARD -> 0.30F;
            case VARIANT_LARGE_GUARD -> 0.45F;
            case VARIANT_CROWN_ALLY -> 0.22F;
            default -> 0.32F;
        };
    }

    public int trailCount() { return trailCount; }
    public Vec3 trailPoint(int idx) { return trailPoints[idx]; }

    @Override
    public boolean shouldRenderAtSqrDistance(double distSqr) {
        return distSqr < 96.0D * 96.0D;
    }

    /**
     * Prevents vanilla server move packets from snapping/stuttering our client-predicted smooth lunge!
     * Small drift (< 2.4 blocks) blends gently without corrupting `(xo, yo, zo)` frame interpolation.
     */
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        double d2 = distanceToSqr(x, y, z);
        if (d2 > 2.4D * 2.4D) {
            setPos(x, y, z);
        } else {
            double bx = Mth.lerp(0.24D, getX(), x);
            double by = Mth.lerp(0.24D, getY(), y);
            double bz = Mth.lerp(0.24D, getZ(), z);
            setPos(bx, by, bz);
        }
        setRot(yRot, xRot);
    }

    private void recordTrailPoint(Vec3 p) {
        for (int i = Math.min(trailCount, TRAIL_CAPACITY - 1); i > 0; i--) {
            trailPoints[i] = trailPoints[i - 1];
        }
        trailPoints[0] = p;
        if (trailCount < TRAIL_CAPACITY) trailCount++;
    }

    @Override
    public void tick() {
        super.tick();
        int v = variant();
        int windup = entityData.get(DATA_WINDUP);
        long age = Math.max(0L, level().getGameTime() - entityData.get(DATA_SPAWN_TICK));

        if (level().isClientSide) {
            boolean lunging = age >= windup;
            Vec3 dir = syncedDashDir();
            if (lunging) {
                float ramp = CelestialChampionCombat.gestaltLungeRamp((float) (age - windup + 1));
                float spd = entityData.get(DATA_DASH_SPEED) * ramp;
                Vec3 move = dir.scale(spd);
                setDeltaMovement(move);
                setPos(getX() + move.x, getY() + move.y, getZ() + move.z);
            } else {
                setDeltaMovement(Vec3.ZERO);
            }
            recordTrailPoint(position());

            float sc = visualScale();
            if (lunging || tickCount % 2 == 0) {
                double spread = (lunging ? 0.30 : 0.48) * sc;
                level().addParticle(ParticleTypes.GLOW,
                    getX() + (random.nextDouble() - 0.5) * spread,
                    getY() + 0.55 * sc + (random.nextDouble() - 0.5) * 0.30 * sc,
                    getZ() + (random.nextDouble() - 0.5) * spread,
                    0, lunging ? 0.01 : 0.035, 0);
            }
            if (lunging && tickCount % 2 == 0) {
                level().addParticle(ParticleTypes.END_ROD,
                    getX() + (random.nextDouble() - 0.5) * 0.24 * sc,
                    getY() + 0.55 * sc + (random.nextDouble() - 0.5) * 0.22 * sc,
                    getZ() + (random.nextDouble() - 0.5) * 0.24 * sc,
                    0, 0.015, 0);
            }
            return;
        }

        if (!(level() instanceof ServerLevel sl)) return;
        if (age > maxAgeTicks) {
            discard();
            return;
        }

        // Gentle homing during windup or for Enlightened Crown ally dart
        if (focusTargetUuid != null && (age <= windup || v == VARIANT_CROWN_ALLY)) {
            Entity t = sl.getEntity(focusTargetUuid);
            if (t instanceof LivingEntity lt && lt.isAlive()) {
                Vec3 aim = lt.getEyePosition().subtract(getX(), getY() + 0.4, getZ());
                if (aim.lengthSqr() > 1.0E-4) {
                    setDashDirection(aim.normalize());
                }
            }
        }

        if (age < windup) {
            setDeltaMovement(Vec3.ZERO);
            return;
        }

        float ramp = CelestialChampionCombat.gestaltLungeRamp((float) (age - windup + 1));
        double speed = entityData.get(DATA_DASH_SPEED) * ramp;
        Vec3 move = dashDir.scale(speed);
        setDeltaMovement(move);
        setPos(getX() + move.x, getY() + move.y, getZ() + move.z);

        // Collision check
        Entity owner = ownerUuid != null ? sl.getEntity(ownerUuid) : null;
        double hitPad = v == VARIANT_LARGE_GUARD ? 0.68 : (v == VARIANT_CROWN_ALLY ? 0.60 : 0.48);
        AABB box = getBoundingBox().inflate(hitPad);
        List<LivingEntity> targets = sl.getEntitiesOfClass(LivingEntity.class, box, e -> {
            if (!e.isAlive() || e == owner) return false;
            if (v == VARIANT_CROWN_ALLY) {
                // Enlightened Crown ally Gestalt strikes BOTH mobs and Player targets (never the wearer!)
                if (focusTargetUuid != null) return e.getUUID().equals(focusTargetUuid);
                return true;
            } else {
                return !(e instanceof CelestialChampion);
            }
        });

        for (LivingEntity victim : targets) {
            if (applyHit(sl, victim, owner, v)) {
                sl.sendParticles(ParticleTypes.GLOW, getX(), getY() + 0.5, getZ(), 10, 0.35, 0.35, 0.35, 0.04);
                discard();
                return;
            }
        }
    }

    private boolean applyHit(ServerLevel sl, LivingEntity victim, @Nullable Entity owner, int v) {
        if (v == VARIANT_NORMAL_SLEEP) {
            // Shield facing the gestalt cleanly deflects sleep stack without breaking shield!
            if (victim instanceof Player player && player.isBlocking()) {
                Vec3 look = player.getViewVector(1.0F);
                Vec3 fromGestalt = position().subtract(player.position()).normalize();
                if (look.dot(fromGestalt) > 0.25D) {
                    sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.85F, 1.35F);
                    return true;
                }
            }
            LunarDrowsinessEffect.applyStack(victim);
            sl.playSound(null, victim.getX(), victim.getY(), victim.getZ(),
                SoundEvents.AMETHYST_CLUSTER_HIT, SoundSource.HOSTILE, 0.75F, 1.35F);
            return true;
        }
        if (v == VARIANT_CROWN_ALLY) {
            DamageSource src = owner instanceof Player p
                ? sl.damageSources().indirectMagic(this, p)
                : sl.damageSources().magic();
            victim.invulnerableTime = 0; // Ally proc never swallowed by the weapon swing i-frames!
            boolean hurt = victim.hurt(src, damage > 0 ? damage : CelestialChampionCombat.CROWN_GESTALT_DAMAGE);
            if (hurt) {
                sl.playSound(null, victim.getX(), victim.getY(), victim.getZ(),
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.85F, 1.45F);
            }
            return true;
        }
        // Small & Large Greater Gestalt Guards: direct uniform lunar magic damage
        DamageSource src = owner instanceof LivingEntity lo
            ? sl.damageSources().indirectMagic(this, lo)
            : sl.damageSources().magic();
        victim.hurt(src, damage);
        LunarDrowsinessEffect.wakeFromDamage(victim);
        return true;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) ownerUuid = tag.getUUID("Owner");
        if (tag.hasUUID("Focus")) focusTargetUuid = tag.getUUID("Focus");
        int v = tag.getInt("Variant");
        entityData.set(DATA_VARIANT, v);
        entityData.set(DATA_DASH_SPEED, baseSpeedForVariant(v));
        damage = tag.getFloat("Damage");
        windupTicks = tag.getInt("Windup");
        entityData.set(DATA_WINDUP, windupTicks);
        setDashDirection(new Vec3(tag.getDouble("Dx"), tag.getDouble("Dy"), tag.getDouble("Dz")));
        entityData.set(DATA_SPAWN_TICK, tag.contains("SpawnTick") ? tag.getLong("SpawnTick") : level().getGameTime());
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (ownerUuid != null) tag.putUUID("Owner", ownerUuid);
        if (focusTargetUuid != null) tag.putUUID("Focus", focusTargetUuid);
        tag.putInt("Variant", variant());
        tag.putFloat("Damage", damage);
        tag.putInt("Windup", windupTicks);
        tag.putDouble("Dx", dashDir.x);
        tag.putDouble("Dy", dashDir.y);
        tag.putDouble("Dz", dashDir.z);
        tag.putLong("SpawnTick", entityData.get(DATA_SPAWN_TICK));
    }
}
