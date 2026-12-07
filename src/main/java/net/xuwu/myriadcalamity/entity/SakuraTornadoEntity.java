package net.xuwu.myriadcalamity.entity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import net.xuwu.myriadcalamity.MyriadCalamity;

/** A wandering Cloud-Sea Tornado with a damaging core and an outer updraft that lifts challengers over sweeps. */
public final class SakuraTornadoEntity extends Entity {
    private static final EntityDataAccessor<Integer> DATA_MAX_AGE = SynchedEntityData.defineId(SakuraTornadoEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> DATA_SPAWN_TICK = SynchedEntityData.defineId(SakuraTornadoEntity.class, EntityDataSerializers.LONG);

    private UUID ownerId;
    private double orbitCenterX = 0.5, orbitCenterZ = 0.5;
    private double orbitRadius = 58.0;
    private double orbitAngle = 0.0;
    private double angularSpeed = 0.014;
    private float coreDamage = 7.0F;
    private int serverAge = 0;
    private final Map<UUID, Integer> hitCooldowns = new HashMap<>();

    // Client-side strictly monotonic animation clock & smooth multi-step network position interpolation
    private boolean clientAgeInit = false;
    private boolean clientAgeSynced = false;
    private int clientAge = 0;
    private int lerpSteps = 0;
    private double lerpX;
    private double lerpY;
    private double lerpZ;

    public SakuraTornadoEntity(EntityType<? extends SakuraTornadoEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        if (!level.isClientSide) {
            entityData.set(DATA_SPAWN_TICK, level.getGameTime());
        }
    }

    public static SakuraTornadoEntity create(Level level, DivineDragon owner,
                                             double centerX, double centerZ, double floorY,
                                             double spawnX, double spawnZ, double orbitAngle,
                                             double angularSpeed, float coreDamage, int maxAge) {
        SakuraTornadoEntity t = new SakuraTornadoEntity(MyriadCalamity.SAKURA_TORNADO.get(), level);
        t.ownerId = owner.getUUID();
        t.orbitCenterX = centerX;
        t.orbitCenterZ = centerZ;
        t.orbitRadius = Math.hypot(spawnX - centerX, spawnZ - centerZ);
        t.orbitAngle = orbitAngle;
        t.angularSpeed = angularSpeed;
        t.coreDamage = coreDamage;
        t.serverAge = 0;
        t.setPos(spawnX, floorY, spawnZ);
        t.xo = spawnX;
        t.yo = floorY;
        t.zo = spawnZ;
        t.entityData.set(DATA_MAX_AGE, maxAge);
        t.entityData.set(DATA_SPAWN_TICK, level.getGameTime());
        return t;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(DATA_MAX_AGE, 240);
        entityData.define(DATA_SPAWN_TICK, -1L);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_SPAWN_TICK.equals(key) && level().isClientSide && !clientAgeSynced) {
            long spawnTick = entityData.get(DATA_SPAWN_TICK);
            if (spawnTick >= 0L) {
                int synced = Mth.clamp((int) (level().getGameTime() - spawnTick), 0, Math.max(0, maxAge()));
                if (!clientAgeInit || Math.abs(synced - clientAge) > 3) {
                    clientAge = synced;
                }
                clientAgeInit = true;
                clientAgeSynced = true;
            }
        }
    }

    public int maxAge() { return entityData.get(DATA_MAX_AGE); }

    private void ensureClientAgeInit() {
        if (!clientAgeInit) {
            long spawnTick = entityData.get(DATA_SPAWN_TICK);
            if (spawnTick >= 0L) {
                clientAge = Mth.clamp((int) (level().getGameTime() - spawnTick), 0, Math.max(0, maxAge()));
                clientAgeSynced = true;
            } else {
                clientAge = 0;
            }
            clientAgeInit = true;
        }
    }

    /** Strictly monotonic sub-tick age for silky 120+ FPS tornado animation without network sawtooth jitter. */
    public float age(float partial) {
        if (level().isClientSide) {
            ensureClientAgeInit();
            return clientAge + partial;
        }
        return serverAge + partial;
    }

    public float lifeProgress(float partial) { return Math.min(1.0F, age(partial) / Math.max(1, maxAge())); }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        if (distanceToSqr(x, y, z) > 12.0D * 12.0D) {
            setPos(x, y, z);
            lerpSteps = 0;
            return;
        }
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpSteps = Math.max(2, steps);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (!clientAgeInit) {
                ensureClientAgeInit();
            } else {
                clientAge++;
            }
            if (lerpSteps > 0) {
                double nx = getX() + (lerpX - getX()) / lerpSteps;
                double ny = getY() + (lerpY - getY()) / lerpSteps;
                double nz = getZ() + (lerpZ - getZ()) / lerpSteps;
                lerpSteps--;
                setPos(nx, ny, nz);
            }
            spawnClientParticles();
            return;
        }
        int age = ++serverAge;

        // Gently wander along the arena combat ring (r = 44..78)
        orbitAngle += angularSpeed;
        double wobbleR = Math.max(44.0, Math.min(78.0, orbitRadius + Math.sin(age * 0.045) * 6.5));
        double nx = orbitCenterX + Math.cos(orbitAngle) * wobbleR;
        double nz = orbitCenterZ + Math.sin(orbitAngle) * wobbleR;
        setDeltaMovement(nx - getX(), 0.0, nz - getZ());
        setPos(nx, getY(), nz);

        if (age > 12 && age < maxAge() - 10) {
            applyWindEffects(age);
        }
        if (age >= maxAge()) discard();
    }

    private void spawnClientParticles() {
        for (int i = 0; i < 4; i++) {
            double h = random.nextDouble() * DivineDragonMath.TORNADO_HEIGHT;
            double frac = h / DivineDragonMath.TORNADO_HEIGHT;
            double r = 3.6 + frac * 7.2;
            double a = tickCount * 0.26 + i * (Math.PI * 2.0) / 4.0 + frac * 8.0;
            boolean spark = i == 0 && tickCount % 3 == 0;
            level().addParticle(spark ? ParticleTypes.END_ROD : ParticleTypes.CHERRY_LEAVES,
                getX() + Math.cos(a) * r, getY() + h, getZ() + Math.sin(a) * r,
                -Math.sin(a) * 0.24, 0.16, Math.cos(a) * 0.24);
        }
    }

    private void applyWindEffects(int age) {
        if (!(level() instanceof ServerLevel sl)) return;
        double rScan = DivineDragonMath.TORNADO_UPDRAFT_RADIUS + 1.5;
        AABB zone = new AABB(getX() - rScan, getY() - 1.5, getZ() - rScan,
            getX() + rScan, getY() + DivineDragonMath.TORNADO_HEIGHT + 2.0, getZ() + rScan);

        LivingEntity owner = resolveOwner(sl);
        for (LivingEntity target : sl.getEntitiesOfClass(LivingEntity.class, zone)) {
            if (!target.isAlive() || target.isSpectator() || DivineDragon.isDragonOrPart(target)) continue;
            if (ownerId != null && ownerId.equals(target.getUUID())) continue;

            DivineDragonMath.TornadoEffect eff = DivineDragonMath.tornadoEffect(
                getX(), getZ(), getY(), target.getX(), target.getY(), target.getZ());
            if (eff.inCore()) {
                int nextAllowed = hitCooldowns.getOrDefault(target.getUUID(), 0);
                if (age >= nextAllowed) {
                    hitCooldowns.put(target.getUUID(), age + 12);
                    target.hurt(owner != null ? damageSources().mobAttack(owner) : damageSources().magic(), coreDamage);
                    target.push(eff.outX() * 0.95, 0.48, eff.outZ() * 0.95);
                    target.hurtMarked = true;
                }
            } else if (eff.inUpdraft()) {
                // Ease off the lift once the target reaches the top of the updraft.
                Vec3 vel = target.getDeltaMovement();
                double maxAirY = getY() + 16.0;
                double vy = target.getY() < maxAirY ? Math.max(vel.y, 0.60) : Math.max(vel.y, 0.10);
                target.setDeltaMovement(vel.x, vy, vel.z);
                target.fallDistance = 0.0F;
                target.hurtMarked = true;
            }
        }
    }

    private LivingEntity resolveOwner(ServerLevel level) {
        if (ownerId == null) return null;
        Entity e = level.getEntity(ownerId);
        return e instanceof LivingEntity living ? living : null;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return new AABB(getX() - 16.0, getY() - 2.0, getZ() - 16.0,
            getX() + 16.0, getY() + DivineDragonMath.TORNADO_HEIGHT + 6.0, getZ() + 16.0);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 260.0 * 260.0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) ownerId = tag.getUUID("Owner");
        orbitCenterX = tag.getDouble("OrbitX");
        orbitCenterZ = tag.getDouble("OrbitZ");
        orbitRadius = tag.getDouble("OrbitR");
        orbitAngle = tag.getDouble("OrbitAng");
        angularSpeed = tag.getDouble("AngSpd");
        coreDamage = tag.getFloat("Damage");
        entityData.set(DATA_MAX_AGE, tag.getInt("MaxAge"));
        serverAge = Math.max(0, tag.getInt("Age"));
        entityData.set(DATA_SPAWN_TICK, level().getGameTime() - serverAge);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (ownerId != null) tag.putUUID("Owner", ownerId);
        tag.putDouble("OrbitX", orbitCenterX);
        tag.putDouble("OrbitZ", orbitCenterZ);
        tag.putDouble("OrbitR", orbitRadius);
        tag.putDouble("OrbitAng", orbitAngle);
        tag.putDouble("AngSpd", angularSpeed);
        tag.putFloat("Damage", coreDamage);
        tag.putInt("MaxAge", maxAge());
        tag.putInt("Age", serverAge);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
