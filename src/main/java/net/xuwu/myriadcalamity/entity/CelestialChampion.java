package net.xuwu.myriadcalamity.entity;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.config.MyriadConfig;
import net.xuwu.myriadcalamity.effect.LunarDrowsinessEffect;
import net.xuwu.myriadcalamity.world.CelestialLunarPlatform;
import net.xuwu.myriadcalamity.world.PixelFx;
import net.xuwu.myriadcalamity.world.PixelFx.Kind;
import net.xuwu.myriadcalamity.world.ZombossArena;

/**
 * Celestial Champion (天体英雄) — 3-Phase Lunar Boss adapted from Don't Starve Together into 3D Minecraft.
 *
 * Phase 1 (320 HP): Moon Rock Megalith — Lunar Roll, Seismic Tantrum, Defensive Shell + Sleep Gestalt Ring.
 * Phase 2 (400 HP): Moonglass Titan — Moonglass Chop, V-Shaped Spike Wall, Adaptive Spin Chase, 3x5 Small Guard Wedge, Anti-Cheese Spike.
 * Phase 3 (480 HP): Ascended Celestial Champion — Floating Kiting, Dual Stab, Tri-Beam Double Blast, Tri-Sweep Double Blast,
 *                   Enlightening Meteor Traps (with laser-overload Gestalt synergy), Gestalt Storm Ritual, Dormant Orb Corpse.
 */
public final class CelestialChampion extends Monster {
    private static final EntityDataAccessor<Integer> DATA_PHASE = SynchedEntityData.defineId(CelestialChampion.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_STATE = SynchedEntityData.defineId(CelestialChampion.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> DATA_STATE_START = SynchedEntityData.defineId(CelestialChampion.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> DATA_TARGET_YAW = SynchedEntityData.defineId(CelestialChampion.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_SHIELDING = SynchedEntityData.defineId(CelestialChampion.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_RITUAL_RADIUS = SynchedEntityData.defineId(CelestialChampion.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_BARRIER_ACTIVE = SynchedEntityData.defineId(CelestialChampion.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<BlockPos> DATA_BARRIER_POS = SynchedEntityData.defineId(CelestialChampion.class, EntityDataSerializers.BLOCK_POS);

    private final ServerBossEvent bossBar = new ServerBossEvent(
        Component.translatable("boss.myriad_calamity.celestial_champion.phase1"),
        BossEvent.BossBarColor.WHITE,
        BossEvent.BossBarOverlay.NOTCHED_10
    );

    private int attackCooldown = 25;
    private int rollCooldown = 40;
    private int spikeCooldown = 80;
    private int spinCooldown = 120;
    private int summonCooldown = 140;
    private int antiCheeseCooldown = 60;
    private int trapsCooldown = 100;
    private int stormCooldown = 160;

    private int p1ShieldsTriggered = 0;
    private double p1ShieldBaseAngle = 0.0D;
    private int p1ShieldGestaltTotal = 0;
    private int p1ShieldGestaltsSpawned = 0;
    private int rollSegmentsLeft = 0;
    private Vec3 rollDir = new Vec3(0, 0, 1);
    private final Set<UUID> rollSegmentHits = new HashSet<>();

    private int spinDurationTicks = CelestialChampionCombat.P2_SPIN_MIN_TICKS;
    private boolean spinHitPlayer = false;
    private int cheeseWatchTicks = 0;
    private Vec3 antiCheesePos = null;

    private float lockedAimYawRad = 0.0F;
    private double lockedTargetDist = 8.0D;
    private float stormBaseYawRad = 0.0F;
    private int stormNoPlayerTicks = 0;
    private boolean p3DesperationStormTriggered = false;
    private int stepSoundTimer = 0;
    private boolean orbDropped = false;

    private Vec3 homePos = null;
    private boolean platformActive = false;
    private int platformCenterX;
    private int platformFloorY;
    private int platformCenterZ;
    private double platformDirX;
    private double platformDirZ = 1.0D;
    private int platformSliceIndex = 0;
    private final Set<UUID> confinedEntities = new HashSet<>();
    private int serverStateTick = 0;
    private boolean startTickSynced = true;
    private boolean clientYawInit = false;
    private float clientYaw = 0.0F;
    private float clientPrevYaw = 0.0F;
    private float clientMoveSpeed = 0.0F;
    private boolean clientMoving = false;

    public CelestialChampion(EntityType<? extends CelestialChampion> type, Level level) {
        super(type, level);
        entityData.set(DATA_STATE_START, level.getGameTime());
        this.xpReward = 250;
        this.setPersistenceRequired();
        this.noCulling = true;
    }

    public static AttributeSupplier.Builder createAttributes() {
        float p1Hp = CelestialChampionCombat.phaseMaxHealth((float) MyriadConfig.DEFAULT_CELESTIAL_HEALTH, CelestialChampionCombat.PHASE_1);
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, p1Hp)
            .add(Attributes.MOVEMENT_SPEED, 0.27D)
            .add(Attributes.ATTACK_DAMAGE, MyriadConfig.DEFAULT_CELESTIAL_DAMAGE)
            .add(Attributes.ARMOR, 8.0D)
            .add(Attributes.ARMOR_TOUGHNESS, 6.0D)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.85D)
            .add(Attributes.FOLLOW_RANGE, 48.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_PHASE, CelestialChampionCombat.PHASE_1);
        entityData.define(DATA_STATE, CelestialChampionCombat.STATE_SPAWN);
        entityData.define(DATA_STATE_START, 0L);
        entityData.define(DATA_TARGET_YAW, 0.0F);
        entityData.define(DATA_SHIELDING, false);
        entityData.define(DATA_RITUAL_RADIUS, 0.0F);
        entityData.define(DATA_BARRIER_ACTIVE, false);
        entityData.define(DATA_BARRIER_POS, BlockPos.ZERO);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_PHASE.equals(key)) {
            refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        if (phase() == CelestialChampionCombat.PHASE_3) {
            float s = CelestialChampionCombat.PHASE_3_SCALE;
            return EntityDimensions.scalable(2.4F * s, 4.2F * s);
        }
        return super.getDimensions(pose);
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions size) {
        return phase() == CelestialChampionCombat.PHASE_3
            ? 3.2F * CelestialChampionCombat.PHASE_3_SCALE
            : 3.2F;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 24.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
            e -> e.isAlive() && !e.isSpectator() && !(e instanceof Player p && p.isCreative())));
    }

    public int phase() { return entityData.get(DATA_PHASE); }
    public int actionState() { return entityData.get(DATA_STATE); }
    public long stateStartTick() { return entityData.get(DATA_STATE_START); }
    public int stateTick() {
        return level().isClientSide
            ? Math.max(0, (int) (level().getGameTime() - stateStartTick()))
            : serverStateTick;
    }
    /** Strictly monotonic sub-tick action age locked to client world tick + partialTick (zero packet jitter). */
    public float actionAge(float partialTick) {
        return CelestialChampionCombat.actionAgeTicks(level().getGameTime(), stateStartTick(), partialTick);
    }
    /** Smooth continuous float yaw isolated from Minecraft's 1.4-degree byte-quantized rotation packets. */
    public float renderYaw(float partialTick) {
        return clientYawInit
            ? Mth.rotLerp(partialTick, clientPrevYaw, clientYaw)
            : Mth.rotLerp(partialTick, yBodyRotO, yBodyRot);
    }
    /** Hysteresis-smoothed client horizontal locomotion flag (prevents walk/idle clip flicker). */
    public boolean isClientMoving() { return clientMoving; }
    public boolean isShielding() { return entityData.get(DATA_SHIELDING); }
    public float ritualRadius() { return entityData.get(DATA_RITUAL_RADIUS); }
    public boolean isBarrierActive() { return entityData.get(DATA_BARRIER_ACTIVE); }
    public BlockPos barrierPos() { return entityData.get(DATA_BARRIER_POS); }
    public boolean isDyingPhase3() { return actionState() == CelestialChampionCombat.STATE_DEATH; }
    public boolean isTransitioning() { return CelestialChampionCombat.isTransitionState(actionState()); }

    private void setActionState(int state) {
        entityData.set(DATA_STATE, state);
        serverStateTick = 0;
        entityData.set(DATA_STATE_START, level().getGameTime());
        startTickSynced = true;
        entityData.set(DATA_SHIELDING, state == CelestialChampionCombat.STATE_P1_SHIELD);
        if (state != CelestialChampionCombat.STATE_P3_GESTALT_STORM) {
            entityData.set(DATA_RITUAL_RADIUS, 0.0F);
        }
    }

    public void beginMeteorSpawn() {
        beginMeteorSpawn(null);
    }

    /**
     * Begins the Phase 1 meteor summon intro and, when enabled, initiates a Confluence-style progressive
     * compact lunar-ground battle platform sweeping from the boss directly toward the summoning player!
     */
    public void beginMeteorSpawn(@Nullable Vec3 summonerPos) {
        setActionState(CelestialChampionCombat.STATE_SPAWN);
        applyPhaseStats(CelestialChampionCombat.PHASE_1);
        homePos = position();
        entityData.set(DATA_TARGET_YAW, yBodyRot);
        if (level() instanceof ServerLevel sl) {
            if (summonerPos != null && MyriadConfig.generateCelestialLunarPlatform() && !ZombossArena.inRealm(sl)) {
                double dx = summonerPos.x - getX();
                double dz = summonerPos.z - getZ();
                double len = Math.hypot(dx, dz);
                if (len > 1.0E-4) {
                    platformDirX = dx / len;
                    platformDirZ = dz / len;
                } else {
                    Vec3 fwd = Vec3.directionFromRotation(0.0F, yBodyRot);
                    platformDirX = fwd.x;
                    platformDirZ = fwd.z;
                }
                platformFloorY = Mth.clamp(Mth.floor(summonerPos.y) - 1, sl.getMinBuildHeight() + 4, sl.getMaxBuildHeight() - CelestialLunarPlatform.CLEAR_HEIGHT - 2);
                platformCenterX = Mth.floor(getX() + platformDirX * 5.0D);
                platformCenterZ = Mth.floor(getZ() + platformDirZ * 5.0D);
                platformActive = true;
                platformSliceIndex = 0;
                confinedEntities.clear();
                entityData.set(DATA_BARRIER_POS, new BlockPos(platformCenterX, platformFloorY, platformCenterZ));
                entityData.set(DATA_BARRIER_ACTIVE, true);
                // Place boss right atop the incoming lunar floor & anchor arena home to the lunar platform center
                setPos(getX(), platformFloorY + 1.0D, getZ());
                homePos = new Vec3(platformCenterX + 0.5D, platformFloorY + 1.0D, platformCenterZ + 0.5D);
            }
            sl.playSound(null, getX(), getY(), getZ(), MyriadCalamity.CELESTIAL_FALL_PRE.get(), SoundSource.HOSTILE, 1.4F, 1.0F);
            sl.addFreshEntity(CelestialHazardEntity.createSkyPillar(sl, getX(), getY(), getZ(), 2.2F, CelestialChampionCombat.SPAWN_METEOR_TICKS));
        }
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType spawnType, @Nullable SpawnGroupData groupData,
                                        @Nullable CompoundTag dataTag) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, groupData, dataTag);
        applyPhaseStats(CelestialChampionCombat.PHASE_1);
        homePos = position();
        entityData.set(DATA_TARGET_YAW, yBodyRot);
        if (spawnType == MobSpawnType.SPAWN_EGG || spawnType == MobSpawnType.COMMAND) {
            setActionState(CelestialChampionCombat.STATE_IDLE);
        }
        return data;
    }

    private void applyPhaseStats(int phase) {
        entityData.set(DATA_PHASE, phase);
        float hp = CelestialChampionCombat.phaseMaxHealth(MyriadConfig.celestialChampionHealth(), phase);
        AttributeInstance maxHpAttr = getAttribute(Attributes.MAX_HEALTH);
        if (maxHpAttr != null) maxHpAttr.setBaseValue(hp);
        setHealth(hp);

        AttributeInstance armorAttr = getAttribute(Attributes.ARMOR);
        if (armorAttr != null) {
            armorAttr.setBaseValue(phase == 1 ? 8.0D : (phase == 2 ? 6.0D : 4.0D));
        }
        AttributeInstance speedAttr = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speedAttr != null) {
            speedAttr.setBaseValue(phase == 1 ? 0.26D : (phase == 2 ? 0.25D : 0.34D));
        }
        setNoGravity(phase == CelestialChampionCombat.PHASE_3);
        refreshDimensions();

        switch (phase) {
            case CelestialChampionCombat.PHASE_1 -> {
                bossBar.setName(Component.translatable("boss.myriad_calamity.celestial_champion.phase1"));
                bossBar.setColor(BossEvent.BossBarColor.WHITE);
                bossBar.setOverlay(BossEvent.BossBarOverlay.NOTCHED_10);
            }
            case CelestialChampionCombat.PHASE_2 -> {
                bossBar.setName(Component.translatable("boss.myriad_calamity.celestial_champion.phase2"));
                bossBar.setColor(BossEvent.BossBarColor.BLUE);
                bossBar.setOverlay(BossEvent.BossBarOverlay.NOTCHED_12);
            }
            default -> {
                bossBar.setName(Component.translatable("boss.myriad_calamity.celestial_champion.phase3"));
                bossBar.setColor(BossEvent.BossBarColor.PURPLE);
                bossBar.setOverlay(BossEvent.BossBarOverlay.NOTCHED_20);
            }
        }
    }

    private float scaledDamage(float mult) {
        float phaseFactor = switch (phase()) {
            case CelestialChampionCombat.PHASE_2 -> 1.1F;
            case CelestialChampionCombat.PHASE_3 -> 1.2F;
            default -> 1.0F;
        };
        return CelestialChampionCombat.moveDamage(MyriadConfig.celestialChampionDamage() * phaseFactor, mult);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossBar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossBar.removePlayer(player);
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        int st = actionState();
        if (st == CelestialChampionCombat.STATE_SPAWN
                || CelestialChampionCombat.isTransitionState(st)
                || st == CelestialChampionCombat.STATE_DEATH) {
            return false;
        }
        if (isShielding()) {
            boolean isPickaxe = source.getEntity() instanceof Player p && p.getMainHandItem().is(ItemTags.PICKAXES);
            amount *= CelestialChampionCombat.shieldDamageMultiplier(isPickaxe);
            if (level() instanceof ServerLevel sl) {
                sl.playSound(null, getX(), getY(), getZ(),
                    isPickaxe ? SoundEvents.ANVIL_LAND : SoundEvents.SHIELD_BLOCK,
                    SoundSource.HOSTILE, 0.7F, isPickaxe ? 1.45F : 0.75F);
                if (isPickaxe) {
                    sl.sendParticles(ParticleTypes.CRIT, getX(), getY() + 1.8, getZ(), 10, 0.9, 0.9, 0.9, 0.15);
                }
            }
        } else if (st == CelestialChampionCombat.STATE_P3_GESTALT_STORM) {
            amount *= CelestialChampionCombat.p3StormDamageMultiplier();
            if (level() instanceof ServerLevel sl && sl.random.nextInt(3) == 0) {
                sl.sendParticles(ParticleTypes.GLOW, getX(), getY() + 3.2, getZ(), 6, 1.3, 1.4, 1.3, 0.08);
            }
        }

        // Prevent lethal blow from killing before Phase 1 -> 2 -> 3 transitions or Phase 3 orb sequence!
        if (!level().isClientSide && amount >= getHealth()) {
            int p = phase();
            if (p == CelestialChampionCombat.PHASE_1 || p == CelestialChampionCombat.PHASE_2) {
                setHealth(1.0F);
                beginPhaseTransition();
                return true;
            } else {
                setHealth(1.0F);
                beginPhase3Death();
                return true;
            }
        }

        boolean ok = super.hurt(source, amount);
        if (ok && !level().isClientSide && phase() == CelestialChampionCombat.PHASE_1
                && actionState() == CelestialChampionCombat.STATE_IDLE
                && CelestialChampionCombat.shouldTriggerP1Shield(getHealth(), getMaxHealth(), p1ShieldsTriggered)) {
            enterP1Shield();
        } else if (ok && !level().isClientSide && phase() == CelestialChampionCombat.PHASE_3
                && !p3DesperationStormTriggered
                && getHealth() <= getMaxHealth() * CelestialChampionCombat.P3_STORM_DESPERATION_HP) {
            p3DesperationStormTriggered = true;
            stormCooldown = 0;
        }
        return ok;
    }

    private void beginPhaseTransition() {
        setActionState(CelestialChampionCombat.STATE_TRANSITION);
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        if (level() instanceof ServerLevel sl) {
            SoundEvent deathSfx = phase() == CelestialChampionCombat.PHASE_1
                ? MyriadCalamity.CELESTIAL_P1_DEATH.get()
                : MyriadCalamity.CELESTIAL_P2_DEATH.get();
            sl.playSound(null, getX(), getY(), getZ(), deathSfx, SoundSource.HOSTILE, 1.5F, 1.0F);
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PRISMARINE.defaultBlockState()),
                getX(), getY() + 2.0, getZ(), 36, 1.4, 1.4, 1.4, 0.25);
        }
    }

    private void releaseLunarBarrier(@Nullable ServerLevel sl) {
        if (!isBarrierActive()) return;
        BlockPos bp = barrierPos();
        entityData.set(DATA_BARRIER_ACTIVE, false);
        confinedEntities.clear();
        if (sl != null) {
            PixelFx.groundRing(sl, Kind.SHOCKWAVE_RING,
                new Vec3(bp.getX() + 0.5D, bp.getY() + 1.15D, bp.getZ() + 0.5D),
                CelestialLunarPlatform.RADIUS, CelestialLunarPlatform.RADIUS + 4.5F, 18, 0x8CF6FF, true);
            sl.playSound(null, bp.getX() + 0.5D, bp.getY() + 2.0D, bp.getZ() + 0.5D,
                SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 1.4F, 1.2F);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && (reason.shouldDestroy() || reason == RemovalReason.CHANGED_DIMENSION)) {
            releaseLunarBarrier(level() instanceof ServerLevel sl ? sl : null);
        }
        super.remove(reason);
    }

    private void beginPhase3Death() {
        setActionState(CelestialChampionCombat.STATE_DEATH);
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        bossBar.setProgress(0.0F);
        if (level() instanceof ServerLevel sl) {
            releaseLunarBarrier(sl);
            sl.playSound(null, getX(), getY(), getZ(), MyriadCalamity.CELESTIAL_P3_DEATH.get(), SoundSource.HOSTILE, 1.6F, 1.0F);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            tickClientSmoothing();
            spawnAmbientClientParticles();
            return;
        }
        if (homePos == null) homePos = position();
        if (!startTickSynced) {
            startTickSynced = true;
            entityData.set(DATA_STATE_START, level().getGameTime() - serverStateTick);
            entityData.set(DATA_TARGET_YAW, yBodyRot);
        }

        // Update BossBar (smoothly empties during shell rupture and refills smoothly during next-phase emergence!)
        int curState = actionState();
        if (curState == CelestialChampionCombat.STATE_DEATH || curState == CelestialChampionCombat.STATE_TRANSITION) {
            bossBar.setProgress(0.0F);
        } else if (curState == CelestialChampionCombat.STATE_TRANSITION_EMERGE) {
            int emergeDur = phase() == CelestialChampionCombat.PHASE_2
                ? CelestialChampionCombat.P1_TO_P2_EMERGE_TICKS
                : CelestialChampionCombat.P2_TO_P3_EMERGE_TICKS;
            float p = Mth.clamp(serverStateTick / (float) Math.max(1, emergeDur), 0.0F, 1.0F);
            bossBar.setProgress(p * p * (3.0F - 2.0F * p));
        } else {
            bossBar.setProgress(Mth.clamp(getHealth() / Math.max(1.0F, getMaxHealth()), 0.0F, 1.0F));
        }

        // Decrement cooldowns
        if (attackCooldown > 0) attackCooldown--;
        if (rollCooldown > 0) rollCooldown--;
        if (spikeCooldown > 0) spikeCooldown--;
        if (spinCooldown > 0) spinCooldown--;
        if (summonCooldown > 0) summonCooldown--;
        if (antiCheeseCooldown > 0) antiCheeseCooldown--;
        if (trapsCooldown > 0) trapsCooldown--;
        if (stormCooldown > 0) stormCooldown--;

        int st = actionState();
        int t = ++serverStateTick;

        // Enforce one-way ("enter freely, cannot exit") lunar arena barrier while the fight is ongoing
        if (isBarrierActive() && st != CelestialChampionCombat.STATE_DEATH && level() instanceof ServerLevel sl) {
            BlockPos bp = barrierPos();
            CelestialLunarPlatform.enforceOneWayBarrier(sl, bp.getX(), bp.getY(), bp.getZ(), confinedEntities, this);
        }

        if (st == CelestialChampionCombat.STATE_SPAWN) {
            tickSpawn(t);
            return;
        }
        if (st == CelestialChampionCombat.STATE_TRANSITION) {
            tickTransition(t);
            return;
        }
        if (st == CelestialChampionCombat.STATE_TRANSITION_EMERGE) {
            tickTransitionEmerge(t);
            return;
        }
        if (st == CelestialChampionCombat.STATE_DEATH) {
            tickPhase3Death(t);
            return;
        }

        // Maintain Phase 3 smooth hover above ground
        if (phase() == CelestialChampionCombat.PHASE_3) {
            maintainPhase3Hover();
        }

        LivingEntity target = getTarget();
        if (target != null && (!target.isAlive() || (target instanceof Player p && (p.isCreative() || p.isSpectator())))) {
            setTarget(null);
            target = null;
        }

        // Dispatch active phase state machine
        switch (phase()) {
            case CelestialChampionCombat.PHASE_1 -> tickPhase1(st, t, target);
            case CelestialChampionCombat.PHASE_2 -> tickPhase2(st, t, target);
            default -> tickPhase3(st, t, target);
        }
        // Keep full-precision float yaw synced whenever LookAtPlayerGoal or navigation turns the boss
        if (Math.abs(Mth.wrapDegrees(yBodyRot - entityData.get(DATA_TARGET_YAW))) > 0.2F) {
            entityData.set(DATA_TARGET_YAW, yBodyRot);
        }
    }

    private void tickClientSmoothing() {
        // 1. Continuous float yaw smoothing (eliminates 1.4-deg quantized byte yaw snapping!)
        float targetYaw = entityData.get(DATA_TARGET_YAW);
        if (!clientYawInit) {
            clientYawInit = true;
            clientYaw = targetYaw;
            clientPrevYaw = targetYaw;
        } else {
            clientPrevYaw = clientYaw;
            clientYaw = Mth.rotLerp(0.34F, clientYaw, targetYaw);
        }
        yBodyRotO = clientPrevYaw;
        yBodyRot = clientYaw;
        yHeadRotO = clientPrevYaw;
        yHeadRot = clientYaw;

        // 2. Smooth client horizontal speed with hysteresis so walk <-> idle never flickers
        float stepDist = (float) Math.hypot(getX() - xo, getZ() - zo);
        clientMoveSpeed = Mth.lerp(0.28F, clientMoveSpeed, stepDist);
        if (clientMoving) {
            if (clientMoveSpeed < 0.024F) clientMoving = false;
        } else {
            if (clientMoveSpeed > 0.055F) clientMoving = true;
        }
    }

    private void spawnAmbientClientParticles() {
        int p = phase();
        if (tickCount % (p == 3 ? 2 : 5) == 0) {
            double r = p == 3 ? 2.4 : 1.6;
            double a = random.nextDouble() * Math.PI * 2.0;
            level().addParticle(ParticleTypes.GLOW,
                getX() + Math.cos(a) * r,
                getY() + 0.8 + random.nextDouble() * (p == 3 ? 3.5 : 2.2),
                getZ() + Math.sin(a) * r,
                0, 0.03, 0);
        }
        // Subtle lunar dust in surrounding arena (client atmosphere)
        if (tickCount % 3 == 0) {
            double a = random.nextDouble() * Math.PI * 2.0;
            double d = 4.0 + random.nextDouble() * 18.0;
            level().addParticle(ParticleTypes.END_ROD,
                getX() + Math.cos(a) * d,
                getY() + 2.0 + random.nextDouble() * 9.0,
                getZ() + Math.sin(a) * d,
                0, -0.02, 0);
        }
    }

    private void tickSpawn(int t) {
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        if (platformActive && level() instanceof ServerLevel sl) {
            if (platformSliceIndex < CelestialLunarPlatform.SWEEP_TICKS) {
                CelestialLunarPlatform.buildSlice(sl, platformCenterX, platformFloorY, platformCenterZ,
                    platformDirX, platformDirZ, platformSliceIndex++);
            } else {
                platformActive = false;
            }
        }
        if (t == 15 && level() instanceof ServerLevel sl) {
            sl.playSound(null, getX(), getY(), getZ(), MyriadCalamity.CELESTIAL_P1_SPAWN.get(), SoundSource.HOSTILE, 1.5F, 1.0F);
        }
        if (t == 24 && level() instanceof ServerLevel sl) {
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CALCITE.defaultBlockState()),
                getX(), getY() + 0.5, getZ(), 42, 2.2, 0.5, 2.2, 0.25);
            sl.playSound(null, getX(), getY(), getZ(), MyriadCalamity.CELESTIAL_SLAM.get(), SoundSource.HOSTILE, 1.4F, 0.9F);
        }
        if (t >= CelestialChampionCombat.SPAWN_METEOR_TICKS) {
            platformActive = false;
            setActionState(CelestialChampionCombat.STATE_IDLE);
            attackCooldown = 25;
        }
    }

    /** Act 1 of DST phase transition: outgoing shell fractures, shudders, and erupts into a blinding lunar burst. */
    private void tickTransition(int t) {
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        int curPhase = phase();
        int breakDur = curPhase == CelestialChampionCombat.PHASE_1
            ? CelestialChampionCombat.P1_TO_P2_BREAK_TICKS
            : CelestialChampionCombat.P2_TO_P3_BREAK_TICKS;

        if (level() instanceof ServerLevel sl) {
            float progress = Mth.clamp(t / (float) Math.max(1, breakDur), 0.0F, 1.0F);
            // Intensifying fracture fissures & swirling lunar energy
            if (t % 3 == 0) {
                int count = 6 + Math.round(progress * 14.0F);
                double spread = 1.2 + progress * 0.9;
                sl.sendParticles(ParticleTypes.GLOW, getX(), getY() + 2.0 + progress * 0.7, getZ(), count, spread, 1.4, spread, 0.09);
                sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 2.1 + progress * 0.7, getZ(), 4 + Math.round(progress * 8.0F), spread * 0.8, 1.3, spread * 0.8, 0.08);
            }
            if (t % 6 == 0) {
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK,
                        curPhase == CelestialChampionCombat.PHASE_1 ? Blocks.DEEPSLATE.defaultBlockState() : Blocks.PRISMARINE.defaultBlockState()),
                    getX(), getY() + 1.8, getZ(), 10 + Math.round(progress * 12.0F), 1.3, 1.2, 1.3, 0.18);
            }
            // P2 -> P3 summons a radiant sky-ascension moonbeam column wrapping the fracturing shell!
            if (curPhase == CelestialChampionCombat.PHASE_2 && t == 12) {
                sl.addFreshEntity(CelestialHazardEntity.createSkyPillar(sl, getX(), getY(), getZ(), 2.35F, breakDur + 14));
                sl.playSound(null, getX(), getY(), getZ(), MyriadCalamity.CELESTIAL_SUMMON.get(), SoundSource.HOSTILE, 1.4F, 1.15F);
            }
            // Pre-shatter crystalline crack crescendo
            if (t == breakDur - 8) {
                sl.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 1.6F, 0.65F);
            }
            // Exact shatter pivot: blinding flash + radial debris + shard drops + phase model swap into Act 2 (`spawn`)!
            if (t >= breakDur) {
                int nextPhase = curPhase == CelestialChampionCombat.PHASE_1
                    ? CelestialChampionCombat.PHASE_2
                    : CelestialChampionCombat.PHASE_3;
                int shardCount = curPhase == CelestialChampionCombat.PHASE_1 ? 3 : 5;
                for (int i = 0; i < shardCount; i++) {
                    double ang = (Math.PI * 2.0 * i) / shardCount + random.nextDouble() * 0.4;
                    ItemEntity item = new ItemEntity(sl, getX(), getY() + 2.0, getZ(),
                        new ItemStack(MyriadCalamity.MOONGLASS_SHARD.get(), 1));
                    item.setDeltaMovement(Math.cos(ang) * 0.24, 0.34 + random.nextDouble() * 0.12, Math.sin(ang) * 0.24);
                    sl.addFreshEntity(item);
                }

                // Blinding lunar flash + shattered outer stone explosion + ground shockwave ring!
                sl.sendParticles(ParticleTypes.FLASH, getX(), getY() + 2.4, getZ(), 3, 0.3, 0.3, 0.3, 0);
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK,
                        curPhase == CelestialChampionCombat.PHASE_1 ? Blocks.DEEPSLATE.defaultBlockState() : Blocks.PRISMARINE.defaultBlockState()),
                    getX(), getY() + 2.2, getZ(), 52, 1.8, 1.6, 1.8, 0.34);
                for (int i = 0; i < 28; i++) {
                    double a = (Math.PI * 2.0 * i) / 28.0;
                    sl.sendParticles(ParticleTypes.END_ROD,
                        getX() + Math.cos(a) * 1.6, getY() + 2.2, getZ() + Math.sin(a) * 1.6,
                        1, Math.cos(a) * 0.35, 0.12, Math.sin(a) * 0.35, 0.18);
                }
                sl.addFreshEntity(CelestialHazardEntity.createCircle(sl, getX(), getY(), getZ(), curPhase == 1 ? 5.2F : 6.8F, 18));

                SoundEvent spawnSfx = nextPhase == CelestialChampionCombat.PHASE_2
                    ? MyriadCalamity.CELESTIAL_P2_SPAWN.get()
                    : MyriadCalamity.CELESTIAL_P3_SPAWN.get();
                sl.playSound(null, getX(), getY(), getZ(), spawnSfx, SoundSource.HOSTILE, 1.6F, 1.0F);
                sl.playSound(null, getX(), getY(), getZ(), MyriadCalamity.CELESTIAL_SLAM.get(), SoundSource.HOSTILE, 1.35F, 0.85F);

                applyPhaseStats(nextPhase);
                setActionState(CelestialChampionCombat.STATE_TRANSITION_EMERGE);
            }
        }
    }

    /** Act 2 of DST phase transition: incoming phase emerges seamlessly out of the lunar flash, playing `spawn` into `idle`. */
    private void tickTransitionEmerge(int t) {
        getNavigation().stop();
        int curPhase = phase();
        int emergeDur = curPhase == CelestialChampionCombat.PHASE_2
            ? CelestialChampionCombat.P1_TO_P2_EMERGE_TICKS
            : CelestialChampionCombat.P2_TO_P3_EMERGE_TICKS;

        if (curPhase == CelestialChampionCombat.PHASE_3) {
            maintainPhase3Hover();
        } else {
            setDeltaMovement(0, getDeltaMovement().y, 0);
        }

        if (level() instanceof ServerLevel sl) {
            float progress = Mth.clamp(t / (float) Math.max(1, emergeDur), 0.0F, 1.0F);
            if (t % 3 == 0) {
                double r = (1.0 - progress * 0.35) * (curPhase == 3 ? 2.6 : 2.0);
                for (int i = 0; i < 6; i++) {
                    double a = t * 0.28 + (Math.PI * 2.0 * i) / 6.0;
                    sl.sendParticles(ParticleTypes.GLOW,
                        getX() + Math.cos(a) * r, getY() + 1.2 + progress * 2.4, getZ() + Math.sin(a) * r,
                        1, 0, 0.06, 0, 0.02);
                }
            }
            // Phase 3 crown lock-in & cloud-flame full ignition chime!
            if (curPhase == CelestialChampionCombat.PHASE_3 && t == emergeDur / 2) {
                sl.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.4F, 1.35F);
                sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 4.0, getZ(), 24, 1.2, 0.8, 1.2, 0.14);
            }
            if (t >= emergeDur) {
                setActionState(CelestialChampionCombat.STATE_IDLE);
                attackCooldown = 26;
            }
        }
    }

    private void tickPhase3Death(int t) {
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        if (level() instanceof ServerLevel sl) {
            if (t % 3 == 0) {
                sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 2.2, getZ(), 10, 1.8, 1.8, 1.8, 0.12);
                sl.sendParticles(ParticleTypes.GLOW, getX(), getY() + 2.2, getZ(), 12, 2.0, 2.0, 2.0, 0.08);
            }
            if (t >= CelestialChampionCombat.P3_DEATH_TICKS) {
                if (!orbDropped) {
                    orbDropped = true;
                    double groundY = findGroundY(sl, getX(), getY(), getZ());
                    sl.addFreshEntity(CelestialOrbCorpseEntity.create(sl, getX(), groundY, getZ()));
                    sl.addFreshEntity(new ItemEntity(sl, getX(), groundY + 1.0, getZ(),
                        new ItemStack(MyriadCalamity.MOONGLASS_SHARD.get(), 6)));
                    sl.playSound(null, getX(), groundY, getZ(), SoundEvents.TOTEM_USE, SoundSource.HOSTILE, 1.2F, 1.1F);
                    sl.sendParticles(ParticleTypes.FLASH, getX(), groundY + 1.2, getZ(), 2, 0, 0, 0, 0);
                }
                bossBar.removeAllPlayers();
                discard();
            }
        }
    }

    // ==================== PHASE 1: MOON ROCK MEGALITH ====================

    private void tickPhase1(int st, int t, @Nullable LivingEntity target) {
        if (st == CelestialChampionCombat.STATE_IDLE) {
            // Check 25% HP shield trigger
            if (CelestialChampionCombat.shouldTriggerP1Shield(getHealth(), getMaxHealth(), p1ShieldsTriggered)) {
                enterP1Shield();
                return;
            }
            if (target == null) return;
            faceTarget(target);
            double dist = distanceTo(target);
            if (dist > 4.0) {
                getNavigation().moveTo(target, 1.05D);
                tickFootstep();
            } else {
                getNavigation().stop();
            }
            if (attackCooldown <= 0) {
                if (dist > 4.5D && rollCooldown <= 0) {
                    startP1Roll(target);
                } else if (dist <= 6.0D) {
                    startP1Tantrum();
                } else if (rollCooldown <= 0) {
                    startP1Roll(target);
                }
            }
            return;
        }

        if (st == CelestialChampionCombat.STATE_P1_ROLL_WINDUP) {
            getNavigation().stop();
            setDeltaMovement(Vec3.ZERO);
            if (target != null && t <= 12) {
                faceTarget(target);
                Vec3 diff = target.position().subtract(position());
                diff = new Vec3(diff.x, 0, diff.z);
                if (diff.lengthSqr() > 1.0E-4) rollDir = diff.normalize();
            }
            if (t == 12 && level() instanceof ServerLevel sl) {
                float yawRad = (float) Math.atan2(-rollDir.x, rollDir.z);
                sl.addFreshEntity(CelestialHazardEntity.createRollLane(sl, getX(), getY(), getZ(), 14.0F, yawRad, 22));
            }
            if (t >= CelestialChampionCombat.P1_ROLL_WINDUP_TICKS) {
                rollSegmentsLeft = CelestialChampionCombat.P1_ROLL_MAX_SEGMENTS;
                rollSegmentHits.clear();
                setActionState(CelestialChampionCombat.STATE_P1_ROLL);
                playBossSound(MyriadCalamity.CELESTIAL_ROLL_BOUNCE.get(), 1.2F, 1.0F);
            }
            return;
        }

        if (st == CelestialChampionCombat.STATE_P1_ROLL) {
            getNavigation().stop();
            setDeltaMovement(rollDir.x * 0.78D, getDeltaMovement().y, rollDir.z * 0.78D);
            float rollYaw = (float) Math.toDegrees(Math.atan2(-rollDir.x, rollDir.z));
            setYRot(rollYaw);
            yBodyRot = rollYaw;
            yHeadRot = rollYaw;
            entityData.set(DATA_TARGET_YAW, rollYaw);

            if (level() instanceof ServerLevel sl) {
                if (t % 4 == 0) {
                    sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()),
                        getX(), getY() + 0.3, getZ(), 6, 0.8, 0.2, 0.8, 0.12);
                }
                if (t % 11 == 0) {
                    playBossSound(MyriadCalamity.CELESTIAL_ROLL_BOUNCE.get(), 1.0F, 0.95F + random.nextFloat() * 0.15F);
                }
                // Roll impact damage
                AABB hitBox = getBoundingBox().inflate(0.6, 0.2, 0.6);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, hitBox,
                        ent -> ent.isAlive() && ent != this && !rollSegmentHits.contains(ent.getUUID()))) {
                    rollSegmentHits.add(e.getUUID());
                    if (e instanceof Player pl && pl.isBlocking()) {
                        pl.disableShield(true);
                        sl.playSound(null, pl.getX(), pl.getY(), pl.getZ(), SoundEvents.SHIELD_BREAK, SoundSource.PLAYERS, 1.0F, 0.9F);
                    } else {
                        if (e.hurt(sl.damageSources().mobAttack(this), scaledDamage(1.4F))) {
                            LunarDrowsinessEffect.wakeFromDamage(e);
                            e.push(rollDir.x * 1.1, 0.42, rollDir.z * 1.1);
                            e.hurtMarked = true;
                        }
                    }
                }
                if (MyriadConfig.celestialChampionGriefing()) {
                    breakLowBlocksAround(sl, 1.7);
                }
            }

            if (t >= CelestialChampionCombat.P1_ROLL_SEGMENT_TICKS) {
                rollSegmentsLeft--;
                if (rollSegmentsLeft > 0 && target != null && target.isAlive()) {
                    // Re-aim next roll segment toward player with crisp telegraph lane
                    Vec3 diff = target.position().subtract(position());
                    diff = new Vec3(diff.x, 0, diff.z);
                    if (diff.lengthSqr() > 1.0E-4) rollDir = diff.normalize();
                    rollSegmentHits.clear();
                    // Keep DATA_STATE_START continuous on client so the 360-deg roll loop NEVER jumps on re-aim!
                    serverStateTick = 0;
                    if (level() instanceof ServerLevel sl) {
                        float yawRad = (float) Math.atan2(-rollDir.x, rollDir.z);
                        sl.addFreshEntity(CelestialHazardEntity.createRollLane(sl, getX(), getY(), getZ(), 14.0F, yawRad, 18));
                    }
                    playBossSound(MyriadCalamity.CELESTIAL_ROLL_BOUNCE.get(), 1.15F, 1.05F);
                } else {
                    setActionState(CelestialChampionCombat.STATE_P1_ROLL_SLAM);
                }
            }
            return;
        }

        if (st == CelestialChampionCombat.STATE_P1_ROLL_SLAM) {
            setDeltaMovement(0, getDeltaMovement().y, 0);
            if (t == 6) {
                doGroundSlamAoe(4.5D, scaledDamage(0.9F), true, true);
            }
            if (t >= CelestialChampionCombat.P1_ROLL_SLAM_TICKS) {
                rollCooldown = CelestialChampionCombat.P1_ROLL_CD_TICKS;
                attackCooldown = 36; // 1.8s recovery window
                setActionState(CelestialChampionCombat.STATE_IDLE);
            }
            return;
        }

        if (st == CelestialChampionCombat.STATE_P1_TANTRUM) {
            getNavigation().stop();
            setDeltaMovement(0, getDeltaMovement().y, 0);
            if (t == 1 && level() instanceof ServerLevel sl) {
                sl.addFreshEntity(CelestialHazardEntity.createIndicatorCircle(sl, getX(), getY(), getZ(), 4.5F, CelestialChampionCombat.P1_TANTRUM_TICKS));
            }
            if (t == 12 || t == 25 || t == 38) {
                doGroundSlamAoe(4.5D, scaledDamage(0.8F), true, true);
            }
            if (t >= CelestialChampionCombat.P1_TANTRUM_TICKS) {
                attackCooldown = 32;
                setActionState(CelestialChampionCombat.STATE_IDLE);
            }
            return;
        }

        if (st == CelestialChampionCombat.STATE_P1_SHIELD) {
            getNavigation().stop();
            setDeltaMovement(0, getDeltaMovement().y, 0);
            if (level() instanceof ServerLevel sl) {
                if (t == 14) {
                    playBossSound(MyriadCalamity.CELESTIAL_SUMMON.get(), 1.35F, 1.0F);
                }
                while (p1ShieldGestaltsSpawned < p1ShieldGestaltTotal
                        && t >= CelestialChampionCombat.p1SpiralGestaltSpawnTick(p1ShieldGestaltsSpawned)) {
                    spawnNextP1SpiralGestalt(sl, p1ShieldGestaltsSpawned, p1ShieldGestaltTotal);
                    p1ShieldGestaltsSpawned++;
                }
            }
            if (t >= CelestialChampionCombat.P1_SHIELD_TICKS) {
                attackCooldown = 28;
                setActionState(CelestialChampionCombat.STATE_IDLE);
            }
        }
    }

    private void startP1Roll(LivingEntity target) {
        Vec3 diff = target.position().subtract(position());
        diff = new Vec3(diff.x, 0, diff.z);
        rollDir = diff.lengthSqr() > 1.0E-4 ? diff.normalize() : Vec3.directionFromRotation(0, getYRot());
        setActionState(CelestialChampionCombat.STATE_P1_ROLL_WINDUP);
        playBossSound(MyriadCalamity.CELESTIAL_STEP.get(), 1.2F, 0.85F);
    }

    private void startP1Tantrum() {
        setActionState(CelestialChampionCombat.STATE_P1_TANTRUM);
        playBossSound(MyriadCalamity.CELESTIAL_SCREAM.get(), 1.0F, 0.9F);
    }

    private void enterP1Shield() {
        p1ShieldsTriggered++;
        p1ShieldBaseAngle = random.nextDouble() * Math.PI * 2.0;
        p1ShieldGestaltTotal = CelestialChampionCombat.p1ShellGestaltCount(getHealth() / Math.max(1.0F, getMaxHealth()));
        p1ShieldGestaltsSpawned = 0;
        setActionState(CelestialChampionCombat.STATE_P1_SHIELD);
        playBossSound(MyriadCalamity.CELESTIAL_SHIELD.get(), 1.4F, 1.0F);
    }

    /**
     * Authentic DST alterguardian_phase1 shield attack: spawns Gestalts sequentially in a 3.75*PI
     * double-spiral around the shell, radiating outward in ALL 360-degree directions and lunging in strict order!
     */
    private void spawnNextP1SpiralGestalt(ServerLevel sl, int index, int total) {
        double ang = CelestialChampionCombat.p1SpiralGestaltAngle(p1ShieldBaseAngle, index, total);
        double ringRadius = 2.8D + (index % 3) * 0.55D;
        double dx = Math.cos(ang);
        double dz = Math.sin(ang);
        double gx = getX() + dx * ringRadius;
        double gz = getZ() + dz * ringRadius;
        double gy = getY() + 1.1D;
        Vec3 outwardDir = new Vec3(dx, 0.0D, dz);
        CelestialGestaltEntity g = CelestialGestaltEntity.create(
            sl, gx, gy, gz, outwardDir, CelestialGestaltEntity.VARIANT_NORMAL_SLEEP, this, 0.0F);
        // No single-target homing: keeps true DST 360-deg omnidirectional spiral lunge in sequential order!
        g.setTiming(12, 52);
        sl.addFreshEntity(g);
        sl.sendParticles(ParticleTypes.GLOW, gx, gy + 0.3, gz, 6, 0.25, 0.25, 0.25, 0.04);
        if (index % 2 == 0) {
            sl.playSound(null, gx, gy, gz, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE,
                0.72F, 1.05F + (index / (float) Math.max(1, total)) * 0.45F);
        }
    }

    private void doGroundSlamAoe(double radius, float damage, boolean jumpReduces, boolean emitSeismicWave) {
        if (!(level() instanceof ServerLevel sl)) return;
        playBossSound(MyriadCalamity.CELESTIAL_SLAM.get(), 1.35F, 0.88F + random.nextFloat() * 0.14F);
        if (emitSeismicWave) {
            sl.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 0.85F, 0.62F);
            sl.addFreshEntity(CelestialHazardEntity.createSeismicWave(
                sl, getX(), getY(), getZ(),
                CelestialChampionCombat.P1_SEISMIC_WAVE_MAX_RADIUS,
                CelestialChampionCombat.P1_SEISMIC_WAVE_TICKS,
                this, scaledDamage(0.55F)));
            PixelFx.groundRing(sl, Kind.SHOCKWAVE_RING, new Vec3(getX(), getY() + 0.1, getZ()),
                1.4F, CelestialChampionCombat.P1_SEISMIC_WAVE_MAX_RADIUS, 16, 0x8CEEF8, true);
            PixelFx.burst(sl, Kind.SMOKE_PUFF, new Vec3(getX(), getY() + 0.35, getZ()),
                10, 2.2, 0.2, 0.14, 0.65F, 1.35F, 18, 0xC4D6E0, false);
        }
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()),
            getX(), getY() + 0.25, getZ(), 30, radius * 0.55, 0.25, radius * 0.55, 0.20);
        for (int i = 0; i < 20; i++) {
            double a = (Math.PI * 2.0 * i) / 20.0;
            sl.sendParticles(ParticleTypes.GLOW,
                getX() + Math.cos(a) * radius, getY() + 0.3, getZ() + Math.sin(a) * radius,
                1, 0, 0.08, 0, 0.02);
        }
        AABB box = new AABB(getX() - radius, getY() - 1.0, getZ() - radius, getX() + radius, getY() + 3.0, getZ() + radius);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, ent -> ent.isAlive() && ent != this)) {
            if (e.distanceToSqr(this) <= radius * radius) {
                float d = damage;
                if (jumpReduces && !e.onGround() && (e.getY() - getY()) > 1.05D) {
                    d *= 0.5F;
                }
                if (e.hurt(sl.damageSources().mobAttack(this), d)) {
                    LunarDrowsinessEffect.wakeFromDamage(e);
                    Vec3 kb = e.position().subtract(position());
                    if (kb.lengthSqr() > 1.0E-4) {
                        kb = kb.normalize().scale(0.65);
                        e.push(kb.x, 0.32, kb.z);
                        e.hurtMarked = true;
                    }
                }
            }
        }
    }

    // ==================== PHASE 2: MOONGLASS TITAN ====================

    private void tickPhase2(int st, int t, @Nullable LivingEntity target) {
        // Watch for high pillar or water cheese
        if (target != null && ((target.getY() - getY()) > 3.5D || target.isInWater())) {
            cheeseWatchTicks++;
        } else {
            cheeseWatchTicks = Math.max(0, cheeseWatchTicks - 2);
        }

        if (st == CelestialChampionCombat.STATE_IDLE) {
            if (target == null) return;
            faceTarget(target);
            double dist = distanceTo(target);
            if (dist > 4.2) {
                getNavigation().moveTo(target, 1.05D);
                tickFootstep();
            } else {
                getNavigation().stop();
            }

            if (attackCooldown <= 0) {
                if (antiCheeseCooldown <= 0 && CelestialChampionCombat.shouldTriggerAntiCheese(getY(), target.getY(), target.isInWater(), cheeseWatchTicks)) {
                    cheeseWatchTicks = 0;
                    antiCheesePos = target.position();
                    setActionState(CelestialChampionCombat.STATE_P2_ANTI_CHEESE);
                    playBossSound(MyriadCalamity.CELESTIAL_SPIKE_PRE.get(), 1.3F, 1.0F);
                    if (level() instanceof ServerLevel sl) {
                        sl.addFreshEntity(CelestialHazardEntity.createIndicatorCircle(sl, antiCheesePos.x, antiCheesePos.y, antiCheesePos.z, 2.2F, 22));
                    }
                } else if (spinCooldown <= 0 && dist >= 4.5 && dist <= 20.0) {
                    spinDurationTicks = CelestialChampionCombat.P2_SPIN_MIN_TICKS + random.nextInt(CelestialChampionCombat.P2_SPIN_MAX_TICKS - CelestialChampionCombat.P2_SPIN_MIN_TICKS + 1);
                    spinHitPlayer = false;
                    setActionState(CelestialChampionCombat.STATE_P2_SPIN_WINDUP);
                    playBossSound(MyriadCalamity.CELESTIAL_SCREAM.get(), 1.15F, 1.1F);
                } else if (summonCooldown <= 0) {
                    setActionState(CelestialChampionCombat.STATE_P2_SUMMON_WEDGE);
                    playBossSound(MyriadCalamity.CELESTIAL_SUMMON.get(), 1.3F, 1.05F);
                } else if (spikeCooldown <= 0 && dist <= 18.0) {
                    setActionState(CelestialChampionCombat.STATE_P2_SPIKE_WALL);
                    playBossSound(MyriadCalamity.CELESTIAL_SPIKE_PRE.get(), 1.3F, 1.0F);
                } else if (dist <= 5.5) {
                    setActionState(CelestialChampionCombat.STATE_P2_CHOP);
                    playBossSound(MyriadCalamity.CELESTIAL_SCREAM.get(), 1.0F, 1.0F);
                }
            }
            return;
        }

        if (st == CelestialChampionCombat.STATE_P2_CHOP) {
            getNavigation().stop();
            setDeltaMovement(0, getDeltaMovement().y, 0);
            if (target != null && t <= 12) faceTarget(target);
            if (t == 14 && level() instanceof ServerLevel sl) {
                playBossSound(MyriadCalamity.CELESTIAL_CHOP.get(), 1.3F, 0.95F);
                Vec3 fwd = Vec3.directionFromRotation(0, getYRot());
                Vec3 center = position().add(fwd.scale(2.8));
                sl.sendParticles(ParticleTypes.SWEEP_ATTACK, center.x, getY() + 1.4, center.z, 3, 1.0, 0.3, 1.0, 0);
                AABB cleave = new AABB(center.x - 2.8, getY() - 0.5, center.z - 2.8, center.x + 2.8, getY() + 3.2, center.z + 2.8);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, cleave, ent -> ent.isAlive() && ent != this)) {
                    if (e instanceof Player pl && pl.isBlocking()) {
                        pl.disableShield(true);
                        sl.playSound(null, pl.getX(), pl.getY(), pl.getZ(), SoundEvents.SHIELD_BREAK, SoundSource.PLAYERS, 1.0F, 0.95F);
                    }
                    if (e.hurt(sl.damageSources().mobAttack(this), scaledDamage(1.15F))) {
                        LunarDrowsinessEffect.wakeFromDamage(e);
                    }
                }
            }
            if (t >= CelestialChampionCombat.P2_CHOP_TICKS) {
                attackCooldown = 26;
                setActionState(CelestialChampionCombat.STATE_IDLE);
            }
            return;
        }

        if (st == CelestialChampionCombat.STATE_P2_SPIKE_WALL) {
            getNavigation().stop();
            setDeltaMovement(0, getDeltaMovement().y, 0);
            if (target != null && t <= 14) faceTarget(target);
            if (t == 18 && level() instanceof ServerLevel sl) {
                playBossSound(MyriadCalamity.CELESTIAL_SPIKE_ERUPT.get(), 1.4F, 1.0F);
                spawnP2SpikeWalls(sl, target);
            }
            if (t >= CelestialChampionCombat.P2_SPIKE_WALL_TICKS) {
                spikeCooldown = CelestialChampionCombat.P2_SPIKE_CD_TICKS;
                attackCooldown = 30;
                setActionState(CelestialChampionCombat.STATE_IDLE);
            }
            return;
        }

        if (st == CelestialChampionCombat.STATE_P2_SPIN_WINDUP) {
            getNavigation().stop();
            setDeltaMovement(0, getDeltaMovement().y, 0);
            if (target != null) faceTarget(target);
            if (t >= CelestialChampionCombat.P2_SPIN_WINDUP_TICKS) {
                setActionState(CelestialChampionCombat.STATE_P2_SPIN);
                playBossSound(MyriadCalamity.CELESTIAL_SPIN.get(), 1.3F, 1.0F);
            }
            return;
        }

        if (st == CelestialChampionCombat.STATE_P2_SPIN) {
            getNavigation().stop();
            Vec3 moveDir = target != null
                ? new Vec3(target.getX() - getX(), 0, target.getZ() - getZ())
                : Vec3.directionFromRotation(0, getYRot());
            if (moveDir.lengthSqr() > 1.0E-4) moveDir = moveDir.normalize();
            // Adaptive chase speed slightly below player sprint so sprinting / terrain kiting works cleanly
            double chaseSpeed = 0.34D;
            setDeltaMovement(moveDir.x * chaseSpeed, getDeltaMovement().y, moveDir.z * chaseSpeed);

            if (level() instanceof ServerLevel sl) {
                if (t % 3 == 0) {
                    sl.sendParticles(ParticleTypes.GLOW, getX(), getY() + 0.55, getZ(), 8, 2.4, 0.25, 2.4, 0.07);
                    sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PRISMARINE.defaultBlockState()),
                        getX(), getY() + 0.2, getZ(), 5, 2.2, 0.15, 2.2, 0.12);
                }
                if (t % 7 == 0) {
                    PixelFx.groundRing(sl, Kind.SHOCKWAVE_RING, new Vec3(getX(), getY() + 0.14, getZ()),
                        1.6F, 4.2F, 10, 0x8EF6F8, true);
                }
                if (t % 8 == 0) {
                    AABB box = getBoundingBox().inflate(2.2, 0.5, 2.2);
                    // Smash any moonglass spikes in spin path
                    for (CelestialSpikeEntity spike : sl.getEntitiesOfClass(CelestialSpikeEntity.class, box)) {
                        spike.shatter(false);
                    }
                    for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, ent -> ent.isAlive() && ent != this)) {
                        if (e.hurt(sl.damageSources().mobAttack(this), scaledDamage(0.75F))) {
                            LunarDrowsinessEffect.wakeFromDamage(e);
                            if ((e instanceof Player || e == getTarget()) && !spinHitPlayer) {
                                spinHitPlayer = true;
                                // Faithful to DST: end spin shortly after hitting a player or enemy boss to prevent infinite stun-chains
                                spinDurationTicks = Math.min(spinDurationTicks, t + 20);
                            }
                        }
                    }
                }
            }

            if (t >= spinDurationTicks) {
                spinCooldown = CelestialChampionCombat.P2_SPIN_CD_TICKS;
                attackCooldown = 34; // 1.7s dizzy recovery
                setDeltaMovement(0, getDeltaMovement().y, 0);
                setActionState(CelestialChampionCombat.STATE_IDLE);
            }
            return;
        }

        if (st == CelestialChampionCombat.STATE_P2_SUMMON_WEDGE) {
            getNavigation().stop();
            setDeltaMovement(0, getDeltaMovement().y, 0);
            if (target != null) faceTarget(target);
            // 3 slams -> each unleashes a 5-piece V-wedge of Small Greater Gestalt Guards!
            if ((t == 14 || t == 32 || t == 50) && level() instanceof ServerLevel sl) {
                playBossSound(MyriadCalamity.CELESTIAL_SPELL_CAST.get(), 1.2F, 1.0F + (t / 50.0F) * 0.15F);
                spawnP2GestaltWedge(sl, target);
            }
            if (t >= CelestialChampionCombat.P2_SUMMON_WEDGE_TICKS) {
                summonCooldown = CelestialChampionCombat.P2_SUMMON_CD_TICKS;
                attackCooldown = 32;
                setActionState(CelestialChampionCombat.STATE_IDLE);
            }
            return;
        }

        if (st == CelestialChampionCombat.STATE_P2_ANTI_CHEESE) {
            getNavigation().stop();
            setDeltaMovement(0, getDeltaMovement().y, 0);
            if (target != null && t <= 12) {
                faceTarget(target);
                antiCheesePos = target.position();
            }
            if (t == 20 && antiCheesePos != null && level() instanceof ServerLevel sl) {
                CelestialSpikeEntity spike = CelestialSpikeEntity.create(
                    sl, antiCheesePos.x, antiCheesePos.y, antiCheesePos.z, this, scaledDamage(1.0F));
                sl.addFreshEntity(spike);
                playBossSound(MyriadCalamity.CELESTIAL_SPIKE_ERUPT.get(), 1.3F, 1.15F);
            }
            if (t >= CelestialChampionCombat.P2_ANTI_CHEESE_TICKS) {
                antiCheeseCooldown = CelestialChampionCombat.P2_ANTI_CHEESE_CD_TICKS;
                attackCooldown = 28;
                setActionState(CelestialChampionCombat.STATE_IDLE);
            }
        }
    }

    private void spawnP2SpikeWalls(ServerLevel sl, @Nullable LivingEntity target) {
        double baseYaw = target != null
            ? Math.atan2(-(target.getX() - getX()), target.getZ() - getZ())
            : Math.toRadians(getYRot());
        // Spawn 2 chevron walls (center toward target + slight side arc)
        double[] wallAngles = { baseYaw, baseYaw + 0.55, baseYaw - 0.55 };
        int walls = target != null ? 2 : 1;
        double[][] localOffsets = CelestialChampionCombat.spikeWallLocalOffsets(7);
        for (int w = 0; w < walls; w++) {
            double yaw = wallAngles[w];
            double fwdX = -Math.sin(yaw), fwdZ = Math.cos(yaw);
            double rightX = Math.cos(yaw), rightZ = Math.sin(yaw);
            double wallDist = w == 0 && target != null ? Mth.clamp(distanceTo(target) + 1.5, 6.0, 14.0) : 9.5;
            double cx = getX() + fwdX * wallDist;
            double cz = getZ() + fwdZ * wallDist;
            for (double[] off : localOffsets) {
                double sx = cx + rightX * off[0] + fwdX * off[1];
                double sz = cz + rightZ * off[0] + fwdZ * off[1];
                double sy = findGroundY(sl, sx, getY(), sz);
                sl.addFreshEntity(CelestialSpikeEntity.create(sl, sx, sy, sz, this, scaledDamage(0.8F)));
            }
        }
    }

    private void spawnP2GestaltWedge(ServerLevel sl, @Nullable LivingEntity target) {
        Vec3 dir = target != null
            ? target.getEyePosition().subtract(getX(), getY() + 1.8, getZ())
            : Vec3.directionFromRotation(0, getYRot());
        Vec3 horiz = new Vec3(dir.x, 0, dir.z);
        if (horiz.lengthSqr() < 1.0E-4) horiz = new Vec3(0, 0, 1);
        horiz = horiz.normalize();
        Vec3 right = new Vec3(-horiz.z, 0, horiz.x);
        Vec3 origin = position().add(horiz.scale(3.2)).add(0, 1.5, 0);
        double[][] offsets = CelestialChampionCombat.gestaltWedgeLocalOffsets(5);
        float dmg = scaledDamage(0.65F);
        for (double[] off : offsets) {
            Vec3 pos = origin.add(right.scale(off[0])).add(horiz.scale(off[1]));
            Vec3 aim = target != null
                ? target.getEyePosition().subtract(pos).normalize()
                : horiz;
            CelestialGestaltEntity g = CelestialGestaltEntity.create(
                sl, pos.x, pos.y, pos.z, aim, CelestialGestaltEntity.VARIANT_SMALL_GUARD, this, dmg);
            sl.addFreshEntity(g);
        }
    }

    // ==================== PHASE 3: ASCENDED CELESTIAL CHAMPION ====================

    private void maintainPhase3Hover() {
        if (!(level() instanceof ServerLevel sl)) return;
        double groundY = findGroundY(sl, getX(), getY(), getZ());
        boolean inStorm = actionState() == CelestialChampionCombat.STATE_P3_GESTALT_STORM;
        double desiredOffset = 1.55D;
        if (inStorm) {
            if (serverStateTick < CelestialChampionCombat.P3_STORM_SUPERNOVA_DETONATE) {
                float ascendU = Mth.clamp(serverStateTick / (float) CelestialChampionCombat.P3_STORM_ASCEND_END, 0.0F, 1.0F);
                desiredOffset = Mth.lerp(ascendU * ascendU * (3.0F - 2.0F * ascendU), 1.55D, 3.85D);
            } else {
                float descendU = Mth.clamp((serverStateTick - CelestialChampionCombat.P3_STORM_SUPERNOVA_DETONATE) / 16.0F, 0.0F, 1.0F);
                desiredOffset = Mth.lerp(descendU, 3.85D, 1.55D);
            }
        }
        double desiredY = groundY + desiredOffset;
        double dy = Mth.clamp((desiredY - getY()) * 0.22D, -0.32D, 0.32D);
        Vec3 v = getDeltaMovement();
        double damp = inStorm ? 0.72D : 0.86D;
        setDeltaMovement(v.x * damp, dy, v.z * damp);
    }

    private void tickPhase3(int st, int t, @Nullable LivingEntity target) {
        if (st == CelestialChampionCombat.STATE_IDLE) {
            if (target == null) return;
            faceTarget(target);
            double dist = distanceTo(target);
            Vec3 toTarget = new Vec3(target.getX() - getX(), 0, target.getZ() - getZ());
            if (toTarget.lengthSqr() > 1.0E-4) toTarget = toTarget.normalize();

            // Authentic DST Phase 3 kiting AI: float away if player crowds < 4.0 blocks, glide closer if > 13 blocks
            if (dist < 4.0D) {
                setDeltaMovement(getDeltaMovement().add(-toTarget.x * 0.08, 0, -toTarget.z * 0.08));
            } else if (dist > 13.0D) {
                setDeltaMovement(getDeltaMovement().add(toTarget.x * 0.09, 0, toTarget.z * 0.09));
            } else if (homePos != null && position().distanceToSqr(homePos) > 22.0 * 22.0) {
                Vec3 back = homePos.subtract(position());
                back = new Vec3(back.x, 0, back.z).normalize();
                setDeltaMovement(getDeltaMovement().add(back.x * 0.07, 0, back.z * 0.07));
            }

            if (attackCooldown <= 0) {
                // Celestial Ascension Supernova unlocked below 75% Phase 3 HP (and guaranteed reset once below 35% HP!)
                if (stormCooldown <= 0 && getHealth() <= getMaxHealth() * 0.75F && dist <= CelestialChampionCombat.P3_STORM_RADIUS + 4.0D) {
                    stormNoPlayerTicks = 0;
                    stormBaseYawRad = (float) Math.atan2(-(target.getX() - getX()), target.getZ() - getZ());
                    setActionState(CelestialChampionCombat.STATE_P3_GESTALT_STORM);
                    entityData.set(DATA_RITUAL_RADIUS, (float) CelestialChampionCombat.P3_STORM_RADIUS);
                    playBossSound(MyriadCalamity.CELESTIAL_SUMMON.get(), 1.75F, 0.85F);
                    playBossSound(MyriadCalamity.CELESTIAL_SKYBEAM.get(), 1.55F, 1.08F);
                    playBossSound(SoundEvents.BEACON_ACTIVATE, 1.45F, 0.78F);
                    return;
                }
                if (trapsCooldown <= 0 && countActiveTraps() <= CelestialChampionCombat.P3_TRAPS_MAX_ACTIVE_FOR_CAST) {
                    setActionState(CelestialChampionCombat.STATE_P3_TRAPS);
                    playBossSound(MyriadCalamity.CELESTIAL_SKYBEAM.get(), 1.6F, 1.05F);
                    if (level() instanceof ServerLevel sl) {
                        float headRelY = 3.45F * CelestialChampionCombat.PHASE_3_SCALE;
                        sl.addFreshEntity(CelestialHazardEntity.createUpwardSkyPillar(sl, getX(), getY(), getZ(), 1.95F, 26, headRelY));
                        sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + headRelY, getZ(), 28, 0.85, 1.6, 0.85, 0.24);
                    }
                    return;
                }
                if (dist <= 5.2D) {
                    setActionState(CelestialChampionCombat.STATE_P3_STAB);
                    playBossSound(MyriadCalamity.CELESTIAL_STAB.get(), 1.3F, 1.0F);
                } else {
                    lockedAimYawRad = (float) Math.atan2(-(target.getX() - getX()), target.getZ() - getZ());
                    lockedTargetDist = dist;
                    if (random.nextBoolean()) {
                        setActionState(CelestialChampionCombat.STATE_P3_TRI_BEAM);
                        playBossSound(MyriadCalamity.CELESTIAL_BEAM.get(), 1.35F, 0.95F);
                    } else {
                        setActionState(CelestialChampionCombat.STATE_P3_TRI_SWEEP);
                        playBossSound(MyriadCalamity.CELESTIAL_BEAM.get(), 1.35F, 1.1F);
                    }
                }
            }
            return;
        }

        if (st == CelestialChampionCombat.STATE_P3_STAB) {
            if (target != null && t <= 12) faceTarget(target);
            if ((t == 11 || t == 20) && level() instanceof ServerLevel sl) {
                playBossSound(MyriadCalamity.CELESTIAL_STAB.get(), 1.25F, t == 11 ? 1.0F : 1.15F);
                Vec3 fwd = Vec3.directionFromRotation(0, getYRot());
                Vec3 center = position().add(fwd.scale(2.9));
                AABB box = new AABB(center.x - 2.9, getY() - 1.0, center.z - 2.9, center.x + 2.9, getY() + 4.2, center.z + 2.9);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, ent -> ent.isAlive() && ent != this)) {
                    if (e.hurt(sl.damageSources().mobAttack(this), scaledDamage(1.0F))) {
                        LunarDrowsinessEffect.wakeFromDamage(e);
                    }
                }
                if (t == 20) {
                    // Slight retreat glide after 2nd stab
                    setDeltaMovement(-fwd.x * 0.45, getDeltaMovement().y, -fwd.z * 0.45);
                }
            }
            if (t >= CelestialChampionCombat.P3_STAB_TICKS) {
                attackCooldown = 28;
                setActionState(CelestialChampionCombat.STATE_IDLE);
            }
            return;
        }

        if (st == CelestialChampionCombat.STATE_P3_TRI_BEAM) {
            if (target != null && t <= 14) {
                faceTarget(target);
                lockedAimYawRad = (float) Math.atan2(-(target.getX() - getX()), target.getZ() - getZ());
            }
            if (t == 14 && level() instanceof ServerLevel sl) {
                double groundY = findGroundY(sl, getX(), getY(), getZ());
                int warnLeft = CelestialChampionCombat.P3_BEAM_CHARGE_TICKS - t; // 9 ticks (~0.45s locked telegraph)
                float dmg1 = scaledDamage(1.25F);
                float dmg2 = scaledDamage(1.12F);
                float headRelY = (float) (getY() - groundY + 3.45D * CelestialChampionCombat.PHASE_3_SCALE);
                for (double ang : CelestialChampionCombat.triBeamAngles(lockedAimYawRad)) {
                    sl.addFreshEntity(CelestialHazardEntity.createLaserBeam(
                        sl, getX(), groundY, getZ(), 22.0F, (float) ang, warnLeft, this, dmg1, dmg2, headRelY));
                }
            }
            if (t >= CelestialChampionCombat.P3_BEAM_TOTAL_TICKS) {
                attackCooldown = 30;
                setActionState(CelestialChampionCombat.STATE_IDLE);
            }
            return;
        }

        if (st == CelestialChampionCombat.STATE_P3_TRI_SWEEP) {
            if (target != null && t <= 11) {
                faceTarget(target);
                lockedAimYawRad = (float) Math.atan2(-(target.getX() - getX()), target.getZ() - getZ());
                lockedTargetDist = distanceTo(target);
            }
            if (t == 11 && level() instanceof ServerLevel sl) {
                double groundY = findGroundY(sl, getX(), getY(), getZ());
                int warnLeft = CelestialChampionCombat.P3_SWEEP_CHARGE_TICKS - t;
                float dmg1 = scaledDamage(1.25F);
                float dmg2 = scaledDamage(1.12F);
                float headRelY = (float) (getY() - groundY + 3.45D * CelestialChampionCombat.PHASE_3_SCALE);
                for (double rad : CelestialChampionCombat.triSweepRadii(lockedTargetDist)) {
                    sl.addFreshEntity(CelestialHazardEntity.createLaserArc(
                        sl, getX(), groundY, getZ(), (float) rad, lockedAimYawRad, warnLeft, this, dmg1, dmg2, headRelY));
                }
            }
            if (t >= CelestialChampionCombat.P3_SWEEP_TOTAL_TICKS) {
                attackCooldown = 32;
                setActionState(CelestialChampionCombat.STATE_IDLE);
            }
            return;
        }

        if (st == CelestialChampionCombat.STATE_P3_TRAPS) {
            // Beat 1 (t=0..15): Boss fires upward skybeam into the heavens
            // Beat 2 & 3 (t=16 & t=26): Each trap spot lights up with its own descending sky-beam telegraph, then plunges smoothly!
            if (t == 16 && level() instanceof ServerLevel sl) {
                spawnTrapWave(sl, 3, 5.5, 9.0, 14);
            }
            if (t == 26 && level() instanceof ServerLevel sl) {
                spawnTrapWave(sl, 4, 9.5, 14.0, 14);
            }
            if (t >= CelestialChampionCombat.P3_TRAPS_TICKS) {
                trapsCooldown = CelestialChampionCombat.P3_TRAPS_CD_TICKS;
                attackCooldown = 34;
                setActionState(CelestialChampionCombat.STATE_IDLE);
            }
            return;
        }

        if (st == CelestialChampionCombat.STATE_P3_GESTALT_STORM) {
            tickPhase3UltimateStorm(t);
        }
    }

    /**
     * Phase 3 Ultimate — Celestial Ascension Supernova (3-Act Spectacle & Barrage):
     *   Act 1 (t = 1..23): Ascension into towering sky-pillar, Star-Chart deployment, arena trap overload.
     *   Act 2 (t = 24..185): Pincer Gestalt volleys + 4 rotating Cross Lunar Laser waves + targeted Sky-Smites + sanctuary repulse.
     *   Act 3 (t = 186..220): Converging Supernova charge -> 6-Way Hexagram Lunar Laser Nova + arena-wide Supernova shockwave + 6 Greater Guards!
     */
    private void tickPhase3UltimateStorm(int t) {
        if (level() instanceof ServerLevel sl) {
            double groundY = findGroundY(sl, getX(), getY(), getZ());
            float headRelY = (float) (getY() - groundY + 3.45D * CelestialChampionCombat.PHASE_3_SCALE);
            double stormR = CelestialChampionCombat.P3_STORM_RADIUS + 4.0D;
            boolean lowHp = getHealth() <= getMaxHealth() * 0.42F;

            // Act 1: Ascension & Arena Star-Chart Awakening
            if (t == 1) {
                PixelFx.groundRing(sl, Kind.SHOCKWAVE_RING, new Vec3(getX(), groundY + 0.14, getZ()),
                    1.8F, (float) CelestialChampionCombat.P3_STORM_RADIUS, 22, 0x7CF5FF, true);
                sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 2.5, getZ(), 42, 1.8, 3.4, 1.8, 0.25);
            } else if (t == 18) {
                playBossSound(SoundEvents.BEACON_POWER_SELECT, 1.5F, 1.4F);
            } else if (t == 22) {
                // Overload every standing Enlightening Meteor Trap across the arena into bonus Gestalts!
                AABB trapBox = new AABB(getX() - 22.0, getY() - 10.0, getZ() - 22.0, getX() + 22.0, getY() + 12.0, getZ() + 22.0);
                for (CelestialTrapEntity trap : sl.getEntitiesOfClass(CelestialTrapEntity.class, trapBox, Entity::isAlive)) {
                    trap.triggerLaserOverload();
                }
            }

            // Collect valid storm targets (players + any forced non-player boss-vs-boss target)
            List<LivingEntity> stormTargets = collectStormTargets(sl, stormR);
            if (t >= CelestialChampionCombat.P3_STORM_ASCEND_END && t < CelestialChampionCombat.P3_STORM_SUPERNOVA_START) {
                if (stormTargets.isEmpty()) {
                    stormNoPlayerTicks++;
                } else {
                    stormNoPlayerTicks = 0;
                }
            }

            // Act 2: Multi-Layered Cataclysm Barrage (t = 24..185)
            if (t >= CelestialChampionCombat.P3_STORM_ASCEND_END && t < CelestialChampionCombat.P3_STORM_SUPERNOVA_START) {
                // 2A. Pincer Gestalt volleys every 11 ticks (2 per target; 3 below 42% HP; 65% Greater Guard @ 1.15x)
                if ((t - CelestialChampionCombat.P3_STORM_ASCEND_END) % 11 == 0 && !stormTargets.isEmpty()) {
                    int perTarget = lowHp ? 3 : 2;
                    for (LivingEntity stormVictim : stormTargets) {
                        double baseAng = random.nextDouble() * Math.PI * 2.0;
                        for (int k = 0; k < perTarget; k++) {
                            boolean largeGuard = k == 0 || random.nextFloat() < 0.65F;
                            double ang = baseAng + k * (Math.PI * 2.0 / perTarget) + (random.nextDouble() - 0.5) * 0.45;
                            double dist = 5.2 + random.nextDouble() * 2.6;
                            double gx = stormVictim.getX() + Math.cos(ang) * dist;
                            double gz = stormVictim.getZ() + Math.sin(ang) * dist;
                            double gy = stormVictim.getY() + 1.15 + random.nextDouble() * 0.9;
                            Vec3 dir = stormVictim.getEyePosition().subtract(gx, gy, gz).normalize();
                            int variant = largeGuard ? CelestialGestaltEntity.VARIANT_LARGE_GUARD : CelestialGestaltEntity.VARIANT_NORMAL_SLEEP;
                            float dmg = largeGuard ? scaledDamage(1.15F) : 0.0F;
                            CelestialGestaltEntity g = CelestialGestaltEntity.create(sl, gx, gy, gz, dir, variant, this, dmg);
                            g.setFocusTarget(stormVictim);
                            sl.addFreshEntity(g);
                        }
                    }
                }

                // 2B. Rotating 4-Way Celestial Cross Lunar Lasers (4 waves at t = 40, 76, 112, 148)
                if (t == 40 || t == 76 || t == 112 || t == 148) {
                    int waveIdx = (t - 40) / 36;
                    playBossSound(MyriadCalamity.CELESTIAL_BEAM.get(), 1.45F, 0.94F + waveIdx * 0.08F);
                    float dmg1 = scaledDamage(1.35F);
                    float dmg2 = scaledDamage(1.20F);
                    for (double ang : CelestialChampionCombat.p3StormCrossAngles(stormBaseYawRad, waveIdx)) {
                        sl.addFreshEntity(CelestialHazardEntity.createLaserBeam(
                            sl, getX(), groundY, getZ(), 21.0F, (float) ang, 13, this, dmg1, dmg2, headRelY));
                    }
                }

                // 2C. Targeted Falling Lunar Sky-Smites (5 waves at t = 52, 82, 112, 142, 172)
                if (t == 52 || t == 82 || t == 112 || t == 142 || t == 172) {
                    float smiteDmg = scaledDamage(1.45F);
                    for (LivingEntity victim : stormTargets) {
                        Vec3 vel = victim.getDeltaMovement();
                        double leadX = victim.getX() + Mth.clamp(vel.x * 5.0, -3.0, 3.0);
                        double leadZ = victim.getZ() + Mth.clamp(vel.z * 5.0, -3.0, 3.0);
                        double sy = findGroundY(sl, leadX, victim.getY(), leadZ);
                        sl.addFreshEntity(CelestialHazardEntity.createLunarSmite(sl, leadX, sy, leadZ, 2.85F, 16, this, smiteDmg));
                        if (lowHp) {
                            double offAng = random.nextDouble() * Math.PI * 2.0;
                            double sx2 = victim.getX() + Math.cos(offAng) * 3.8;
                            double sz2 = victim.getZ() + Math.sin(offAng) * 3.8;
                            double sy2 = findGroundY(sl, sx2, victim.getY(), sz2);
                            sl.addFreshEntity(CelestialHazardEntity.createLunarSmite(sl, sx2, sy2, sz2, 2.45F, 18, this, smiteDmg * 0.9F));
                        }
                    }
                }

                // 2D. Repelling Inner Sanctuary Pulse every 20 ticks (prevents free melee face-tanking)
                if ((t - CelestialChampionCombat.P3_STORM_ASCEND_END) % 20 == 0) {
                    double sancR = CelestialChampionCombat.P3_STORM_SANCTUARY_RADIUS;
                    PixelFx.groundRing(sl, Kind.SHOCKWAVE_RING, new Vec3(getX(), groundY + 0.14, getZ()),
                        1.2F, (float) sancR, 12, 0x9AF8FF, true);
                    AABB sancBox = new AABB(getX() - sancR, groundY - 1.5, getZ() - sancR, getX() + sancR, getY() + 6.5, getZ() + sancR);
                    for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, sancBox, ent -> ent.isAlive() && ent != this)) {
                        double d = Math.hypot(e.getX() - getX(), e.getZ() - getZ());
                        if (d > sancR) continue;
                        if (e.hurt(sl.damageSources().indirectMagic(this, this), scaledDamage(0.95F))) {
                            LunarDrowsinessEffect.wakeFromDamage(e);
                        }
                        double ox = d > 1.0E-4 ? (e.getX() - getX()) / d : 1.0;
                        double oz = d > 1.0E-4 ? (e.getZ() - getZ()) / d : 0.0;
                        e.push(ox * 0.78, 0.34, oz * 0.78);
                        e.hurtMarked = true;
                    }
                }
            }

            // Act 3: SUPERNOVA FINALE (t = 186..220)
            if (t == CelestialChampionCombat.P3_STORM_SUPERNOVA_START) {
                playBossSound(MyriadCalamity.CELESTIAL_SKYBEAM.get(), 1.85F, 0.72F);
                playBossSound(SoundEvents.BEACON_ACTIVATE, 1.65F, 1.65F);
            }
            if (t >= CelestialChampionCombat.P3_STORM_SUPERNOVA_START && t < CelestialChampionCombat.P3_STORM_SUPERNOVA_DETONATE && t % 2 == 0) {
                double headY = getY() + 3.45D * CelestialChampionCombat.PHASE_3_SCALE;
                for (int i = 0; i < 8; i++) {
                    double ang = random.nextDouble() * Math.PI * 2.0;
                    double rad = 4.5 + random.nextDouble() * 4.5;
                    double px = getX() + Math.cos(ang) * rad;
                    double py = headY + (random.nextDouble() - 0.5) * 4.0;
                    double pz = getZ() + Math.sin(ang) * rad;
                    sl.sendParticles(ParticleTypes.END_ROD, px, py, pz, 0,
                        (getX() - px) * 0.14, (headY - py) * 0.14, (getZ() - pz) * 0.14, 0.9);
                }
            }
            // Spawn 6-Way Hexagram Lunar Laser Nova at t=192 with 12-tick telegraph -> detonates cleanly at t=204!
            if (t == CelestialChampionCombat.P3_STORM_SUPERNOVA_DETONATE - 12) {
                playBossSound(MyriadCalamity.CELESTIAL_BEAM.get(), 1.65F, 0.85F);
                float dmg1 = scaledDamage(1.55F);
                float dmg2 = scaledDamage(1.35F);
                for (double ang : CelestialChampionCombat.p3StormSupernovaAngles(stormBaseYawRad + 0.26D)) {
                    sl.addFreshEntity(CelestialHazardEntity.createLaserBeam(
                        sl, getX(), groundY, getZ(), 22.5F, (float) ang, 12, this, dmg1, dmg2, headRelY));
                }
            }
            // SUPERNOVA DETONATION at t = 204!
            if (t == CelestialChampionCombat.P3_STORM_SUPERNOVA_DETONATE) {
                playBossSound(MyriadCalamity.CELESTIAL_P3_DEATH.get(), 1.35F, 1.38F);
                playBossSound(SoundEvents.GENERIC_EXPLODE, 1.85F, 0.72F);
                playBossSound(SoundEvents.LIGHTNING_BOLT_THUNDER, 1.65F, 1.15F);

                // Arena-wide jumpable Lunar Supernova Shockwave (radius 18.0 blocks!)
                sl.addFreshEntity(CelestialHazardEntity.createSeismicWave(
                    sl, getX(), groundY, getZ(), (float) CelestialChampionCombat.P3_STORM_RADIUS, 22, this, scaledDamage(1.30F)));
                PixelFx.groundRing(sl, Kind.SHOCKWAVE_RING, new Vec3(getX(), groundY + 0.16, getZ()),
                    1.5F, (float) CelestialChampionCombat.P3_STORM_RADIUS, 20, 0xD8FFFF, true);
                PixelFx.groundRing(sl, Kind.SHOCKWAVE_RING, new Vec3(getX(), groundY + 0.22, getZ()),
                    0.8F, 11.0F, 14, 0xFFFFFF, true);
                sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 3.6, getZ(), 64, 2.8, 3.2, 2.8, 0.42);
                sl.sendParticles(ParticleTypes.GLOW, getX(), getY() + 2.8, getZ(), 48, 3.4, 2.4, 3.4, 0.24);

                // Direct inner nova shock blast (radius 5.5)
                AABB innerNova = new AABB(getX() - 5.5, groundY - 1.5, getZ() - 5.5, getX() + 5.5, getY() + 8.0, getZ() + 5.5);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, innerNova, ent -> ent.isAlive() && ent != this)) {
                    double d = Math.hypot(e.getX() - getX(), e.getZ() - getZ());
                    if (d > 5.5D) continue;
                    if (e.hurt(sl.damageSources().indirectMagic(this, this), scaledDamage(1.50F))) {
                        LunarDrowsinessEffect.wakeFromDamage(e);
                    }
                    double ox = d > 1.0E-4 ? (e.getX() - getX()) / d : 1.0;
                    double oz = d > 1.0E-4 ? (e.getZ() - getZ()) / d : 0.0;
                    e.push(ox * 1.15, 0.52, oz * 1.15);
                    e.hurtMarked = true;
                }

                // 6-Spirit Radial Burst of Greater Gestalt Guards launching outward from the Supernova!
                float guardDmg = scaledDamage(1.20F);
                double[] novaAngles = CelestialChampionCombat.p3StormSupernovaAngles(stormBaseYawRad);
                for (int i = 0; i < novaAngles.length; i++) {
                    double ang = novaAngles[i];
                    double gx = getX() - Math.sin(ang) * 3.4;
                    double gz = getZ() + Math.cos(ang) * 3.4;
                    double gy = groundY + 1.65;
                    Vec3 dir = new Vec3(-Math.sin(ang), 0.0, Math.cos(ang));
                    LivingEntity focus = stormTargets.isEmpty() ? null : stormTargets.get(i % stormTargets.size());
                    if (focus != null) {
                        dir = focus.getEyePosition().subtract(gx, gy, gz).normalize();
                    }
                    CelestialGestaltEntity g = CelestialGestaltEntity.create(
                        sl, gx, gy, gz, dir, CelestialGestaltEntity.VARIANT_LARGE_GUARD, this, guardDmg);
                    if (focus != null) g.setFocusTarget(focus);
                    g.setTiming(10, 54);
                    sl.addFreshEntity(g);
                }
            }
        }

        if (t >= CelestialChampionCombat.P3_STORM_MAX_TICKS
                || (t < CelestialChampionCombat.P3_STORM_SUPERNOVA_START && stormNoPlayerTicks >= 55)) {
            stormCooldown = CelestialChampionCombat.P3_STORM_CD_TICKS;
            attackCooldown = 34;
            setActionState(CelestialChampionCombat.STATE_IDLE);
        }
    }

    private List<LivingEntity> collectStormTargets(ServerLevel sl, double r) {
        AABB arena = new AABB(getX() - r, getY() - 10, getZ() - r, getX() + r, getY() + 14, getZ() + r);
        List<LivingEntity> stormTargets = new java.util.ArrayList<>(sl.getEntitiesOfClass(Player.class, arena,
            p -> p.isAlive() && !p.isCreative() && !p.isSpectator() && p.distanceToSqr(this) <= r * r));
        LivingEntity curTarget = getTarget();
        if (curTarget != null && curTarget.isAlive() && !(curTarget instanceof Player)
                && curTarget.distanceToSqr(this) <= r * r && !stormTargets.contains(curTarget)) {
            stormTargets.add(curTarget);
        }
        return stormTargets;
    }

    private void spawnTrapWave(ServerLevel sl, int count, double minR, double maxR, int telegraphTicks) {
        double base = random.nextDouble() * Math.PI * 2.0;
        float landDmg = scaledDamage(0.8F);
        sl.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 1.25F, 1.35F);
        for (int i = 0; i < count; i++) {
            double ang = base + (Math.PI * 2.0 * i) / count + (random.nextDouble() - 0.5) * 0.35;
            double r = minR + random.nextDouble() * (maxR - minR);
            double tx = getX() + Math.cos(ang) * r;
            double tz = getZ() + Math.sin(ang) * r;
            double gy = findGroundY(sl, tx, getY(), tz);
            // Each trap renders its own vertical sky-beam telegraph at (tx, gy, tz), then drops smoothly in 0.30s!
            sl.addFreshEntity(CelestialTrapEntity.createFalling(sl, tx, gy, tz, this, landDmg, telegraphTicks + (i % 2) * 2));
        }
    }

    private int countActiveTraps() {
        if (!(level() instanceof ServerLevel sl)) return 0;
        AABB box = getBoundingBox().inflate(32.0);
        return sl.getEntitiesOfClass(CelestialTrapEntity.class, box,
            trap -> trap.isAlive() && getUUID().equals(trap.ownerUuid())).size();
    }

    private void breakLowBlocksAround(ServerLevel sl, double radius) {
        if (ZombossArena.inRealm(sl)) return;
        BlockPos min = BlockPos.containing(getX() - radius, getY(), getZ() - radius);
        BlockPos max = BlockPos.containing(getX() + radius, getY() + 2.5, getZ() + radius);
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            BlockState st = sl.getBlockState(pos);
            if (!st.isAir() && st.getDestroySpeed(sl, pos) >= 0 && st.getDestroySpeed(sl, pos) < 12.0F) {
                sl.destroyBlock(pos, true);
            }
        }
    }

    private void tickFootstep() {
        stepSoundTimer++;
        if (stepSoundTimer >= 16) {
            stepSoundTimer = 0;
            playBossSound(MyriadCalamity.CELESTIAL_STEP.get(), 0.75F, 0.9F + random.nextFloat() * 0.2F);
        }
    }

    private void faceTarget(LivingEntity target) {
        double dx = target.getX() - getX();
        double dz = target.getZ() - getZ();
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0D);
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
        entityData.set(DATA_TARGET_YAW, yaw);
    }

    private void playBossSound(SoundEvent event, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), event, SoundSource.HOSTILE, volume, pitch);
    }

    private static double findGroundY(ServerLevel sl, double x, double refY, double z) {
        int bx = Mth.floor(x), bz = Mth.floor(z);
        int startY = Mth.clamp(Mth.floor(refY) + 4, sl.getMinBuildHeight() + 2, sl.getMaxBuildHeight() - 2);
        for (int y = startY; y >= Math.max(sl.getMinBuildHeight() + 1, startY - 24); y--) {
            BlockPos pos = new BlockPos(bx, y, bz);
            if (!sl.getBlockState(pos).getCollisionShape(sl, pos).isEmpty()) {
                return y + 1.0D;
            }
        }
        return sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("CelestialPhase", phase());
        tag.putInt("P1Shields", p1ShieldsTriggered);
        tag.putBoolean("P3DespStorm", p3DesperationStormTriggered);
        tag.putBoolean("OrbDropped", orbDropped);
        tag.putFloat("TargetYaw", entityData.get(DATA_TARGET_YAW));
        if (homePos != null) {
            tag.putDouble("HomeX", homePos.x);
            tag.putDouble("HomeY", homePos.y);
            tag.putDouble("HomeZ", homePos.z);
        }
        tag.putBoolean("BarrierActive", isBarrierActive());
        BlockPos bp = barrierPos();
        tag.putInt("BarrierX", bp.getX());
        tag.putInt("BarrierY", bp.getY());
        tag.putInt("BarrierZ", bp.getZ());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        int savedPhase = Mth.clamp(tag.getInt("CelestialPhase"), CelestialChampionCombat.PHASE_1, CelestialChampionCombat.PHASE_3);
        float savedHp = getHealth();
        applyPhaseStats(savedPhase);
        if (savedHp > 0.0F) setHealth(Math.min(savedHp, getMaxHealth()));
        p1ShieldsTriggered = tag.getInt("P1Shields");
        p3DesperationStormTriggered = tag.getBoolean("P3DespStorm");
        orbDropped = tag.getBoolean("OrbDropped");
        if (tag.contains("HomeX")) {
            homePos = new Vec3(tag.getDouble("HomeX"), tag.getDouble("HomeY"), tag.getDouble("HomeZ"));
        }
        if (tag.getBoolean("BarrierActive")) {
            platformCenterX = tag.getInt("BarrierX");
            platformFloorY = tag.getInt("BarrierY");
            platformCenterZ = tag.getInt("BarrierZ");
            entityData.set(DATA_BARRIER_POS, new BlockPos(platformCenterX, platformFloorY, platformCenterZ));
            entityData.set(DATA_BARRIER_ACTIVE, true);
        }
        if (tag.contains("TargetYaw")) {
            float savedYaw = tag.getFloat("TargetYaw");
            setYRot(savedYaw);
            yBodyRot = savedYaw;
            yHeadRot = savedYaw;
            entityData.set(DATA_TARGET_YAW, savedYaw);
        }
        setActionState(CelestialChampionCombat.STATE_IDLE);
        startTickSynced = false;
    }
}
