package net.xuwu.myriadcalamity.entity;

import java.util.List;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.world.ZombossArena;

/** Exercises motion and contact without starting a game or loading a world. */
public final class ZombossProjectileTest {
    private static int checks;

    private static void check(boolean result, String description) {
        checks++;
        if (!result) throw new AssertionError(description);
    }

    private static boolean near(double actual, double expected) { return Math.abs(actual - expected) < 1.0E-5; }

    private static void rvFlight() {
        double floor = ZombossArena.FLOOR;
        double north = ZombossArena.MIN_Z;
        check(ZombossRvMotion.spawn(new Vec3(-40, floor, 0)).x == ZombossArena.MIN_X + 3
            && ZombossRvMotion.spawn(new Vec3(40, floor, 0)).x == ZombossArena.MAX_X - 3,
            "The RV launch point keeps three blocks of clearance from both sides");
        for (Vec3 aim : new Vec3[] {new Vec3(0, floor, 0), new Vec3(-17.9, floor, north + 2.1), new Vec3(17.9, floor, 13.9)}) {
            Vec3 pos = ZombossRvMotion.spawn(aim);
            Vec3 velocity = ZombossRvMotion.launchVelocity(pos, aim);
            check(pos.z == north - 5.5 && pos.y == floor + 8.5 && !ZombossRvMotion.insideRoom(pos), "The RV starts beyond the north wall");
            check(velocity.z > 0 && velocity.y > 0, "The RV initially travels up and toward the arena");
            boolean entered = false;
            boolean partlyInside = false;
            int breaches = 0;
            for (int tick = 1; tick <= ZombossRvMotion.FLIGHT_TICKS; tick++) {
                var step = ZombossRvMotion.advance(pos, velocity, entered);
                Vec3 next = step.position();
                Vec3 crossing = ZombossRvMotion.northWallCrossing(pos, next);
                if (crossing != null) {
                    breaches++;
                    check(crossing.z == north && crossing.y > floor && crossing.y + ZombossProjectile.RV_HEIGHT < ZombossArena.CEILING,
                        "The wall breach is located at the exact north face, inside the room height");
                }
                entered |= ZombossRvMotion.insideRoom(next);
                partlyInside |= entered && next.z < north + ZombossProjectile.RV_WIDTH * .5;
                check(step.impact() == (tick == ZombossRvMotion.FLIGHT_TICKS), "The RV survives entry and impacts on schedule");
                check(next.y + ZombossProjectile.RV_HEIGHT < ZombossArena.CEILING, "The launch arc clears the ceiling");
                pos = next;
                velocity = velocity.add(0, -ZombossRvMotion.GRAVITY, 0);
            }
            check(entered && breaches == 1 && partlyInside, "The RV enters in one sweep without clipping its motion at the north face");
            check(pos.y == floor && pos.distanceToSqr(aim) < 1.0E-10, "The clear flight ends at the aimed floor position");
        }
        var outside = ZombossRvMotion.advance(new Vec3(0, ZombossArena.CEILING - 3, north - 5), new Vec3(0, 1, 1), false);
        check(!outside.impact(), "The ceiling does not affect the RV while outside");
        var ground = ZombossRvMotion.advance(new Vec3(0, floor + .25, north - 5), new Vec3(0, -1, 1), false);
        check(ground.impact() && ground.position().equals(new Vec3(0, floor, north - 4.75)),
            "Ground contact stops even an RV that has yet to enter");
        var roof = ZombossRvMotion.advance(new Vec3(0, ZombossArena.CEILING - 3, 0), new Vec3(1, 1, 0), true);
        check(roof.impact() && roof.position().equals(new Vec3(.5, ZombossArena.CEILING - ZombossProjectile.RV_HEIGHT, 0)),
            "The RV stops at the first point of ceiling contact");
        var exit = ZombossRvMotion.advance(new Vec3(0, floor + 1, north + 2), new Vec3(0, 0, -.5), true);
        check(exit.impact() && near(exit.position().z, north + ZombossProjectile.RV_WIDTH * .5), "The north wall stops outward flight");
    }

    public static void main(String[] args) {
        rvFlight();
        sphereCollisions();
        double radius = 2;
        double floor = ZombossArena.FLOOR + radius;
        Vec3 grounded = new Vec3(0, floor, 0);
        Vec3 rollVel = new Vec3(.35, 0, .48);
        var straight = ZombossBallMotion.advance(grounded, rollVel, radius);
        check(straight.center().equals(grounded.add(rollVel)), "Open-room rolling follows the horizontal launch vector on the floor");
        check(!straight.bounced() && straight.velocity().equals(rollVel), "Floor rolling never steers toward a moving target");

        Vec3 highMuzzle = new Vec3(1.5, ZombossArena.FLOOR + 7.5, -2.0);
        Vec3 launchCenter = ZombossBallMotion.groundedCenter(highMuzzle, radius);
        check(near(launchCenter.y, floor), "Elemental spheres always spawn grounded on the arena floor");
        Vec3 upAimVel = ZombossBallMotion.launchVelocity(new Vec3(3.0, 4.0, 4.0));
        check(near(upAimVel.y, 0.0) && near(upAimVel.length(), ZombossBallMotion.SPEED),
            "Upward aim still launches strictly horizontally along the floor");

        double east = ZombossArena.MAX_X - radius;
        double south = ZombossArena.MAX_Z - radius;
        var corner = ZombossBallMotion.advance(new Vec3(east - .2, floor, south - .3), new Vec3(.5, 0, .4), radius);
        check(corner.bounced() && corner.velocity().equals(new Vec3(-.5, 0, -.4)), "Each wall reflects only its normal component");
        check(near(corner.center().x, east - .3) && near(corner.center().y, floor) && near(corner.center().z, south - .1),
            "Reflection consumes the rest of the tick inside the room while staying grounded");

        var offEast = ZombossBallMotion.advance(new Vec3(east - .35, floor, 0), new Vec3(.7, 0, 0), radius);
        AABB nearWall = new AABB(east + radius - .1, floor - .5, -.1, east + radius, floor + .5, .1);
        check(offEast.intersects(nearWall, radius), "The incoming leg of the bounce can hit a target near the wall");
        check(!ZombossBallMotion.sweepsSphere(nearWall, offEast.path().getFirst(), offEast.center(), radius),
            "Checking just the positions before and after a bounce would miss the wall contact");

        Vec3 airborneVel = new Vec3(.35, -.22, .48);
        var land = ZombossBallMotion.advance(new Vec3(0, floor + .1, 0), airborneVel, radius);
        check(near(land.center().y, floor) && land.velocity().equals(new Vec3(airborneVel.x, 0, airborneVel.z)) && !land.bounced(),
            "An airborne sphere settles at its radius above the floor, retaining its horizontal momentum");
        double ceiling = ZombossArena.CEILING - radius;
        var roof = ZombossBallMotion.advance(new Vec3(0, ceiling - .1, 0), new Vec3(.3, .5, .1), radius);
        check(near(roof.center().y, ceiling) && roof.velocity().y < 0,
            "Ceiling contact immediately drops the sphere downward instead of rolling along the ceiling");
        Vec3 fallingPos = roof.center();
        Vec3 fallingVel = roof.velocity();
        for (int t = 0; t < 40; t++) {
            var next = ZombossBallMotion.advance(fallingPos, fallingVel, radius);
            fallingPos = next.center();
            fallingVel = next.velocity();
        }
        check(near(fallingPos.y, floor) && near(fallingVel.y, 0.0),
            "Any airborne sphere falls under gravity onto the arena floor and never rolls in mid-air");

        AABB target = new AABB(-.05, -.05, -.05, .05, .05, .05);
        check(ZombossBallMotion.sweepsSphere(target, new Vec3(-2, .5, 0), new Vec3(2, .5, 0), 1), "A fast sphere cannot skip through a target");
        check(!ZombossBallMotion.sweepsSphere(target, new Vec3(-2, .9, .9), new Vec3(2, .9, .9), 1),
            "An empty corner of the search box is outside the sphere");

        float strength = ZombossBallMotion.weakenedStrength(1, 2.5F);
        check(near(strength, .85), "A landed snowball immediately reduces the size and damage multiplier");
        for (int i = 0; i < 4; i++) strength = ZombossBallMotion.weakenedStrength(strength, 2.5F);
        check(strength == 0, "Repeated opposing elemental hits can dispel a fresh sphere");

        System.out.println("ZombossProjectileTest: " + checks + " checks passed");
    }

    private static void sphereCollisions() {
        Vec3 start = new Vec3(-10, 0, 0), end = new Vec3(10, 0, 0);
        check(ZombossBallMotion.spheresCollide(Vec3.ZERO, Vec3.ZERO, 1, new Vec3(2, 0, 0), 1),
            "Stationary spheres collide when their surfaces touch");
        check(ZombossBallMotion.spheresCollide(start, end, 1, Vec3.ZERO, 1),
            "A fast sphere collides even when neither endpoint overlaps");
        check(!ZombossBallMotion.spheresCollide(start, end, 1, new Vec3(0, 2.01, 0), 1),
            "A sideways near miss remains outside the combined radii");
        check(!ZombossBallMotion.spheresCollide(start, end, 1, new Vec3(12.01, 0, 0), 1),
            "The sweep stops at the endpoint");
        Vec3 turn = new Vec3(0, 0, 4);
        var bounced = new ZombossBallMotion(List.of(start, turn, end), end.subtract(turn), true);
        check(bounced.intersectsSphere(turn, .3, .3) && !ZombossBallMotion.spheresCollide(start, end, .3, turn, .3),
            "The reflected sweep includes intermediate wall contacts");
        check(bounced.intersectsSphere(turn.lerp(end, .5), .3, .3), "A collision after the bounce is included");
        check(!bounced.intersectsSphere(Vec3.ZERO, .3, .3), "A point on the direct chord can miss both reflected segments");
    }
}
