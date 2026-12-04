package net.xuwu.myriadcalamity.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.MyriadCalamity;

/** A short-lived combat bobber. The owner controls when to cast and how to follow up. */
public final class SteveFishingHook extends ThrowableProjectile {
    private static final int MAX_FLIGHT_TICKS = 24;

    public SteveFishingHook(EntityType<? extends SteveFishingHook> type, Level level) {
        super(type, level);
    }

    static boolean launch(SteveBoss owner, Vec3 velocity) {
        SteveFishingHook hook = new SteveFishingHook(MyriadCalamity.STEVE_HOOK.get(), owner.level());
        hook.setOwner(owner);
        hook.setPos(owner.getX(), owner.getEyeY() - 0.1, owner.getZ());
        hook.setDeltaMovement(velocity);
        if (!owner.level().addFreshEntity(hook)) return false;
        owner.playSound(SoundEvents.FISHING_BOBBER_THROW, 0.7F, 1.0F);
        return true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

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
        if (result instanceof EntityHitResult hit && getOwner() instanceof SteveBoss steve
            && hit.getEntity() instanceof LivingEntity target && target == steve.getTarget()) {
            Vec3 pull = steve.position().subtract(target.position());
            Vec3 horizontal = new Vec3(pull.x, 0, pull.z).normalize().scale(0.95);
            double lift = Math.max(0.13, Math.min(0.38, 0.16 + pull.y * 0.08));
            target.setSprinting(false);
            target.setDeltaMovement(target.getDeltaMovement().scale(0.35).add(horizontal.x, lift, horizontal.z));
            target.hurtMarked = true;
            Vec3 contact = result.getLocation();
            server.sendParticles(ParticleTypes.CRIT, contact.x, contact.y, contact.z, 6, 0.15, 0.15, 0.15, 0.04);
            steve.playSound(SoundEvents.FISHING_BOBBER_RETRIEVE, 0.9F, 0.9F);
            steve.onFishingHookReel();
        }
        discard();
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }
}
