package net.xuwu.myriadcalamity.entity;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dedicated.DedicatedPlayerList;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.InactiveProfiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.damagesource.DamageScaling;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventListenerHelper;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.server.ServerLifecycleHooks;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.item.DebugProjectileStickItem;
import net.xuwu.myriadcalamity.item.LanBroadcastItemTest;
import net.xuwu.myriadcalamity.world.ZombossArena;
import sun.misc.Unsafe;

public final class ZombossDeathSequenceTest {
    private static final float HIGH_DAMAGE = DebugProjectileStickItem.MAX_DAMAGE;
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) throws Exception {
        SharedConstants.tryDetectVersion();
        // Register listeners against ordinary (untransformed) event classes in this standalone test JVM.
        Method listeners = accessible(EventListenerHelper.class.getDeclaredMethod("getListenerListInternal", Class.class, boolean.class));
        warmListeners(listeners, NetworkEvent.class);
        for (Class<?> nested : NetworkEvent.class.getDeclaredClasses()) {
            if (Event.class.isAssignableFrom(nested)) warmListeners(listeners, nested);
        }
        for (Class<?> event : List.of(EntityEvent.class, LivingEvent.class, LivingAttackEvent.class,
                LivingHurtEvent.class, LivingDamageEvent.class)) {
            warmListeners(listeners, event);
        }
        Bootstrap.bootStrap();
        set(FluidType.SIZE.getClass(), FluidType.SIZE, "supplier", (Supplier<Integer>) () -> 3);
        for (var fluid : List.of(ForgeMod.EMPTY_TYPE, ForgeMod.WATER_TYPE, ForgeMod.LAVA_TYPE)) {
            bind(fluid, new FluidType(FluidType.Properties.create()));
        }
        for (var attribute : List.of(ForgeMod.SWIM_SPEED, ForgeMod.NAMETAG_DISTANCE, ForgeMod.ENTITY_GRAVITY,
                ForgeMod.BLOCK_REACH, ForgeMod.ENTITY_REACH, ForgeMod.STEP_HEIGHT_ADDITION)) {
            bind(attribute, new RangedAttribute("test", 1, 0, 1024));
        }
        for (var sound : List.of(MyriadCalamity.ZOMBOSS_HURT, MyriadCalamity.ZOMBOSS_LAUGH, MyriadCalamity.ZOMBOSS_STOMP,
                MyriadCalamity.ZOMBOSS_RV_CRASH, MyriadCalamity.ZOMBOSS_DEFEAT, MyriadCalamity.ZOMBOSS_HEAD_RETRACT)) {
            bind(sound, SoundEvents.AMETHYST_BLOCK_HIT);
        }
        net.xuwu.myriadcalamity.network.PixelFxNetwork.register();
        Method tickDeath = accessible(Zomboss.class.getDeclaredMethod("tickDeathSequence", ServerLevel.class));
        Method arenaResult = accessible(ZombossArena.class.getDeclaredMethod("resolveBossState",
            boolean.class, boolean.class, boolean.class, boolean.class, boolean.class));

        Fixture capped = new Fixture(Zomboss.HEAD_RETRACT - 1, 260);
        capped.fire(HIGH_DAMAGE);
        check(!capped.boss.isDying() && capped.boss.getHealth() == 195, "First high-damage shot consumes a quarter of max health");
        check(!capped.head.exposed(), "Reaching the cap makes the head retract and closes its hitbox");
        capped.fire(HIGH_DAMAGE);
        check(capped.boss.getHealth() == 195 && !capped.boss.isDying(), "Rapid fire cannot bypass cap-triggered retraction");

        for (int headAge : new int[] {Zomboss.HEAD_ENTER - 2, Zomboss.HEAD_ENTER + 12, Zomboss.HEAD_RETRACT + 2}) {
            Fixture encounter = new Fixture(headAge, 55);
            encounter.head.setExposed(false);
            DebugProjectile hiddenShot = encounter.fire(HIGH_DAMAGE);
            check(!hiddenShot.isRemoved() && encounter.boss.getHealth() == 55,
                "The hidden controller and closed head cannot intercept a shot");
            encounter.head.setExposed(true);
            if (headAge > Zomboss.HEAD_RETRACT) encounter.head.startRetract();
            check(encounter.fire(HIGH_DAMAGE).isRemoved(), "A projectile consumes itself on the exposed head");
            check(encounter.boss.isDying() && encounter.boss.getHealth() == 1 && !encounter.head.exposed(),
                "A lethal projectile starts the encounter death sequence and closes the hitbox");
            for (int tick = 0; tick <= 90; tick++) {
                if (tick > 0) {
                    encounter.level.time++;
                    tickDeath.invoke(encounter.boss, encounter.level);
                }
                if (tick == 1 || tick == 20 || tick == 26 || tick == 76) {
                    check(!encounter.fire(HIGH_DAMAGE).isRemoved(), "A dying head cannot intercept more shots at tick " + tick);
                }
                String result = (String) arenaResult.invoke(null, encounter.boss.isDeathSequenceDone(),
                    encounter.boss.isDying(), encounter.boss.isDeadOrDying(), encounter.boss.isRemoved(), false);
                check(tick == 90 ? "victory".equals(result) : result == null,
                    "Arena must retain the death sequence until tick 90. Tick " + tick + " returned " + result);
                check(encounter.head.isRemoved() == (tick >= 80), "Head is discarded at detonation tick 80, checked tick " + tick);
                if (tick < 80) {
                    check(encounter.head.deathAge(0) == tick, "The head death clock survives repeated shots at tick " + tick);
                    AABB cull = encounter.head.getBoundingBoxForCulling();
                    check(!cull.hasNaN() && Double.isFinite(cull.getSize())
                        && cull.getXsize() > 0 && cull.getYsize() > 0 && cull.getZsize() > 0,
                        "Dying head has finite, non-empty culling bounds at tick " + tick);
                }
            }
        }
        System.out.println("ZombossDeathSequenceTest: " + checks + " checks passed");
        LanBroadcastItemTest.verify();
    }

    private static final class Fixture {
        final TestLevel level;
        final Zomboss boss;
        final Zomboss.Part head;

        @SuppressWarnings({"rawtypes", "unchecked"})
        Fixture(int age, float health) throws Exception {
            level = allocate(TestLevel.class);
            level.time = 500;
            level.random = RandomSource.create(42L);
            level.rules = new GameRules();
            level.damage = allocate(ThrownDamageSources.class);
            level.server = allocate(DedicatedServer.class);
            DedicatedPlayerList playerList = allocate(DedicatedPlayerList.class);
            set(PlayerList.class, playerList, "players", List.of());
            level.server.setPlayerList(playerList);
            set(ServerLifecycleHooks.class, null, "currentServer", level.server);
            boss = new Zomboss((EntityType) EntityType.ZOMBIE, level);
            head = new Zomboss.Part((EntityType) EntityType.ZOMBIE, level);
            level.entities = List.of(boss, head);
            boss.startEncounter(new UUID(0, 1), 0, 0);
            boss.getAttribute(Attributes.ARMOR).setBaseValue(0);
            boss.setHealth(health);
            boss.setSilent(true);
            boss.setPos(.5, ZombossArena.FLOOR + 6, -7);
            head.bind(boss, true);
            head.moveTo(.5, ZombossArena.FLOOR + 6, -2, 0, 0);
            head.setExposed(true);
            head.setSilent(true);
            set(Zomboss.class, boss, "head", head);
            set(Zomboss.class, boss, "encounter", ZombossCombat.EncounterStage.ACTIVE);
            set(Zomboss.class, boss, "age", age);
            var retreat = ZombossCombat.retreat(new Vec3(.5, ZombossArena.FLOOR, -4));
            set(Zomboss.class, boss, "retreat", retreat);
            set(Zomboss.class, boss, "entrance", retreat.headEntrance(false, new Vec3(.5, ZombossArena.FLOOR + 2, 11.5)));
        }

        @SuppressWarnings({"rawtypes", "unchecked"})
        DebugProjectile fire(float damage) throws Exception {
            var projectile = new DebugProjectile((EntityType) EntityType.SNOWBALL, level);
            projectile.setPos(head.getBoundingBox().getCenter().add(0, 0, -5));
            set(DebugProjectile.class, projectile, "damage", damage);
            set(DebugProjectile.class, projectile, "flightVelocity", new Vec3(0, 0, 10));
            projectile.tick();
            return projectile;
        }
    }

    // Allocate a stripped-down level without opening a saved world, chunks, or sockets.
    @SuppressWarnings("deprecation")
    private static final class TestLevel extends ServerLevel {
        long time;
        List<Entity> entities;
        DamageSources damage;
        RandomSource random;
        GameRules rules;
        DedicatedServer server;

        private TestLevel() { super(null, null, null, null, null, null, null, false, 0, null, false, null); }

        @Override public MinecraftServer getServer() { return server; }
        @Override public long getGameTime() { return time; }
        @Override public ResourceKey<Level> dimension() { return ResourceKey.create(Registries.DIMENSION, ZombossArena.ID); }
        @Override public RandomSource getRandom() { return random; }
        @Override public GameRules getGameRules() { return rules; }
        @Override public DamageSources damageSources() { return damage; }
        @Override public Iterable<Entity> getAllEntities() { return entities; }
        @Override public List<ServerPlayer> players() { return List.of(); }
        @Override public void broadcastEntityEvent(Entity entity, byte event) {}
        @Override public void broadcastDamageEvent(Entity entity, DamageSource source) {}
        @Override public boolean hasChunk(int x, int z) { return false; }
        @Override public int getMinBuildHeight() { return -64; }
        @Override public int getMaxBuildHeight() { return 320; }
        @Override public ProfilerFiller getProfiler() { return InactiveProfiler.INSTANCE; }
        @Override public BlockState getBlockState(BlockPos pos) { return Blocks.AIR.defaultBlockState(); }
        @Override public FluidState getFluidState(BlockPos pos) { return Fluids.EMPTY.defaultFluidState(); }
        @Override public void gameEvent(GameEvent event, Vec3 pos, GameEvent.Context context) {}

        @Override
        public List<Entity> getEntities(Entity shooter, AABB bounds, Predicate<? super Entity> canHit) {
            return entities.stream()
                .filter(entity -> entity != shooter && entity.getBoundingBox().intersects(bounds) && canHit.test(entity))
                .toList();
        }

        @Override
        public BlockHitResult clip(ClipContext context) {
            Vec3 end = context.getTo();
            return BlockHitResult.miss(end, Direction.NORTH, BlockPos.containing(end));
        }

        @Override
        public void playSound(Player player, double x, double y, double z, SoundEvent sound, SoundSource source, float volume, float pitch) {}

        @Override
        public <T extends ParticleOptions> int sendParticles(T particle, double x, double y, double z, int count,
                                                               double dx, double dy, double dz, double speed) { return 0; }
    }

    private static final class ThrownDamageSources extends DamageSources {
        private ThrownDamageSources() { super(null); }

        @Override
        public DamageSource thrown(Entity projectile, Entity owner) {
            return new DamageSource(Holder.direct(new DamageType("thrown", DamageScaling.NEVER, .1F)), projectile, owner);
        }
    }

    private static <T> T allocate(Class<T> type) throws ReflectiveOperationException {
        Unsafe allocator = (Unsafe) accessible(Unsafe.class.getDeclaredField("theUnsafe")).get(null);
        return type.cast(allocator.allocateInstance(type));
    }

    private static void set(Class<?> type, Object instance, String name, Object value) throws ReflectiveOperationException {
        Field field = accessible(type.getDeclaredField(name));
        field.set(instance, value);
    }

    private static <T extends java.lang.reflect.AccessibleObject> T accessible(T member) {
        member.setAccessible(true);
        return member;
    }

    private static void bind(RegistryObject<?> holder, Object value) throws ReflectiveOperationException {
        set(RegistryObject.class, holder, "value", value);
    }

    private static void warmListeners(Method helper, Class<?> type) throws ReflectiveOperationException {
        if (type == Event.class) return;
        warmListeners(helper, type.getSuperclass());
        helper.invoke(null, type, true);
    }
}
