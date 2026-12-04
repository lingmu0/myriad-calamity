package net.xuwu.myriadcalamity.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.MyriadCalamity;

/** An owned pearl whose teleport requires a walkable landing close to the impact. */
public final class StevePearl extends ThrowableItemProjectile {
    private static final int MAX_FLIGHT_TICKS = 65;
    private static final int[] LANDING_HEIGHT_OFFSETS = {0, 1, -1, 2, -2};

    public StevePearl(EntityType<? extends StevePearl> type, Level level) {
        super(type, level);
    }

    static boolean launch(SteveBoss owner, Vec3 velocity) {
        StevePearl pearl = new StevePearl(MyriadCalamity.STEVE_PEARL.get(), owner.level());
        pearl.setOwner(owner);
        pearl.setPos(owner.getX(), owner.getEyeY() - 0.1, owner.getZ());
        pearl.setDeltaMovement(velocity);
        if (!owner.level().addFreshEntity(pearl)) return false;
        owner.playSound(SoundEvents.ENDER_PEARL_THROW, 0.7F, 1.0F);
        return true;
    }

    @Override
    protected Item getDefaultItem() {
        return Items.ENDER_PEARL;
    }

    @Override
    public void tick() {
        if (!level().isClientSide() && (tickCount >= MAX_FLIGHT_TICKS || !(getOwner() instanceof SteveBoss steve)
            || !steve.isAlive() || steve.level() != level())) {
            discard();
            return;
        }
        super.tick();
    }

    @Override
    protected void onHit(HitResult result) {
        if (!(level() instanceof ServerLevel server)) return;
        Vec3 impact = result.getLocation();
        portalParticles(server, impact, 16);
        if (getOwner() instanceof SteveBoss steve && steve.isAlive() && steve.level() == server) {
            Vec3 openSide = impact.subtract(getDeltaMovement().normalize().scale(0.05));
            BlockPos near = result instanceof BlockHitResult hit
                ? hit.getBlockPos().relative(hit.getDirection())
                : BlockPos.containing(openSide);
            Vec3 landing = findLanding(server, steve, openSide, near);
            if (landing != null) {
                Vec3 departure = steve.position();
                steve.stopRiding();
                steve.getNavigation().stop();
                steve.teleportTo(landing.x, landing.y, landing.z);
                steve.setDeltaMovement(Vec3.ZERO);
                steve.resetFallDistance();
                teleportEffect(server, departure);
                teleportEffect(server, landing);
            }
        }
        discard();
    }

    private static Vec3 findLanding(ServerLevel server, SteveBoss steve, Vec3 openSide, BlockPos near) {
        for (int radius = 0; radius <= 2; radius++) {
            for (int dy : LANDING_HEIGHT_OFFSETS) {
                for (int dx = -radius; dx <= radius; dx++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                        BlockPos feet = near.offset(dx, dy, dz);
                        if (server.isOutsideBuildHeight(feet.above()) || server.isOutsideBuildHeight(feet.below()) || !server.hasChunkAt(feet)
                            || !server.getWorldBorder().isWithinBounds(feet)) continue;
                        BlockPos floor = feet.below();
                        if (!server.getBlockState(floor).isFaceSturdy(server, floor, Direction.UP)
                            || !server.getFluidState(feet).isEmpty() || server.getFluidState(floor).is(FluidTags.LAVA)
                            || server.getBlockState(feet).is(Blocks.COBWEB)
                            || server.getBlockState(feet).is(Blocks.POWDER_SNOW)) continue;
                        Vec3 position = Vec3.atBottomCenterOf(feet);
                        AABB bounds = steve.getBoundingBox().move(position.subtract(steve.position()));
                        if (server.noCollision(steve, bounds) && server.clip(new ClipContext(openSide, position.add(0.0, 0.4, 0.0),
                            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, steve)).getType() == HitResult.Type.MISS) return position;
                    }
                }
            }
        }
        return null;
    }

    private static void portalParticles(ServerLevel server, Vec3 position, int count) {
        server.sendParticles(ParticleTypes.PORTAL, position.x, position.y, position.z, count, 0.35, 0.3, 0.35, 0.6);
    }

    private static void teleportEffect(ServerLevel server, Vec3 position) {
        portalParticles(server, position.add(0, 0.8, 0), 24);
        server.playSound(null, position.x, position.y, position.z, SoundEvents.ENDERMAN_TELEPORT,
            SoundSource.HOSTILE, 0.9F, 1.1F);
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }
}
