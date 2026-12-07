package net.xuwu.myriadcalamity.entity;

import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.WindCharge;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.config.MyriadConfig;
import net.xuwu.myriadcalamity.world.SteveTemporaryBlocks;
import org.jspecify.annotations.Nullable;

public final class SteveBoss extends Monster implements RangedAttackMob {
    private static final String BOSS_NAME = "boss.myriad_calamity.steve";
    private static final int APPLE_STOCK = 3;
    private static final int BUILD_LIFE = 300;
    private static final double BOW_SPEED = 3.0;
    private static final double PEARL_SPEED = 1.5;
    private static final double ROD_SPEED = 1.65;

    private final ServerBossEvent bossBar = new ServerBossEvent(UUID.randomUUID(), Component.translatable(BOSS_NAME),
            BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
    private final JoinAnnouncement joinAnnouncement = new JoinAnnouncement();
    private boolean initialized;
    private int apples = APPLE_STOCK;
    private int potions = 2;
    private long nextAttack, nextShield, nextRod, nextPearl, nextWind, nextBow, nextHeal, nextWeb, nextBlock;
    private long guardUntil, rodCastUntil, backstepUntil, chaseUntil, criticalUntil, healAfter, bucketUntil;
    private long nextStrafe, nextPillar, nextPotion;
    private int strafeSign = 1;
    private int pillarBlocks;
    private int blockedTicks;
    private boolean drawingBow, eating, maceFlight, maceSwung;
    @Nullable private BlockPos clutchWater;
    @Nullable private Vec3 safeGround;
    @Nullable private Vec3 lastTargetPosition;
    @Nullable private LivingEntity observedTarget;
    private Vec3 targetVelocity = Vec3.ZERO;

    public SteveBoss(EntityType<? extends SteveBoss> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        xpReward = 90;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 220.0)
                .add(Attributes.ATTACK_DAMAGE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 48.0)
                .add(Attributes.MOVEMENT_SPEED, 0.30)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.10)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    private void initializeLoadout() {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(MyriadConfig.steveHealth());
        setHealth(getMaxHealth());
        setItemSlot(EquipmentSlot.HEAD, enchanted(Items.NETHERITE_HELMET, Enchantments.PROTECTION));
        setItemSlot(EquipmentSlot.CHEST, enchanted(Items.NETHERITE_CHESTPLATE, Enchantments.PROTECTION));
        setItemSlot(EquipmentSlot.LEGS, enchanted(Items.NETHERITE_LEGGINGS, Enchantments.PROTECTION));
        setItemSlot(EquipmentSlot.FEET, enchanted(Items.NETHERITE_BOOTS, Enchantments.PROTECTION));
        hand(Items.NETHERITE_SWORD);
        setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND}) {
            setDropChance(slot, 0.0F);
        }
        initialized = true;
    }

    public void prepareLanSummon(Player summoner) {
        if (!initialized) initializeLoadout();
        if (summoner.isAlive() && !summoner.isCreative() && !summoner.isSpectator()) {
            setTarget(summoner);
        }
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (level() instanceof ServerLevel server && server.getEntity(getUUID()) == this) {
            announceJoin(server);
        }
    }

    private void announceJoin(ServerLevel server) {
        if (!joinAnnouncement.announced) {
            joinAnnouncement.broadcastOnce(message -> server.getServer().getPlayerList().broadcastSystemMessage(message, false));
        }
    }

    @Override
    public void tick() {
        if (level() instanceof ServerLevel server) {
            if (!initialized) initializeLoadout();
            // An entity may be added before its chunk is tracked by the server lookup.
            announceJoin(server);
        }
        super.tick();
        if (!level().isClientSide() && isAlive()) {
            bossBar.setProgress(Mth.clamp(getHealth() / getMaxHealth(), 0.0F, 1.0F));
        }
    }

    @Override
    protected void customServerAiStep(ServerLevel server) {
        long now = server.getGameTime();
        if (eating && !isUsingItem()) eating = false;
        updateClutchBucket(now);
        if (onGround() && safeFooting(blockPosition())) safeGround = position();
        LivingEntity target = selectTarget();
        setTarget(target);
        if (target == null) {
            if (!eating) {
                stopUsingItem();
                drawingBow = false;
                hand(Items.NETHERITE_SWORD);
            }
            setSprinting(false);
            if (dangerousFall() && now >= nextPearl) throwPearl(null, true, now);
            else tryClutch(server, now);
            return;
        }

        observe(target);
        double distance = distanceTo(target);
        double height = target.getY() - getY();
        Vec3 towards = flat(target.position().subtract(position())).normalize();
        boolean visible = hasLineOfSight(target);
        Projectile incoming = now % 2 == 0 || isBlocking() ? incomingProjectile() : null;
        boolean rangedThreat = incoming != null || visible && aimedBow(target);
        boolean charging = distance < 5.0 && (target.isSprinting() || !target.onGround())
                && targetVelocity.dot(towards) < -0.12;
        boolean meleeThreat = visible && (charging || distance < 3.8 && target.swinging && now < nextAttack);
        if (now >= nextStrafe) {
            strafeSign = -strafeSign;
            nextStrafe = now + (rangedThreat || meleeThreat ? 6 : 14) + random.nextInt(10);
        }
        turnTowards(incoming != null ? incoming.position() : target.getEyePosition());

        if (eating) {
            if (!tryClutch(server, now) && now >= bucketUntil) steerAway(towards, now, server);
            return;
        }
        boolean fall = dangerousFall();
        boolean trapped = isInLava() || inWeb() || blockedTicks >= 22 && height > 2.0;
        if ((fall || trapped) && now >= nextPearl && throwPearl(target, true, now)) {
            maceFlight = false;
            return;
        }
        if (maceFlight && tickSmash(server, target, now, visible)) return;
        if (tryClutch(server, now)) return;
        if (clutchWater != null || now < bucketUntil) return;
        if (drawingBow && tickDraw(target, now, distance, visible, rangedThreat)) {
            if (drawingBow) steer(towards.scale(-0.2).add(side(towards).scale(0.55)), 0.16, false, now, server);
            return;
        }
        if (now < rodCastUntil) {
            if (rangedThreat && now >= nextShield) raiseShield(now);
            steer(towards.add(side(towards).scale(0.45)), 0.25, false, now, server);
            return;
        }
        if (isUsingItem() && getUsedItemHand() == InteractionHand.OFF_HAND && now < guardUntil
                && !(target.isBlocking() && now >= nextAttack && distance <= StevePvpBrain.MELEE_REACH)) {
            steer(side(towards).add(towards.scale(-0.35)), 0.17, false, now, server);
            return;
        }
        if (isUsingItem()) {
            stopUsingItem();
            nextShield = Math.max(nextShield, now + 7);
        }
        if (now < healAfter) {
            if (rangedThreat && now >= nextShield) raiseShield(now);
            steerAway(towards, now, server);
            return;
        }
        if (pillarBlocks > 0 && tickPillar(server, target, now)) return;

        double healthFraction = getHealth() / getMaxHealth();
        boolean punishing = now < chaseUntil;
        if (!punishing && now >= nextPotion && potions > 0 && distance > 5.5
                && healthFraction < (potions == 2 ? 0.54 : 0.29) && onGround() && !rangedThreat
                && (potions == 1 || !hasEffect(MobEffects.SPEED)) && throwPotion(server, potions == 1)) {
            nextPotion = now + 160;
            return;
        }
        StevePvpBrain.Move move = StevePvpBrain.choose(new StevePvpBrain.Situation(
                distance, height, healthFraction, target.isBlocking(), rangedThreat, meleeThreat,
                trapped, fall, visible, now >= nextAttack, now >= nextShield,
                !punishing && now >= nextRod, !punishing && now >= nextPearl,
                !punishing && now >= nextWind && onGround(), !punishing && now >= nextBow,
                apples > 0 && now >= nextHeal && (!punishing || healthFraction < 0.25),
                !punishing && MyriadConfig.steveBlockPlacement() && now >= nextWeb));
        switch (move) {
            case AXE -> {
                hand(Items.NETHERITE_AXE);
                attack(server, target, now, true);
                footwork(server, towards, distance, now, false, true);
            }
            case MELEE -> {
                attack(server, target, now, false);
                footwork(server, towards, distance, now, false, false);
            }
            case SHIELD -> {
                hand(Items.NETHERITE_SWORD);
                raiseShield(now);
                steer(side(towards).add(towards.scale(-0.25)), 0.17, false, now, server);
            }
            case HEAL -> beginHeal(server, target, towards, distance, now);
            case BOW -> beginDraw();
            case ROD -> {
                if (!castRod(target, now)) footwork(server, towards, distance, now, true, false);
            }
            case PEARL_APPROACH, PEARL_ESCAPE -> {
                if (!throwPearl(target, move == StevePvpBrain.Move.PEARL_ESCAPE, now)) {
                    pursue(server, target, towards, distance, now, visible);
                } else if (move == StevePvpBrain.Move.PEARL_ESCAPE && apples > 0 && now >= nextHeal && healthFraction <= 0.60) {
                    healAfter = now + 13;
                }
            }
            case WIND_SMASH -> {
                if (!launchSmash(target, now)) pursue(server, target, towards, distance, now, visible);
            }
            case WEB -> {
                if (!trapTarget(server, target, now)) pursue(server, target, towards, distance, now, visible);
            }
            case CHASE -> pursue(server, target, towards, distance, now, visible);
        }
    }

    @Nullable
    private LivingEntity selectTarget() {
        LivingEntity current = getTarget();
        // Honor a valid external mod-forced non-player LivingEntity target (Boss-vs-Boss!)
        if (current != null && !(current instanceof Player) && validTarget(current) && distanceToSqr(current) <= 48.0 * 48.0) {
            return current;
        }
        LivingEntity aggressor = getLastHurtByMob();
        if (aggressor != null && validTarget(aggressor)
                && distanceToSqr(aggressor) <= 48.0 * 48.0 && tickCount - getLastHurtByMobTimestamp() < 120) {
            return aggressor;
        }
        if (current != null && validTarget(current) && distanceToSqr(current) <= 48.0 * 48.0) return current;
        return level().getNearestPlayer(getX(), getY(), getZ(), 48.0, entity -> entity instanceof Player player && validTarget(player));
    }

    private boolean validTarget(@Nullable LivingEntity target) {
        if (target == null || target == this || !target.isAlive() || isAlliedTo(target)) return false;
        if (target instanceof Player player && (player.isCreative() || player.isSpectator())) return false;
        return canAttack(target);
    }

    private void observe(LivingEntity target) {
        Vec3 observed = observedTarget == target && lastTargetPosition != null
                ? target.position().subtract(lastTargetPosition) : target.getDeltaMovement();
        if (observed.lengthSqr() > 2.25) observed = target.getDeltaMovement();
        targetVelocity = observedTarget == target ? targetVelocity.lerp(observed, 0.8) : observed;
        observedTarget = target;
        lastTargetPosition = target.position();
    }

    private void turnTowards(Vec3 point) {
        Vec3 offset = point.subtract(getEyePosition());
        float yaw = (float) (Math.atan2(offset.z, offset.x) * (180.0 / Math.PI)) - 90.0F;
        float pitch = (float) (-Math.atan2(offset.y, offset.horizontalDistance()) * (180.0 / Math.PI));
        float facing = Mth.approachDegrees(getYRot(), yaw, 38.0F);
        setYRot(facing);
        setYHeadRot(facing);
        setYBodyRot(facing);
        setXRot(Mth.approachDegrees(getXRot(), pitch, 26.0F));
        getLookControl().setLookAt(point.x, point.y, point.z, 38.0F, 26.0F);
    }

    @Nullable
    private Projectile incomingProjectile() {
        AABB intercept = getBoundingBox().inflate(0.55);
        Projectile nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (Projectile projectile : level().getEntitiesOfClass(Projectile.class, getBoundingBox().inflate(18.0),
                arrow -> arrow.getOwner() != this && arrow.getDeltaMovement().lengthSqr() >= 0.16)) {
            Vec3 velocity = projectile.getDeltaMovement();
            double distance = distanceToSqr(projectile);
            if (distance < nearestDistance && intercept.clip(projectile.position(), projectile.position().add(velocity.scale(9.0))).isPresent()) {
                nearest = projectile;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    private boolean aimedBow(LivingEntity target) {
        ItemStack drawn = target.getUseItem();
        return target.isUsingItem() && (drawn.is(Items.BOW) || drawn.is(Items.CROSSBOW))
                && target.getLookAngle().dot(getBoundingBox().getCenter().subtract(target.getEyePosition()).normalize()) > 0.85;
    }

    private void raiseShield(long now) {
        if (!getOffhandItem().is(Items.SHIELD)) setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
        if (!isUsingItem()) {
            startUsingItem(InteractionHand.OFF_HAND);
            guardUntil = now + 13;
        }
    }

    @Override
    protected void blockUsingItem(ServerLevel level, LivingEntity attacker) {
        super.blockUsingItem(level, attacker);
        attacker.knockback(0.45, getX() - attacker.getX(), getZ() - attacker.getZ());
        if (attacker instanceof Player player) player.hurtMarked = true;
        ItemStack blockingWith = getItemBlockingWith();
        BlocksAttacks blocksAttacks = blockingWith != null ? blockingWith.get(DataComponents.BLOCKS_ATTACKS) : null;
        float disableSeconds = attacker.getSecondsToDisableBlocking();
        if (disableSeconds > 0.0F && blocksAttacks != null) {
            blocksAttacks.disable(level, this, disableSeconds, blockingWith);
            int disableTicks = Math.round(disableSeconds * blocksAttacks.disableCooldownScale() * 20.0F);
            nextShield = level.getGameTime() + Math.max(100, disableTicks);
            guardUntil = 0;
            level.broadcastEntityEvent(this, (byte) 30);
        }
    }

    private void attack(ServerLevel server, LivingEntity target, long now, boolean axe) {
        if (now < nextAttack || distanceTo(target) > StevePvpBrain.MELEE_REACH) return;
        boolean critical = !axe && StevePvpBrain.isCritical(onGround(), getDeltaMovement().y) && !isInWater() && !onClimbable();
        if (!axe && !critical && !onGround() && now < criticalUntil) return;
        if (!axe && onGround() && now >= criticalUntil && random.nextInt(3) == 0) {
            setSprinting(false);
            jumpFromGround();
            criticalUntil = now + 13;
            return;
        }
        hand(axe ? Items.NETHERITE_AXE : Items.NETHERITE_SWORD);
        boolean sprintHit = !axe && !critical && isSprinting();
        DamageSource source = damageSources().mobAttack(this);
        swing(InteractionHand.MAIN_HAND, true);
        boolean hit = target.hurtServer(server, source, (axe ? 11.0F : critical ? 13.5F : 9.0F) * damageScale());
        if (hit) {
            setLastHurtMob(target);
            if (sprintHit) target.knockback(0.65, getX() - target.getX(), getZ() - target.getZ());
            if (critical) {
                server.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY(0.55), target.getZ(), 16, 0.25, 0.3, 0.25, 0.16);
                playSound(SoundEvents.PLAYER_ATTACK_CRIT, 1.0F, 1.0F);
            } else {
                playSound(sprintHit ? SoundEvents.PLAYER_ATTACK_KNOCKBACK : SoundEvents.PLAYER_ATTACK_STRONG, 1.0F, 1.0F);
            }
        }
        nextAttack = now + (axe ? 11 : 13);
        backstepUntil = now + 4;
        if (axe) chaseUntil = now + 22;
    }

    private void footwork(ServerLevel server, Vec3 towards, double distance, long now, boolean pursuit, boolean axe) {
        // Keep the axe for one equipment update after a chop, then resume sword pressure.
        if (!axe && (!getMainHandItem().is(Items.NETHERITE_AXE) || now > nextAttack - 10)) hand(Items.NETHERITE_SWORD);
        double forward = now < backstepUntil || distance < 2.6 ? -0.8 : distance > 3.15 ? 0.9 : 0.05;
        if (pursuit && distance > 4.0) forward = 1.6;
        boolean sprint = forward > 0.5 && (distance > 4.0 || now + 5 >= nextAttack);
        Vec3 direction = towards.scale(forward).add(side(towards).scale(distance > 4.5 ? 0.25 : 0.8));
        double pace = sprint ? 0.36 : 0.235;
        if (getHealth() / getMaxHealth() < 0.30 && sprint) pace += 0.035;
        steer(direction, pace, sprint, now, server);
    }

    private void pursue(ServerLevel server, LivingEntity target, Vec3 towards, double distance, long now, boolean visible) {
        if (MyriadConfig.steveBlockPlacement() && onGround() && now >= nextPillar
                && distance > 4.7 && distance < 10.0 && target.getY() - getY() >= 2.2
                && (target.getY() - getY() < 5.0 || !visible)) {
            pillarBlocks = 2 + random.nextInt(3);
            nextPillar = now + 95;
            if (tickPillar(server, target, now)) return;
        }
        footwork(server, towards, distance, now, true, false);
    }

    private void steerAway(Vec3 towards, long now, ServerLevel server) {
        steer(towards.scale(-1.0).add(side(towards).scale(0.45)), 0.17, false, now, server);
    }

    private Vec3 side(Vec3 towards) {
        return new Vec3(-towards.z * strafeSign, 0, towards.x * strafeSign);
    }

    private void steer(Vec3 desired, double pace, boolean sprint, long now, ServerLevel server) {
        Vec3 direction = desired.normalize();
        boolean canBuild = sprint && !isUsingItem() && now >= rodCastUntil;
        if ((onGround() || isInWater()) && direction.lengthSqr() > 0.01 && !safeAhead(direction)) {
            BlockPos support = BlockPos.containing(position().add(direction.scale(0.85)).add(0, -0.15, 0));
            if (!canBuild || !place(server, support, Blocks.COBBLESTONE.defaultBlockState(), BUILD_LIFE, now, Items.COBBLESTONE)) {
                Vec3 skirt = side(direction).add(direction.scale(0.14)).normalize();
                direction = safeAhead(skirt) ? skirt : Vec3.ZERO;
            }
        }
        blockedTicks = horizontalCollision || direction.lengthSqr() < 0.01 ? Math.min(40, blockedTicks + 1) : 0;
        if (onGround() && horizontalCollision) {
            BlockPos step = BlockPos.containing(position().add(direction.scale(0.70)));
            if (solid(step) && !solid(step.above()) && !solid(step.above(2))) jumpFromGround();
        } else if (isInWater() && getDeltaMovement().y < 0.10) {
            addDeltaMovement(new Vec3(0, 0.08, 0));
        }
        setSprinting(sprint && direction.lengthSqr() > 0.01 && !isUsingItem());
        double speed = pace * Mth.clamp(getAttributeValue(Attributes.MOVEMENT_SPEED) / (isSprinting() ? 0.39 : 0.30), 0.4, 1.4);
        steerVelocity(direction, speed, onGround() ? 0.72 : 0.30);
    }

    private void steerVelocity(Vec3 direction, double speed, double control) {
        Vec3 current = getDeltaMovement();
        Vec3 desired = direction.scale(speed);
        setDeltaMovement(Mth.lerp(control, current.x, desired.x), current.y, Mth.lerp(control, current.z, desired.z));
    }

    private boolean safeAhead(Vec3 direction) {
        BlockPos at = BlockPos.containing(position().add(direction.scale(0.85)));
        if (level().getFluidState(at).is(FluidTags.LAVA) || level().getFluidState(at.below()).is(FluidTags.LAVA)) return false;
        return solid(at) && !solid(at.above()) || solid(at.below()) || solid(at.below(2));
    }

    private boolean safeFooting(BlockPos at) {
        return level().isInWorldBounds(at) && solid(at.below()) && !level().getFluidState(at).is(FluidTags.LAVA);
    }

    private boolean solid(BlockPos at) {
        return level().hasChunkAt(at) && level().getBlockState(at).isFaceSturdy(level(), at, Direction.UP);
    }

    private boolean inWeb() {
        return stuckSpeedMultiplier.x > 0.0 && stuckSpeedMultiplier.x < 0.4
                || level().getBlockState(blockPosition()).is(Blocks.COBWEB)
                || level().getBlockState(blockPosition().above()).is(Blocks.COBWEB);
    }

    private boolean dangerousFall() {
        return !onGround() && getDeltaMovement().y < -0.25 && !isInWater()
                && (getY() < level().getMinY() + 4
                || fallDistance > 5.0 && groundBelow(16.0) == null);
    }

    private boolean castRod(LivingEntity target, long now) {
        hand(Items.FISHING_ROD);
        Vec3 velocity = SteveBallistics.aim(projectileOrigin(), target.getBoundingBox().getCenter(),
                targetVelocity, ROD_SPEED, 0.03, 0.99, 24);
        if (!SteveFishingHook.launch(this, velocity)) return false;
        nextRod = now + 96;
        rodCastUntil = now + 24;
        swing(InteractionHand.MAIN_HAND, true);
        return true;
    }

    void onFishingHookReel() {
        long now = level().getGameTime();
        rodCastUntil = now;
        chaseUntil = now + 26;
        nextAttack = Math.min(nextAttack, now + 2);
        hand(Items.NETHERITE_SWORD);
        setSprinting(true);
    }

    private boolean throwPearl(@Nullable LivingEntity target, boolean escape, long now) {
        Vec3 landing = escape ? escapePoint(target) : approachPoint(target);
        if (landing == null) {
            nextPearl = now + 12;
            return false;
        }
        Vec3 velocity = SteveBallistics.aim(projectileOrigin(), landing.add(0, -0.15, 0),
                Vec3.ZERO, PEARL_SPEED, 0.03, 0.99, 46);
        if (!StevePearl.launch(this, velocity)) return false;
        stopUsingItem();
        drawingBow = false;
        hand(Items.ENDER_PEARL);
        swing(InteractionHand.MAIN_HAND, true);
        nextPearl = now + (escape ? 85 : 110);
        chaseUntil = now + 28;
        return true;
    }

    @Nullable
    private Vec3 approachPoint(@Nullable LivingEntity target) {
        if (target == null) return null;
        Vec3 facing = flat(target.getLookAngle()).normalize();
        Vec3 predicted = target.position().add(flat(targetVelocity).scale(5.0));
        Vec3 behind = safeLanding(predicted.subtract(facing.scale(1.8)), 2, 3);
        if (behind != null) return behind;
        Vec3 near = safeLanding(predicted, 2, 5);
        if (near != null) return near;
        return safeLanding(target.position().add(flat(position().subtract(target.position())).normalize().scale(2.0)), 2, 6);
    }

    @Nullable
    private Vec3 escapePoint(@Nullable LivingEntity target) {
        Vec3 away = target == null ? flat(getLookAngle()).normalize().scale(-1.0)
                : flat(position().subtract(target.position())).normalize();
        for (float angle : new float[]{0.0F, 0.55F, -0.55F, 1.4F, -1.4F, 3.14F}) {
            Vec3 point = safeLanding(position().add(away.yRot(angle).scale(8.0)), 3, 8);
            if (point != null) return point;
        }
        return safeGround != null && position().distanceToSqr(safeGround) < 28.0 * 28.0
                && safeFooting(BlockPos.containing(safeGround)) ? safeGround : null;
    }

    @Nullable
    private Vec3 safeLanding(Vec3 near, int up, int down) {
        BlockPos start = BlockPos.containing(near);
        for (int dy = up; dy >= -down; dy--) {
            BlockPos at = start.offset(0, dy, 0);
            if (!safeFooting(at) || level().getBlockState(at).is(Blocks.COBWEB) || !level().getWorldBorder().isWithinBounds(at)) continue;
            Vec3 feet = Vec3.atBottomCenterOf(at);
            if (level().noCollision(this, getBoundingBox().move(feet.subtract(position())))) return feet;
        }
        return null;
    }

    private boolean tickPillar(ServerLevel server, LivingEntity target, long now) {
        if (distanceTo(target) <= 4.4 || isInLava() || !MyriadConfig.steveBlockPlacement()) {
            pillarBlocks = 0;
            return false;
        }
        setSprinting(false);
        steerVelocity(Vec3.ZERO, 0.0, 0.85);
        if (onGround()) {
            if (solid(blockPosition().above(2))) {
                pillarBlocks = 0;
                return false;
            }
            jumpFromGround();
        } else if (getDeltaMovement().y <= 0.0) {
            BlockPos below = BlockPos.containing(position().add(0.0, -0.03, 0.0)).below();
            if (!solid(below)) {
                if (place(server, below, Blocks.COBBLESTONE.defaultBlockState(), BUILD_LIFE, now, Items.COBBLESTONE)) --pillarBlocks;
                else pillarBlocks = 0;
            }
        }
        return true;
    }

    private boolean trapTarget(ServerLevel server, LivingEntity target, long now) {
        BlockPos feet = BlockPos.containing(target.position().add(flat(targetVelocity).scale(1.8)));
        nextWeb = now + 45;
        if (!solid(feet.below()) || !place(server, feet, Blocks.COBWEB.defaultBlockState(), 90, now, Items.COBWEB)) return false;
        nextWeb = now + 145;
        nextWind = Math.min(nextWind, now + 8);
        nextBow = Math.min(nextBow, now + 8);
        return true;
    }

    private boolean place(ServerLevel server, BlockPos pos, BlockState state, int lifetime, long now, Item material) {
        if (now < nextBlock || !MyriadConfig.steveBlockPlacement()) return false;
        if (!SteveTemporaryBlocks.place(server, getUUID(), pos, state, lifetime)) return false;
        nextBlock = now + 3;
        if (!isUsingItem()) {
            hand(material);
            swing(InteractionHand.MAIN_HAND, true);
        }
        if (!state.is(Blocks.WATER)) playSound(state.getSoundType().getPlaceSound(), 0.85F, 0.95F);
        return true;
    }

    private boolean launchSmash(LivingEntity target, long now) {
        if (!launchWind()) return false;
        hand(Items.WIND_CHARGE);
        swing(InteractionHand.MAIN_HAND, true);
        Vec3 towards = flat(target.position().subtract(position())).normalize();
        setSprinting(false);
        setDeltaMovement(towards.x * 0.27, 1.18, towards.z * 0.27);
        resetFallDistance();
        needsSync = true;
        maceFlight = true;
        maceSwung = false;
        nextWind = now + 126;
        return true;
    }

    private boolean launchWind() {
        WindCharge charge = new WindCharge(level(), getX(), getY() + 0.30, getZ(), new Vec3(0, -1.0, 0)) {
            @Override
            public void tick() {
                super.tick();
                if (!level().isClientSide() && tickCount >= 10) discard();
            }

            @Override
            protected void onHitBlock(BlockHitResult hit) {
                // The burst belongs to the boss's move. Do not toggle doors, buttons, or redstone.
                explode(hit.getLocation());
                discard();
            }

            @Override
            protected boolean canHitEntity(Entity entity) {
                return false;
            }

            @Override
            protected void explode(Vec3 point) {
                if (level() instanceof ServerLevel server) {
                    server.sendParticles(ParticleTypes.GUST_EMITTER_SMALL, point.x, point.y + 0.1, point.z, 1, 0, 0, 0, 0);
                    playSound(SoundEvents.WIND_CHARGE_BURST.value(), 0.9F, 1.0F);
                }
            }
        };
        charge.setOwner(this);
        charge.shoot(0, -1.0, 0, 1.1F, 0.0F);
        if (!level().addFreshEntity(charge)) return false;
        playSound(SoundEvents.WIND_CHARGE_THROW, 1.0F, 1.0F);
        return true;
    }

    private boolean tickSmash(ServerLevel server, LivingEntity target, long now, boolean visible) {
        if (onGround() || isInWater()) {
            maceFlight = false;
            return false;
        }
        Item mace = Items.MACE;
        if (!getMainHandItem().is(mace)) setItemInHand(InteractionHand.MAIN_HAND, enchanted(mace, Enchantments.UNBREAKING));
        Vec3 predicted = target.position().add(flat(targetVelocity).scale(Mth.clamp((getY() - target.getY()) * 0.7, 0.0, 5.0)));
        Vec3 movement = flat(predicted.subtract(position()));
        steerVelocity(movement.normalize(), Math.min(0.54, movement.length() * 0.25), 0.42);
        if (!maceSwung && visible && getDeltaMovement().y < -0.18 && fallDistance >= 1.5
                && getY() >= target.getY() + 0.1 && getY() <= target.getY() + 2.65
                && movement.lengthSqr() <= 2.75 * 2.75 && distanceTo(target) <= StevePvpBrain.MELEE_REACH) {
            maceSwung = true;
            float damage = StevePvpBrain.smashDamage((float) fallDistance) * damageScale();
            swing(InteractionHand.MAIN_HAND, true);
            if (target.hurtServer(server, damageSources().mobAttack(this), damage)) {
                setLastHurtMob(target);
                resetFallDistance();
                setDeltaMovement(getDeltaMovement().multiply(0.35, 0, 0.35).add(0, 0.22, 0));
                smashBurst(server, target);
                maceFlight = false;
                nextAttack = now + 17;
            }
        }
        if (maceFlight && tryClutch(server, now)) maceFlight = false;
        return true;
    }

    private void smashBurst(ServerLevel server, LivingEntity primary) {
        Vec3 impact = primary.position();
        server.sendParticles(ParticleTypes.GUST_EMITTER_SMALL, impact.x, impact.y + 0.2, impact.z, 1, 0, 0, 0, 0);
        server.sendParticles(ParticleTypes.CRIT, impact.x, impact.y + 0.8, impact.z, 24, 0.65, 0.5, 0.65, 0.3);
        playSound(primary.onGround() ? SoundEvents.MACE_SMASH_GROUND_HEAVY : SoundEvents.MACE_SMASH_AIR, 1.25F, 1.0F);
        for (LivingEntity victim : server.getEntitiesOfClass(LivingEntity.class, new AABB(impact, impact).inflate(3.5), this::validTarget)) {
            double range = victim.position().distanceTo(impact);
            if (range >= 3.5 || !hasLineOfSight(victim)) continue;
            Vec3 offset = victim == primary ? position().subtract(impact) : impact.subtract(victim.position());
            victim.knockback(1.05 * (1.0 - range / 4.0), offset.x, offset.z);
            victim.hurtMarked = true;
        }
    }

    @Nullable
    private BlockHitResult groundBelow(double distance) {
        if (!level().hasChunkAt(blockPosition())) return null;
        Vec3 from = position().add(0, 0.03, 0);
        var hit = level().clip(new ClipContext(from, from.add(0, -distance, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        return hit.getType() == HitResult.Type.BLOCK && hit.getDirection() == Direction.UP ? hit : null;
    }

    private boolean tryClutch(ServerLevel server, long now) {
        if (onGround() || isInWater() || fallDistance <= 4.5 || getDeltaMovement().y >= -0.2 || now < bucketUntil) return false;
        double checkDistance = Math.max(2.0, -getDeltaMovement().y + 0.7);
        var ground = groundBelow(checkDistance);
        if (ground == null || !StevePvpBrain.shouldClutch((float) fallDistance, false, getY() - ground.getLocation().y)) return false;
        if (drawingBow) {
            stopUsingItem();
            drawingBow = false;
        }
        if (!eating) stopUsingItem();
        BlockPos landing = ground.getBlockPos().above();
        if (!eating && !server.environmentAttributes().getValue(EnvironmentAttributes.WATER_EVAPORATES, landing)
                && level().getFluidState(landing).isEmpty()
                && place(server, landing, Blocks.WATER.defaultBlockState(), 3, now, Items.WATER_BUCKET)) {
            clutchWater = landing;
            bucketUntil = now + 3;
            hand(Items.BUCKET);
            playSound(SoundEvents.BUCKET_EMPTY, 0.85F, 1.0F);
            setDeltaMovement(getDeltaMovement().multiply(0.2, 0.35, 0.2));
        } else {
            if (!eating) {
                hand(Items.WIND_CHARGE);
                swing(InteractionHand.MAIN_HAND, true);
            }
            launchWind();
            setDeltaMovement(getDeltaMovement().multiply(0.5, 0, 0.5).add(0, 0.20, 0));
            bucketUntil = now + 4;
        }
        resetFallDistance();
        needsSync = true;
        return true;
    }

    private void updateClutchBucket(long now) {
        if (clutchWater == null || now < bucketUntil) return;
        clutchWater = null;
        hand(Items.WATER_BUCKET);
        swing(InteractionHand.MAIN_HAND, true);
        playSound(SoundEvents.BUCKET_FILL, 0.85F, 1.0F);
        bucketUntil = now + 2;
    }

    private void beginDraw() {
        setSprinting(false);
        if (!getMainHandItem().is(Items.BOW)) {
            setItemInHand(InteractionHand.MAIN_HAND, enchanted(Items.BOW, Enchantments.POWER));
        }
        drawingBow = true;
        startUsingItem(InteractionHand.MAIN_HAND);
    }

    private boolean tickDraw(LivingEntity target, long now, double distance, boolean visible, boolean incoming) {
        if (distance < 5.0 || (incoming && now >= nextShield) || !isUsingItem() || !visible && getTicksUsingItem() >= 20) {
            stopUsingItem();
            drawingBow = false;
            nextBow = now + 14;
            hand(Items.NETHERITE_SWORD);
            if (incoming && now >= nextShield) raiseShield(now);
            return false;
        }
        Vec3 lead = SteveBallistics.aim(projectileOrigin(), target.getBoundingBox().getCenter(),
                targetVelocity, BOW_SPEED, 0.05, 0.99, 35);
        turnTowards(getEyePosition().add(lead.normalize().scale(distance)));
        if (getTicksUsingItem() >= 20) {
            performRangedAttack(target, 1.0F);
            stopUsingItem();
            drawingBow = false;
            nextBow = now + 31;
        }
        return true;
    }

    @Override
    public void performRangedAttack(LivingEntity target, float pullStrength) {
        if (!(level() instanceof ServerLevel server) || !getMainHandItem().is(Items.BOW)) return;
        Arrow arrow = new Arrow(server, this, new ItemStack(Items.ARROW), null) {
            @Override
            protected boolean canHitEntity(Entity entity) {
                return !SteveBoss.this.isAlliedTo(entity) && super.canHitEntity(entity);
            }
        };
        double speed = BOW_SPEED * Mth.clamp(pullStrength, 0.1F, 1.0F);
        Vec3 velocity = SteveBallistics.aim(arrow.position(), target.getBoundingBox().getCenter(),
                target == observedTarget ? targetVelocity : target.getDeltaMovement(), speed, 0.05, 0.99, 35);
        arrow.shoot(velocity.x, velocity.y, velocity.z, (float) velocity.length(), 0.0F);
        // The shared base includes Power I and applies the configured damage multiplier once.
        arrow.setBaseDamage(3.15 * damageScale());
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        if (server.addFreshEntity(arrow)) {
            swing(InteractionHand.MAIN_HAND, true);
            playSound(SoundEvents.ARROW_SHOOT, 1.0F, 0.95F);
        }
    }

    private Vec3 projectileOrigin() {
        return new Vec3(getX(), getEyeY() - 0.1, getZ());
    }

    private void beginHeal(ServerLevel server, LivingEntity target, Vec3 towards, double distance, long now) {
        if (distance < 4.7 && now >= nextPearl && throwPearl(target, true, now)) {
            healAfter = now + 13;
            return;
        }
        if (distance > 3.8 && distance < 12.0 && onGround()) buildCover(server, towards, now);
        hand(Items.GOLDEN_APPLE);
        eating = true;
        startUsingItem(InteractionHand.MAIN_HAND);
        steerAway(towards, now, server);
    }

    private void buildCover(ServerLevel server, Vec3 towards, long now) {
        BlockPos at = BlockPos.containing(position().add(towards.scale(1.55)));
        if (solid(at.below()) && place(server, at, Blocks.COBBLESTONE.defaultBlockState(), BUILD_LIFE, now, Items.COBBLESTONE)) {
            // Place the top as part of the same two-block cover action.
            SteveTemporaryBlocks.place(server, getUUID(), at.above(), Blocks.COBBLESTONE.defaultBlockState(), BUILD_LIFE);
        }
    }

    @Override
    protected void completeUsingItem() {
        boolean finishingApple = !level().isClientSide() && eating && getUseItem().is(Items.GOLDEN_APPLE);
        super.completeUsingItem();
        if (finishingApple && !isUsingItem()) {
            if (getMainHandItem().isEmpty()) {
                --apples;
                heal(Math.min(16.0F, getMaxHealth() * 0.055F));
                nextHeal = level().getGameTime() + 220;
                chaseUntil = level().getGameTime() + 24;
            } else {
                nextHeal = level().getGameTime() + 40;
            }
            eating = false;
            hand(Items.NETHERITE_SWORD);
        }
    }

    private boolean throwPotion(ServerLevel server, boolean healing) {
        ItemStack stack = PotionContents.createItemStack(Items.SPLASH_POTION, healing ? Potions.HEALING : Potions.SWIFTNESS);
        ThrownSplashPotion potion = new ThrownSplashPotion(server, this, stack);
        potion.shoot(0, -1.0, 0, 0.65F, 0.0F);
        if (!server.addFreshEntity(potion)) return false;
        --potions;
        setItemInHand(InteractionHand.MAIN_HAND, stack);
        swing(InteractionHand.MAIN_HAND, true);
        playSound(SoundEvents.SPLASH_POTION_THROW, 0.85F, 1.0F);
        return true;
    }

    private float damageScale() {
        return MyriadConfig.steveDamage();
    }

    private void hand(Item item) {
        if (!getMainHandItem().is(item)) setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
    }

    private ItemStack enchanted(Item item, ResourceKey<Enchantment> enchantment) {
        ItemStack stack = new ItemStack(item);
        registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(enchantment).ifPresent(holder -> stack.enchant(holder, 1));
        return stack;
    }

    private static Vec3 flat(Vec3 vector) {
        return new Vec3(vector.x, 0.0, vector.z);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (isAlive()) bossBar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossBar.removePlayer(player);
    }

    @Override
    public void die(DamageSource source) {
        cleanup();
        super.die(source);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (reason.shouldDestroy() || reason == RemovalReason.CHANGED_DIMENSION) cleanup();
        super.remove(reason);
    }

    private void cleanup() {
        bossBar.removeAllPlayers();
        if (level() instanceof ServerLevel server) SteveTemporaryBlocks.release(server, getUUID());
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        joinAnnouncement.save(output);
        output.putBoolean("SteveInitialized", initialized);
        output.putInt("SteveApples", apples);
        output.putInt("StevePotions", potions);
        output.putLong("SteveNextHeal", nextHeal);
        output.putLong("SteveNextPearl", nextPearl);
        output.putLong("SteveNextShield", nextShield);
        output.putLong("SteveNextWind", nextWind);
        output.putLong("SteveNextPotion", nextPotion);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        joinAnnouncement.load(input);
        initialized = input.getBooleanOr("SteveInitialized", false);
        input.getInt("SteveApples").ifPresent(value -> apples = Mth.clamp(value, 0, APPLE_STOCK));
        input.getInt("StevePotions").ifPresent(value -> potions = Mth.clamp(value, 0, 2));
        nextHeal = input.getLongOr("SteveNextHeal", 0L);
        nextPearl = input.getLongOr("SteveNextPearl", 0L);
        nextShield = input.getLongOr("SteveNextShield", 0L);
        nextWind = input.getLongOr("SteveNextWind", 0L);
        nextPotion = input.getLongOr("SteveNextPotion", 0L);
    }

    static final class JoinAnnouncement {
        private boolean announced;

        void broadcastOnce(Consumer<Component> broadcast) {
            if (announced) return;
            announced = true;
            broadcast.accept(Component.translatable("multiplayer.player.joined",
                    Component.translatable("entity.myriad_calamity.steve")).withStyle(ChatFormatting.YELLOW));
        }

        void save(ValueOutput output) {
            output.putBoolean("JoinAnnounced", announced);
        }

        void load(ValueInput input) {
            announced = input.getBooleanOr("JoinAnnounced", false);
        }
    }
}
