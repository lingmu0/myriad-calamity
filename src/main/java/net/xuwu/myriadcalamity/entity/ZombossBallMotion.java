package net.xuwu.myriadcalamity.entity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.world.ZombossArena;

/** A sphere's floor-grounded rolling path through one tick, including gravity fallback and wall reflections. */
record ZombossBallMotion(List<Vec3> path, Vec3 velocity, boolean bounced) {
    static final double SPEED = .78;
    static final double GRAVITY = .085;

    static double floorCenterY(double radius) {
        return ZombossArena.FLOOR + radius;
    }

    /** Places the sphere directly on the arena floor beneath the muzzle so it never spawns floating in mid-air. */
    static Vec3 groundedCenter(Vec3 muzzle, double radius) {
        Vec3 clamped = ZombossArena.clamp(muzzle, radius, radius, radius);
        return new Vec3(clamped.x, floorCenterY(radius), clamped.z);
    }

    /** Launches strictly horizontally along the arena floor even if the target is jumping or airborne. */
    static Vec3 launchVelocity(Vec3 forward) {
        double horizontal = Math.hypot(forward.x, forward.z);
        if (horizontal < 1.0E-5) return new Vec3(0, 0, SPEED);
        return new Vec3(forward.x / horizontal * SPEED, 0, forward.z / horizontal * SPEED);
    }

    Vec3 center() { return path.getLast(); }

    boolean intersects(AABB victim, double radius) {
        for (int i = 1; i < path.size(); i++) {
            if (sweepsSphere(victim, path.get(i - 1), path.get(i), radius)) return true;
        }
        return false;
    }

    boolean intersectsSphere(Vec3 otherCenter, double radiusA, double radiusB) {
        for (int i = 1; i < path.size(); i++) {
            if (spheresCollide(path.get(i - 1), path.get(i), radiusA, otherCenter, radiusB)) return true;
        }
        return false;
    }

    static boolean spheresCollide(Vec3 from, Vec3 to, double radiusA, Vec3 center, double radiusB) {
        Vec3 segment = to.subtract(from);
        double lengthSquared = segment.lengthSqr();
        double progress = lengthSquared == 0 ? 0 : Mth.clamp(center.subtract(from).dot(segment) / lengthSquared, 0, 1);
        double radius = radiusA + radiusB;
        return from.lerp(to, progress).distanceToSqr(center) <= radius * radius;
    }

    static ZombossBallMotion advance(Vec3 from, Vec3 velocity, double radius) {
        double floorY = floorCenterY(radius);
        boolean airborne = from.y > floorY + 1.0E-5;
        Vec3 start = airborne ? from : new Vec3(from.x, floorY, from.z);
        double stepVy = airborne ? (velocity.y - GRAVITY) : 0.0;
        Vec3 stepVel = new Vec3(velocity.x, stepVy, velocity.z);

        Vec3 intended = start.add(stepVel);
        Vec3 wall = ZombossArena.clamp(intended, radius, radius, radius);
        boolean bounceX = wall.x != intended.x;
        boolean hitFloor = intended.y <= floorY;
        boolean hitCeiling = !hitFloor && wall.y != intended.y;
        boolean stopY = wall.y != intended.y;
        boolean bounceZ = wall.z != intended.z;

        double nextVy = hitFloor ? 0.0 : (hitCeiling ? -GRAVITY : stepVy);
        Vec3 nextVelocity = new Vec3(bounceX ? -stepVel.x : stepVel.x, nextVy, bounceZ ? -stepVel.z : stepVel.z);

        if (!bounceX && !stopY && !bounceZ) {
            Vec3 end = hitFloor ? new Vec3(intended.x, floorY, intended.z) : intended;
            return new ZombossBallMotion(List.of(start, end), nextVelocity, false);
        }
        double[] crossings = {
            bounceX && stepVel.x != 0 ? (wall.x - start.x) / stepVel.x : 1,
            stopY && stepVel.y != 0 ? (wall.y - start.y) / stepVel.y : 1,
            bounceZ && stepVel.z != 0 ? (wall.z - start.z) / stepVel.z : 1
        };
        Arrays.sort(crossings);
        // Sweep out to each contact before reflecting. A chord from the start to the final position
        // alone would miss anything touched at the turning point.
        var path = new ArrayList<Vec3>(5);
        path.add(start);
        for (double time : crossings) {
            if (time > 0 && time < 1) path.add(ballPosition(start.add(stepVel.scale(time)), radius));
        }
        path.add(ballPosition(intended, radius));
        return new ZombossBallMotion(path, nextVelocity, bounceX || bounceZ);
    }

    private static Vec3 ballPosition(Vec3 intended, double radius) {
        Vec3 boundary = ZombossArena.clamp(intended, radius, radius, radius);
        return new Vec3(2 * boundary.x - intended.x, boundary.y, 2 * boundary.z - intended.z);
    }

    static boolean sweepsSphere(AABB victim, Vec3 from, Vec3 to, double radius) {
        double radiusSquared = radius * radius;
        if (victim.distanceToSqr(from) <= radiusSquared || victim.distanceToSqr(to) <= radiusSquared) return true;
        // Squared distance from a box is convex along the segment. Check its minimum, including corner grazes.
        double left = 0, right = 1;
        for (int i = 0; i < 12; i++) {
            double low = (2 * left + right) / 3, high = (left + 2 * right) / 3;
            if (victim.distanceToSqr(from.lerp(to, low)) <= victim.distanceToSqr(from.lerp(to, high))) right = high;
            else left = low;
        }
        return victim.distanceToSqr(from.lerp(to, (left + right) * .5)) <= radiusSquared;
    }

    static float weakenedStrength(float strength, float damage) {
        float residual = strength - Mth.clamp(damage * .06F, .10F, .34F);
        return residual <= .30F ? 0 : residual;
    }
}
