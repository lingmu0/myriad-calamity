package net.xuwu.myriadcalamity.entity;

import net.minecraft.world.phys.Vec3;

/** Discrete projectile lead with movement first, then drag and gravity. */
public final class SteveBallistics {
    private SteveBallistics() {}

    public static Vec3 aim(Vec3 origin, Vec3 target, Vec3 targetVelocity, double speed,
                           double gravity, double drag, int maxTicks) {
        if (speed <= 0.0 || maxTicks < 1) return Vec3.ZERO;
        Vec3 offset = target.subtract(origin);
        Vec3 best = offset;
        double bestError = Double.POSITIVE_INFINITY;
        double previousTime = 0.0;
        boolean previousFast = true;
        // Search in flight order so a reachable target gets the flatter, faster solution.
        for (double time = 0.5; time <= maxTicks; time += 0.5) {
            Vec3 velocity = requiredVelocity(offset, targetVelocity, time, gravity, drag);
            double error = velocity.length() - speed;
            if (Math.abs(error) < bestError) {
                bestError = Math.abs(error);
                best = velocity;
            }
            if (error <= 0.0 && previousFast) {
                double left = previousTime;
                double right = time;
                for (int step = 0; step < 24; step++) {
                    double mid = (left + right) * 0.5;
                    if (requiredVelocity(offset, targetVelocity, mid, gravity, drag).lengthSqr() > speed * speed) {
                        left = mid;
                    } else {
                        right = mid;
                    }
                }
                return requiredVelocity(offset, targetVelocity, right, gravity, drag).normalize().scale(speed);
            }
            previousFast = error > 0.0;
            previousTime = time;
        }
        return best.normalize().scale(speed);
    }

    private static Vec3 requiredVelocity(Vec3 offset, Vec3 targetVelocity, double time, double gravity, double drag) {
        int wholeTicks = (int) time;
        double partialTick = time - wholeTicks;
        double velocitySum;
        double gravitySum;
        if (drag == 1.0) {
            velocitySum = time;
            gravitySum = wholeTicks * (wholeTicks - 1) * 0.5 + wholeTicks * partialTick;
        } else {
            double retained = Math.pow(drag, wholeTicks);
            velocitySum = (1.0 - retained) / (1.0 - drag) + partialTick * retained;
            gravitySum = (time - velocitySum) / (1.0 - drag);
        }
        return offset.add(targetVelocity.scale(time)).add(0.0, gravity * gravitySum, 0.0).scale(1.0 / velocitySum);
    }
}
