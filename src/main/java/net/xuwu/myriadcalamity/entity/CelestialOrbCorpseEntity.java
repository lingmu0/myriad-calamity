package net.xuwu.myriadcalamity.entity;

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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.network.NetworkHooks;
import net.xuwu.myriadcalamity.MyriadCalamity;

/**
 * Dormant Celestial Core orb dropped when Celestial Champion Phase 3 is defeated
 * (faithful to DST's alterguardian_phase3deadorb).
 *
 * Hit or right-click with a Pickaxe (or break in 3 hits) to shatter it in a radiant beam and receive
 * the Enlightened Crown + Charged Moonglass. Auto-opens after 30 seconds as a safety fallback.
 */
public final class CelestialOrbCorpseEntity extends Entity {
    private static final EntityDataAccessor<Integer> DATA_HITS_LEFT = SynchedEntityData.defineId(CelestialOrbCorpseEntity.class, EntityDataSerializers.INT);
    private static final int AUTO_OPEN_TICKS = 600; // 30s safety fallback

    public CelestialOrbCorpseEntity(EntityType<? extends CelestialOrbCorpseEntity> type, Level level) {
        super(type, level);
    }

    public static CelestialOrbCorpseEntity create(Level level, double x, double y, double z) {
        CelestialOrbCorpseEntity orb = new CelestialOrbCorpseEntity(MyriadCalamity.CELESTIAL_ORB_CORPSE.get(), level);
        orb.setPos(x, y, z);
        return orb;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(DATA_HITS_LEFT, 3);
    }

    @Override
    public boolean isPickable() { return true; }

    @Override
    public boolean canBeCollidedWith() { return true; }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (tickCount % 3 == 0) {
                double a = tickCount * 0.25;
                level().addParticle(ParticleTypes.GLOW,
                    getX() + Math.cos(a) * 0.85, getY() + 0.75 + Math.sin(a * 0.5) * 0.2, getZ() + Math.sin(a) * 0.85,
                    0, 0.03, 0);
            }
            return;
        }
        if (tickCount >= AUTO_OPEN_TICKS) {
            crackAndDropLoot();
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (level().isClientSide) return InteractionResult.SUCCESS;
        ItemStack stack = player.getItemInHand(hand);
        int dmg = stack.is(ItemTags.PICKAXES) ? 3 : 1;
        applyMineHit(dmg);
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved()) return false;
        int dmg = 1;
        if (source.getEntity() instanceof Player player && player.getMainHandItem().is(ItemTags.PICKAXES)) {
            dmg = 2;
        }
        applyMineHit(dmg);
        return true;
    }

    private void applyMineHit(int dmg) {
        int remaining = entityData.get(DATA_HITS_LEFT) - dmg;
        entityData.set(DATA_HITS_LEFT, Math.max(0, remaining));
        if (remaining <= 0) {
            crackAndDropLoot();
        } else {
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.BLOCKS, 1.0F, 1.15F);
            if (level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.GLOW, getX(), getY() + 0.7, getZ(), 10, 0.4, 0.4, 0.4, 0.05);
            }
        }
    }

    private void crackAndDropLoot() {
        if (isRemoved()) return;
        if (level() instanceof ServerLevel sl) {
            sl.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.2F, 1.25F);
            sl.playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1.0F, 0.9F);
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SEA_LANTERN.defaultBlockState()),
                getX(), getY() + 0.7, getZ(), 32, 0.6, 0.6, 0.6, 0.2);
            sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.8, getZ(), 28, 0.5, 1.2, 0.5, 0.12);
            sl.addFreshEntity(CelestialHazardEntity.createSkyPillar(sl, getX(), getY(), getZ(), 1.4F, 24));

            dropItem(sl, new ItemStack(MyriadCalamity.ENLIGHTENED_CROWN.get(), 1));
            dropItem(sl, new ItemStack(MyriadCalamity.CHARGED_MOONGLASS.get(), 4 + random.nextInt(3)));
            dropItem(sl, new ItemStack(MyriadCalamity.MOONGLASS_SHARD.get(), 8 + random.nextInt(5)));
        }
        discard();
    }

    private void dropItem(ServerLevel sl, ItemStack stack) {
        ItemEntity ie = new ItemEntity(sl, getX(), getY() + 0.5, getZ(), stack);
        ie.setDeltaMovement((random.nextDouble() - 0.5) * 0.25, 0.35 + random.nextDouble() * 0.15, (random.nextDouble() - 0.5) * 0.25);
        ie.setGlowingTag(true);
        sl.addFreshEntity(ie);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(DATA_HITS_LEFT, Math.max(1, tag.getInt("HitsLeft")));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("HitsLeft", entityData.get(DATA_HITS_LEFT));
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
