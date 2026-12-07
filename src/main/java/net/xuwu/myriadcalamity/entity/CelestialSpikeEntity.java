package net.xuwu.myriadcalamity.entity;

import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import net.xuwu.myriadcalamity.MyriadCalamity;

/**
 * Phase 2 Moonglass Spike obstacle entity.
 * Erupts dealing puncture damage; persists 20s as a solid obstacle and shatters in 1 Pickaxe hit (2 normal hits).
 */
public final class CelestialSpikeEntity extends Entity {
    private static final EntityDataAccessor<Integer> DATA_HITS_LEFT = SynchedEntityData.defineId(CelestialSpikeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_BREAKING = SynchedEntityData.defineId(CelestialSpikeEntity.class, EntityDataSerializers.BOOLEAN);
    private static final int LIFETIME_TICKS = 400; // 20s

    @Nullable
    private UUID ownerUuid;
    private float damage = 8.8F;
    private boolean erupted;
    private int breakTicks;

    public CelestialSpikeEntity(EntityType<? extends CelestialSpikeEntity> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
    }

    public static CelestialSpikeEntity create(Level level, double x, double y, double z, @Nullable CelestialChampion owner, float damage) {
        CelestialSpikeEntity spike = new CelestialSpikeEntity(MyriadCalamity.CELESTIAL_SPIKE.get(), level);
        spike.setPos(x, y, z);
        spike.setYRot(level.random.nextFloat() * 360.0F);
        spike.ownerUuid = owner != null ? owner.getUUID() : null;
        spike.damage = damage;
        return spike;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(DATA_HITS_LEFT, 2);
        entityData.define(DATA_BREAKING, false);
    }

    public boolean isBreaking() { return entityData.get(DATA_BREAKING); }
    public int breakTicks() { return breakTicks; }

    @Override
    public boolean canBeCollidedWith() { return !isBreaking(); }

    @Override
    public boolean isPickable() { return !isBreaking(); }

    @Override
    public boolean isPushable() { return false; }

    @Override
    public void tick() {
        super.tick();
        if (isBreaking()) {
            breakTicks++;
            if (!level().isClientSide && breakTicks >= 6) {
                discard();
            }
            return;
        }
        if (!level().isClientSide) {
            if (!erupted && tickCount >= 3) {
                erupted = true;
                doEruptionHit();
            }
            if (tickCount >= LIFETIME_TICKS) {
                shatter(false);
            }
        }
    }

    private void doEruptionHit() {
        if (!(level() instanceof ServerLevel sl)) return;
        sl.playSound(null, getX(), getY(), getZ(), MyriadCalamity.CELESTIAL_SPIKE_ERUPT.get(), SoundSource.HOSTILE, 0.7F, 0.92F + random.nextFloat() * 0.2F);
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PRISMARINE.defaultBlockState()),
            getX(), getY() + 0.5, getZ(), 10, 0.35, 0.4, 0.35, 0.12);

        Entity owner = ownerUuid != null ? sl.getEntity(ownerUuid) : null;
        AABB box = getBoundingBox().inflate(0.45, 0.3, 0.45);
        List<LivingEntity> victims = sl.getEntitiesOfClass(LivingEntity.class, box,
            e -> e.isAlive() && !(e instanceof CelestialChampion) && e != owner);
        boolean hitAny = false;
        for (LivingEntity victim : victims) {
            DamageSource src = owner instanceof LivingEntity lo
                ? sl.damageSources().mobAttack(lo)
                : sl.damageSources().magic();
            if (victim.hurt(src, damage)) {
                hitAny = true;
                Vec3 v = victim.getDeltaMovement();
                victim.setDeltaMovement(v.x * 0.5, Math.max(v.y, 0.36), v.z * 0.5);
                victim.hurtMarked = true;
            }
        }
        // Faithful to DST: if the spike directly impaled a target on eruption, it shatters right away
        if (hitAny) {
            shatter(false);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isBreaking()) return false;
        int dmgHits = 1;
        if (source.getEntity() instanceof Player player) {
            ItemStack held = player.getMainHandItem();
            if (held.is(ItemTags.PICKAXES)) {
                dmgHits = 2; // 1-hit shatter with any Pickaxe!
            }
        } else if (source.getEntity() instanceof CelestialChampion) {
            dmgHits = 2;
        }
        int remaining = entityData.get(DATA_HITS_LEFT) - dmgHits;
        entityData.set(DATA_HITS_LEFT, Math.max(0, remaining));
        if (remaining <= 0) {
            shatter(true);
        } else {
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_HIT, SoundSource.BLOCKS, 0.9F, 1.25F);
        }
        return true;
    }

    public void shatter(boolean byPlayer) {
        if (isBreaking()) return;
        entityData.set(DATA_BREAKING, true);
        breakTicks = 0;
        if (level() instanceof ServerLevel sl) {
            sl.playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 0.85F, 1.15F + random.nextFloat() * 0.15F);
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SEA_LANTERN.defaultBlockState()),
                getX(), getY() + 1.0, getZ(), 14, 0.35, 0.7, 0.35, 0.14);
            sl.sendParticles(ParticleTypes.GLOW, getX(), getY() + 1.0, getZ(), 6, 0.3, 0.6, 0.3, 0.02);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) ownerUuid = tag.getUUID("Owner");
        damage = tag.getFloat("Damage");
        erupted = tag.getBoolean("Erupted");
        entityData.set(DATA_HITS_LEFT, Math.max(1, tag.getInt("HitsLeft")));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (ownerUuid != null) tag.putUUID("Owner", ownerUuid);
        tag.putFloat("Damage", damage);
        tag.putBoolean("Erupted", erupted);
        tag.putInt("HitsLeft", entityData.get(DATA_HITS_LEFT));
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
