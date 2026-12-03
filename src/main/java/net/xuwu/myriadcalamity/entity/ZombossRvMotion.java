package net.xuwu.myriadcalamity.entity;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.world.ZombossArena;

import static net.xuwu.myriadcalamity.entity.ZombossProjectile.RV_HEIGHT;
import static net.xuwu.myriadcalamity.entity.ZombossProjectile.RV_WIDTH;

final class ZombossRvMotion {
    static final int FLIGHT_TICKS = 26;
    static final double GRAVITY = .067;

    private ZombossRvMotion() {}

    static Vec3 spawn(Vec3 target) {
        double x = Mth.clamp(target.x, ZombossArena.MIN_X + 3.0, ZombossArena.MAX_X - 3.0);
        return new Vec3(x, ZombossArena.FLOOR + 8.5, ZombossArena.MIN_Z - 5.5);
    }

    static Vec3 launchVelocity(Vec3 from, Vec3 target) {
        return target.subtract(from).scale(1.0 / FLIGHT_TICKS).add(0, GRAVITY * (FLIGHT_TICKS - 1) * .5, 0);
    }

    static boolean insideRoom(Vec3 position) {
        return ZombossArena.ROOM.contains(position.x, ZombossArena.FLOOR, position.z);
    }

    static Vec3 northWallCrossing(Vec3 from, Vec3 to) {
        if (from.z >= ZombossArena.MIN_Z || !insideRoom(to)) return null;
        double time = (ZombossArena.MIN_Z - from.z) / (to.z - from.z);
        Vec3 crossing = from.lerp(to, time);
        return new Vec3(crossing.x, crossing.y, ZombossArena.MIN_Z);
    }

    record Step(Vec3 position, boolean impact) {}

    static Step advance(Vec3 from, Vec3 velocity, boolean enteredRoom) {
        Vec3 intended = from.add(velocity);
        double floorTime = from.y <= ZombossArena.FLOOR ? 0 : faceTime(from.y, velocity.y, ZombossArena.FLOOR, false);
        double wallTime = Double.POSITIVE_INFINITY;
        if (enteredRoom || insideRoom(intended)) {
            double halfWidth = RV_WIDTH * .5;
            wallTime = Math.min(
                faceTime(from.x, velocity.x, ZombossArena.MIN_X + halfWidth, false),
                faceTime(from.x, velocity.x, ZombossArena.MAX_X - halfWidth, true));
            // The north face only stops motion heading back out, while the tail is still entering.
            wallTime = Math.min(wallTime, faceTime(from.z, velocity.z, ZombossArena.MIN_Z + halfWidth, false));
            wallTime = Math.min(wallTime, faceTime(from.z, velocity.z, ZombossArena.MAX_Z - halfWidth, true));
            wallTime = Math.min(wallTime, faceTime(from.y, velocity.y, ZombossArena.CEILING - RV_HEIGHT, true));
        }
        if (floorTime <= 1 + 1.0E-7 && floorTime <= wallTime) {
            Vec3 ground = from.lerp(intended, Math.min(1, floorTime));
            return new Step(new Vec3(ground.x, ZombossArena.FLOOR, ground.z), true);
        }
        return wallTime <= 1 ? new Step(from.lerp(intended, wallTime), true) : new Step(intended, false);
    }

    private static double faceTime(double start, double speed, double face, boolean increasing) {
        if (increasing ? speed <= 0 : speed >= 0) return Double.POSITIVE_INFINITY;
        return Math.max(0, (face - start) / speed);
    }
}
