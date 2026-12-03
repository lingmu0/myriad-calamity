package net.xuwu.myriadcalamity.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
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
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.network.NetworkHooks;
import net.xuwu.myriadcalamity.MyriadCalamity;

public final class DebugProjectile extends Projectile implements IEntityAdditionalSpawnData {
    private static final int MAX_TICKS = 160;
    private static final double MAX_RANGE = 180.0;
    private static final float HIT_MARGIN = 0.1F;

    private Vec3 flightVelocity = Vec3.ZERO;
    private Vec3 serverPosition;
    private double distanceLeft = MAX_RANGE;
    private float damage;

    public DebugProjectile(EntityType<? extends DebugProjectile> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public static void fire(ServerLevel level, Player player, float speed, float damage) {
        DebugProjectile projectile = MyriadCalamity.DEBUG_PROJECTILE.get().create(level);
        if (projectile == null) return;
        projectile.setPos(player.getEyePosition());
        projectile.setOwner(player);
        projectile.flightVelocity = player.getLookAngle().normalize().scale(speed);
        projectile.setDeltaMovement(projectile.flightVelocity);
        projectile.damage = damage;
        level.addFreshEntity(projectile);
    }

    public Vec3 flightVelocity() { return flightVelocity; }

    @Override
    protected void defineSynchedData() {}

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) {
            setPos(serverPosition != null ? serverPosition : position().add(flightVelocity));
            serverPosition = null;
            return;
        }

        Vec3 from = position();
        double speed = flightVelocity.length();
        if (speed <= 1.0E-6) {
            discard();
            return;
        }
        double step = Math.min(distanceLeft, speed);
        Vec3 to = from.add(flightVelocity.scale(step / speed));
        HitResult hit = findHit(server, from, to);
        if (hit.getType() != HitResult.Type.MISS && !ForgeEventFactory.onProjectileImpact(this, hit)) {
            Vec3 impact = hit.getLocation();
            setPos(impact);
            if (hit instanceof EntityHitResult entityHit) {
                entityHit.getEntity().hurt(damageSources().thrown(this, getOwner()), damage);
            }
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, impact.x, impact.y, impact.z, 9, .12, .12, .12, .08);
            server.playSound(null, impact.x, impact.y, impact.z, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, .8F, 1.4F);
            discard();
            return;
        }
        setPos(to);
        distanceLeft -= step;
        if (tickCount >= MAX_TICKS || distanceLeft <= 0.0) discard();
    }

    private HitResult findHit(ServerLevel server, Vec3 from, Vec3 to) {
        var blockHit = server.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 end = blockHit.getType() == HitResult.Type.MISS ? to : blockHit.getLocation();
        // The level-based sweep checks box entry points, so handle a shot starting inside a target first.
        for (Entity overlapping : server.getEntities(this, new AABB(from, from).inflate(HIT_MARGIN), this::canHitEntity)) {
            if (overlapping.getBoundingBox().inflate(HIT_MARGIN).contains(from)) return new EntityHitResult(overlapping, from);
        }
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(server, this, from, end,
            getBoundingBox().expandTowards(end.subtract(from)).inflate(HIT_MARGIN), this::canHitEntity, HIT_MARGIN);
        if (hit == null) return blockHit;
        Entity target = hit.getEntity();
        Vec3 contact = target.getBoundingBox().inflate(HIT_MARGIN).clip(from, end).orElse(end);
        return new EntityHitResult(target, contact);
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return entity != getOwner() && !entity.isSpectator() && super.canHitEntity(entity);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().expandTowards(flightVelocity.scale(-0.7)).inflate(1.25);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        serverPosition = new Vec3(x, y, z);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public void writeSpawnData(FriendlyByteBuf buffer) {
        // Vanilla's spawn velocity fields clamp each component to 3.9 blocks per tick.
        buffer.writeDouble(flightVelocity.x);
        buffer.writeDouble(flightVelocity.y);
        buffer.writeDouble(flightVelocity.z);
    }

    @Override
    public void readSpawnData(FriendlyByteBuf buffer) {
        flightVelocity = new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
        setDeltaMovement(flightVelocity);
    }
}
