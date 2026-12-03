package net.xuwu.myriadcalamity.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.MyriadCalamity;

/** Forge 1.20.1's wind-charge projectile. Steve's controller applies his launch impulse. */
public final class SteveWindCharge extends ThrowableItemProjectile {
    public SteveWindCharge(EntityType<? extends SteveWindCharge> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    static boolean launch(SteveBoss owner, Vec3 velocity) {
        SteveWindCharge charge = new SteveWindCharge(MyriadCalamity.STEVE_WIND_CHARGE.get(), owner.level());
        charge.setOwner(owner);
        charge.setPos(owner.getX(), owner.getY() + 0.3, owner.getZ());
        charge.setDeltaMovement(velocity);
        return owner.level().addFreshEntity(charge);
    }

    @Override
    protected Item getDefaultItem() {
        return MyriadCalamity.STEVE_WIND_CHARGE_ITEM.get();
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return false;
    }

    @Override
    public void tick() {
        if (!level().isClientSide && (tickCount >= 8 || !(getOwner() instanceof SteveBoss steve)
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
        server.sendParticles(ParticleTypes.CLOUD, impact.x, impact.y + 0.15, impact.z, 24, 0.35, 0.25, 0.35, 0.16);
        server.sendParticles(ParticleTypes.POOF, impact.x, impact.y + 0.15, impact.z, 12, 0.3, 0.2, 0.3, 0.12);
        server.playSound(null, impact.x, impact.y, impact.z, SoundEvents.TRIDENT_RIPTIDE_1, SoundSource.HOSTILE,
            0.8F, 1.3F);
        discard();
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }
}
