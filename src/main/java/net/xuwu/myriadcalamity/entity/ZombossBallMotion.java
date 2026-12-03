package net.xuwu.myriadcalamity.entity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.world.ZombossArena;

/** A sphere's path through one tick, including any reflections before the tick ends. */
record ZombossBallMotion(List<Vec3> path, Vec3 velocity, boolean bounced) {
    static final double SPEED = .78;

    static Vec3 launchVelocity(Vec3 forward) { return forward.scale(SPEED); }

    Vec3 center() { return path.get(path.size() - 1); }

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

    static boolean spheresCollide(Vec3 aFrom, Vec3 aTo, double radiusA, Vec3 bCenter, double radiusB) {
        Vec3 travel = aTo.subtract(aFrom);
        double lengthSquared = travel.lengthSqr();
        double progress = lengthSquared == 0 ? 0
            : Mth.clamp(bCenter.subtract(aFrom).dot(travel) / lengthSquared, 0, 1);
        double reach = radiusA + radiusB;
        return bCenter.distanceToSqr(aFrom.add(travel.scale(progress))) <= reach * reach;
    }

    static ZombossBallMotion advance(Vec3 from, Vec3 velocity, double radius) {
        Vec3 intended = from.add(velocity);
        Vec3 wall = ZombossArena.clamp(intended, radius, radius, radius);
        boolean bounceX = wall.x != intended.x, stopY = wall.y != intended.y, bounceZ = wall.z != intended.z;
        if (!bounceX && !stopY && !bounceZ) return new ZombossBallMotion(List.of(from, intended), velocity, false);
        double[] crossings = {
            bounceX ? (wall.x - from.x) / velocity.x : 1,
            stopY ? (wall.y - from.y) / velocity.y : 1,
            bounceZ ? (wall.z - from.z) / velocity.z : 1
        };
        Arrays.sort(crossings);
        // Sweep out to each contact before reflecting. A chord from the start to the final position
        // alone would miss anything touched at the turning point.
        var path = new ArrayList<Vec3>(5);
        path.add(from);
        for (double time : crossings) {
            if (time > 0 && time < 1) path.add(ballPosition(from.add(velocity.scale(time)), radius));
        }
        path.add(ballPosition(intended, radius));
        Vec3 nextVelocity = new Vec3(bounceX ? -velocity.x : velocity.x, stopY ? 0 : velocity.y,
            bounceZ ? -velocity.z : velocity.z);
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
