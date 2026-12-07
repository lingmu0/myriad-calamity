package net.xuwu.myriadcalamity.entity;

import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.effect.LunarDrowsinessEffect;
import net.xuwu.myriadcalamity.world.PixelFx;
import net.xuwu.myriadcalamity.world.PixelFx.Kind;

/**
 * Phase 3 Enlightening Meteor Trap (启蒙月陨陷阱).
 */
public final class CelestialTrapEntity extends Entity {
    private static final EntityDataAccessor<Boolean> DATA_LANDED = SynchedEntityData.defineId(CelestialTrapEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_PULSING = SynchedEntityData.defineId(CelestialTrapEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_HITS_LEFT = SynchedEntityData.defineId(CelestialTrapEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> DATA_SPAWN_TICK = SynchedEntityData.defineId(CelestialTrapEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> DATA_TELEGRAPH_TICKS = SynchedEntityData.defineId(CelestialTrapEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_FALL_TICKS = SynchedEntityData.defineId(CelestialTrapEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_DROP_HEIGHT = SynchedEntityData.defineId(CelestialTrapEntity.class, EntityDataSerializers.FLOAT);

    public static final double PULSE_RADIUS = 3.5D;
    public static final int DEFAULT_TELEGRAPH_TICKS = 14;
    public static final int DEFAULT_FALL_TICKS = 6;
    public static final float DEFAULT_DROP_HEIGHT = 26.0F;
    private static final int LIFETIME_AFTER_LAND = 440;
    private static final int PULSE_INTERVAL_TICKS = 70;

    @Nullable
    private UUID ownerUuid;
    private float landingDamage = 9.6F;
    private int landedTicks;
    private int laserOverloadCd;
    private boolean playedDropSfx;

    public CelestialTrapEntity(EntityType<? extends CelestialTrapEntity> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
        entityData.set(DATA_SPAWN_TICK, level.getGameTime());
    }

    public static CelestialTrapEntity createFalling(Level level, double x, double groundY, double z,
                                                    @Nullable CelestialChampion owner, float landingDamage) {
        return createFalling(level, x, groundY, z, owner, landingDamage, DEFAULT_TELEGRAPH_TICKS);
    }

    public static CelestialTrapEntity createFalling(Level level, double x, double groundY, double z,
                                                    @Nullable CelestialChampion owner, float landingDamage,
                                                    int telegraphTicks) {
        CelestialTrapEntity trap = new CelestialTrapEntity(MyriadCalamity.CELESTIAL_TRAP.get(), level);
        trap.setPos(x, groundY, z);
        trap.ownerUuid = owner != null ? owner.getUUID() : null;
        trap.landingDamage = landingDamage;
        trap.entityData.set(DATA_SPAWN_TICK, level.getGameTime());
        trap.entityData.set(DATA_TELEGRAPH_TICKS, Math.max(4, telegraphTicks));
        trap.entityData.set(DATA_FALL_TICKS, DEFAULT_FALL_TICKS);
        trap.entityData.set(DATA_DROP_HEIGHT, DEFAULT_DROP_HEIGHT);
        return trap;
    }

    public static float dropOffsetY(float ageTicks, int telegraphTicks, int fallTicks, float dropHeight) {
        return CelestialChampionCombat.trapDropOffsetY(ageTicks, telegraphTicks, fallTicks, dropHeight);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_LANDED, false);
        builder.define(DATA_PULSING, false);
        builder.define(DATA_HITS_LEFT, 4);
        builder.define(DATA_SPAWN_TICK, 0L);
        builder.define(DATA_TELEGRAPH_TICKS, DEFAULT_TELEGRAPH_TICKS);
        builder.define(DATA_FALL_TICKS, DEFAULT_FALL_TICKS);
        builder.define(DATA_DROP_HEIGHT, DEFAULT_DROP_HEIGHT);
    }

    public boolean isLanded() { return entityData.get(DATA_LANDED); }
    public boolean isPulsing() { return entityData.get(DATA_PULSING); }
    public int telegraphTicks() { return entityData.get(DATA_TELEGRAPH_TICKS); }
    public int fallTicks() { return entityData.get(DATA_FALL_TICKS); }
    public float dropHeight() { return entityData.get(DATA_DROP_HEIGHT); }
    public float clientAge(float partialTick) {
        return Math.max(0.0F, (level().getGameTime() - entityData.get(DATA_SPAWN_TICK)) + partialTick);
    }
    @Nullable public UUID ownerUuid() { return ownerUuid; }

    @Override
    public boolean shouldRenderAtSqrDistance(double distSqr) {
        return distSqr < 128.0D * 128.0D;
    }

    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) { return isLanded(); }

    @Override
    public boolean isPickable() { return isLanded(); }

    @Override
    public void tick() {
        super.tick();
        if (laserOverloadCd > 0) laserOverloadCd--;
        if (!isLanded()) {
            long age = Math.max(0L, level().getGameTime() - entityData.get(DATA_SPAWN_TICK));
            int tele = telegraphTicks();
            int fall = fallTicks();

            if (level().isClientSide()) {
                if (age < tele) {
                    level().addParticle(ParticleTypes.GLOW,
                        getX() + (random.nextDouble() - 0.5) * 1.0,
                        getY() + 0.25 + random.nextDouble() * 3.0,
                        getZ() + (random.nextDouble() - 0.5) * 1.0,
                        0, 0.14, 0);
                } else {
                    float dy = dropOffsetY(age, tele, fall, dropHeight());
                    for (int i = 0; i < 3; i++) {
                        level().addParticle(ParticleTypes.END_ROD,
                            getX() + (random.nextDouble() - 0.5) * 0.55,
                            getY() + dy + 1.2 + i * 1.1,
                            getZ() + (random.nextDouble() - 0.5) * 0.55,
                            0, 0.12, 0);
                    }
                }
            } else {
                if (!playedDropSfx && age >= tele) {
                    playedDropSfx = true;
                    level().playSound(null, getX(), getY() + 6.0, getZ(),
                        SoundEvents.TRIDENT_THROW.value(), SoundSource.HOSTILE, 0.85F, 1.35F);
                }
                if (age >= tele + fall) {
                    onMeteorLand();
                }
            }
            return;
        }

        landedTicks++;
        int cycle = landedTicks % PULSE_INTERVAL_TICKS;
        boolean pulsingNow = cycle >= PULSE_INTERVAL_TICKS - 22;
        if (!level().isClientSide()) {
            if (entityData.get(DATA_PULSING) != pulsingNow) {
                entityData.set(DATA_PULSING, pulsingNow);
            }
            if (cycle == PULSE_INTERVAL_TICKS - 10) {
                emitDrowsinessPulse();
            }
            if (landedTicks >= LIFETIME_AFTER_LAND) {
                shatter(false);
            }
        } else if (isPulsing() && tickCount % 2 == 0) {
            for (int i = 0; i < 6; i++) {
                double a = random.nextDouble() * Math.PI * 2.0;
                double r = 0.8 + random.nextDouble() * (PULSE_RADIUS - 0.8);
                level().addParticle(ParticleTypes.GLOW,
                    getX() + Math.cos(a) * r, getY() + 0.25, getZ() + Math.sin(a) * r,
                    0, 0.04, 0);
            }
        }
    }

    private void onMeteorLand() {
        entityData.set(DATA_LANDED, true);
        landedTicks = 0;
        if (!(level() instanceof ServerLevel sl)) return;
        sl.playSound(null, getX(), getY(), getZ(), MyriadCalamity.CELESTIAL_CHOP.get(), SoundSource.HOSTILE, 0.95F, 1.12F);
        sl.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 0.85F, 0.85F);
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SEA_LANTERN.defaultBlockState()),
            getX(), getY() + 0.3, getZ(), 24, 0.9, 0.35, 0.9, 0.20);
        sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.6, getZ(), 12, 0.7, 0.4, 0.7, 0.12);
        PixelFx.groundRing(sl, Kind.SHOCKWAVE_RING, new Vec3(getX(), getY() + 0.08, getZ()),
            0.55F, (float) PULSE_RADIUS, 11, 0x8CFCE8, true);

        Entity owner = ownerUuid != null ? sl.getEntity(ownerUuid) : null;
        AABB box = new AABB(getX() - 2.5, getY() - 0.5, getZ() - 2.5, getX() + 2.5, getY() + 2.5, getZ() + 2.5);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box,
                ent -> ent.isAlive() && !(ent instanceof CelestialChampion) && ent != owner)) {
            DamageSource src = owner instanceof LivingEntity lo
                ? sl.damageSources().mobAttack(lo)
                : sl.damageSources().magic();
            e.hurtServer(sl, src, landingDamage);
        }
    }

    private void emitDrowsinessPulse() {
        if (!(level() instanceof ServerLevel sl)) return;
        sl.playSound(null, getX(), getY(), getZ(), MyriadCalamity.CELESTIAL_TRAP_PULSE.get(), SoundSource.HOSTILE, 0.6F, 1.0F);
        for (int i = 0; i < 24; i++) {
            double a = (Math.PI * 2.0 * i) / 24.0;
            sl.sendParticles(ParticleTypes.GLOW,
                getX() + Math.cos(a) * PULSE_RADIUS, getY() + 0.3, getZ() + Math.sin(a) * PULSE_RADIUS,
                1, 0, 0.05, 0, 0.01);
        }
        AABB box = new AABB(getX() - PULSE_RADIUS, getY() - 1.0, getZ() - PULSE_RADIUS,
                            getX() + PULSE_RADIUS, getY() + 2.5, getZ() + PULSE_RADIUS);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box,
                ent -> ent.isAlive() && !(ent instanceof CelestialChampion))) {
            if (e.distanceToSqr(this) <= PULSE_RADIUS * PULSE_RADIUS) {
                LunarDrowsinessEffect.applyStack(e);
            }
        }
    }

    public void triggerLaserOverload() {
        if (level().isClientSide() || !isLanded() || laserOverloadCd > 0) return;
        laserOverloadCd = 30;
        if (!(level() instanceof ServerLevel sl)) return;
        Entity owner = ownerUuid != null ? sl.getEntity(ownerUuid) : null;
        LivingEntity aimTarget = (owner instanceof CelestialChampion boss && boss.getTarget() != null && boss.getTarget().isAlive())
            ? boss.getTarget()
            : sl.getNearestPlayer(this, 28.0D);
        Vec3 dir = aimTarget != null
            ? aimTarget.getEyePosition().subtract(getX(), getY() + 1.1, getZ()).normalize()
            : new Vec3(Math.cos(random.nextDouble() * Math.PI * 2), 0, Math.sin(random.nextDouble() * Math.PI * 2));
        CelestialGestaltEntity gestalt = CelestialGestaltEntity.create(
            sl, getX(), getY() + 1.1, getZ(), dir,
            CelestialGestaltEntity.VARIANT_NORMAL_SLEEP,
            owner instanceof LivingEntity lo ? lo : null, 0.0F);
        if (aimTarget != null) gestalt.setFocusTarget(aimTarget);
        sl.addFreshEntity(gestalt);
        sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.1, getZ(), 10, 0.35, 0.35, 0.35, 0.06);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (!isLanded()) return false;
        int dmgHits = 1;
        if (source.getEntity() instanceof Player player && player.getMainHandItem().is(ItemTags.PICKAXES)) {
            dmgHits = 2;
        } else if (source.isDirect() && amount >= 8.0F) {
            dmgHits = 2;
        }
        int remaining = entityData.get(DATA_HITS_LEFT) - dmgHits;
        entityData.set(DATA_HITS_LEFT, Math.max(0, remaining));
        if (remaining <= 0) {
            shatter(true);
        } else {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.BLOCKS, 1.0F, 1.1F);
        }
        return true;
    }

    public void shatter(boolean dropShard) {
        if (isRemoved()) return;
        if (level() instanceof ServerLevel sl) {
            sl.playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 0.9F, 1.05F);
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SEA_LANTERN.defaultBlockState()),
                getX(), getY() + 0.8, getZ(), 16, 0.4, 0.5, 0.4, 0.14);
            if (dropShard) {
                ItemEntity drop = new ItemEntity(sl, getX(), getY() + 0.4, getZ(),
                    new ItemStack(MyriadCalamity.MOONGLASS_SHARD.get(), 1));
                sl.addFreshEntity(drop);
            }
        }
        discard();
    }

    @Override
    protected void readAdditionalSaveData(ValueInput tag) {
        ownerUuid = tag.read("Owner", UUIDUtil.CODEC).orElse(null);
        landingDamage = tag.getFloatOr("LandingDamage", 9.6F);
        landedTicks = tag.getIntOr("LandedTicks", 0);
        entityData.set(DATA_LANDED, tag.getBooleanOr("Landed", false));
        entityData.set(DATA_HITS_LEFT, Math.max(1, tag.getIntOr("HitsLeft", 4)));
        entityData.set(DATA_SPAWN_TICK, tag.getLongOr("SpawnTick", level().getGameTime()));
        entityData.set(DATA_TELEGRAPH_TICKS, tag.getIntOr("TeleTicks", DEFAULT_TELEGRAPH_TICKS));
        entityData.set(DATA_FALL_TICKS, tag.getIntOr("FallTicks", DEFAULT_FALL_TICKS));
        entityData.set(DATA_DROP_HEIGHT, tag.getFloatOr("DropHeight", DEFAULT_DROP_HEIGHT));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput tag) {
        if (ownerUuid != null) tag.store("Owner", UUIDUtil.CODEC, ownerUuid);
        tag.putFloat("LandingDamage", landingDamage);
        tag.putInt("LandedTicks", landedTicks);
        tag.putBoolean("Landed", isLanded());
        tag.putInt("HitsLeft", entityData.get(DATA_HITS_LEFT));
        tag.putLong("SpawnTick", entityData.get(DATA_SPAWN_TICK));
        tag.putInt("TeleTicks", telegraphTicks());
        tag.putInt("FallTicks", fallTicks());
        tag.putFloat("DropHeight", dropHeight());
    }
}
