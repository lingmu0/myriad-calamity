package net.xuwu.myriadcalamity.entity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.config.MyriadConfig;
import net.xuwu.myriadcalamity.entity.ZombossCombat.Entrance;
import net.xuwu.myriadcalamity.entity.ZombossCombat.EncounterStage;
import net.xuwu.myriadcalamity.entity.ZombossCombat.Facing;
import net.xuwu.myriadcalamity.entity.ZombossCombat.Gait;
import net.xuwu.myriadcalamity.world.PixelFx;
import net.xuwu.myriadcalamity.world.PixelFx.Kind;
import net.xuwu.myriadcalamity.world.PixelFx.Mode;
import net.xuwu.myriadcalamity.world.ZombossArena;

import static net.xuwu.myriadcalamity.entity.ZombossCombat.DEATH_DETONATE_TICK;
import static net.xuwu.myriadcalamity.entity.ZombossCombat.DEATH_DROP_TICKS;
import static net.xuwu.myriadcalamity.entity.ZombossCombat.DEATH_LEG_SINK_TICKS;
import static net.xuwu.myriadcalamity.entity.ZombossCombat.JUMP_SLAM_END;
import static net.xuwu.myriadcalamity.entity.ZombossCombat.JUMP_SLAM_IMPACT;
import static net.xuwu.myriadcalamity.entity.ZombossCombat.JUMP_SLAM_WAVE_TICKS;
import static net.xuwu.myriadcalamity.entity.ZombossCombat.JUMP_SLAM_WINDUP;
import static net.xuwu.myriadcalamity.entity.ZombossCombat.smooth;
import static net.xuwu.myriadcalamity.world.PixelFx.NATIVE;

/** Invisible encounter controller. Both legs and the emerging head are separate living hitboxes. */
public final class Zomboss extends Mob {
    private static final double HEALTH = MyriadConfig.DEFAULT_ZOMBOSS_HEALTH;
    private static final String SUMMON_OWNER = "MyriadCalamityZomboss";
    private static final String SUMMON_HP_SCALED = "MyriadCalamitySummonHpScaled";
    private static final Vec3 LEFT = new Vec3(-ZombossCombat.LEG_OFFSET, ZombossArena.FLOOR, -4);
    private static final Vec3 RIGHT = new Vec3(ZombossCombat.LEG_OFFSET, ZombossArena.FLOOR, -4);
    private static final Skill[] SKILLS = Skill.values();
    public static final int HEAD_ENTER = 18, ORB_RELEASE = 26, HEAD_RETRACT = 150, HEAD_END = 168;
    public static final int STOMP_IMPACT = 34, STOMP_WAVE = 14, STOMP_END = 64;
    private static final double STOMP_RADIUS = 7;
    // The death clip tilts the full model farther sideways than its neutral 4.2-block clearance.
    private static final double DEATH_HEAD_CLEARANCE = 5.5;
    private static final byte FOOTSTEP = 76, HEAVY_FOOTSTEP = 77, PART_HURT = 78;
    private static final EntityDataAccessor<Boolean> DYING = SynchedEntityData.defineId(Zomboss.class, EntityDataSerializers.BOOLEAN);
    private static final int DANGER_RED = 0xFF2E24, WARN_AMBER = 0xFFBC2C, FOOTFALL_DUST = 0xD8DCE0;

    private enum Skill { STOMP, SUMMON, RV, ELEMENTAL, JUMP_SLAM, TOMBSTONES }
    private enum ElementalStage { RETREAT, HEAD, RETURN }

    private final ServerBossEvent bar = new ServerBossEvent(UUID.randomUUID(),
        Component.translatable("boss.myriad_calamity.zomboss"),
        BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.PROGRESS);
    private final Set<UUID> waveHits = new HashSet<>();
    private final List<ZombossTombstone> tombstones = new ArrayList<>();
    private UUID challenger;
    private Part leftLeg, rightLeg, head, steppingLeg;
    private Skill skill;
    private ElementalStage elementalStage;
    private Gait gait;
    private EncounterStage encounter = EncounterStage.OPENING;
    private Entrance entrance;
    private ZombossCombat.Retreat retreat;
    private int nextSkill, age, cooldown = 12, summonLimit, tombstoneLimit, nextTombstone, gaitTick;
    private int lastFootstep = -100;
    private float footstepStrength;
    private boolean summonedOnce, nextBallFire;
    private float headDamageTaken;
    private boolean headRetractingEarly;
    private Vec3 headRetractFrom;
    private Vec3 stepOrigin, aim, beforeRetreat;
    private int deathTick;
    private boolean deathFinished;
    private boolean allowDiscardDeath;
    private boolean lethalIntercepted;
    private Vec3 deathHeadStart, deathHeadTarget, deathLeftLegStart, deathRightLegStart;
    private float deathHeadPitchStart;

    public Zomboss(EntityType<? extends Zomboss> type, Level level) {
        super(type, level);
        setNoAi(true);
        setNoGravity(true);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() { return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, HEALTH); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DYING, false);
    }

    public void startEncounter(UUID player, int cap, int tombstones) {
        challenger = player;
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(MyriadConfig.zombossHealth());
        setHealth(getMaxHealth());
        summonLimit = cap;
        tombstoneLimit = tombstones;
        nextTombstone = random.nextInt(ZombossTombstone.KINDS.length);
    }

    public UUID challenger() { return challenger; }
    public boolean isDying() { return entityData.get(DYING); }
    public boolean isDeathSequenceDone() { return deathFinished; }

    private static Optional<UUID> encounterOwner(Entity entity) {
        return entity.getPersistentData().read(SUMMON_OWNER, UUIDUtil.CODEC);
    }

    public static boolean hasEncounterOwner(Entity entity) { return encounterOwner(entity).isPresent(); }

    public boolean ownsSummon(Entity entity) {
        return entity instanceof Mob && ownsEncounterEntity(entity);
    }

    public boolean ownsEncounterEntity(Entity entity) {
        return encounterOwner(entity).map(getUUID()::equals).orElse(false);
    }

    public static void copyEncounterOwner(Entity owner, Entity effect) {
        encounterOwner(owner).ifPresent(id -> effect.getPersistentData().store(SUMMON_OWNER, UUIDUtil.CODEC, id));
    }

    public static boolean friendlySummonDamage(Entity attacker, Entity target) {
        if (attacker == null || !ZombossArena.inRealm(attacker.level())) return false;
        Optional<UUID> attackerOwner = encounterOwner(attacker);
        if (attackerOwner.isEmpty()) return false;
        return target instanceof Zomboss || target instanceof Part || target instanceof ZombossTombstone
            || encounterOwner(target).map(attackerOwner.get()::equals).orElse(false);
    }

    boolean canHit(LivingEntity entity) {
        return entity != this && !(entity instanceof Part) && !(entity instanceof ZombossTombstone)
            && !ownsSummon(entity) && !entity.isSpectator() && entity.isAlive();
    }

    @Override public boolean isPickable() { return false; }
    @Override public boolean isAttackable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean isInWall() { return false; }
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }
    @Override public void move(MoverType type, Vec3 movement) {}

    @Override
    public double getAttributeValue(Holder<Attribute> attribute) {
        if (attribute.equals(Attributes.MAX_HEALTH)) {
            // The controller supports configured health above vanilla's attribute ceiling.
            double base = getAttributeBaseValue(attribute);
            if (base > 1024.0D) return base;
        }
        return super.getAttributeValue(attribute);
    }

    @Override
    public void setHealth(float value) {
        if (!allowDiscardDeath && value <= 0.0F) {
            super.setHealth(1.0F);
            lethalIntercepted = true;
            return;
        }
        super.setHealth(value);
    }

    @Override
    public void die(DamageSource source) {
        if (!allowDiscardDeath) {
            super.setHealth(1.0F);
            if (level() instanceof ServerLevel server) beginDeathSequence(server, head);
            return;
        }
        super.die(source);
    }

    @Override
    public void kill(ServerLevel server) {
        if (!allowDiscardDeath) {
            beginDeathSequence(server, head);
            return;
        }
        super.kill(server);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (encounter.allowsCombat() && player.getUUID().equals(challenger)) bar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    public void clearParts() {
        allowDiscardDeath = true;
        bar.removeAllPlayers();
        if (leftLeg != null) leftLeg.discard();
        if (rightLeg != null) rightLeg.discard();
        if (head != null) head.discard();
        clearTombstones();
    }

    private void clearTombstones() {
        tombstones.forEach(ZombossTombstone::removeMarker);
        tombstones.clear();
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (challenger == null || !ZombossArena.inRealm(level)) {
            discard();
            return;
        }
        if (encounter == EncounterStage.DYING) {
            tickDeathSequence(level);
            return;
        }
        if (lethalIntercepted) {
            beginDeathSequence(level, head);
            return;
        }
        if (!isAlive() || !(level.getPlayerByUUID(challenger) instanceof ServerPlayer player) || !player.isAlive()) return;
        if (leftLeg == null && rightLeg == null) {
            gait = ZombossCombat.openingWalk(LEFT.lerp(RIGHT, .5));
            Vec3 outside = gait.from();
            leftLeg = createLeg(level, outside.add(-ZombossCombat.LEG_OFFSET, 0, 0));
            rightLeg = createLeg(level, outside.add(ZombossCombat.LEG_OFFSET, 0, 0));
        }
        if (leftLeg == null || rightLeg == null || leftLeg.isRemoved() || rightLeg.isRemoved()) {
            discard();
            return;
        }
        bar.setProgress(getHealth() / getMaxHealth());
        if (gait != null) {
            EncounterStage previous = encounter;
            encounter = encounter.afterWalk(walk(level));
            if (previous != encounter) bar.addPlayer(player);
            return;
        }
        if (!encounter.allowsCombat()) return;
        LivingEntity forcedTarget = getTarget();
        LivingEntity combatTarget = (forcedTarget != null && forcedTarget != this && forcedTarget.isAlive()
            && !friendlySummonDamage(this, forcedTarget) && !(forcedTarget instanceof Part) && !(forcedTarget instanceof ZombossTombstone))
            ? forcedTarget : player;
        tickTombstones(level);
        if (skill == null) {
            if (cooldown > ZombossCombat.STEP_TICKS * 2 && approach(combatTarget)) cooldown -= ZombossCombat.STEP_TICKS * 2;
            else if (--cooldown <= 0) begin(combatTarget);
            return;
        }
        age++;
        switch (skill) {
            case STOMP -> stomp(level);
            case SUMMON -> {
                if (age == 20) summon(level, combatTarget);
                if (age >= 30) end();
            }
            case RV -> {
                if (age == 1) warnAt(level, aim, (float) ZombossProjectile.RV_IMPACT_RADIUS, 23, 0xFF2A24);
                if (age < 24 && age % 4 == 0) {
                    PixelFx.burst(level, Kind.SMOKE_PUFF, aim.add(0, .35, 0), 3, .65, .2, .035, .55F, .9F, 14, NATIVE, false);
                }
                if (age == 24) throwRv(level);
                if (age >= 42) end();
            }
            case ELEMENTAL -> elemental(level, combatTarget);
            case JUMP_SLAM -> jumpSlam(level);
            case TOMBSTONES -> {
                if (age == 23) raiseTombstones(level, combatTarget);
                if (age >= 38) end();
            }
        }
    }

    private void begin(LivingEntity targetEntity) {
        skill = SKILLS[nextSkill];
        nextSkill = (nextSkill + 1) % SKILLS.length;
        age = 0;
        Vec3 target = targetEntity.position();
        steppingLeg = target.distanceToSqr(leftLeg.position()) < target.distanceToSqr(rightLeg.position()) ? leftLeg : rightLeg;
        aim = ZombossArena.clamp(new Vec3(target.x, ZombossArena.FLOOR, target.z), 2.1, 0, 0);
        switch (skill) {
            case STOMP -> {
                stepOrigin = steppingLeg.position();
                waveHits.clear();
                steppingLeg.startStomp();
                steppingLeg.playSound(MyriadCalamity.ZOMBOSS_STEP.get(), 2.2F, .78F);
            }
            case SUMMON -> playSound(MyriadCalamity.ZOMBOSS_SUMMON.get(), 2.2F, 1.0F);
            case RV -> playSound(MyriadCalamity.ZOMBOSS_LAUGH.get(), 2.1F, .96F);
            case ELEMENTAL -> {
                beforeRetreat = stance();
                elementalStage = ElementalStage.RETREAT;
                retreat = ZombossCombat.retreat(beforeRetreat);
                startWalk(retreat.destination());
            }
            case JUMP_SLAM -> waveHits.clear();
            case TOMBSTONES -> {
                if (ZombossTombstoneRules.spawnSlots(tombstoneLimit, tombstones.size()) == 0) {
                    end();
                } else {
                    playSound(MyriadCalamity.ZOMBOSS_TOMBSTONE_RISE.get(), 2.1F, .92F);
                }
            }
        }
    }

    private void end() {
        skill = null;
        cooldown = 22;
    }

    private Vec3 stance() { return leftLeg.position().lerp(rightLeg.position(), .5); }

    private boolean approach(LivingEntity target) {
        Vec3 center = stance();
        Vec3 toward = target.position().subtract(center).multiply(1, 0, 1);
        if (toward.horizontalDistanceSqr() < 16) return false;
        Vec3 dest = center.add(toward.normalize().scale(Math.min(3.6, toward.length() - 3.5)));
        double sideMargin = ZombossCombat.LEG_WIDTH * .5 + 1;
        Vec3 next = new Vec3(Mth.clamp(dest.x, ZombossArena.MIN_X + sideMargin + ZombossCombat.LEG_OFFSET,
            ZombossArena.MAX_X - sideMargin - ZombossCombat.LEG_OFFSET), ZombossArena.FLOOR,
            Mth.clamp(dest.z, ZombossArena.MIN_Z + sideMargin, ZombossArena.MAX_Z - sideMargin));
        if (center.distanceToSqr(next) < .5) return false;
        startWalk(next);
        return true;
    }

    private void startWalk(Vec3 destination) {
        gait = new Gait(stance(), destination);
        gaitTick = 0;
    }

    private boolean walk(ServerLevel level) {
        var step = gait.at(++gaitTick);
        Part leg = step.right() ? rightLeg : leftLeg;
        if ((gaitTick - 1) % gait.stepTicks() == 0) {
            leg.startStep();
            leg.playSound(MyriadCalamity.ZOMBOSS_STEP.get(), 2.0F, 0.95F);
        }
        placeLeg(leg, step.foot(), step.lift());
        if (step.landed()) {
            leg.endStep();
            footfall(level, step.foot(), false);
        }
        if (step.done()) gait = null;
        return step.done();
    }

    void triggerCameraShake(ServerLevel level, boolean heavy) {
        level.broadcastEntityEvent(this, heavy ? HEAVY_FOOTSTEP : FOOTSTEP);
    }

    private void footfall(ServerLevel level, Vec3 feet, boolean heavy) {
        triggerCameraShake(level, heavy);
        level.playSound(null, feet.x, feet.y, feet.z, MyriadCalamity.ZOMBOSS_STOMP.get(), getSoundSource(), heavy ? 2.8F : 1.9F, heavy ? 0.88F : 1.18F);
        level.playSound(null, feet.x, feet.y, feet.z, SoundEvents.RAVAGER_STEP, getSoundSource(), heavy ? 2.4F : 2.0F, 0.58F);
        level.playSound(null, feet.x, feet.y, feet.z, SoundEvents.IRON_GOLEM_STEP, getSoundSource(), heavy ? 2.2F : 1.8F, 0.52F);
        if (ZombossArena.ROOM.contains(feet.add(0, .12, 0))) {
            PixelFx.groundRing(level, Kind.SHOCKWAVE_RING, feet, heavy ? 1.2F : 1F, heavy ? 4.6F : 2.8F,
                heavy ? 15 : 10, FOOTFALL_DUST, false);
            PixelFx.burst(level, Kind.SMOKE_PUFF, feet.add(0, .24, 0), heavy ? 9 : 5, 1.1, .14, .085, .45F, 1.2F, 16, FOOTFALL_DUST, false);
            if (heavy) PixelFx.burst(level, Kind.ELECTRIC_SPARK, feet.add(0, .35, 0), 8, 1.6, .3, .16, .4F, .85F, 10, NATIVE, true);
        }
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event == FOOTSTEP || event == HEAVY_FOOTSTEP) {
            lastFootstep = tickCount;
            footstepStrength = event == HEAVY_FOOTSTEP ? 2.1F : 1.15F;
        } else super.handleEntityEvent(event);
    }

    public double cameraShake(double partialTick) {
        return ZombossCombat.shake(tickCount + partialTick - lastFootstep, footstepStrength);
    }

    private void stomp(ServerLevel level) {
        if (age == 1) warnAt(level, aim, (float) STOMP_RADIUS, STOMP_IMPACT - 1, DANGER_RED);
        if (age <= 18 && age % 3 == 0) {
            PixelFx.burst(level, Kind.ELECTRIC_SPARK, steppingLeg.position().add(0, 1.6, 0), 5, 1.1, .8, .09, .45F, .85F, 9, WARN_AMBER, true);
        }
        if (age >= 18 && age <= STOMP_IMPACT) {
            double t = (age - 18.0) / (STOMP_IMPACT - 18);
            float lift = age == STOMP_IMPACT ? 0 : (float) (Math.sin(Math.PI * t) * 1.85);
            placeLeg(steppingLeg, stepOrigin.lerp(aim, smooth(t)), lift);
            if (age % 3 == 0) {
                PixelFx.burst(level, Kind.SMOKE_PUFF, steppingLeg.position().add(0, .35, 0), 3, .9, .2, .05, .55F, 1F, 14, NATIVE, false);
            }
        }
        if (age == STOMP_IMPACT) {
            footfall(level, aim, true);
            explosion(level, aim.add(0, .9, 0), 4F);
            PixelFx.groundRing(level, Kind.SHOCKWAVE_RING, aim, 1F, (float) STOMP_RADIUS, STOMP_WAVE, 0xFF7B24, true);
            PixelFx.burst(level, Kind.SMOKE_PUFF, aim.add(0, .3, 0), 9, 2.2, .2, .12, .8F, 1.6F, 21, FOOTFALL_DUST, false);
        }
        if (age >= STOMP_IMPACT && age <= STOMP_IMPACT + STOMP_WAVE) {
            double radius = STOMP_RADIUS * (age - STOMP_IMPACT + 1) / (STOMP_WAVE + 1);
            DamageSource source = damageSources().mobAttack(this);
            float damage = MyriadConfig.scaleZombossDamage(12.0F);
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area(aim, radius, 2.8), this::canHit)) {
                if (victim.position().subtract(aim).horizontalDistanceSqr() <= radius * radius && waveHits.add(victim.getUUID())) {
                    impact(victim, aim, source, damage, 1.65);
                }
            }
        }
        if (age > STOMP_IMPACT + STOMP_WAVE) {
            double t = (age - STOMP_IMPACT - STOMP_WAVE) / (double) (STOMP_END - STOMP_IMPACT - STOMP_WAVE);
            placeLeg(steppingLeg, aim.lerp(stepOrigin, smooth(t)), age == STOMP_END ? 0 : (float) (1.25 * Math.sin(Math.PI * t)));
        }
        if (age == STOMP_END) {
            steppingLeg.endStomp();
            footfall(level, stepOrigin, false);
            end();
        }
    }

    private void placeLeg(Part leg, Vec3 feet, float lift) {
        Vec3 movement = feet.subtract(leg.position()).multiply(1, 0, 1);
        leg.setPos(feet.add(0, lift, 0));
        if (movement.lengthSqr() < 1.0E-4 || !leg.isSolidLeg()) return;
        Vec3 nudge = movement.normalize().scale(.28);
        for (LivingEntity entity : level().getEntitiesOfClass(LivingEntity.class, leg.getBoundingBox(),
                e -> e != this && !(e instanceof Part) && !(e instanceof ZombossTombstone) && e.isAlive() && !e.isSpectator())) {
            entity.push(nudge.x, .06, nudge.z);
            entity.hurtMarked = true;
        }
    }

    private void jumpSlam(ServerLevel level) {
        if (age <= JUMP_SLAM_WINDUP) {
            Vec3 center = stance();
            if (age == 1) {
                level.playSound(null, center.x, center.y, center.z, MyriadCalamity.ZOMBOSS_STEP.get(), getSoundSource(), 2.2F, 0.78F);
                level.playSound(null, center.x, center.y, center.z, MyriadCalamity.ZOMBOSS_LAUGH.get(), getSoundSource(), 2.2F, 0.96F);
                PixelFx.groundRing(level, Kind.WARNING_RING, center, 1.4F, 9.1F, JUMP_SLAM_WINDUP, DANGER_RED, true);
                PixelFx.groundRing(level, Kind.WARNING_RING, center.add(0, .012, 0), 1.1F, 7.3F, JUMP_SLAM_WINDUP, WARN_AMBER, true);
            }
            if (age % 6 == 0) {
                for (Part leg : List.of(leftLeg, rightLeg)) {
                    PixelFx.burst(level, Kind.SMOKE_PUFF, leg.position().add(0, .6, 0), age == JUMP_SLAM_WINDUP ? 8 : 4,
                        1.1, .4, .09, .65F, 1.4F, 18, FOOTFALL_DUST, false);
                }
            }
            // The shared stomp clip hits at frame 34. Start it during the wind-up to align both impacts.
            if (age == JUMP_SLAM_IMPACT - STOMP_IMPACT) {
                leftLeg.startStomp();
                rightLeg.startStomp();
            }
        }
        if (age >= JUMP_SLAM_WINDUP && age <= JUMP_SLAM_IMPACT) {
            double y = ZombossArena.FLOOR + ZombossCombat.jumpSlamLift(age);
            leftLeg.setPos(leftLeg.getX(), y, leftLeg.getZ());
            rightLeg.setPos(rightLeg.getX(), y, rightLeg.getZ());
        }
        if (age == JUMP_SLAM_IMPACT) {
            Vec3 center = stance();
            level.playSound(null, center.x, center.y, center.z, MyriadCalamity.ZOMBOSS_STOMP.get(), getSoundSource(), 3.0F, 0.85F);
            triggerCameraShake(level, true);
            PixelFx.groundRing(level, Kind.SHOCKWAVE_RING, center, 1.2F, (float) ZombossCombat.jumpSlamReach(center),
                JUMP_SLAM_WAVE_TICKS, 0xFF5620, true);
            for (Part leg : List.of(leftLeg, rightLeg)) {
                Vec3 feet = leg.position();
                explosion(level, feet.add(0, 1.0, 0), 4.6F);
                PixelFx.burst(level, Kind.SMOKE_PUFF, feet.add(0, .26, 0), 12, 2.2, .23, .13, .8F, 1.8F, 24, FOOTFALL_DUST, false);
            }
        }
        int waveEnd = JUMP_SLAM_IMPACT + JUMP_SLAM_WAVE_TICKS;
        if (age >= JUMP_SLAM_IMPACT && age <= waveEnd) jumpSlamShockwave(level, stance());
        if (age == waveEnd) {
            leftLeg.endStomp();
            rightLeg.endStomp();
        }
        if (age == JUMP_SLAM_END) end();
    }

    private void jumpSlamShockwave(ServerLevel level, Vec3 center) {
        double reach = ZombossCombat.jumpSlamReach(center);
        double previousRadius = ZombossCombat.jumpSlamRadius(age - 1, reach);
        double radius = ZombossCombat.jumpSlamRadius(age, reach);
        DamageSource source = damageSources().mobAttack(this);
        float damage = MyriadConfig.scaleZombossDamage(14.0F);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, ZombossArena.ROOM, this::canHit)) {
            Vec3 target = victim.position();
            if (!ZombossCombat.jumpSlamHits(center, previousRadius, radius, target) || !waveHits.add(victim.getUUID())) continue;
            victim.hurtServer(level, source, damage);
            victim.setDeltaMovement(ZombossCombat.jumpSlamLaunch(center, target));
            victim.hurtMarked = true;
        }
    }

    private void summon(ServerLevel level, LivingEntity target) {
        var budget = summonBudget(level);
        boolean mutantPresent = !budget.canAddMutant();
        int slots = Math.min(3, budget.slots(summonLimit));
        for (int i = 0; i < slots; i++) {
            boolean mutant = !mutantPresent && (!summonedOnce || random.nextInt(4) == 0);
            EntityType<? extends Mob> type = mutant ? (random.nextBoolean() ? MyriadCalamity.MUTANT_ZOMBIE.get() : MyriadCalamity.MUTANT_SKELETON.get())
                : random.nextBoolean() ? EntityType.ZOMBIE : EntityType.SKELETON;
            if (spawnSummon(level, target, type)) {
                mutantPresent |= mutant;
                summonedOnce = true;
            }
        }
    }

    private ZombossCombat.SummonBudget summonBudget(ServerLevel level) {
        var budget = new ZombossCombat.SummonBudget(0, 0);
        for (Entity entity : level.getAllEntities()) {
            if (!ownsSummon(entity) || entity.isRemoved()) continue;
            var kind = switch (entity) {
                case MutantZombie ignored -> ZombossCombat.SummonKind.MUTANT_ZOMBIE;
                case MutantSkeleton ignored -> ZombossCombat.SummonKind.MUTANT_SKELETON;
                default -> ZombossCombat.SummonKind.NORMAL;
            };
            budget = budget.withMob(kind, entity.isAlive());
        }
        return budget;
    }

    public boolean addResurrectedSummon(ServerLevel level, Zombie zombie) {
        if (summonBudget(level).slots(summonLimit) == 0 || !ZombossArena.encloses(zombie.getBoundingBox()) || !level.noCollision(zombie)) return false;
        prepareSummon(zombie);
        return level.addFreshEntity(zombie);
    }

    private void prepareSummon(Mob mob) {
        var data = mob.getPersistentData();
        data.store(SUMMON_OWNER, UUIDUtil.CODEC, getUUID());
        if (!data.getBooleanOr(SUMMON_HP_SCALED, false)) {
            var health = mob.getAttribute(Attributes.MAX_HEALTH);
            health.setBaseValue(health.getBaseValue() * Math.max(1.0D, MyriadConfig.zombossSummonHealthMultiplier()));
            mob.setHealth(mob.getMaxHealth());
            data.putBoolean(SUMMON_HP_SCALED, true);
        }
        mob.setPersistenceRequired();
        if (mob instanceof Zombie zombie) zombie.getAttribute(Attributes.SPAWN_REINFORCEMENTS_CHANCE).setBaseValue(0);
    }

    private boolean spawnSummon(ServerLevel level, LivingEntity target, EntityType<? extends Mob> type) {
        Mob mob = type.create(level, EntitySpawnReason.EVENT);
        if (mob == null) return false;
        mob.refreshDimensions();
        prepareSummon(mob);
        if (mob instanceof Skeleton skeleton) skeleton.setItemSlot(EquipmentSlot.MAINHAND, Items.BOW.getDefaultInstance());
        for (int attempt = 0; attempt < 10; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double radius = 5 + random.nextDouble() * 6;
            Vec3 pos = ZombossArena.clamp(new Vec3(target.getX() + Math.cos(angle) * radius, ZombossArena.FLOOR,
                target.getZ() + Math.sin(angle) * radius), 1.2, 0, mob.getBbHeight());
            if (pos.distanceToSqr(target.position()) < 9) continue;
            mob.snapTo(pos.x, pos.y, pos.z, random.nextFloat() * 360, 0);
            if (!level.noCollision(mob) || !level.getEntities(mob, mob.getBoundingBox(), Entity::isAlive).isEmpty()) continue;
            if (!level.addFreshEntity(mob)) return false;
            if (!(target instanceof ServerPlayer sp && sp.isCreative())) mob.setTarget(target);
            boolean isMutant = mob instanceof MutantZombie || mob instanceof MutantSkeleton;
            float portalRadius = isMutant ? 2.4F : 1.45F;
            PixelFx.groundRing(level, Kind.PORTAL_RIFT, pos.add(0, .015, 0), portalRadius, portalRadius, 24, 0x84FF52, true);
            PixelFx.groundRing(level, Kind.SHOCKWAVE_RING, pos, .7F, portalRadius * 1.4F, 17, 0x6CF838, true);
            PixelFx.burst(level, Kind.TOMBSTONE_RUNE, pos.add(0, .8, 0), isMutant ? 9 : 5, .8, .65, .095, .45F, .9F, 20, 0x84FF52, true);
            if (isMutant) {
                explosion(level, pos.add(0, 1.4, 0), 2.7F);
                PixelFx.burst(level, Kind.ELECTRIC_SPARK, pos.add(0, 1.5, 0), 8, .9, 1.0, .14, .45F, .95F, 12, 0xB9FF7A, true);
            }
            mob.playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 1.25F, isMutant ? .65F : 1.1F);
            return true;
        }
        return false;
    }

    private void raiseTombstones(ServerLevel level, LivingEntity target) {
        int slots = ZombossTombstoneRules.spawnSlots(tombstoneLimit, tombstones.size());
        for (int i = 0; i < slots; i++) {
            ZombossTombstone marker = MyriadCalamity.ZOMBOSS_TOMBSTONE.get().create(level, EntitySpawnReason.EVENT);
            if (marker == null) return;
            for (int attempt = 0; attempt < 14; attempt++) {
                double angle = random.nextDouble() * Math.PI * 2;
                double radius = 3.75 + random.nextDouble() * 5;
                Vec3 center = ZombossArena.clamp(new Vec3(target.getX() + radius * Math.cos(angle), ZombossArena.FLOOR,
                    target.getZ() + radius * Math.sin(angle)), 1.2, 0, 3);
                BlockPos base = BlockPos.containing(center.x, ZombossArena.FLOOR, center.z);
                double dx = (base.getX() + 0.5) - target.getX();
                double dz = (base.getZ() + 0.5) - target.getZ();
                if (dx * dx + dz * dz < 9.0
                        || !level.isEmptyBlock(base) || !level.isEmptyBlock(base.above()) || !level.isEmptyBlock(base.above(2))) {
                    continue;
                }
                marker.bind(this, base, ZombossTombstone.KINDS[nextTombstone]);
                AABB space = marker.getBoundingBox().expandTowards(0, -ZombossTombstoneRules.BASE_HEIGHT, 0);
                if (!level.noCollision(marker, space) || !level.getEntities(marker, space, Entity::isAlive).isEmpty()) continue;
                if (!ZombossArena.placeTombstoneBase(level, this, base)) continue;
                if (!level.addFreshEntity(marker)) {
                    ZombossArena.removeTombstoneBase(level, base);
                    break;
                }
                tombstones.add(marker);
                nextTombstone = (nextTombstone + 1) % ZombossTombstone.KINDS.length;
                int tint = marker.kind().color;
                Vec3 root = Vec3.atBottomCenterOf(base);
                PixelFx.groundRing(level, Kind.SHOCKWAVE_RING, root, .45F, 2.4F, 19, tint, true);
                PixelFx.burst(level, Kind.TOMBSTONE_RUNE, marker.position().add(0, .9, 0), 8, .6, .8, .09, .4F, .8F, 21, tint, true);
                PixelFx.burst(level, Kind.SMOKE_PUFF, root.add(0, .22, 0), 6, .8, .15, .06, .5F, .95F, 18, NATIVE, false);
                marker.playSound(MyriadCalamity.ZOMBOSS_TOMBSTONE_RISE.get(), 1.6F, 1.05F);
                break;
            }
        }
    }

    private void tickTombstones(ServerLevel level) {
        if (tombstones.isEmpty()) return;
        tombstones.removeIf(marker -> {
            if (marker.active()) return false;
            marker.removeMarker();
            return true;
        });
        if (tickCount % 20 != 0 || tombstones.isEmpty()) return;
        List<ZombossTombstoneRules.Aura> auras = activeAuras();
        for (Mob summon : level.getEntitiesOfClass(Mob.class, ZombossArena.ROOM, e -> e.isAlive() && ownsSummon(e))) {
            float heal = ZombossTombstoneRules.at(summon.position(), auras).healPerPulse();
            if (heal > 0 && summon.getHealth() < summon.getMaxHealth()) summon.heal(heal);
        }
    }

    private List<ZombossTombstoneRules.Aura> activeAuras() {
        return tombstones.stream().filter(ZombossTombstone::active).map(ZombossTombstone::aura).toList();
    }

    public ZombossTombstoneRules.Effects tombstoneEffects(Vec3 position) {
        return ZombossTombstoneRules.at(position, activeAuras());
    }

    private void throwRv(ServerLevel level) {
        ZombossProjectile rv = MyriadCalamity.ZOMBOSS_RV.get().create(level, EntitySpawnReason.EVENT);
        if (rv == null) return;
        Vec3 from = ZombossRvMotion.spawn(aim);
        rv.launchRv(this, from, aim);
        if (level.addFreshEntity(rv)) {
            rv.playSound(MyriadCalamity.ZOMBOSS_RV_THROW.get(), 2.6F, 1.0F);
            PixelFx.burst(level, Kind.SMOKE_PUFF, from.add(0, 1, 0), 6, 1.1, .55, .08, .8F, 1.6F, 20, NATIVE, false);
        }
    }

    private boolean beginEmergence(ServerLevel level, LivingEntity target) {
        Vec3 near = target.position().add(random.nextDouble() * 12 - 6, 0, random.nextDouble() * 12 - 6);
        entrance = retreat.headEntrance(random.nextBoolean(), near);
        headDamageTaken = 0F;
        headRetractingEarly = false;
        headRetractFrom = null;
        boolean hasFire = false, hasIce = false;
        for (ZombossProjectile ball : level.getEntitiesOfClass(ZombossProjectile.class, ZombossArena.ROOM,
                ball -> ball.isAlive() && !ball.isRv() && ball.isOwnedBy(this))) {
            hasFire |= ball.isFireBall();
            hasIce |= !ball.isFireBall();
        }
        nextBallFire = ZombossCombat.chooseBallFire(hasFire, hasIce, random.nextBoolean());
        head = MyriadCalamity.ZOMBOSS_PART.get().create(level, EntitySpawnReason.EVENT);
        if (head == null) return false;
        head.bind(this, true);
        positionHead(target, entrance.outside());
        if (!level.addFreshEntity(head)) {
            head = null;
            return false;
        }
        headRift(level, HEAD_ENTER + 5);
        head.playSound(MyriadCalamity.ZOMBOSS_HEAD_EMERGE.get(), 2.6F, .95F);
        head.playSound(MyriadCalamity.ZOMBOSS_LAUGH.get(), 2.1F, 1.0F);
        return true;
    }

    private void elemental(ServerLevel level, LivingEntity target) {
        switch (elementalStage) {
            case RETREAT -> {
                if (!ZombossCombat.canEmerge(leftLeg.physicalBounds(), rightLeg.physicalBounds()) || !beginEmergence(level, target)) {
                    returnLegs();
                    return;
                }
                elementalStage = ElementalStage.HEAD;
                age = 0;
            }
            case HEAD -> animateHead(level, target);
            case RETURN -> end();
        }
    }

    private void returnLegs() {
        if (head != null) head.discard();
        head = null;
        elementalStage = ElementalStage.RETURN;
        Vec3 start = ZombossCombat.reentryStart(beforeRetreat);
        leftLeg.setPos(start.x - ZombossCombat.LEG_OFFSET, start.y, start.z);
        rightLeg.setPos(start.x + ZombossCombat.LEG_OFFSET, start.y, start.z);
        gait = ZombossCombat.reentryWalk(beforeRetreat);
        gaitTick = 0;
    }

    private void animateHead(ServerLevel level, LivingEntity target) {
        if (head == null || head.isRemoved()) {
            returnLegs();
            return;
        }
        Vec3 pivot = entrance.inside();
        if (age <= HEAD_ENTER) pivot = entrance.outside().lerp(pivot, smooth(age / (double) HEAD_ENTER));
        else if (age >= HEAD_RETRACT) {
            Vec3 start = headRetractFrom != null ? headRetractFrom : pivot;
            pivot = start.lerp(entrance.outside(), smooth((age - HEAD_RETRACT) / (double) (HEAD_END - HEAD_RETRACT)));
        }
        Facing facing = positionHead(target, pivot);
        if (age >= HEAD_ENTER - 4 && age < ORB_RELEASE && age % 2 == 0) {
            Vec3 muzzle = facing.muzzle(pivot);
            PixelFx.burst(level, nextBallFire ? Kind.FIRE_BURST : Kind.ICE_SHATTER, muzzle,
                4, .85, .75, .085, .65F, 1.2F, 10, NATIVE, true);
        }
        if (age == ORB_RELEASE) {
            ZombossProjectile ball = MyriadCalamity.ZOMBOSS_ELEMENTAL_BALL.get().create(level, EntitySpawnReason.EVENT);
            if (ball != null) {
                Vec3 muzzle = facing.muzzle(pivot);
                Vec3 rollForward = facing.forward();
                if (rollForward.horizontalDistanceSqr() < 1.0E-4) {
                    Vec3 towardTarget = target.position().subtract(muzzle).multiply(1, 0, 1);
                    rollForward = towardTarget.lengthSqr() > 1.0E-4 ? towardTarget : new Vec3(0, 0, 1);
                }
                ball.launchBall(this, muzzle, rollForward, nextBallFire);
                if (level.addFreshEntity(ball)) {
                    Vec3 launchCenter = ball.getBoundingBox().getCenter();
                    ball.playSound(nextBallFire ? MyriadCalamity.ZOMBOSS_FIREBALL.get() : MyriadCalamity.ZOMBOSS_ICEBALL.get(), 2.6F, 1.0F);
                    PixelFx.burst(level, nextBallFire ? Kind.FIRE_BURST : Kind.ICE_SHATTER, launchCenter,
                        9, 1.25, 1.1, .18, .85F, 1.6F, 13, NATIVE, true);
                    explosion(level, launchCenter, 2.3F);
                }
            }
        }
        if (age == HEAD_RETRACT) startHeadRetraction(level, head);
        if (age >= HEAD_END) returnLegs();
    }

    private void startHeadRetraction(ServerLevel level, Part part) {
        part.startRetract();
        part.playSound(MyriadCalamity.ZOMBOSS_HEAD_RETRACT.get(), 2.4F, .96F);
        headRift(level, HEAD_END - HEAD_RETRACT + 4);
    }

    private void headRift(ServerLevel level, int duration) {
        Vec3 normal = Vec3.atLowerCornerOf(retreat.outward().getOpposite().getUnitVec3i());
        Vec3 crossing = entrance.crossing();
        PixelFx.wallRift(level, crossing, normal, 6.8F, duration);
        Vec3 inside = crossing.add(normal.scale(.6));
        PixelFx.burst(level, Kind.ELECTRIC_SPARK, inside, 9, .9, 1.05, .15, .45F, 1F, 13, 0xB98EFF, true);
        PixelFx.burst(level, Kind.SMOKE_PUFF, inside, 7, 1.4, .9, .07, .65F, 1.35F, 20, NATIVE, false);
    }

    private Facing positionHead(LivingEntity target, Vec3 pivot) {
        Facing facing = Facing.toward(pivot, target.getEyePosition());
        head.setYRot(facing.yaw());
        head.setYHeadRot(facing.yaw());
        head.setXRot(facing.pitch());
        head.syncHeadAngles(facing.yaw(), facing.pitch());
        head.setPos(pivot.subtract(0, ZombossCombat.MOUTH_Y, 0));
        head.setExposed(!headRetractingEarly && head.hasRoomBounds());
        return facing;
    }

    private Part createLeg(ServerLevel level, Vec3 pos) {
        Part part = MyriadCalamity.ZOMBOSS_PART.get().create(level, EntitySpawnReason.EVENT);
        if (part == null) return null;
        part.bind(this, false);
        part.snapTo(pos.x, pos.y, pos.z, 0, 0);
        return level.addFreshEntity(part) ? part : null;
    }

    static AABB area(Vec3 center, double radius, double height) {
        return new AABB(center.x - radius, center.y - 1, center.z - radius, center.x + radius, center.y + height, center.z + radius);
    }

    private static void warnAt(ServerLevel level, Vec3 center, float radius, int duration, int color) {
        PixelFx.groundRing(level, Kind.WARNING_RING, center, radius, radius, duration, color, true);
        PixelFx.groundRing(level, Kind.WARNING_RING, center.add(0, .012, 0), radius * .85F, .8F, duration, WARN_AMBER, true);
    }

    private static void explosion(ServerLevel level, Vec3 center, float scale) {
        PixelFx.emit(level, Kind.EXPLOSION, center, Vec3.ZERO, scale, scale * 1.2F, 16, NATIVE, true);
    }

    static boolean impact(LivingEntity victim, Vec3 center, DamageSource source, float damage, double strength) {
        if (!(victim.level() instanceof ServerLevel server) || !victim.hurtServer(server, source, damage)) return false;
        double dx = center.x - victim.getX(), dz = center.z - victim.getZ();
        if (dx * dx + dz * dz < 1.0E-4) dx = .01;
        victim.knockback(strength, dx, dz);
        victim.hurtMarked = true;
        return true;
    }

    private boolean hurtPart(Part part, DamageSource source, float amount) {
        if (encounter == EncounterStage.DYING || lethalIntercepted || !(level() instanceof ServerLevel server)) return false;
        Entity attacker = source.getEntity();
        float damage = ZombossCombat.partDamage(part.isHead(), part.exposed(), amount);
        if (damage <= 0 || !isAlive() || attacker == this || attacker != null && ownsSummon(attacker)) return false;
        float maxHealth = getMaxHealth();
        float remaining = 0F;
        if (part.isHead()) {
            if (headRetractingEarly || ZombossCombat.headCapReached(headDamageTaken, maxHealth)) return false;
            remaining = Math.max(0F, ZombossCombat.headEmergenceCap(maxHealth) - headDamageTaken);
            damage = ZombossCombat.clampHeadDamage(damage, headDamageTaken, maxHealth);
            if (damage <= 0F) return false;
        }

        float beforeHp = getHealth();
        lethalIntercepted = false;
        boolean canDieThisHit = !part.isHead() || beforeHp <= remaining + 1.0E-4F;
        boolean lethal = canDieThisHit && damage >= beforeHp;
        if (!lethal) {
            if (!super.hurtServer(server, source, damage)) return false;
            boolean droppedToZero = lethalIntercepted || getHealth() <= 0.0F || encounter == EncounterStage.DYING;
            lethalIntercepted = false;
            lethal = canDieThisHit && droppedToZero;
            if (!canDieThisHit && droppedToZero) {
                super.setHealth(Math.max(1.0F, beforeHp - remaining));
            }
        }
        if (lethal) {
            super.setHealth(1F);
            bar.setProgress(0F);
        } else {
            if (part.isHead()) {
                float actualLost = Math.max(0F, beforeHp - getHealth());
                if (actualLost > remaining) {
                    super.setHealth(Math.max(1.0F, beforeHp - remaining));
                    actualLost = remaining;
                }
                headDamageTaken += actualLost;
                if (ZombossCombat.headCapReached(headDamageTaken, maxHealth)) {
                    headRetractingEarly = true;
                    part.setExposed(false);
                    if (age < HEAD_RETRACT) {
                        headRetractFrom = part.position().add(0, ZombossCombat.MOUTH_Y, 0);
                        age = HEAD_RETRACT;
                        startHeadRetraction(server, part);
                        PixelFx.burst(server, Kind.SMOKE_PUFF, part.getBoundingBox().getCenter(), 7,
                            1.4, .9, .07, .65F, 1.35F, 20, NATIVE, false);
                    }
                }
            }
            bar.setProgress(getHealth() / maxHealth);
        }

        part.hurtTime = 10;
        server.broadcastEntityEvent(part, PART_HURT);
        part.playSound(MyriadCalamity.ZOMBOSS_HURT.get(), 1.8F, .95F + random.nextFloat() * .15F);
        PixelFx.burst(server, Kind.ELECTRIC_SPARK, part.getBoundingBox().getCenter(), lethal ? 12 : 7,
            1.2, .9, .15, .45F, 1F, 11, NATIVE, true);
        if (lethal) beginDeathSequence(server, part);
        return true;
    }

    private void beginDeathSequence(ServerLevel level, Part hitPart) {
        if (encounter == EncounterStage.DYING) return;
        encounter = EncounterStage.DYING;
        entityData.set(DYING, true);
        super.setHealth(1.0F);
        bar.setProgress(0F);
        clearFire();
        removeAllEffects();
        skill = null;
        gait = null;
        deathTick = 0;

        clearTombstones();
        var cleanup = new ArrayList<Entity>();
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof ZombossProjectile || ownsEncounterEntity(entity)
                    || entity instanceof Projectile projectile && projectile.getOwner() != null && ownsSummon(projectile.getOwner())) {
                cleanup.add(entity);
            }
        }
        cleanup.forEach(Entity::discard);

        if (head == null && hitPart != null && hitPart.isHead() && !hitPart.isRemoved()) head = hitPart;
        boolean newHead = head == null || head.isRemoved();
        Vec3 fallback = new Vec3(.5, ZombossArena.FLOOR + 6.5, -2);
        if (newHead) {
            head = MyriadCalamity.ZOMBOSS_PART.get().create(level, EntitySpawnReason.EVENT);
            if (head != null) head.bind(this, true);
        }
        if (head != null && (newHead || !ZombossArena.ROOM.contains(head.position()))) {
            var player = challenger == null ? null : level.getPlayerByUUID(challenger);
            Vec3 target = player == null ? new Vec3(.5, ZombossArena.FLOOR + 2, 11.5) : player.getEyePosition();
            Facing facing = Facing.toward(fallback.add(0, ZombossCombat.MOUTH_Y, 0), target);
            head.snapTo(fallback.x, fallback.y, fallback.z, facing.yaw(), facing.pitch());
            head.setYHeadRot(facing.yaw());
            head.syncHeadAngles(facing.yaw(), facing.pitch());
        }
        if (newHead && head != null && !level.addFreshEntity(head)) head = null;
        deathHeadStart = head == null ? fallback : head.position();
        deathHeadTarget = ZombossArena.clamp(new Vec3(deathHeadStart.x, ZombossArena.FLOOR, deathHeadStart.z),
            DEATH_HEAD_CLEARANCE, 0, 0);
        deathHeadPitchStart = head == null ? 0F : head.getXRot();
        deathLeftLegStart = leftLeg == null ? LEFT : leftLeg.position();
        deathRightLegStart = rightLeg == null ? RIGHT : rightLeg.position();

        Vec3 center = deathHeadStart.add(0, 2, 0);
        if (head != null) {
            head.setExposed(false);
            head.startDeath();
            center = head.getBoundingBox().getCenter();
        }
        level.playSound(null, center.x, center.y, center.z, MyriadCalamity.ZOMBOSS_LAUGH.get(), getSoundSource(), 2.7F, .62F);
        level.playSound(null, center.x, center.y, center.z, MyriadCalamity.ZOMBOSS_HURT.get(), getSoundSource(), 2.1F, .72F);
        triggerCameraShake(level, true);
        PixelFx.burst(level, Kind.ELECTRIC_SPARK, center, 13, 2.2, 1.4, .16, .5F, 1.25F, 14, 0xFFE18A, true);
        PixelFx.burst(level, Kind.SMOKE_PUFF, center, 7, 1.65, .75, .085, .65F, 1.25F, 20, NATIVE, false);
    }

    private void tickDeathSequence(ServerLevel level) {
        ++deathTick;
        bar.setProgress(0F);
        if (deathTick <= DEATH_LEG_SINK_TICKS) {
            sinkDeathLeg(level, leftLeg, deathLeftLegStart);
            sinkDeathLeg(level, rightLeg, deathRightLegStart);
            if (deathTick == DEATH_LEG_SINK_TICKS) {
                leftLeg = null;
                rightLeg = null;
            }
        }
        if (head != null && !head.isRemoved() && deathTick < DEATH_DETONATE_TICK) {
            double progress = smooth(Math.min(1D, deathTick / (double) DEATH_DROP_TICKS));
            Vec3 position = deathHeadStart.lerp(deathHeadTarget, progress);
            float deathPitch = Mth.lerp((float) progress, deathHeadPitchStart, 16F);
            head.setXRot(deathPitch);
            head.syncHeadAngles(head.getYRot(), deathPitch);
            head.setPos(position.x, ZombossCombat.deathHeadY(deathTick, deathHeadStart.y), position.z);
        }
        if (deathTick == DEATH_DROP_TICKS) {
            deathHeadImpact(level);
        } else if (deathTick >= 26 && deathTick <= 76 && (deathTick - 26) % 6 == 0) {
            deathChainBlast(level);
        } else if (deathTick == DEATH_DETONATE_TICK) {
            deathDetonation(level);
        }
        // LivingEntity also defines DEATH_DURATION for its vanilla death animation.
        if (deathTick >= ZombossCombat.DEATH_DURATION) deathFinished = true;
    }

    private void sinkDeathLeg(ServerLevel level, Part leg, Vec3 start) {
        if (leg == null || leg.isRemoved()) return;
        leg.setPos(start.x, ZombossCombat.deathLegY(deathTick, start.y), start.z);
        Vec3 base = new Vec3(start.x, ZombossArena.FLOOR + .2, start.z);
        if (deathTick % 3 == 1 && ZombossArena.ROOM.contains(base)) {
            PixelFx.burst(level, Kind.SMOKE_PUFF, base, 3, 1.4, .15, .09, .8F, 1.55F, 19, FOOTFALL_DUST, false);
        }
        if (deathTick == DEATH_LEG_SINK_TICKS) leg.discard();
    }

    private void deathHeadImpact(ServerLevel level) {
        Vec3 pos = deathHeadTarget;
        if (head != null && !head.isRemoved()) head.playSound(MyriadCalamity.ZOMBOSS_STOMP.get(), 3F, .72F);
        else level.playSound(null, pos.x, pos.y, pos.z, MyriadCalamity.ZOMBOSS_STOMP.get(), getSoundSource(), 3F, .72F);
        triggerCameraShake(level, true);
        PixelFx.groundRing(level, Kind.SHOCKWAVE_RING, pos, 1.2F, 9.5F, 19, 0xE8A55A, true);
        explosion(level, pos.add(0, 1.05, 0), 4.2F);
        for (int i = 0; i < 12; i++) {
            double angle = i * Math.PI / 6;
            Vec3 outward = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            PixelFx.emit(level, Kind.SMOKE_PUFF, pos.add(outward.scale(2.4)).add(0, .28, 0),
                outward.scale(.13).add(0, .07, 0), .85F, 1.65F, 22, FOOTFALL_DUST, false);
        }
        PixelFx.burst(level, Kind.ELECTRIC_SPARK, pos.add(0, 1, 0), 13, 2.1, .7, .19, .45F, 1.15F, 13, 0xFFD87A, true);
    }

    private void deathChainBlast(ServerLevel level) {
        int blast = (deathTick - 26) / 6;
        Vec3 origin = head != null && !head.isRemoved() ? head.position() : deathHeadTarget;
        Vec3 center = origin.add((random.nextDouble() - .5) * 4.2, .6 + random.nextDouble() * 3,
            (random.nextDouble() - .5) * 4.2);
        explosion(level, center, Mth.lerp(random.nextFloat(), 2.4F, 3.8F));
        PixelFx.burst(level, Kind.FIRE_BURST, center, 3, .9, .7, .14, .7F, 1.35F, 14, NATIVE, true);
        PixelFx.burst(level, Kind.ELECTRIC_SPARK, center, 4, 1.05, .8, .18, .4F, .95F, 12, NATIVE, true);
        PixelFx.burst(level, Kind.SMOKE_PUFF, center, 3, 1.2, .7, .095, .8F, 1.45F, 20, NATIVE, false);
        var sound = blast % 2 == 0 ? MyriadCalamity.ZOMBOSS_RV_CRASH.get() : SoundEvents.GENERIC_EXPLODE.value();
        level.playSound(null, center.x, center.y, center.z, sound, getSoundSource(), 2.2F, .75F + blast * .055F);
        if (blast % 2 == 0) triggerCameraShake(level, true);
    }

    private void deathDetonation(ServerLevel level) {
        Vec3 center = head != null && !head.isRemoved() ? head.getBoundingBox().getCenter() : deathHeadTarget.add(0, 2, 0);
        level.playSound(null, center.x, center.y, center.z, MyriadCalamity.ZOMBOSS_DEFEAT.get(), getSoundSource(), 3.2F, .92F);
        triggerCameraShake(level, true);
        explosion(level, center, 6.8F);
        for (int i = 0; i < 6; i++) {
            double angle = i * Math.PI / 3;
            explosion(level, center.add(Math.cos(angle) * 3.2, random.nextDouble() * 2, Math.sin(angle) * 3.2), 4.2F);
        }
        PixelFx.groundRing(level, Kind.SHOCKWAVE_RING, deathHeadTarget, 1.5F, 16.5F, 26, 0xFF9830, true);
        PixelFx.burst(level, Kind.FIRE_BURST, center, 8, 3.3, 1.8, .24, 1.3F, 2.5F, 22, NATIVE, true);
        PixelFx.burst(level, Kind.ELECTRIC_SPARK, center, 8, 3.4, 1.7, .28, .75F, 1.6F, 17, NATIVE, true);
        PixelFx.burst(level, Kind.SMOKE_PUFF, center, 10, 4, 1.5, .15, 1.45F, 2.9F, 35, NATIVE, false);
        if (head != null) head.discard();
        head = null;
        bar.removeAllPlayers();
    }

    public static final class Part extends Mob {
        private static final EntityDataAccessor<Boolean> HEAD = SynchedEntityData.defineId(Part.class, EntityDataSerializers.BOOLEAN);
        private static final EntityDataAccessor<Boolean> EXPOSED = SynchedEntityData.defineId(Part.class, EntityDataSerializers.BOOLEAN);
        private static final EntityDataAccessor<Long> STOMP_START = SynchedEntityData.defineId(Part.class, EntityDataSerializers.LONG);
        private static final EntityDataAccessor<Long> STEP_START = SynchedEntityData.defineId(Part.class, EntityDataSerializers.LONG);
        private static final EntityDataAccessor<Long> DEATH_START = SynchedEntityData.defineId(Part.class, EntityDataSerializers.LONG);
        private static final EntityDataAccessor<Long> RETRACT_START = SynchedEntityData.defineId(Part.class, EntityDataSerializers.LONG);
        private static final EntityDataAccessor<Float> TARGET_YAW = SynchedEntityData.defineId(Part.class, EntityDataSerializers.FLOAT);
        private static final EntityDataAccessor<Float> TARGET_PITCH = SynchedEntityData.defineId(Part.class, EntityDataSerializers.FLOAT);
        private final InterpolationHandler partInterpolation = new InterpolationHandler(this) {
            @Override
            public void interpolateTo(Vec3 pos, float yRot, float xRot) {
                // Snap the long relocation to the north staging area so the legs stay hidden behind the walls.
                if (!isHead() && pos.z < ZombossArena.MIN_Z && distanceToSqr(pos.x, getY(), pos.z) > 64) {
                    absSnapTo(pos.x, pos.y, pos.z, yRot, xRot);
                    setOldPosAndRot();
                    cancel();
                    return;
                }
                super.interpolateTo(pos, yRot, xRot);
            }
        };
        private Zomboss boss;
        private boolean clientRotInit;
        private float clientYaw, clientPrevYaw, clientPitch, clientPrevPitch;

        public Part(EntityType<? extends Part> type, Level level) {
            super(type, level);
            setNoAi(true);
            setNoGravity(true);
        }

        public static AttributeSupplier.Builder attributes() { return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, HEALTH); }

        @Override
        protected void defineSynchedData(SynchedEntityData.Builder builder) {
            super.defineSynchedData(builder);
            builder.define(HEAD, false);
            builder.define(EXPOSED, false);
            builder.define(STOMP_START, -1L);
            builder.define(STEP_START, -1L);
            builder.define(DEATH_START, -1L);
            builder.define(RETRACT_START, -1L);
            builder.define(TARGET_YAW, 0.0F);
            builder.define(TARGET_PITCH, 0.0F);
        }

        void bind(Zomboss owner, boolean head) {
            boss = owner;
            entityData.set(HEAD, head);
        }

        public boolean isHead() { return entityData.get(HEAD); }
        public boolean exposed() { return entityData.get(EXPOSED); }
        void setExposed(boolean exposed) { entityData.set(EXPOSED, exposed); }
        void startStomp() { entityData.set(STOMP_START, level().getGameTime()); }
        void endStomp() { entityData.set(STOMP_START, -1L); }
        void startStep() { entityData.set(STEP_START, level().getGameTime()); }
        void endStep() { entityData.set(STEP_START, -1L); }
        void startDeath() { entityData.set(DEATH_START, level().getGameTime()); }
        void startRetract() { entityData.set(RETRACT_START, level().getGameTime()); }
        void syncHeadAngles(float yaw, float pitch) {
            entityData.set(TARGET_YAW, yaw);
            entityData.set(TARGET_PITCH, pitch);
        }

        public float renderHeadYaw(float partial) {
            return clientRotInit ? Mth.rotLerp(partial, clientPrevYaw, clientYaw) : Mth.rotLerp(partial, yRotO, getYRot());
        }

        public float renderHeadPitch(float partial) {
            return clientRotInit ? Mth.lerp(partial, clientPrevPitch, clientPitch) : getViewXRot(partial);
        }

        public double retractAge(float partial) {
            long start = entityData.get(RETRACT_START);
            return start < 0 ? -1 : Math.max(0, level().getGameTime() - start + partial);
        }

        public double stompAge(float partial) {
            long start = entityData.get(STOMP_START);
            return start < 0 ? -1 : Math.clamp(level().getGameTime() - start + partial, 0, STOMP_END);
        }

        public double stepAge(float partial) {
            long start = entityData.get(STEP_START);
            return start < 0 ? -1 : Math.max(0, level().getGameTime() - start + partial);
        }

        public double deathAge(float partial) {
            long start = entityData.get(DEATH_START);
            return start < 0 ? -1 : Math.max(0, level().getGameTime() - start + partial);
        }

        @Override
        protected EntityDimensions getDefaultDimensions(Pose pose) {
            if (entityData == null) return super.getDefaultDimensions(pose);
            return isHead() ? EntityDimensions.fixed(ZombossCombat.HEAD_WIDTH, ZombossCombat.HEAD_HEIGHT)
                : EntityDimensions.fixed(ZombossCombat.LEG_WIDTH, ZombossArena.CEILING - ZombossArena.FLOOR);
        }

        AABB physicalBounds() { return physicalBounds(position()); }

        private AABB physicalBounds(Vec3 pos) {
            if (isHead()) return Facing.angles(getYRot(), getXRot()).bounds(pos.add(0, ZombossCombat.MOUTH_Y, 0));
            return super.makeBoundingBox(pos);
        }

        @Override
        protected AABB makeBoundingBox(Vec3 pos) {
            if (entityData == null || !ZombossArena.inRealm(level())) return super.makeBoundingBox(pos);
            AABB roomBounds = ZombossArena.clipToRoom(physicalBounds(pos));
            return roomBounds != null ? roomBounds : new AABB(pos, pos);
        }

        private boolean hasRoomBounds() { return getBoundingBox().getXsize() > 0; }
        boolean isSolidLeg() { return !isHead() && !isRemoved() && hasRoomBounds(); }

        @Override
        public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
            super.onSyncedDataUpdated(key);
            if (key.equals(HEAD)) refreshDimensions();
        }

        @Override public InterpolationHandler getInterpolation() { return partInterpolation; }
        @Override public Component getName() { return Component.translatable("entity.myriad_calamity.zomboss"); }
        @Override public boolean canBeCollidedWith(Entity entity) { return isSolidLeg(); }
        @Override public boolean canBeHitByProjectile() { return isHead() ? isPickable() : isSolidLeg(); }
        @Override public boolean isPickable() { return isHead() && exposed() && !isRemoved() && hasRoomBounds(); }
        @Override public boolean isAttackable() { return isPickable(); }
        @Override public boolean fireImmune() { return entityData == null || !isHead(); }
        @Override public boolean isPushable() { return false; }
        @Override public boolean isInWall() { return false; }
        @Override protected void doPush(Entity entity) {}
        @Override public void move(MoverType type, Vec3 movement) {}

        @Override
        public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
            return isPickable() && boss != null && boss.hurtPart(this, source, amount);
        }

        @Override
        public void handleEntityEvent(byte event) {
            if (event == PART_HURT) hurtTime = 10;
            else super.handleEntityEvent(event);
        }

        @Override
        public void tick() {
            if (!level().isClientSide() && (boss == null || !boss.isAlive())) {
                discard();
                return;
            }
            setDeltaMovement(Vec3.ZERO);
            super.tick();
            if (level().isClientSide() && isHead()) {
                float targetYaw = entityData.get(TARGET_YAW);
                float targetPitch = entityData.get(TARGET_PITCH);
                if (!clientRotInit) {
                    clientRotInit = true;
                    clientYaw = targetYaw;
                    clientPrevYaw = targetYaw;
                    clientPitch = targetPitch;
                    clientPrevPitch = targetPitch;
                } else {
                    clientPrevYaw = clientYaw;
                    clientYaw = Mth.rotLerp(0.42F, clientYaw, targetYaw);
                    clientPrevPitch = clientPitch;
                    clientPitch = Mth.lerp(0.42F, clientPitch, targetPitch);
                }
                setBoundingBox(makeBoundingBox());
                if (deathAge(0) >= 0 && tickCount % 2 == 0) deathCrackle();
            }
        }

        private void deathCrackle() {
            Vec3 center = getBoundingBox().getCenter().add((random.nextDouble() - .5) * 3.5,
                (random.nextDouble() - .5) * 2.5, (random.nextDouble() - .5) * 3.5);
            PixelFx.spawnLocal(Kind.ELECTRIC_SPARK, Mode.BILLBOARD, center,
                new Vec3((random.nextDouble() - .5) * .24, .13, (random.nextDouble() - .5) * .24),
                .55F, .9F, 9, 0xFFE9AB, true);
            PixelFx.spawnLocal(Kind.SMOKE_PUFF, Mode.BILLBOARD, center, new Vec3(0, .11, 0),
                .65F, 1.45F, 17, NATIVE, false);
        }
    }
}
