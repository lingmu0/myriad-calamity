package net.xuwu.myriadcalamity.entity;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.config.MyriadConfig;
import net.xuwu.myriadcalamity.effect.LunarDrowsinessEffect;
import net.xuwu.myriadcalamity.world.PixelFx;
import net.xuwu.myriadcalamity.world.PixelFx.Kind;
import net.xuwu.myriadcalamity.world.ZombossArena;

/**
 * 3D visual telegraph & active lunar laser / sweep / ritual-circle hazard entity for Celestial Champion.
 * Handles both the crisp ground/beam visuals and the authentic DST Double-Blast laser explosions
 * (including triggering Gestalt overload on any CelestialTrapEntity struck by a laser!).
 */
public final class CelestialHazardEntity extends Entity {
    public static final int KIND_CIRCLE_RING = 0;   // Tantrum / Anti-Cheese / Meteor / Ritual boundary
    public static final int KIND_ROLL_LANE = 1;     // Phase 1 rolling charge telegraph strip
    public static final int KIND_LASER_BEAM = 2;    // Phase 3 single ray of Tri-Beam (telegraph -> blast 1 -> blast 2)
    public static final int KIND_LASER_ARC = 3;     // Phase 3 single 75-deg ring of Tri-Sweep (telegraph -> blast 1 -> blast 2)
    public static final int KIND_SKY_PILLAR = 4;    // Vertical luminous lunar column (spawn / skybeam / core crack)
    public static final int KIND_SEISMIC_WAVE = 5;  // Phase 1/3 large-radius expanding seismic/supernova shockwave
    public static final int KIND_LUNAR_SMITE = 6;   // Phase 3 Ultimate targeted falling sky-pillar orbital smite

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(CelestialHazardEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_PARAM_A = SynchedEntityData.defineId(CelestialHazardEntity.class, EntityDataSerializers.FLOAT); // radius or length
    private static final EntityDataAccessor<Float> DATA_PARAM_B = SynchedEntityData.defineId(CelestialHazardEntity.class, EntityDataSerializers.FLOAT); // width or yawRad
    private static final EntityDataAccessor<Integer> DATA_WARN_TICKS = SynchedEntityData.defineId(CelestialHazardEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TOTAL_TICKS = SynchedEntityData.defineId(CelestialHazardEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BLAST_STAGE = SynchedEntityData.defineId(CelestialHazardEntity.class, EntityDataSerializers.INT); // 0=warn, 1=blast1, 2=scorch, 3=blast2
    private static final EntityDataAccessor<Boolean> DATA_IS_INDICATOR = SynchedEntityData.defineId(CelestialHazardEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_SOURCE_Y = SynchedEntityData.defineId(CelestialHazardEntity.class, EntityDataSerializers.FLOAT);

    @Nullable private UUID ownerUuid;
    private float blast1Damage = 13.2F;
    private float blast2Damage = 12.0F;
    private boolean firedBlast1;
    private boolean firedBlast2;
    private final Set<UUID> seismicWaveHits = new HashSet<>();

    public CelestialHazardEntity(EntityType<? extends CelestialHazardEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public static CelestialHazardEntity createCircle(Level level, double x, double y, double z, float radius, int durationTicks) {
        return createCircle(level, x, y, z, radius, durationTicks, false);
    }

    public static CelestialHazardEntity createIndicatorCircle(Level level, double x, double y, double z, float radius, int durationTicks) {
        return createCircle(level, x, y, z, radius, durationTicks, true);
    }

    private static CelestialHazardEntity createCircle(Level level, double x, double y, double z, float radius, int durationTicks, boolean indicator) {
        CelestialHazardEntity h = new CelestialHazardEntity(MyriadCalamity.CELESTIAL_HAZARD.get(), level);
        h.setPos(x, y, z);
        h.entityData.set(DATA_KIND, KIND_CIRCLE_RING);
        h.entityData.set(DATA_PARAM_A, radius);
        h.entityData.set(DATA_PARAM_B, 0.0F);
        h.entityData.set(DATA_WARN_TICKS, durationTicks);
        h.entityData.set(DATA_TOTAL_TICKS, durationTicks);
        h.entityData.set(DATA_IS_INDICATOR, indicator);
        return h;
    }

    public static CelestialHazardEntity createRollLane(Level level, double x, double y, double z, float length, float yawRad, int durationTicks) {
        CelestialHazardEntity h = new CelestialHazardEntity(MyriadCalamity.CELESTIAL_HAZARD.get(), level);
        h.setPos(x, y, z);
        h.entityData.set(DATA_KIND, KIND_ROLL_LANE);
        h.entityData.set(DATA_PARAM_A, length);
        h.entityData.set(DATA_PARAM_B, yawRad);
        h.entityData.set(DATA_WARN_TICKS, durationTicks);
        h.entityData.set(DATA_TOTAL_TICKS, durationTicks);
        h.entityData.set(DATA_IS_INDICATOR, true);
        return h;
    }

    public static CelestialHazardEntity createSeismicWave(Level level, double x, double y, double z, float maxRadius, int durationTicks,
                                                          @Nullable CelestialChampion owner, float outerDamage) {
        CelestialHazardEntity h = new CelestialHazardEntity(MyriadCalamity.CELESTIAL_HAZARD.get(), level);
        h.setPos(x, y, z);
        h.ownerUuid = owner != null ? owner.getUUID() : null;
        h.blast1Damage = outerDamage;
        h.entityData.set(DATA_KIND, KIND_SEISMIC_WAVE);
        h.entityData.set(DATA_PARAM_A, maxRadius);
        h.entityData.set(DATA_PARAM_B, 4.5F); // inner slam radius already hit immediately on slam
        h.entityData.set(DATA_WARN_TICKS, durationTicks);
        h.entityData.set(DATA_TOTAL_TICKS, durationTicks);
        h.entityData.set(DATA_IS_INDICATOR, false);
        return h;
    }

    public static CelestialHazardEntity createSkyPillar(Level level, double x, double y, double z, float radius, int durationTicks) {
        CelestialHazardEntity h = new CelestialHazardEntity(MyriadCalamity.CELESTIAL_HAZARD.get(), level);
        h.setPos(x, y, z);
        h.entityData.set(DATA_KIND, KIND_SKY_PILLAR);
        h.entityData.set(DATA_PARAM_A, radius);
        h.entityData.set(DATA_PARAM_B, 0.0F);
        h.entityData.set(DATA_WARN_TICKS, durationTicks);
        h.entityData.set(DATA_TOTAL_TICKS, durationTicks);
        h.entityData.set(DATA_SOURCE_Y, 0.0F);
        return h;
    }

    /** Upward-shooting lunar sky-pillar fired from Phase 3's head before summoning Enlightening Meteor Traps. */
    public static CelestialHazardEntity createUpwardSkyPillar(Level level, double x, double y, double z,
                                                              float radius, int durationTicks, float startRelY) {
        CelestialHazardEntity h = new CelestialHazardEntity(MyriadCalamity.CELESTIAL_HAZARD.get(), level);
        h.setPos(x, y, z);
        h.entityData.set(DATA_KIND, KIND_SKY_PILLAR);
        h.entityData.set(DATA_PARAM_A, radius);
        h.entityData.set(DATA_PARAM_B, 1.0F); // 1.0 = upward shooting beam from boss head!
        h.entityData.set(DATA_WARN_TICKS, durationTicks);
        h.entityData.set(DATA_TOTAL_TICKS, durationTicks);
        h.entityData.set(DATA_SOURCE_Y, Math.max(0.5F, startRelY));
        return h;
    }

    public static CelestialHazardEntity createLaserBeam(Level level, double x, double y, double z, float length, float yawRad,
                                                        int warnTicks, @Nullable CelestialChampion owner, float dmg1, float dmg2, float sourceRelY) {
        CelestialHazardEntity h = new CelestialHazardEntity(MyriadCalamity.CELESTIAL_HAZARD.get(), level);
        h.setPos(x, y, z);
        h.ownerUuid = owner != null ? owner.getUUID() : null;
        h.blast1Damage = dmg1;
        h.blast2Damage = dmg2;
        h.entityData.set(DATA_KIND, KIND_LASER_BEAM);
        h.entityData.set(DATA_PARAM_A, length);
        h.entityData.set(DATA_PARAM_B, yawRad);
        h.entityData.set(DATA_WARN_TICKS, warnTicks);
        h.entityData.set(DATA_TOTAL_TICKS, warnTicks + CelestialChampionCombat.P3_SECOND_BLAST_DELAY_TICKS + 14);
        h.entityData.set(DATA_IS_INDICATOR, false);
        h.entityData.set(DATA_SOURCE_Y, Math.max(1.8F, sourceRelY));
        return h;
    }

    public static CelestialHazardEntity createLaserArc(Level level, double x, double y, double z, float radius, float centerYawRad,
                                                       int warnTicks, @Nullable CelestialChampion owner, float dmg1, float dmg2, float sourceRelY) {
        CelestialHazardEntity h = new CelestialHazardEntity(MyriadCalamity.CELESTIAL_HAZARD.get(), level);
        h.setPos(x, y, z);
        h.ownerUuid = owner != null ? owner.getUUID() : null;
        h.blast1Damage = dmg1;
        h.blast2Damage = dmg2;
        h.entityData.set(DATA_KIND, KIND_LASER_ARC);
        h.entityData.set(DATA_PARAM_A, radius);
        h.entityData.set(DATA_PARAM_B, centerYawRad);
        h.entityData.set(DATA_WARN_TICKS, warnTicks);
        h.entityData.set(DATA_TOTAL_TICKS, warnTicks + CelestialChampionCombat.P3_SECOND_BLAST_DELAY_TICKS + 14);
        h.entityData.set(DATA_IS_INDICATOR, false);
        h.entityData.set(DATA_SOURCE_Y, Math.max(1.8F, sourceRelY));
        return h;
    }

    /** Phase 3 Ultimate targeted lunar sky-smite: sharp converging sky-beam lock-on -> blazing pillar blast! */
    public static CelestialHazardEntity createLunarSmite(Level level, double x, double y, double z, float radius,
                                                         int warnTicks, @Nullable CelestialChampion owner, float damage) {
        CelestialHazardEntity h = new CelestialHazardEntity(MyriadCalamity.CELESTIAL_HAZARD.get(), level);
        h.setPos(x, y, z);
        h.ownerUuid = owner != null ? owner.getUUID() : null;
        h.blast1Damage = damage;
        h.entityData.set(DATA_KIND, KIND_LUNAR_SMITE);
        h.entityData.set(DATA_PARAM_A, radius);
        h.entityData.set(DATA_PARAM_B, 0.0F);
        h.entityData.set(DATA_WARN_TICKS, Math.max(6, warnTicks));
        h.entityData.set(DATA_TOTAL_TICKS, Math.max(6, warnTicks) + 14);
        h.entityData.set(DATA_IS_INDICATOR, false);
        h.entityData.set(DATA_SOURCE_Y, 0.0F);
        return h;
    }

    public void updateAngle(float yawRad) {
        entityData.set(DATA_PARAM_B, yawRad);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_KIND, KIND_CIRCLE_RING);
        builder.define(DATA_PARAM_A, 4.0F);
        builder.define(DATA_PARAM_B, 0.0F);
        builder.define(DATA_WARN_TICKS, 20);
        builder.define(DATA_TOTAL_TICKS, 20);
        builder.define(DATA_BLAST_STAGE, 0);
        builder.define(DATA_IS_INDICATOR, false);
        builder.define(DATA_SOURCE_Y, 4.6F);
    }

    public int kind() { return entityData.get(DATA_KIND); }
    public float paramA() { return entityData.get(DATA_PARAM_A); }
    public float paramB() { return entityData.get(DATA_PARAM_B); }
    public int warnTicks() { return entityData.get(DATA_WARN_TICKS); }
    public int totalTicks() { return entityData.get(DATA_TOTAL_TICKS); }
    public int blastStage() { return entityData.get(DATA_BLAST_STAGE); }
    public boolean isIndicator() { return entityData.get(DATA_IS_INDICATOR); }
    public float sourceRelY() { return entityData.get(DATA_SOURCE_Y); }

    @Override
    public boolean shouldRenderAtSqrDistance(double distSqr) {
        return distSqr < 128.0D * 128.0D;
    }

    @Override
    public void tick() {
        super.tick();
        int total = totalTicks();
        if (level().isClientSide) return;

        int k = kind();
        int warn = warnTicks();
        int secondTick = warn + CelestialChampionCombat.P3_SECOND_BLAST_DELAY_TICKS;

        if (k == KIND_SEISMIC_WAVE && level() instanceof ServerLevel sl) {
            tickSeismicWave(sl, total);
        } else if (k == KIND_LUNAR_SMITE && level() instanceof ServerLevel sl) {
            if (tickCount == 1) {
                sl.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 0.65F, 1.65F);
            } else if (!firedBlast1 && tickCount % 3 == 0) {
                sl.sendParticles(ParticleTypes.GLOW, getX(), getY() + 0.5, getZ(), 4, paramA() * 0.45, 0.6, paramA() * 0.45, 0.08);
            }
            if (!firedBlast1 && tickCount >= warn) {
                firedBlast1 = true;
                entityData.set(DATA_BLAST_STAGE, 1);
                detonateLunarSmite(sl);
            }
        } else if (k == KIND_LASER_BEAM || k == KIND_LASER_ARC) {
            if (!firedBlast1 && tickCount >= warn) {
                firedBlast1 = true;
                entityData.set(DATA_BLAST_STAGE, 1);
                detonateLaser(blast1Damage, false);
            } else if (firedBlast1 && !firedBlast2 && tickCount >= warn + 8 && tickCount < secondTick) {
                entityData.set(DATA_BLAST_STAGE, 2);
            } else if (!firedBlast2 && tickCount >= secondTick) {
                firedBlast2 = true;
                entityData.set(DATA_BLAST_STAGE, 3);
                detonateLaser(blast2Damage, true);
            }
        }

        if (tickCount >= total) {
            discard();
        }
    }

    private void tickSeismicWave(ServerLevel sl, int total) {
        float maxR = Math.max(4.5F, paramA());
        float prevP = Mth.clamp((tickCount - 1) / (float) Math.max(1, total), 0.0F, 1.0F);
        float curP = Mth.clamp(tickCount / (float) Math.max(1, total), 0.0F, 1.0F);
        double r0 = Mth.lerp(prevP, 1.4F, maxR);
        double r1 = Mth.lerp(curP, 1.4F, maxR);

        if (tickCount % 2 == 1) {
            int pts = 12;
            for (int i = 0; i < pts; i++) {
                double ang = (Math.PI * 2.0 * i) / pts + tickCount * 0.23;
                double px = getX() + Math.cos(ang) * r1;
                double pz = getZ() + Math.sin(ang) * r1;
                sl.sendParticles(ParticleTypes.GLOW, px, getY() + 0.35, pz, 1, 0.15, 0.15, 0.15, 0.03);
            }
        }
        // Jump-avoidable outer earthquake shockwave ring (only hits grounded / low-altitude targets outside inner slam!)
        if (r1 > paramB() && blast1Damage > 0.0F) {
            Entity owner = ownerUuid != null ? sl.getEntity(ownerUuid) : null;
            DamageSource src = owner instanceof LivingEntity lo
                ? sl.damageSources().mobAttack(lo)
                : sl.damageSources().magic();
            AABB box = new AABB(getX() - r1 - 1.0, getY() - 1.5, getZ() - r1 - 1.0,
                                getX() + r1 + 1.0, getY() + 2.4, getZ() + r1 + 1.0);
            for (LivingEntity victim : sl.getEntitiesOfClass(LivingEntity.class, box,
                    e -> e.isAlive() && e != owner && !(e instanceof CelestialChampion) && !seismicWaveHits.contains(e.getUUID()))) {
                double dist = Math.hypot(victim.getX() - getX(), victim.getZ() - getZ());
                if (dist >= Math.max(paramB(), r0 - 1.1) && dist <= r1 + 0.9) {
                    // Jump cleanly over the seismic shockwave!
                    boolean jumpedOver = !victim.onGround() && (victim.getY() - getY()) > 0.90D;
                    if (jumpedOver) continue;
                    seismicWaveHits.add(victim.getUUID());
                    if (victim.hurt(src, blast1Damage)) {
                        LunarDrowsinessEffect.wakeFromDamage(victim);
                        Vec3 out = victim.position().subtract(getX(), victim.getY(), getZ());
                        double hLen = Math.hypot(out.x, out.z);
                        double ox = hLen > 1.0E-4 ? out.x / hLen : 1.0;
                        double oz = hLen > 1.0E-4 ? out.z / hLen : 0.0;
                        victim.push(ox * 0.45, 0.28, oz * 0.45);
                        victim.hurtMarked = true;
                    }
                }
            }
        }
    }

    private void detonateLaser(float damage, boolean isSecondBlast) {
        if (!(level() instanceof ServerLevel sl)) return;
        sl.playSound(null, getX(), getY(), getZ(),
            isSecondBlast ? SoundEvents.GENERIC_EXPLODE.value() : MyriadCalamity.CELESTIAL_BEAM.get(),
            SoundSource.HOSTILE, isSecondBlast ? 0.85F : 0.75F, isSecondBlast ? 1.25F : 1.0F);

        Entity owner = ownerUuid != null ? sl.getEntity(ownerUuid) : null;
        DamageSource src = owner instanceof LivingEntity lo
            ? sl.damageSources().indirectMagic(this, lo)
            : sl.damageSources().magic();
        Set<UUID> hitEntities = new HashSet<>();
        boolean griefing = MyriadConfig.celestialChampionGriefing() && !ZombossArena.inRealm(sl);

        if (kind() == KIND_LASER_BEAM) {
            float length = paramA();
            float yaw = paramB();
            double dx = -Math.sin(yaw);
            double dz = Math.cos(yaw);
            int steps = Math.max(4, Math.round(length / 1.25F));
            for (int i = 1; i <= steps; i++) {
                double dist = (length * i) / steps;
                double px = getX() + dx * dist;
                double pz = getZ() + dz * dist;
                double py = getY() + 0.4;
                applyBlastPoint(sl, px, py, pz, 1.35D, damage, src, owner, hitEntities, griefing);
            }
        } else if (kind() == KIND_LASER_ARC) {
            float radius = paramA();
            float centerYaw = paramB();
            double halfArc = CelestialChampionCombat.SWEEP_ARC_RAD * 0.5D;
            int steps = Math.max(8, Math.round((float) (radius * CelestialChampionCombat.SWEEP_ARC_RAD / 1.2D)));
            for (int i = 0; i <= steps; i++) {
                double frac = steps == 0 ? 0.5 : (double) i / steps;
                double ang = centerYaw - halfArc + frac * CelestialChampionCombat.SWEEP_ARC_RAD;
                double px = getX() - Math.sin(ang) * radius;
                double pz = getZ() + Math.cos(ang) * radius;
                double py = getY() + 0.4;
                applyBlastPoint(sl, px, py, pz, 1.35D, damage, src, owner, hitEntities, griefing);
            }
        }
    }

    private void applyBlastPoint(ServerLevel sl, double px, double py, double pz, double rad,
                                 float damage, DamageSource src, @Nullable Entity owner,
                                 Set<UUID> hitEntities, boolean griefing) {
        sl.sendParticles(ParticleTypes.GLOW, px, py + 0.5, pz, 4, 0.35, 0.55, 0.35, 0.05);
        sl.sendParticles(ParticleTypes.END_ROD, px, py + 0.45, pz, 2, 0.28, 0.45, 0.28, 0.05);
        if (sl.random.nextInt(3) == 0) {
            PixelFx.emit(sl, Kind.ELECTRIC_SPARK, new Vec3(px, py + 0.4, pz), new Vec3(0, 0.08, 0),
                0.55F, 1.15F, 10, 0x8AF4FF, true);
        }

        AABB box = new AABB(px - rad, py - 1.5, pz - rad, px + rad, py + 3.0, pz + rad);
        List<Entity> ents = sl.getEntities(this, box, e -> e.isAlive() && e != owner && !(e instanceof CelestialChampion));
        for (Entity e : ents) {
            if (e instanceof CelestialTrapEntity trap) {
                // Authentic DST hidden synergy: laser hitting a trap unleashes a Gestalt!
                trap.triggerLaserOverload();
                continue;
            }
            if (e instanceof CelestialSpikeEntity spike) {
                spike.shatter(false);
                continue;
            }
            if (e instanceof LivingEntity victim && hitEntities.add(victim.getUUID())) {
                if (victim.hurt(src, damage)) {
                    victim.setTicksFrozen(0); // Authentic DST: lunar laser unfreezes targets
                    LunarDrowsinessEffect.wakeFromDamage(victim);
                    Vec3 kb = victim.position().subtract(getX(), victim.getY(), getZ());
                    if (kb.lengthSqr() > 1.0E-4) {
                        kb = kb.normalize().scale(0.55);
                        victim.push(kb.x, 0.28, kb.z);
                        victim.hurtMarked = true;
                    }
                }
            }
        }

        if (griefing) {
            BlockPos bp = BlockPos.containing(px, py, pz);
            for (int dy = 0; dy <= 1; dy++) {
                BlockPos targetPos = bp.above(dy);
                BlockState st = sl.getBlockState(targetPos);
                if (!st.isAir() && st.getDestroySpeed(sl, targetPos) >= 0 && st.getDestroySpeed(sl, targetPos) < 25.0F) {
                    sl.destroyBlock(targetPos, true);
                }
            }
        }
    }

    private void detonateLunarSmite(ServerLevel sl) {
        float rad = Math.max(1.8F, paramA());
        sl.playSound(null, getX(), getY(), getZ(), MyriadCalamity.CELESTIAL_BEAM.get(), SoundSource.HOSTILE, 1.05F, 1.25F);
        sl.playSound(null, getX(), getY(), getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 0.85F, 1.35F);

        PixelFx.groundRing(sl, Kind.SHOCKWAVE_RING, new Vec3(getX(), getY() + 0.14, getZ()),
            0.5F, rad * 1.55F, 12, 0x8CF8FF, true);
        sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.5, getZ(), 26, rad * 0.45, 3.2, rad * 0.45, 0.22);
        sl.sendParticles(ParticleTypes.GLOW, getX(), getY() + 0.8, getZ(), 20, rad * 0.55, 1.4, rad * 0.55, 0.12);
        for (int i = 0; i < 6; i++) {
            double ang = (Math.PI * 2.0 * i) / 6.0;
            PixelFx.emit(sl, Kind.ELECTRIC_SPARK,
                new Vec3(getX() + Math.cos(ang) * rad * 0.45, getY() + 0.6, getZ() + Math.sin(ang) * rad * 0.45),
                new Vec3(Math.cos(ang) * 0.14, 0.20, Math.sin(ang) * 0.14),
                0.75F, 1.35F, 12, 0x9AF8FF, true);
        }

        Entity owner = ownerUuid != null ? sl.getEntity(ownerUuid) : null;
        DamageSource src = owner instanceof LivingEntity lo
            ? sl.damageSources().indirectMagic(this, lo)
            : sl.damageSources().magic();
        double hitR = rad + 0.35D;
        AABB box = new AABB(getX() - hitR, getY() - 1.5, getZ() - hitR, getX() + hitR, getY() + 14.0, getZ() + hitR);
        for (Entity e : sl.getEntities(this, box, ent -> ent.isAlive() && ent != owner && !(ent instanceof CelestialChampion))) {
            double hDist = Math.hypot(e.getX() - getX(), e.getZ() - getZ());
            if (hDist > hitR) continue;
            if (e instanceof CelestialTrapEntity trap) {
                trap.triggerLaserOverload();
                continue;
            }
            if (e instanceof CelestialSpikeEntity spike) {
                spike.shatter(false);
                continue;
            }
            if (e instanceof LivingEntity victim && victim.hurt(src, blast1Damage)) {
                victim.setTicksFrozen(0);
                LunarDrowsinessEffect.wakeFromDamage(victim);
                double ox = hDist > 1.0E-4 ? (victim.getX() - getX()) / hDist : 0.0;
                double oz = hDist > 1.0E-4 ? (victim.getZ() - getZ()) / hDist : 1.0;
                victim.push(ox * 0.62, 0.42, oz * 0.62);
                victim.hurtMarked = true;
            }
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) ownerUuid = tag.getUUID("Owner");
        entityData.set(DATA_KIND, tag.getInt("Kind"));
        entityData.set(DATA_PARAM_A, tag.getFloat("ParamA"));
        entityData.set(DATA_PARAM_B, tag.getFloat("ParamB"));
        entityData.set(DATA_WARN_TICKS, tag.getInt("WarnTicks"));
        entityData.set(DATA_TOTAL_TICKS, tag.getInt("TotalTicks"));
        blast1Damage = tag.getFloat("Dmg1");
        blast2Damage = tag.getFloat("Dmg2");
        firedBlast1 = tag.getBoolean("Fired1");
        firedBlast2 = tag.getBoolean("Fired2");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (ownerUuid != null) tag.putUUID("Owner", ownerUuid);
        tag.putInt("Kind", kind());
        tag.putFloat("ParamA", paramA());
        tag.putFloat("ParamB", paramB());
        tag.putInt("WarnTicks", warnTicks());
        tag.putInt("TotalTicks", totalTicks());
        tag.putFloat("Dmg1", blast1Damage);
        tag.putFloat("Dmg2", blast2Damage);
        tag.putBoolean("Fired1", firedBlast1);
        tag.putBoolean("Fired2", firedBlast2);
    }
}
