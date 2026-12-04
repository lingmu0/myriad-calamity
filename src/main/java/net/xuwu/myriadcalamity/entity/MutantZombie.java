/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Derived from Mutant Monsters 1.21.1, commit 15e00d5b8cacfffeafc484a28743897ba03cec13.
 * Copyright (c) the Mutant Monsters authors and contributors (shcott21, Chumbanotz, Fuzs, tdstress).
 * Modified for Myriad Calamity, 2026-12-01. See NOTICE.md and LICENSE.
 */
package net.xuwu.myriadcalamity.entity;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveThroughVillageGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.mutant.MutantCombat;
import net.xuwu.myriadcalamity.mutant.MutantRegistry;
import net.xuwu.myriadcalamity.mutant.world.entity.EntityAnimation;
import net.xuwu.myriadcalamity.mutant.world.entity.ai.goal.AnimationGoal;
import net.xuwu.myriadcalamity.mutant.world.entity.ai.goal.AvoidDamageGoal;
import net.xuwu.myriadcalamity.mutant.world.entity.ai.goal.HurtByNearestTargetGoal;
import net.xuwu.myriadcalamity.mutant.world.entity.ai.goal.MutantMeleeAttackGoal;
import net.xuwu.myriadcalamity.mutant.world.entity.mutant.AbstractMutantMonster;
import net.xuwu.myriadcalamity.mutant.world.level.SeismicWave;
import net.xuwu.myriadcalamity.mutant.world.level.ZombieResurrection;
import net.xuwu.myriadcalamity.world.ZombossArena;

public class MutantZombie extends AbstractMutantMonster {
    public static final int MAX_VANISH_TIME = 100;
    public static final int MAX_DEATH_TIME = 140;
    public static final EntityAnimation SLAM_GROUND_ANIMATION = new EntityAnimation(25);
    public static final EntityAnimation THROW_ANIMATION = new EntityAnimation(15);
    public static final EntityAnimation ROAR_ANIMATION = new EntityAnimation(120);
    private static final EntityDataAccessor<Integer> LIVES = SynchedEntityData.defineId(MutantZombie.class,
            EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> THROW_ATTACK_STATE = SynchedEntityData.defineId(MutantZombie.class,
            EntityDataSerializers.BYTE);
    private static final EntityAnimation[] ANIMATIONS = new EntityAnimation[]{
            SLAM_GROUND_ANIMATION, THROW_ANIMATION, ROAR_ANIMATION
    };
    private final List<SeismicWave> seismicWaveList;
    private final List<ZombieResurrection> resurrectionList;
    public int throwHitTick;
    public int throwFinishTick;
    public int vanishTime;
    private EntityAnimation animation;
    private int animationTick;
    private DamageSource deathCause;

    public MutantZombie(EntityType<? extends MutantZombie> type, Level worldIn) {
        super(type, worldIn);
        this.animation = EntityAnimation.NONE;
        this.throwHitTick = -1;
        this.throwFinishTick = -1;
        this.seismicWaveList = new ArrayList<>();
        this.resurrectionList = new ArrayList<>();
        this.xpReward = 30;
    }

    public static AttributeSupplier.Builder registerAttributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 150.0)
                .add(Attributes.ATTACK_DAMAGE, 12.0)
                .add(Attributes.FOLLOW_RANGE, 35.0)
                .add(Attributes.MOVEMENT_SPEED, 0.26)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new SlamGroundGoal(this));
        this.goalSelector.addGoal(0, new RoarGoal(this));
        this.goalSelector.addGoal(0, new ThrowAttackGoal(this));
        this.goalSelector.addGoal(1, new MutantMeleeAttackGoal(this, 1.2).setMaxAttackTick(0));
        this.goalSelector.addGoal(2, new AvoidDamageGoal(this, 1.0));
        this.goalSelector.addGoal(3, new MoveThroughVillageGoal(this, 1.0, true, 4, () -> false));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 1.0));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(0, new HurtByNearestTargetGoal(this, WitherBoss.class).setAlertOthers());
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
        this.targetSelector.addGoal(2,
                new NearestAttackableTargetGoal<>(this, Player.class, true).setUnseenMemoryTicks(300));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, true));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LIVES, 3);
        builder.define(THROW_ATTACK_STATE, (byte) 0);
    }

    public int getRemainingLives() {
        return this.entityData.get(LIVES);
    }

    private void setRemainingLives(int lives) {
        this.entityData.set(LIVES, lives);
    }

    public boolean hasThrowAttackHit() {
        return (this.entityData.get(THROW_ATTACK_STATE) & 1) != 0;
    }

    private void setThrowAttackHit(boolean hit) {
        byte b0 = this.entityData.get(THROW_ATTACK_STATE);
        this.entityData.set(THROW_ATTACK_STATE, hit ? (byte) (b0 | 1) : (byte) (b0 & -2));
    }

    public boolean isThrowAttackFinished() {
        return (this.entityData.get(THROW_ATTACK_STATE) & 2) != 0;
    }

    private void setThrowAttackFinished(boolean finished) {
        byte b0 = this.entityData.get(THROW_ATTACK_STATE);
        this.entityData.set(THROW_ATTACK_STATE, finished ? (byte) (b0 | 2) : (byte) (b0 & -3));
    }

    @Override
    public EntityAnimation getAnimation() {
        return this.animation;
    }

    @Override
    public void setAnimation(EntityAnimation animation) {
        this.animation = animation;
    }

    @Override
    public EntityAnimation[] getAnimations() {
        return ANIMATIONS;
    }

    @Override
    public int getAnimationTick() {
        return this.animationTick;
    }

    @Override
    public void setAnimationTick(int tick) {
        this.animationTick = tick;
    }

    @Override
    protected void tickHeadTurn(float yRot) {
        if (this.deathTime <= 0) {
            super.tickHeadTurn(yRot);
        }
    }

    @Override
    public int getMaxSpawnClusterSize() {
        return 1;
    }

    @Override
    public int getMaxFallDistance() {
        return this.getTarget() != null ? (int) this.distanceTo(this.getTarget()) : 3;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 vec) {
        // we cannot use #mobInteract as it does not trigger for dead mobs
        if (player.isSpectator()) return InteractionResult.PASS;
        ItemStack itemInHand = player.getItemInHand(hand);
        ItemStack itemInHandCopy = itemInHand.copy();
        InteractionResult interactionResult = this.deadMobInteract(player, hand);
        if (interactionResult.consumesAction()) {
            if (player.getAbilities().instabuild && itemInHand == player.getItemInHand(hand)
                    && itemInHand.getCount() < itemInHandCopy.getCount()) {
                itemInHand.setCount(itemInHandCopy.getCount());
            }
            if (itemInHand.isEmpty() && !player.getAbilities().instabuild) {
                player.setItemInHand(hand, ItemStack.EMPTY);
            }
            this.gameEvent(GameEvent.ENTITY_INTERACT);

            return interactionResult;
        }

        return super.interact(player, hand, vec);
    }

    private InteractionResult deadMobInteract(Player player, InteractionHand interactionHand) {
        ItemStack itemInHand = player.getItemInHand(interactionHand);
        if (itemInHand.is(ItemTags.CREEPER_IGNITERS) && !this.isAlive() && !this.isOnFire()
                && !this.isInWaterOrRain()) {
            this.level()
                    .playSound(player,
                            this.getX(),
                            this.getY(),
                            this.getZ(),
                            SoundEvents.FLINTANDSTEEL_USE,
                            this.getSoundSource(),
                            1.0F,
                            this.random.nextFloat() * 0.4F + 0.8F);
            if (!this.level().isClientSide()) {
                this.igniteForSeconds(8.0F);
                if (!itemInHand.isDamageableItem()) {
                    itemInHand.shrink(1);
                } else {
                    itemInHand.hurtAndBreak(1, player, interactionHand);
                }
                player.awardStat(Stats.ITEM_USED.get(itemInHand.getItem()));
            }
            return this.level().isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
        } else {
            return InteractionResult.PASS;
        }
    }

    @Override
    public void igniteForTicks(int ticks) {
        super.igniteForTicks(ticks);
        if (this.level() instanceof ServerLevel && this.isDeadOrDying()) {
            this.setRemainingLives(0);
        }
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity entityIn) {
        if (!MutantCombat.canHarm(this, entityIn)) return false;
        if (!this.isAnimationPlaying()) {
            if (entityIn.getVehicle() != this && this.random.nextInt(5) != 0) {
                if (this.onGround() || !this.getInBlockState().getFluidState().isEmpty()) {
                    this.animation = SLAM_GROUND_ANIMATION;
                }
            } else {
                this.animation = THROW_ANIMATION;
            }
        }

        return true;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        if (!this.isAnimationPlaying() && this.getTarget() != null
                && Math.abs(this.getY() - this.getTarget().getY()) <= 1.0
                && this.distanceToSqr(this.getTarget()) <= 49.0 && this.random.nextInt(20) == 0) {
            this.animation = SLAM_GROUND_ANIMATION;
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (this.isInvulnerableTo(level, source)) {
            return false;
        } else {
            Entity entity = source.getEntity();
            return (entity == null || this.canHarm(entity) && (this.animation != THROW_ANIMATION
                    || entity != this.getTarget())) && super.hurtServer(level, source, amount);
        }
    }

    @Override
    protected void updateNoActionTime() {
        // NO-OP
    }

    @Override
    public void tick() {
        super.tick();
        this.fixRotation();
        this.updateAnimation();
        this.updateMeleeGrounds();
        if (this.level().isDarkOutside() && this.tickCount % 100 == 0 && this.isAlive()
                && this.getHealth() < this.getMaxHealth()) {
            this.heal(2.0F);
        }

        for (int i = this.resurrectionList.size() - 1; i >= 0; --i) {
            ZombieResurrection zr = this.resurrectionList.get(i);
            if (!zr.update(this)) {
                this.resurrectionList.remove(zr);
            }
        }

        if (this.getHealth() > 0.0F) {
            this.deathTime = 0;
            this.vanishTime = 0;
        }
    }

    private void fixRotation() {
        float yaw = this.yHeadRot - this.yBodyRot;
        while (yaw < -180.0F) {
            yaw += 360.0F;
        }

        while (yaw >= 180.0F) {
            yaw -= 360.0F;
        }

        float offset = 0.1F;
        if (this.animation == SLAM_GROUND_ANIMATION) {
            offset = 0.2F;
        }

        this.yBodyRot += yaw * offset;
    }

    private void updateAnimation() {
        if (this.isAnimationPlaying()) {
            ++this.animationTick;
        }

        if (this.level().isClientSide()) {
            if (this.animation == THROW_ANIMATION) {
                if (this.hasThrowAttackHit()) {
                    if (this.throwHitTick == -1) {
                        this.throwHitTick = 0;
                    }

                    ++this.throwHitTick;
                }

                if (this.isThrowAttackFinished()) {
                    if (this.throwFinishTick == -1) {
                        this.throwFinishTick = 0;
                    }

                    ++this.throwFinishTick;
                }
            } else {
                this.throwHitTick = -1;
                this.throwFinishTick = -1;
            }
        }
    }

    private void updateMeleeGrounds() {
        if (this.level() instanceof ServerLevel serverLevel && !this.seismicWaveList.isEmpty()) {
            SeismicWave wave = this.seismicWaveList.remove(0);
            if (!MutantCombat.waveInsideRoom(serverLevel, wave)) return;
            wave.affectBlocks(serverLevel, this);
            AABB box = new AABB(wave.getX(),
                    (double) wave.getY() + 1.0,
                    wave.getZ(),
                    (double) wave.getX() + 1.0,
                    (double) wave.getY() + 2.0,
                    (double) wave.getZ() + 1.0);
            if (wave.isFirst()) {
                double addScale = this.random.nextDouble() * 0.75;
                box = box.inflate(0.25 + addScale, 0.25 + addScale * 0.5, 0.25 + addScale);
            }

            DamageSource source = MutantCombat.damage(serverLevel,
                    MutantRegistry.MUTANT_ZOMBIE_SEISMIC_WAVE_DAMAGE_TYPE,
                    this);

            for (Entity entity : serverLevel
                    .getEntities(this, box, EntitySelector.NO_CREATIVE_OR_SPECTATOR.and(this::canHarm))) {
                if (entity instanceof LivingEntity living && living.hurtServer(serverLevel, source,
                        wave.isFirst() ? (float) (9 + this.random.nextInt(4)) : (float) (6 + this.random.nextInt(3)))
                        && this.random.nextInt(5) == 0) {
                    living.addEffect(new MobEffectInstance(MobEffects.HUNGER, 160, 1));
                }

                double x = entity.getX() - this.getX();
                double z = entity.getZ() - this.getZ();
                double d = Math.max(1.0E-6, Math.sqrt(x * x + z * z));
                entity.setDeltaMovement(x / d * 0.3, 0.04, z / d * 0.3);
                MutantCombat.sendPlayerVelocityPacket(entity);
            }
        }
    }

    @Override
    protected boolean canRide(Entity entityIn) {
        return false;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    protected void blockedByItem(LivingEntity livingEntity) {
        livingEntity.hurtMarked = true;
    }

    @Override
    public void die(DamageSource damageSource) {
        if (!this.level().isClientSide()) {
            if (this.isOnFire()) {
                this.setRemainingLives(0);
            }

            this.deathCause = damageSource;
            for (WrappedGoal goal : this.goalSelector.getAvailableGoals()) {
                if (goal.isRunning()) {
                    goal.stop();
                }
            }
            this.setLastHurtMob(this.getLastHurtByMob());
            this.level().broadcastEntityEvent(this, (byte) 3);
            if (this.lastHurtByPlayerMemoryTime > 0) {
                this.lastHurtByPlayerMemoryTime += MAX_DEATH_TIME;
            }
        }
    }

    @Override
    protected void tickDeath() {
        if (this.getRemainingLives() > 0) {
            if (++this.deathTime >= MAX_DEATH_TIME) {
                this.deathTime = 0;
                this.deathCause = null;
                this.setHealth(this.getMaxHealth() / 4.0F);
                this.setRemainingLives(this.getRemainingLives() - 1);
            }
        } else {
            if (this.deathTime > MAX_VANISH_TIME) {
                this.deathTime--;
            } else if (this.deathTime < MAX_VANISH_TIME) {
                this.deathTime++;
            }

            if (++this.vanishTime >= MAX_VANISH_TIME) {
                DamageSource killedByDamageSource = this.deathCause;
                super.die(killedByDamageSource != null ? killedByDamageSource : this.damageSources().generic());
                super.tickDeath();
            }
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 60) {
            this.makePoofParticles();
        } else {
            super.handleEntityEvent(id);
        }
    }

    public void makePoofParticles() {
        for (int i = 0; i < 30; ++i) {
            double d0 = this.random.nextGaussian() * 0.02;
            double d1 = this.random.nextGaussian() * 0.02;
            double d2 = this.random.nextGaussian() * 0.02;
            this.level()
                    .addParticle(this.isOnFire() ? ParticleTypes.FLAME : ParticleTypes.POOF,
                            this.getRandomX(1.0),
                            this.getRandomY() + 0.5,
                            this.getRandomZ(1.0),
                            d0,
                            d1,
                            d2);
        }
    }

    @Override
    public void kill(ServerLevel level) {
        super.kill(level);
        this.setRemainingLives(0);
    }

    private boolean canHarm(Entity entity) {
        return MutantCombat.canHarm(this, entity) && entity.getType() != EntityType.ZOMBIE && entity.getType() != EntityType.ZOMBIE_VILLAGER
                && entity.getType() != EntityType.HUSK && entity.getType() != EntityType.DROWNED
                && !(entity instanceof MutantZombie);
    }

    @Override
    public boolean killedEntity(ServerLevel level, LivingEntity entity, DamageSource damageSource) {
        boolean bl = super.killedEntity(level, entity, damageSource);
        if (ZombossArena.inRealm(level)) return bl;
        if ((level.getDifficulty() == Difficulty.NORMAL || level.getDifficulty() == Difficulty.HARD)
                && entity instanceof Villager villager) {
            if (level.getDifficulty() != Difficulty.HARD && this.random.nextBoolean()) {
                return bl;
            }

            ZombieVillager zombieVillager = villager.convertTo(
                    EntityType.ZOMBIE_VILLAGER,
                    ConversionParams.single(villager, false, false),
                    EntitySpawnReason.CONVERSION,
                    converted -> {
                        converted.finalizeSpawn(level,
                                level.getCurrentDifficultyAt(converted.blockPosition()),
                                EntitySpawnReason.CONVERSION,
                                new Zombie.ZombieGroupData(false, true));
                        converted.setVillagerData(villager.getVillagerData());
                        converted.setGossips(villager.getGossips().copy());
                        converted.setTradeOffers(villager.getOffers().copy());
                        converted.setVillagerXp(villager.getVillagerXp());
                        if (!this.isSilent()) {
                            level.levelEvent(null, LevelEvent.SOUND_ZOMBIE_INFECTED, this.blockPosition(), 0);
                        }
                    });
            if (zombieVillager != null) {
                bl = false;
            }
        }

        return bl;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("Lives", this.getRemainingLives());
        output.putShort("VanishTime", (short) this.vanishTime);
        if (!this.resurrectionList.isEmpty()) {
            ValueOutput.ValueOutputList list = output.childrenList("Resurrections");
            for (ZombieResurrection resurrection : this.resurrectionList) {
                ValueOutput entry = list.addChild();
                entry.store("ResurrectionPosition", BlockPos.CODEC, resurrection);
                entry.putInt("Tick", resurrection.getTick());
            }
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        input.getInt("Lives").ifPresent(this::setRemainingLives);
        this.vanishTime = input.getShortOr("VanishTime", (short) 0);
        this.resurrectionList.clear();
        for (ValueInput entry : input.childrenListOrEmpty("Resurrections")) {
            entry.read("ResurrectionPosition", BlockPos.CODEC)
                    .ifPresent(blockPos -> this.resurrectionList.add(new ZombieResurrection(blockPos,
                            entry.getIntOr("Tick", 0))));
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return MutantRegistry.ENTITY_MUTANT_ZOMBIE_AMBIENT_SOUND_EVENT.value();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSourceIn) {
        return MutantRegistry.ENTITY_MUTANT_ZOMBIE_HURT_SOUND_EVENT.value();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return MutantRegistry.ENTITY_MUTANT_ZOMBIE_DEATH_SOUND_EVENT.value();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState blockIn) {
        if (this.deathTime == 0) {
            this.playSound(SoundEvents.ZOMBIE_STEP, 0.15F, 1.0F);
        }
    }

    @Override
    public void writeSpawnData(RegistryFriendlyByteBuf buffer) {
        super.writeSpawnData(buffer);
        buffer.writeVarInt(this.deathTime);
        buffer.writeVarInt(this.vanishTime);
        buffer.writeVarInt(this.throwHitTick);
        buffer.writeVarInt(this.throwFinishTick);
    }

    @Override
    public void readSpawnData(RegistryFriendlyByteBuf additionalData) {
        super.readSpawnData(additionalData);
        this.deathTime = additionalData.readVarInt();
        this.vanishTime = additionalData.readVarInt();
        this.throwHitTick = additionalData.readVarInt();
        this.throwFinishTick = additionalData.readVarInt();
    }

    static class ThrowAttackGoal extends AnimationGoal<MutantZombie> {
        private int finish = -1;

        public ThrowAttackGoal(MutantZombie mob) {
            super(mob);
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        protected EntityAnimation getAnimation() {
            return MutantZombie.THROW_ANIMATION;
        }

        @Override
        public boolean canUse() {
            return this.mob.getTarget() != null && super.canUse();
        }

        @Override
        public void start() {
            super.start();
            LivingEntity target = this.mob.getTarget();
            if (target != null) {
                target.stopRiding();
                double x = target.getX() - this.mob.getX();
                double z = target.getZ() - this.mob.getZ();
                double d = Math.max(1.0E-6, Math.sqrt(x * x + z * z));
                target.setDeltaMovement(x / d * 0.8, 1.6, z / d * 0.8);
                MutantCombat.sendPlayerVelocityPacket(target);
            }
        }

        @Override
        public boolean canContinueToUse() {
            if (this.finish >= 10) {
                return false;
            }
            LivingEntity target = this.mob.getTarget();
            if (target == null) {
                return false;
            } else if (!target.isAlive()) {
                return false;
            } else {
                return !(target instanceof Player) || !target.isSpectator() && !((Player) target).isCreative();
            }
        }

        @Override
        public void tick() {
            LivingEntity target = this.mob.getTarget();
            if (target != null) {
                this.mob.getNavigation().stop();
                this.mob.lookControl.setLookAt(target, 30.0F, 30.0F);
                if (this.mob.animationTick == MutantZombie.THROW_ANIMATION.duration()) {
                    this.mob.stuckSpeedMultiplier = Vec3.ZERO;
                    double d1 = target.getX() - this.mob.getX();
                    double d2 = target.getY() - this.mob.getY();
                    double x = target.getZ() - this.mob.getZ();
                    double z = Math.sqrt(d1 * d1 + d2 * d2 + x * x);
                    this.mob.setDeltaMovement(d1 / z * 3.4, d2 / z * 1.4, x / z * 3.4);
                } else if (this.mob.animationTick > MutantZombie.THROW_ANIMATION.duration()) {
                    double d1 = this.mob.getBbWidth() * 2.0F * this.mob.getBbWidth() * 2.0F;
                    double d2 = this.mob.distanceToSqr(target.getX(), target.getBoundingBox().minY, target.getZ());
                    if (d2 < d1 && !this.mob.hasThrowAttackHit()) {
                        this.mob.setThrowAttackHit(true);
                        if (this.mob.level() instanceof ServerLevel serverLevel
                                && !target.hurtServer(serverLevel, serverLevel.damageSources().mobAttack(this.mob),
                                        (float) this.mob.getAttributeValue(Attributes.ATTACK_DAMAGE))) {
                            MutantCombat.disableShield(target, 150);
                        }

                        double x = target.getX() - this.mob.getX();
                        double z = target.getZ() - this.mob.getZ();
                        double d = Math.max(1.0E-6, Math.sqrt(x * x + z * z));
                        target.setDeltaMovement(x / d * 0.6, -1.2, z / d * 0.6);
                        target.invulnerableTime = 10;
                        MutantCombat.sendPlayerVelocityPacket(target);
                        MutantCombat.stunRavager(target);
                        this.mob.playSound(MutantRegistry.ENTITY_MUTANT_ZOMBIE_GRUNT_SOUND_EVENT.value(),
                                0.3F,
                                0.8F + this.mob.random.nextFloat() * 0.4F);
                    }

                    if ((this.mob.onGround() || !this.mob.getInBlockState().getFluidState().isEmpty())
                            && !this.mob.isThrowAttackFinished()) {
                        this.finish = 0;
                        this.mob.setThrowAttackFinished(true);
                    }

                    if (this.finish >= 0) {
                        ++this.finish;
                    }
                }
            }
        }

        @Override
        public void stop() {
            super.stop();
            this.finish = -1;
            this.mob.setThrowAttackHit(false);
            this.mob.setThrowAttackFinished(false);
        }
    }

    static class RoarGoal extends AnimationGoal<MutantZombie> {
        public RoarGoal(MutantZombie mob) {
            super(mob);
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        protected EntityAnimation getAnimation() {
            return MutantZombie.ROAR_ANIMATION;
        }

        @Override
        public boolean canUse() {
            return this.mob.tickCount % 3 == 0 && !this.mob.isAnimationPlaying() && this.mob.getTarget() != null
                    && this.mob.onGround() && this.mob.resurrectionList.isEmpty()
                    && this.mob.distanceToSqr(this.mob.getTarget()) > 16.0
                    && this.mob.random.nextFloat() * 100.0F < 0.35F;
        }

        @Override
        public void start() {
            super.start();
            this.mob.invulnerableTime = 20;
            this.mob.ambientSoundTime = -this.mob.getAmbientSoundInterval();
        }

        @Override
        public void tick() {
            this.mob.getNavigation().stop();
            if (this.mob.animationTick < 75 && this.mob.getTarget() != null) {
                this.mob.lookControl.setLookAt(this.mob.getTarget(), 30.0F, 30.0F);
            }

            if (this.mob.animationTick == 10) {
                this.mob.playSound(MutantRegistry.ENTITY_MUTANT_ZOMBIE_ROAR_SOUND_EVENT.value(),
                        3.0F,
                        0.7F + this.mob.random.nextFloat() * 0.2F);

                if (this.mob.level() instanceof ServerLevel serverLevel) {
                    for (Entity entity : serverLevel
                            .getEntities(this.mob,
                                    this.mob.getBoundingBox().inflate(12.0, 8.0, 12.0),
                                    EntitySelector.NO_CREATIVE_OR_SPECTATOR)) {
                        if (this.mob.canHarm(entity) && this.mob.distanceToSqr(entity) <= 196.0) {
                            double x = entity.getX() - this.mob.getX();
                            double z = entity.getZ() - this.mob.getZ();
                            double d = Math.max(1.0E-6, Math.sqrt(x * x + z * z));
                            entity.setDeltaMovement(x / d * 0.7, 0.3, z / d * 0.7);
                            entity.hurtServer(serverLevel, MutantCombat.damage(serverLevel,
                                    MutantRegistry.PIERCING_MOB_ATTACK_DAMAGE_TYPE,
                                    this.mob), (float) (2 + this.mob.random.nextInt(2)));
                            MutantCombat.sendPlayerVelocityPacket(entity);
                        }
                    }
                }
            }

            if (this.mob.animationTick >= 20 && this.mob.animationTick < 80 && this.mob.animationTick % 10 == 0) {
                int x = Mth.floor(this.mob.getX());
                int y = Mth.floor(this.mob.getBoundingBox().minY);
                int z = Mth.floor(this.mob.getZ());
                x += (1 + this.mob.random.nextInt(8)) * (this.mob.random.nextBoolean() ? 1 : -1);
                z += (1 + this.mob.random.nextInt(8)) * (this.mob.random.nextBoolean() ? 1 : -1);
                y = ZombieResurrection.getSuitableGround(this.mob.level(), x, y - 1, z);
                if (y != -1) {
                    this.mob.resurrectionList.add(new ZombieResurrection(this.mob.level(), x, y, z));
                }
            }
        }
    }

    static class SlamGroundGoal extends AnimationGoal<MutantZombie> {
        private double dirX = -1.0;
        private double dirZ = -1.0;

        public SlamGroundGoal(MutantZombie mob) {
            super(mob);
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        protected EntityAnimation getAnimation() {
            return MutantZombie.SLAM_GROUND_ANIMATION;
        }

        @Override
        public boolean canUse() {
            return this.mob.getTarget() != null && super.canUse();
        }

        @Override
        public void start() {
            super.start();
            this.mob.ambientSoundTime = -this.mob.getAmbientSoundInterval();
            this.mob.playSound(MutantRegistry.ENTITY_MUTANT_ZOMBIE_ATTACK_SOUND_EVENT.value(),
                    0.3F,
                    0.8F + this.mob.random.nextFloat() * 0.4F);
        }

        @Override
        public void tick() {
            LivingEntity target = this.mob.getTarget();
            if (target != null) {
                this.mob.getNavigation().stop();
                if (this.mob.animationTick < 8) {
                    this.mob.lookControl.setLookAt(target, 30.0F, 30.0F);
                }

                if (this.mob.animationTick == 8) {
                    double x = target.getX() - this.mob.getX();
                    double z = target.getZ() - this.mob.getZ();
                    double d = Math.max(1.0E-6, Math.sqrt(x * x + z * z));
                    this.dirX = x / d;
                    this.dirZ = z / d;
                }

                if (this.mob.animationTick == 12) {
                    int x = Mth.floor(this.mob.getX() + this.dirX * 2.0);
                    int y = Mth.floor(this.mob.getBoundingBox().minY);
                    int z = Mth.floor(this.mob.getZ() + this.dirZ * 2.0);
                    int x1 = Mth.floor(this.mob.getX() + this.dirX * 8.0);
                    int z1 = Mth.floor(this.mob.getZ() + this.dirZ * 8.0);
                    SeismicWave.createWaves(this.mob.level(), this.mob.seismicWaveList, x, z, x1, z1, y);
                    this.mob.playSound(SoundEvents.GENERIC_EXPLODE.value(),
                            0.5F,
                            0.8F + this.mob.random.nextFloat() * 0.4F);
                }
            }
        }

        @Override
        public void stop() {
            super.stop();
            this.dirX = -1.0;
            this.dirZ = -1.0;
        }
    }
}
