package net.xuwu.myriadcalamity.entity;

import com.electronwill.nightconfig.core.CommentedConfig;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.config.IConfigSpec.ILoadedConfig;
import net.neoforged.fml.config.ModConfig;
import net.xuwu.myriadcalamity.config.MyriadConfig;
import net.xuwu.myriadcalamity.world.ZombossArena;

public final class ZombossCombatTest {
    private static int checks;

    private static void check(boolean condition, String description) {
        checks++;
        if (!condition) throw new AssertionError(description);
    }

    private static boolean near(double a, double b) { return Math.abs(a - b) < 1.0E-5; }

    private static AABB leg(Vec3 foot) {
        double width = ZombossCombat.LEG_WIDTH * .5;
        return new AABB(foot.x - width, foot.y, foot.z - width, foot.x + width, foot.y + 14, foot.z + width);
    }

    private static void walkAndRetreat() {
        Vec3 stance = new Vec3(1, ZombossArena.FLOOR, -6);
        Vec3 left = stance.add(-ZombossCombat.LEG_OFFSET, 0, 0), right = stance.add(ZombossCombat.LEG_OFFSET, 0, 0);
        Vec3 outside = ZombossCombat.retreat(stance).destination();
        var gait = new ZombossCombat.Gait(stance, outside);
        check(gait.pairs() > 1, "Retreat uses multiple strides when the legs are far from the wall");
        check(!ZombossCombat.canEmerge(leg(left), leg(right)), "The head cannot emerge while either leg is inside");
        int footfalls = 0;
        for (int i = 1; i <= gait.duration(); i++) {
            var step = gait.at(i);
            if (step.right()) right = step.foot().add(0, step.lift(), 0);
            else left = step.foot().add(0, step.lift(), 0);
            if (step.landed()) {
                check(step.right() == (footfalls % 2 == 1) && step.lift() == 0, "Feet land in alternating order at floor level");
                footfalls++;
            } else check(step.lift() > 0, "A swinging foot lifts during its stride");
            if (i <= gait.duration() - ZombossCombat.STEP_TICKS) {
                check(!ZombossCombat.canEmerge(leg(left), leg(right)), "At least part of a leg stays in the room before the last foot crosses the wall");
            }
        }
        check(footfalls == gait.pairs() * 2, "Every full stride ends with a footfall");
        check(ZombossCombat.canEmerge(leg(left), leg(right)), "The head can emerge once both full leg volumes have left");
        check(!ZombossCombat.canEmerge(leg(left), leg(stance)), "One leg outside is insufficient");

        AABB lifted = leg(new Vec3(ZombossArena.MIN_X + .75, ZombossArena.FLOOR + 2, 0));
        AABB clipped = ZombossArena.clipToRoom(lifted);
        check(clipped.minX == ZombossArena.MIN_X && clipped.maxY == ZombossArena.CEILING && clipped.minY == lifted.minY,
            "A lifted leg crossing a wall keeps only its in-bounds collision volume");
        check(near(ZombossCombat.shake(0, 1.15), 1.15) && ZombossCombat.shake(5, 1.15) > 0 && ZombossCombat.shake(10, 1.15) == 0,
            "Each landed step begins a brief, decaying shake");
    }

    private static void forwardReentry() {
        for (Vec3 destination : List.of(
                new Vec3(-5, ZombossArena.FLOOR, -8), new Vec3(13, ZombossArena.FLOOR, -5),
                new Vec3(-13, ZombossArena.FLOOR, 5), new Vec3(4, ZombossArena.FLOOR, 11))) {
            Vec3 start = ZombossCombat.reentryStart(destination);
            check(start.z < ZombossArena.ROOM.minZ && start.z < destination.z, "Re-entry begins north of the room");
            Vec3 left = start.add(-ZombossCombat.LEG_OFFSET, 0, 0);
            Vec3 right = start.add(ZombossCombat.LEG_OFFSET, 0, 0);
            check(ZombossCombat.canEmerge(leg(left), leg(right)), "Both re-entry legs stage fully outside the room");

            var gait = ZombossCombat.reentryWalk(destination);
            check(gait.from().equals(start) && gait.to().equals(destination), "Re-entry walks from staging to the prior stance");
            for (int tick = 1; tick <= gait.duration(); tick++) {
                var step = gait.at(tick);
                Vec3 delta = step.foot().subtract(step.right() ? right : left);
                check(delta.x == 0 && delta.z > 0, "Each foot advances strictly south along its own track");
                if (step.right()) right = step.foot();
                else left = step.foot();
            }
            check(left.equals(destination.add(-ZombossCombat.LEG_OFFSET, 0, 0))
                && right.equals(destination.add(ZombossCombat.LEG_OFFSET, 0, 0)), "Both feet return to the prior stance");
        }
    }

    private static void headAndLaunch() {
        check(ZombossCombat.partDamage(false, false, 12) == 0 && ZombossCombat.partDamage(false, true, 12) == 0,
            "Legs are immune even if an exposure flag is present");
        check(ZombossCombat.partDamage(true, false, 12) == 0 && ZombossCombat.partDamage(true, true, 12) == 12,
            "The exposed head forwards the original damage value");

        Vec3 target = new Vec3(2, ZombossArena.FLOOR + 1.6, 8);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            var retreat = ZombossCombat.Retreat.toward(new Vec3(0, ZombossArena.FLOOR, 0), side);
            Vec3 outward = Vec3.atLowerCornerOf(side.getUnitVec3i());
            for (boolean diagonal : new boolean[] {false, true}) {
                var path = retreat.headEntrance(diagonal, target);
                check(path.outside().subtract(path.crossing()).dot(outward) > 6
                    && path.inside().subtract(path.crossing()).dot(outward) < 0,
                    "Both entrances use the wall the legs just crossed");
                var before = ZombossCombat.Facing.toward(path.outside(), target);
                var exposed = ZombossCombat.Facing.toward(path.inside(), target);
                check(ZombossArena.clipToRoom(before.bounds(path.outside())) == null, "The enlarged head begins fully outside");
                check(ZombossArena.ROOM.contains(path.inside()), "The enlarged head finishes inside the room");
                check(diagonal == (path.outside().y > ZombossArena.CEILING), "Only the diagonal variant also begins over the ceiling");
                Vec3 muzzle = exposed.muzzle(path.inside());
                Vec3 visualMouth = exposed.transform(path.inside(), new Vec3(0, ZombossCombat.MOUTH_Y, ZombossCombat.MOUTH_Z));
                Vec3 velocity = ZombossBallMotion.launchVelocity(exposed.forward());
                Vec3 horizToTarget = target.subtract(muzzle).multiply(1, 0, 1).normalize();
                check(muzzle.distanceToSqr(visualMouth) < 1.0E-10, "The launch point is on the enlarged, rotated face");
                check(near(velocity.length(), ZombossBallMotion.SPEED) && near(velocity.y, 0.0)
                    && velocity.normalize().dot(horizToTarget) > .99999, "The sphere rolls horizontally along the head's horizontal aim");
                double r = ZombossCombat.BALL_RADIUS;
                check(muzzle.equals(ZombossArena.clamp(muzzle, r, r, r)), "A full sphere fits at the mouth");
                check(near(ZombossBallMotion.groundedCenter(muzzle, r).y, ZombossArena.FLOOR + r), "Launched sphere starts planted on the floor");
            }
        }
        var unrotated = ZombossCombat.Facing.angles(0, 0).bounds(new Vec3(0, 135, 0));
        check(near(unrotated.getXsize(), 4.8 * 1.2) && near(unrotated.getYsize(), 4 * 1.2), "The hitbox grows with the model");
    }

    private static void entranceShow() {
        Vec3 stance = new Vec3(0, ZombossArena.FLOOR, -4);
        var intro = ZombossCombat.openingWalk(stance);
        check(intro.stepTicks() > ZombossCombat.STEP_TICKS, "Intro steps are slower than combat strides");
        check(ZombossCombat.canEmerge(leg(intro.from().add(-ZombossCombat.LEG_OFFSET, 0, 0)),
            leg(intro.from().add(ZombossCombat.LEG_OFFSET, 0, 0))), "Both legs wait beyond the arena before walking");
        var stage = ZombossCombat.EncounterStage.OPENING;
        check(!stage.allowsCombat(), "No skills or boss bar at start");
        int landings = 0;
        for (int t = 1; t <= intro.duration(); t++) {
            var step = intro.at(t);
            if (step.landed()) landings++;
            stage = stage.afterWalk(step.done());
            check(stage.allowsCombat() == (t == intro.duration()), "Only the final landing starts the encounter");
        }
        check(landings == intro.pairs() * 2 && intro.at(intro.duration()).foot().equals(stance.add(ZombossCombat.LEG_OFFSET, 0, 0)),
            "The opening lands both legs at the initial battle stance");
    }

    private static void jumpSlam() {
        check(ZombossCombat.jumpSlamLift(1) == 0 && ZombossCombat.jumpSlamLift(18) == 0, "Both feet stay planted for the wind-up");
        check(near(ZombossCombat.jumpSlamLift(24), 4.5) && near(ZombossCombat.jumpSlamLift(36), 4.5),
            "Both sides of the leap follow the same parabola");
        check(near(ZombossCombat.jumpSlamLift(30), 6), "Both feet reach six blocks above the floor");
        check(ZombossCombat.jumpSlamLift(41) > 0 && ZombossCombat.jumpSlamLift(42) == 0 && ZombossCombat.jumpSlamLift(43) == 0,
            "The legs land exactly on the impact tick and stay grounded");

        double floor = ZombossArena.FLOOR;
        Vec3 stance = new Vec3(0, floor, -4);
        double reach = ZombossCombat.jumpSlamReach(stance);
        check(reach == 28, "The opening stance uses the nominal 28-block radius");
        check(ZombossCombat.jumpSlamRadius(42, reach) == 0 && ZombossCombat.jumpSlamRadius(57, reach) == 14
            && ZombossCombat.jumpSlamRadius(72, reach) == 28, "The shockwave grows steadily from impact through the next 30 ticks");
        check(ZombossCombat.jumpSlamHits(stance, 0, 0, stance), "A grounded target at the origin is vulnerable on impact");
        check(ZombossCombat.jumpSlamHits(stance, 8, 9, stance.add(9.9, 0.55, 0)), "The leading edge and jump threshold are inclusive");
        check(!ZombossCombat.jumpSlamHits(stance, 8, 9, new Vec3(9, Math.nextUp(floor + 0.55), stance.z)),
            "Any height above the jump threshold dodges the wave");
        check(!ZombossCombat.jumpSlamHits(stance, 8, 9, stance.add(6.89, 0, 0))
            && ZombossCombat.jumpSlamHits(stance, 8, 9, stance.add(6.9, 0, 0))
            && !ZombossCombat.jumpSlamHits(stance, 8, 9, stance.add(9.91, 0, 0)),
            "Only the moving band from previous radius minus 1.1 to current radius plus 0.9 hits");
        check(!ZombossCombat.jumpSlamHits(stance, 14, 17, new Vec3(0, floor, ZombossArena.MIN_Z - 2)),
            "The wave stays inside the arena");

        Vec3 offCenter = new Vec3(11, floor, -13);
        check(ZombossCombat.jumpSlamReach(offCenter) > 28, "The wave reaches the far side even when cast near a wall");
        for (Vec3 origin : List.of(stance, offCenter)) {
            for (double x : new double[] {ZombossArena.MIN_X + 0.01, ZombossArena.MAX_X - 0.01}) {
                for (double z : new double[] {ZombossArena.MIN_Z + 0.01, ZombossArena.MAX_Z - 0.01}) {
                    Vec3 corner = new Vec3(x, floor, z);
                    double range = ZombossCombat.jumpSlamReach(origin);
                    boolean reached = false;
                    for (int age = 42; age <= 72; age++) {
                        double previous = ZombossCombat.jumpSlamRadius(age - 1, range);
                        double radius = ZombossCombat.jumpSlamRadius(age, range);
                        reached |= ZombossCombat.jumpSlamHits(origin, previous, radius, corner);
                    }
                    check(reached, "The moving wave reaches each corner before recovery");
                }
            }
        }
        Vec3 launch = ZombossCombat.jumpSlamLaunch(stance, stance.add(3, 0, 4));
        check(near(launch.x, .87) && near(launch.y, .95) && near(launch.z, 1.16), "The shockwave launches outward and up");
        check(near(ZombossCombat.jumpSlamLaunch(stance, stance).horizontalDistance(), 1.45),
            "A target exactly at the origin still gets an outward launch");
    }

    private static void iceFireExplosion() {
        double floor = ZombossArena.FLOOR;
        double ceiling = ZombossArena.CEILING;
        double minX = ZombossArena.MIN_X;
        double maxX = ZombossArena.MAX_X;
        double minZ = ZombossArena.MIN_Z;
        double maxZ = ZombossArena.MAX_Z;
        var roomPositions = List.of(Vec3.ZERO,
            new Vec3(minX, 0, minZ), new Vec3(minX, 0, maxZ),
            new Vec3(maxX, 0, minZ), new Vec3(maxX, 0, maxZ));
        for (Vec3 roomPosition : roomPositions) {
            for (double y : new double[] {floor, floor + 1.25, floor + 6.5, ceiling - .5}) {
                Vec3 target = roomPosition.add(0, y, 0);
                check(ZombossCombat.iceFireExplosionHits(target), "The ice-fire explosion hits in the room at " + target);
            }
        }
        check(ZombossCombat.iceFireExplosionHits(new Vec3(maxX + .25, ceiling + .25, maxZ + .25)),
            "The explosion includes the padded room boundary");
        for (Vec3 outside : List.of(
                new Vec3(minX - .75, floor, 0), new Vec3(maxX + .75, floor, 0),
                new Vec3(0, floor, minZ - .75), new Vec3(0, floor, maxZ + .75),
                new Vec3(0, floor - .75, 0), new Vec3(0, ceiling + .75, 0))) {
            check(!ZombossCombat.iceFireExplosionHits(outside), "The ice-fire explosion misses outside the room at " + outside);
        }
    }

    private static void deathSequence() {
        var dying = ZombossCombat.EncounterStage.DYING;
        check(!dying.allowsCombat() && dying.afterWalk(true) == dying && dying.afterWalk(false) == dying,
            "The death sequence disables combat even after a gait completes");
        int drop = ZombossCombat.DEATH_DROP_TICKS;
        int bounce = ZombossCombat.DEATH_BOUNCE_TICKS;
        check(drop == 20 && bounce == 12 && ZombossCombat.DEATH_DETONATE_TICK == 80 && ZombossCombat.DEATH_DURATION == 90,
            "The drop, bounce, detonation and finish align with the four-and-a-half-second sequence");

        double start = ZombossArena.FLOOR + 6.5;
        double impact = ZombossArena.FLOOR + .12;
        check(near(ZombossCombat.deathHeadY(-1, start), start) && near(ZombossCombat.deathHeadY(0, start), start),
            "The drop begins at the original head position");
        check(near(ZombossCombat.deathHeadY(drop / 2, start), start + (impact - start) * .25),
            "Halfway through the gravity drop the head has fallen a quarter of the distance");
        check(near(ZombossCombat.deathHeadY(drop, start), impact), "The head makes contact on the drop tick");
        check(near(ZombossCombat.deathHeadY(drop + bounce / 2, start), impact + 1.15), "The head bounces 1.15 blocks above impact");
        check(near(ZombossCombat.deathHeadY(drop + bounce, start), impact), "The head comes back down at the end of the bounce");
        check(near(ZombossCombat.deathHeadY(drop + bounce + 1, start), ZombossArena.FLOOR + .08)
                && near(ZombossCombat.deathHeadY(ZombossCombat.DEATH_DETONATE_TICK - 1, start), ZombossArena.FLOOR + .08),
            "The head rests just above the floor until the detonation");

        double feet = ZombossArena.FLOOR + 1;
        check(near(ZombossCombat.deathLegY(-1, feet), feet) && near(ZombossCombat.deathLegY(0, feet), feet),
            "The legs begin sinking from their current height");
        check(near(ZombossCombat.deathLegY(11, feet), feet - 6)
                && ZombossCombat.deathLegY(1, feet) > feet - 12.0 / 22
                && ZombossCombat.deathLegY(21, feet) < feet - 12.0 * 21 / 22,
            "The sink eases in and out around the halfway point");
        check(near(ZombossCombat.deathLegY(22, feet), feet - 12) && near(ZombossCombat.deathLegY(90, feet), feet - 12),
            "The sink stops after 22 ticks at 12 blocks below the starting position");
    }

    private static void mutants() {
        var empty = new ZombossCombat.SummonBudget(0, 0);
        var zombie = ZombossCombat.SummonKind.MUTANT_ZOMBIE;
        var skeleton = ZombossCombat.SummonKind.MUTANT_SKELETON;
        var regular = ZombossCombat.SummonKind.NORMAL;
        check(empty.canAddMutant(), "A vacant shared slot may select either mutant");
        check(!empty.withMob(zombie, true).canAddMutant(), "A mutant zombie blocks a second mutant");
        check(!empty.withMob(skeleton, true).canAddMutant(), "A mutant skeleton also blocks a second mutant");
        check(!empty.withMob(zombie, false).canAddMutant(), "The zombie still occupies a slot while waiting to revive");
        var full = empty.withMob(zombie, false).withMob(regular, true).withMob(regular, false);
        check(full.slots(2) == 0 && full.slots(3) == 1, "Revival reserves the slot in the overall cap too");
    }

    private static void headDamageCap() {
        check(ZombossCombat.headEmergenceCap(260F) == 65F, "One emergence allows damage equal to a quarter of maximum health");
        check(ZombossCombat.headEmergenceCap(1_000_000F) == 250_000F, "The cap follows the configured maximum health");
        check(ZombossCombat.clampHeadDamage(12F, 50F, 260F) == 12F, "Damage within the remaining budget passes through");
        check(ZombossCombat.clampHeadDamage(100_000F, 50F, 260F) == 15F, "An oversized hit is limited to the remaining budget");
        check(ZombossCombat.clampHeadDamage(1F, 65F, 260F) == 0F
            && ZombossCombat.clampHeadDamage(1F, 66F, 260F) == 0F, "An exhausted budget accepts no further damage");
        check(!ZombossCombat.headCapReached(64.99F, 260F) && ZombossCombat.headCapReached(64.99995F, 260F)
            && ZombossCombat.headCapReached(65F, 260F), "The cap tolerates floating-point rounding at the boundary");
    }

    private static void ballSelection() {
        for (boolean fallbackFire : new boolean[] {false, true}) {
            check(ZombossCombat.chooseBallFire(false, false, fallbackFire) == fallbackFire, "An empty arena uses the fallback element");
            check(!ZombossCombat.chooseBallFire(true, false, fallbackFire), "Fire alone guarantees ice next");
            check(ZombossCombat.chooseBallFire(false, true, fallbackFire), "Ice alone guarantees fire next");
            check(ZombossCombat.chooseBallFire(true, true, fallbackFire) == fallbackFire, "Both elements present use the fallback");
        }
    }

    private static void configScaling() throws ReflectiveOperationException {
        check(MyriadConfig.zombossHealth() == 260F, "Unloaded config falls back to 260 boss health");
        check(MyriadConfig.ZOMBOSS_DAMAGE.getDefault() == 12D && MyriadConfig.scaleZombossDamage(14F) == 14F,
            "Default boss damage keeps individual moves at base damage");
        check(MyriadConfig.zombossSummonHealthMultiplier() == 1D && MyriadConfig.zombossSummonDamageMultiplier() == 1F,
            "Summon health and damage default to unscaled");

        var config = CommentedConfig.inMemory();
        MyriadConfig.SPEC.correct(config);
        config.set("zomboss.health", 1_000_000D);
        config.set("zomboss.damage", 18D);
        config.set("zomboss.summonHealthMultiplier", 3.0D);
        config.set("zomboss.summonDamageMultiplier", .5D);
        // The loader's sole ILoadedConfig implementation is package-private.
        var constructor = Class.forName("net.neoforged.fml.config.LoadedConfig")
            .getDeclaredConstructor(CommentedConfig.class, Path.class, ModConfig.class);
        constructor.setAccessible(true);
        MyriadConfig.SPEC.acceptConfig((ILoadedConfig) constructor.newInstance(config, null, null));
        try {
            check(MyriadConfig.zombossHealth() == 1_000_000F, "The health helper reads the configured maximum");
            check(MyriadConfig.scaleZombossDamage(12F) == 18F && MyriadConfig.scaleZombossDamage(8F) == 12F
                && MyriadConfig.scaleZombossDamage(6F) == 9F, "The configured attack base scales every move by the same ratio");
            check(MyriadConfig.zombossSummonHealthMultiplier() == 3D && MyriadConfig.zombossSummonDamageMultiplier() == .5F,
                "The two summon multipliers are read independently");
        } finally {
            MyriadConfig.SPEC.acceptConfig(null);
        }
    }

    private static void tombstones() {
        var warding = ZombossTombstoneRules.Kind.WARDING;
        var healing = ZombossTombstoneRules.Kind.HEALING;
        var fury = ZombossTombstoneRules.Kind.FURY;
        Vec3 center = Vec3.ZERO;
        var auras = List.of(new ZombossTombstoneRules.Aura(center, warding), new ZombossTombstoneRules.Aura(new Vec3(5, 0, 0), warding),
            new ZombossTombstoneRules.Aura(center, healing), new ZombossTombstoneRules.Aura(new Vec3(-5, 0, 0), healing),
            new ZombossTombstoneRules.Aura(center, fury), new ZombossTombstoneRules.Aura(new Vec3(0, 0, 5), fury),
            new ZombossTombstoneRules.Aura(new Vec3(8, 0, 0), fury));
        var effects = ZombossTombstoneRules.at(center, auras);
        check(effects.warding() == 2 && effects.healing() == 2 && effects.fury() == 2, "All three nearby types stack together, including duplicate types");
        check(near(effects.incoming(), .64) && near(effects.healPerPulse(), 2.5) && near(effects.outgoing(), 1.5), "The combat multipliers and recovery apply per stone");
        check(new ZombossTombstoneRules.Effects(32, 0, 0).incoming() > 0, "Repeated reduction cannot result in immunity or negative damage");
        check(ZombossTombstoneRules.at(new Vec3(0, 0, -20), auras).equals(new ZombossTombstoneRules.Effects(0, 0, 0)), "Aura effects end outside their radius");
        int cap = MyriadConfig.ZOMBOSS_TOMBSTONE_LIMIT.getDefault();
        check(cap == 6 && ZombossTombstoneRules.spawnSlots(cap, 5) == 1 && ZombossTombstoneRules.spawnSlots(cap, 6) == 0,
            "The production config defaults to six and casts respect the remaining slots");
        check(ZombossTombstoneRules.spawnSlots(0, 0) == 0 && ZombossTombstoneRules.spawnSlots(9, 6) == 2, "Lower or higher configured caps affect the same spawn rule");

        float hp = ZombossTombstoneRules.HEALTH;
        check(ZombossTombstoneRules.active(true, true, hp - 20), "A high-health marker remains active after ordinary combat damage");
        check(!ZombossTombstoneRules.active(true, false, hp), "Mining out the base disables and removes the upper marker");
        check(!ZombossTombstoneRules.active(true, true, 0), "Breaking the marker by damage removes its base and aura");
        check(!ZombossTombstoneRules.active(false, true, hp), "Resetting the fight removes intact tombstones too");

        double baseTop = ZombossTombstoneRules.BASE_HEIGHT, half = ZombossTombstoneRules.MARKER_WIDTH * .5;
        AABB base = new AABB(-.4375, 0, -.4375, .4375, baseTop, .4375);
        AABB marker = new AABB(-half, baseTop, -half, half, baseTop + ZombossTombstoneRules.MARKER_HEIGHT, half);
        check(base.clip(new Vec3(0, .25, -3), new Vec3(0, .25, 3)).isPresent()
            && marker.clip(new Vec3(0, .25, -3), new Vec3(0, .25, 3)).isEmpty(), "The lower pedestal is separately targetable by vanilla mining");
        for (int distance : new int[] {3, 25}) {
            Vec3 from = new Vec3(0, 1.5, -distance), to = new Vec3(0, 1.5, 3);
            check(base.clip(from, to).isEmpty() && marker.clip(from, to).isPresent(), "Melee and projectile rays can hit the upper marker without obstruction");
        }
    }

    public static void main(String[] args) throws ReflectiveOperationException {
        walkAndRetreat();
        forwardReentry();
        headAndLaunch();
        entranceShow();
        jumpSlam();
        iceFireExplosion();
        deathSequence();
        headDamageCap();
        ballSelection();
        configScaling();
        mutants();
        tombstones();
        System.out.println("ZombossCombatTest: " + checks + " checks passed");
    }
}
