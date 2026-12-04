package net.xuwu.myriadcalamity.entity;

import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.world.ZombossArena;

public final class ZombossCombat {
    public static final float LEG_WIDTH = 3.6F;
    public static final float HEAD_SCALE = 1.2F;
    public static final float HEAD_WIDTH = 4.8F * HEAD_SCALE, HEAD_HEIGHT = 4 * HEAD_SCALE;
    public static final double MOUTH_Y = .8 * HEAD_SCALE, MOUTH_Z = 2.4 * HEAD_SCALE;
    static final double BALL_RADIUS = ZombossProjectile.BALL_DIAMETER * .5;
    static final double LEG_OFFSET = 6;
    static final int STEP_TICKS = 8;
    static final int INTRO_STEP_TICKS = 15;
    static final int JUMP_SLAM_WINDUP = 18, JUMP_SLAM_IMPACT = 42, JUMP_SLAM_WAVE_TICKS = 30, JUMP_SLAM_END = 82;
    public static final int DEATH_DROP_TICKS = 20, DEATH_BOUNCE_TICKS = 12, DEATH_DETONATE_TICK = 80, DEATH_DURATION = 90;
    static final int DEATH_LEG_SINK_TICKS = 22;
    private static final double JUMP_SLAM_RADIUS = 28.0;
    private static final double SHOCKWAVE_BEHIND = 1.1, SHOCKWAVE_AHEAD = 0.9;

    private ZombossCombat() {}

    enum SummonKind { NORMAL, MUTANT_ZOMBIE, MUTANT_SKELETON }

    record SummonBudget(int occupied, int mutants) {
        SummonBudget withMob(SummonKind kind, boolean alive) {
            boolean mutant = kind != SummonKind.NORMAL;
            return new SummonBudget(occupied + (alive || mutant ? 1 : 0), mutants + (mutant ? 1 : 0));
        }

        int slots(int cap) { return Math.max(0, cap - occupied); }
        boolean canAddMutant() { return mutants == 0; }
    }

    enum EncounterStage {
        OPENING, ACTIVE, DYING;

        EncounterStage afterWalk(boolean arrived) { return this == OPENING && arrived ? ACTIVE : this; }
        boolean allowsCombat() { return this == ACTIVE; }
    }

    public record Facing(float yaw, float pitch, Vec3 forward, Vec3 right, Vec3 up) {
        public static Facing angles(float yaw, float pitch) {
            Vec3 forward = Vec3.directionFromRotation(pitch, yaw).normalize();
            Vec3 right = Vec3.directionFromRotation(0, yaw - 90).normalize();
            return new Facing(yaw, pitch, forward, right, forward.cross(right).normalize());
        }

        static Facing toward(Vec3 pivot, Vec3 target) {
            Vec3 delta = target.subtract(pivot);
            return angles((float) Math.toDegrees(Mth.atan2(-delta.x, delta.z)),
                (float) Math.toDegrees(Mth.atan2(-delta.y, delta.horizontalDistance())));
        }

        public Vec3 transform(Vec3 pivot, Vec3 modelPoint) {
            return pivot.add(right.scale(modelPoint.x)).add(up.scale(modelPoint.y - MOUTH_Y)).add(forward.scale(modelPoint.z));
        }

        Vec3 muzzle(Vec3 pivot) { return pivot.add(forward.scale(MOUTH_Z)); }

        AABB bounds(Vec3 pivot) {
            double half = HEAD_WIDTH * .5;
            Vec3 center = pivot.add(up.scale(HEAD_HEIGHT * .5 - MOUTH_Y));
            double x = half * (Math.abs(right.x) + Math.abs(forward.x)) + HEAD_HEIGHT * .5 * Math.abs(up.x);
            double y = half * (Math.abs(right.y) + Math.abs(forward.y)) + HEAD_HEIGHT * .5 * Math.abs(up.y);
            double z = half * (Math.abs(right.z) + Math.abs(forward.z)) + HEAD_HEIGHT * .5 * Math.abs(up.z);
            return new AABB(center.x - x, center.y - y, center.z - z, center.x + x, center.y + y, center.z + z);
        }
    }

    record Entrance(Vec3 outside, Vec3 inside, Vec3 crossing) {
        static Entrance plan(Direction outward, boolean diagonal, Vec3 target) {
            double margin = BALL_RADIUS + MOUTH_Z + .2;
            double outside = 6.75, pivotY = ZombossArena.FLOOR + margin;
            Vec3 near = ZombossArena.clamp(target, margin, 0, 0);
            double height = diagonal ? ZombossArena.CEILING : pivotY;
            Vec3 crossing = switch (outward) {
                case NORTH -> new Vec3(near.x, height, ZombossArena.MIN_Z);
                case SOUTH -> new Vec3(near.x, height, ZombossArena.MAX_Z);
                case WEST -> new Vec3(ZombossArena.MIN_X, height, near.z);
                case EAST -> new Vec3(ZombossArena.MAX_X, height, near.z);
                default -> throw new IllegalArgumentException("Invalid head entrance: " + outward);
            };
            Vec3 normal = Vec3.atLowerCornerOf(outward.getUnitVec3i());
            Vec3 start = crossing.add(normal.scale(outside)).add(0, diagonal ? outside : 0, 0);
            Vec3 end = crossing.subtract(normal.scale(diagonal ? 9.6 : margin));
            return new Entrance(start, new Vec3(end.x, pivotY, end.z), crossing);
        }
    }

    record Gait(Vec3 from, Vec3 to, int pairs, int stepTicks) {
        Gait(Vec3 from, Vec3 to, int stepTicks) { this(from, to, Math.max(1, Mth.ceil(from.distanceTo(to) / 5.25)), stepTicks); }
        Gait(Vec3 from, Vec3 to) { this(from, to, STEP_TICKS); }

        Step at(int tick) {
            int index = (tick - 1) / stepTicks;
            int pair = index / 2;
            int tickInStep = (tick - 1) % stepTicks + 1;
            boolean right = index % 2 == 1;
            double progress = tickInStep / (double) stepTicks;
            Vec3 center = from.lerp(to, (pair + smooth(progress)) / pairs);
            boolean landed = tickInStep == stepTicks;
            float lift = landed ? 0 : (float) (1.45 * Math.sin(Math.PI * progress));
            return new Step(right, center.add(right ? LEG_OFFSET : -LEG_OFFSET, 0, 0), lift, landed, tick == duration());
        }

        int duration() { return pairs * 2 * stepTicks; }
    }

    record Step(boolean right, Vec3 foot, float lift, boolean landed, boolean done) {}

    record Retreat(Direction outward, Vec3 destination) {
        static Retreat toward(Vec3 stance, Direction outward) {
            double clearance = LEG_WIDTH * .5 + .75;
            Vec3 end = switch (outward) {
                case NORTH -> new Vec3(stance.x, stance.y, ZombossArena.MIN_Z - clearance);
                case SOUTH -> new Vec3(stance.x, stance.y, ZombossArena.MAX_Z + clearance);
                case WEST -> new Vec3(ZombossArena.MIN_X - clearance - LEG_OFFSET, stance.y, stance.z);
                case EAST -> new Vec3(ZombossArena.MAX_X + clearance + LEG_OFFSET, stance.y, stance.z);
                default -> throw new IllegalArgumentException("Invalid leg retreat: " + outward);
            };
            return new Retreat(outward, end);
        }

        Entrance headEntrance(boolean diagonal, Vec3 target) { return Entrance.plan(outward, diagonal, target); }
    }

    static Retreat retreat(Vec3 stance) {
        Direction z = stance.z > 0 ? Direction.SOUTH : Direction.NORTH;
        Direction x = stance.x > 0 ? Direction.EAST : Direction.WEST;
        Retreat alongZ = Retreat.toward(stance, z), alongX = Retreat.toward(stance, x);
        return alongX.destination.distanceToSqr(stance) < alongZ.destination.distanceToSqr(stance) ? alongX : alongZ;
    }

    static Gait openingWalk(Vec3 stance) {
        return new Gait(reentryStart(stance), stance, INTRO_STEP_TICKS);
    }

    static Vec3 reentryStart(Vec3 destination) {
        return Retreat.toward(destination, Direction.NORTH).destination;
    }

    static Gait reentryWalk(Vec3 destination) {
        return new Gait(reentryStart(destination), destination);
    }

    static boolean canEmerge(AABB left, AABB right) {
        return !left.intersects(ZombossArena.ROOM) && !right.intersects(ZombossArena.ROOM);
    }

    static float headEmergenceCap(float maxHealth) { return maxHealth * 0.25F; }

    static float clampHeadDamage(float incoming, float takenSoFar, float maxHealth) {
        return Math.min(incoming, Math.max(0F, headEmergenceCap(maxHealth) - takenSoFar));
    }

    static boolean headCapReached(float takenSoFar, float maxHealth) {
        return takenSoFar >= headEmergenceCap(maxHealth) - 1.0E-4F;
    }

    static boolean chooseBallFire(boolean hasFireBall, boolean hasIceBall, boolean fallbackFire) {
        if (hasIceBall && !hasFireBall) return true;
        if (hasFireBall && !hasIceBall) return false;
        return fallbackFire;
    }

    static boolean iceFireExplosionHits(Vec3 targetPosition) {
        return ZombossArena.ROOM.inflate(.5).contains(targetPosition);
    }

    static float partDamage(boolean head, boolean exposed, float incoming) {
        return head && exposed && Float.isFinite(incoming) && incoming > 0 ? incoming : 0;
    }

    static double deathHeadY(int deathTick, double startY) {
        double impactY = ZombossArena.FLOOR + .12;
        if (deathTick <= DEATH_DROP_TICKS) {
            double progress = Math.max(0, deathTick) / (double) DEATH_DROP_TICKS;
            return Mth.lerp(progress * progress, startY, impactY);
        }
        if (deathTick <= DEATH_DROP_TICKS + DEATH_BOUNCE_TICKS) {
            double progress = (deathTick - DEATH_DROP_TICKS) / (double) DEATH_BOUNCE_TICKS;
            return impactY + 1.15 * Math.sin(Math.PI * progress);
        }
        return ZombossArena.FLOOR + .08;
    }

    static double deathLegY(int deathTick, double startY) {
        return startY - 12 * smooth(Mth.clamp(deathTick / (double) DEATH_LEG_SINK_TICKS, 0, 1));
    }

    static double jumpSlamLift(double age) {
        double progress = Mth.clamp((age - JUMP_SLAM_WINDUP) / (JUMP_SLAM_IMPACT - JUMP_SLAM_WINDUP), 0, 1);
        return 24.0 * progress * (1 - progress);
    }

    static double jumpSlamReach(Vec3 origin) {
        double x = Math.max(origin.x - ZombossArena.MIN_X, ZombossArena.MAX_X - origin.x);
        double z = Math.max(origin.z - ZombossArena.MIN_Z, ZombossArena.MAX_Z - origin.z);
        double farthestCorner = Math.hypot(x, z);
        return farthestCorner <= JUMP_SLAM_RADIUS + SHOCKWAVE_AHEAD ? JUMP_SLAM_RADIUS : farthestCorner;
    }

    static double jumpSlamRadius(int age, double reach) {
        return reach * Mth.clamp((age - JUMP_SLAM_IMPACT) / (double) JUMP_SLAM_WAVE_TICKS, 0, 1);
    }

    static boolean jumpSlamHits(Vec3 origin, double previousRadius, double radius, Vec3 target) {
        double distance = target.subtract(origin).horizontalDistance();
        return target.y <= ZombossArena.FLOOR + 0.55
            && ZombossArena.ROOM.contains(target.x, ZombossArena.FLOOR, target.z)
            && distance >= previousRadius - SHOCKWAVE_BEHIND && distance <= radius + SHOCKWAVE_AHEAD;
    }

    static Vec3 jumpSlamLaunch(Vec3 origin, Vec3 target) {
        Vec3 away = new Vec3(target.x - origin.x, 0, target.z - origin.z).normalize();
        if (away.equals(Vec3.ZERO)) away = new Vec3(0, 0, 1);
        return away.scale(1.45).add(0, 0.95, 0);
    }

    static double smooth(double t) { return t * t * (3 - 2 * t); }

    public static double shake(double age, double strength) {
        return age < 0 || age >= 10 ? 0 : strength * (1 - age / 10) * (1 - age / 10);
    }
}
