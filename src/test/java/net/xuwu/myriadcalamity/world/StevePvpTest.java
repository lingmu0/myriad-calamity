package net.xuwu.myriadcalamity.world;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.entity.SteveBallistics;
import net.xuwu.myriadcalamity.entity.SteveJoinAnnouncementTest;
import net.xuwu.myriadcalamity.entity.StevePvpBrain;
import net.xuwu.myriadcalamity.item.LanBroadcastTest;
import net.xuwu.myriadcalamity.entity.StevePvpBrain.Move;
import net.xuwu.myriadcalamity.entity.StevePvpBrain.Situation;

public final class StevePvpTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        checks++;
    }

    private static final class Opening {
        double range = 3.0;
        double height;
        double health = 1.0;
        boolean blocking, arrow, rush, trapped, falling, rod, pearl, wind, bow, heal, web;
        boolean visible = true, attackReady = true, shieldReady = true;

        Move choose() {
            return StevePvpBrain.choose(new Situation(range, height, health, blocking, arrow, rush, trapped,
                falling, visible, attackReady, shieldReady, rod, pearl, wind, bow, heal, web));
        }
    }

    private static void tactics() {
        Opening melee = new Opening();
        check(melee.choose() == Move.MELEE, "A close, exposed opponent gets a sword attack");
        melee.blocking = true;
        check(melee.choose() == Move.AXE, "A raised shield triggers an axe swap");
        melee.blocking = false;
        melee.rush = true;
        melee.attackReady = false;
        check(melee.choose() == Move.SHIELD, "A melee opener during recovery triggers the shield");
        melee.shieldReady = false;
        check(melee.choose() == Move.MELEE, "A disabled shield cannot be raised");

        Opening mid = new Opening();
        mid.range = 10;
        mid.rod = mid.bow = true;
        check(mid.choose() == Move.ROD, "Cast a rod inside its pull-combo range");
        mid.rod = false;
        check(mid.choose() == Move.BOW, "Draw the bow when the rod is unavailable");
        mid.arrow = true;
        check(mid.choose() == Move.SHIELD, "Incoming arrow preempts a ranged attack");
        mid.arrow = false;
        mid.range = 4;
        check(mid.choose() == Move.CHASE, "Bow is unsuitable when the opponent closes in");
        mid.range = 6;
        mid.wind = true;
        check(mid.choose() == Move.WIND_SMASH, "Launch the mace combo inside air-steering range");
        mid.web = true;
        check(mid.choose() == Move.WEB, "An exposed target can be caught in a tactical web");
        mid.visible = false;
        check(mid.choose() == Move.CHASE, "Obstructed sight prevents web or aim tactics");

        Opening distant = new Opening();
        distant.range = 20;
        distant.pearl = true;
        check(distant.choose() == Move.PEARL_APPROACH, "Pearl after a kiting player");
        distant.range = 8;
        distant.height = 5;
        check(distant.choose() == Move.PEARL_APPROACH, "Pearl toward high ground");
        distant.trapped = true;
        check(distant.choose() == Move.PEARL_ESCAPE, "Escape a trap before attacking");
        distant.trapped = false;
        distant.falling = true;
        check(distant.choose() == Move.PEARL_ESCAPE, "Escape a dangerous fall with a pearl");
        distant.falling = false;
        distant.health = 0.23;
        distant.heal = true;
        check(distant.choose() == Move.HEAL, "Heal in space at low health");
        distant.range = 3;
        check(distant.choose() == Move.PEARL_ESCAPE, "Make space for healing under melee pressure");

        check(StevePvpBrain.isCritical(false, -0.09) && !StevePvpBrain.isCritical(true, -0.30)
            && !StevePvpBrain.isCritical(false, 0.18) && !StevePvpBrain.isCritical(false, -0.08),
            "A jump crit only connects on the downward arc");
        check(StevePvpBrain.smashDamage(2.0F) < StevePvpBrain.smashDamage(6.0F)
            && StevePvpBrain.smashDamage(6.0F) < StevePvpBrain.smashDamage(20.0F)
            && StevePvpBrain.smashDamage(120.0F) == 30.0F, "Mace damage rises with fall height and caps at 30");
        check(StevePvpBrain.shouldClutch(5.0F, false, 1.0)
            && !StevePvpBrain.shouldClutch(5.0F, true, 1.0)
            && !StevePvpBrain.shouldClutch(4.5F, false, 1.0)
            && !StevePvpBrain.shouldClutch(7.0F, false, 8.0),
            "Clutch only near landing on a dangerous fall after a missed smash");
    }

    private static void ballistics() {
        hits(new Vec3(20, 0, 0), Vec3.ZERO, 3.0, 0.05, 0.99);
        hits(new Vec3(34, 2, 0), new Vec3(0.10, -0.15, 0.23), 3.0, 0.05, 0.99);
        hits(new Vec3(-12, 5, 8), new Vec3(-0.18, 0.18, -0.21), 3.0, 0.05, 0.99);
        hits(new Vec3(11, 2, -5), new Vec3(0.12, -0.24, 0.11), 1.5, 0.03, 1.0);
        Vec3 unreachable = SteveBallistics.aim(Vec3.ZERO, new Vec3(300, 70, 100), Vec3.ZERO, 3, .05, .99, 24);
        check(Math.abs(unreachable.length() - 3.0) < 1.0e-7, "An unreachable shot falls back to a valid launch velocity");
    }

    private static void hits(Vec3 target, Vec3 targetVelocity, double speed, double gravity, double drag) {
        Vec3 position = new Vec3(-0.5, 1.4, 0.25);
        Vec3 velocity = SteveBallistics.aim(position, target, targetVelocity, speed, gravity, drag, 50);
        check(Math.abs(velocity.length() - speed) < 1.0e-8, "The lead solver maintains launch speed");
        double closest = Double.POSITIVE_INFINITY;
        for (int tick = 0; tick < 50; tick++) {
            Vec3 relative = position.subtract(target);
            Vec3 step = velocity.subtract(targetVelocity);
            double fraction = Math.max(0.0, Math.min(1.0, -relative.dot(step) / step.lengthSqr()));
            closest = Math.min(closest, relative.add(step.scale(fraction)).length());
            target = target.add(targetVelocity);
            position = position.add(velocity);
            velocity = velocity.scale(drag).add(0, -gravity, 0);
        }
        check(closest < 1.0e-5, "Discrete projectile intersects the moving target, separation was " + closest);
    }

    private static void temporaryTerrain() {
        SteveTemporaryBlocks journal = new SteveTemporaryBlocks();
        UUID steve = new UUID(0, 1);
        UUID other = new UUID(0, 2);
        BlockPos bridge = new BlockPos(2, 50, -3);
        BlockPos web = bridge.east();
        BlockPos bucket = web.east();
        CompoundTag air = state("air");
        CompoundTag cobble = state("cobblestone");
        CompoundTag water = state("water");
        CompoundTag snow = state("snow");
        CompoundTag layers = new CompoundTag();
        layers.putString("layers", "1");
        snow.put("Properties", layers);
        CompoundTag trap = state("cobweb");
        CompoundTag chest = state("chest");

        var bridgeEntry = new SteveTemporaryBlocks.Placement(steve, water, cobble, 320);
        check(journal.track(bridge, bridgeEntry), "The first placement captures the exact original block");
        check(!journal.track(bridge, new SteveTemporaryBlocks.Placement(other, air, cobble, 500)),
            "Overlapping tactics cannot steal the restoration record or replace its original");
        check(journal.track(web, new SteveTemporaryBlocks.Placement(other, snow, trap, 100))
                && journal.track(bucket, new SteveTemporaryBlocks.Placement(steve, air, water, 3)),
            "Cobweb and clutch water are both journaled");
        SteveTemporaryBlocks recovered = SteveTemporaryBlocks.load(
            journal.save(new CompoundTag(), RegistryAccess.EMPTY).copy(), RegistryAccess.EMPTY);
        Map<BlockPos, CompoundTag> world = new HashMap<>(Map.of(bridge, cobble, web, chest, bucket, water));
        java.util.function.BiPredicate<BlockPos, SteveTemporaryBlocks.Placement> restore = (pos, entry) -> {
            world.computeIfPresent(pos, (ignored, current) -> SteveTemporaryBlocks.replacement(current, entry));
            return true;
        };
        recovered.expire(2, pos -> true, restore);
        check(world.get(bucket).equals(water), "The water remains during the three-tick clutch");
        recovered.expire(3, pos -> true, restore);
        check(world.get(bucket).equals(air), "The clutch restores the location on the third tick");
        recovered.markReleased(steve);
        recovered.expire(4, pos -> !pos.equals(bridge), restore);
        check(world.get(bridge).equals(cobble), "An unloaded chunk keeps its restoration record pending");
        recovered.expire(5, pos -> true, restore);
        check(world.get(bridge).equals(water) && world.get(web).equals(chest),
            "Death cleanup restores Steve's bridge immediately on load and preserves other owners' terrain");
        check(SteveTemporaryBlocks.replacement(trap, new SteveTemporaryBlocks.Placement(other, snow, trap, 100)).equals(snow),
            "A timed-out web restores the exact properties of its covered block");
        recovered.expire(100, pos -> true, restore);
        check(world.get(web).equals(chest)
                && recovered.save(new CompoundTag(), RegistryAccess.EMPTY).getList("Placements", Tag.TAG_COMPOUND).isEmpty(),
            "Expiration preserves a replacement made by the player and clears the journal");
    }

    private static CompoundTag state(String name) {
        CompoundTag tag = new CompoundTag();
        tag.putString("Name", "minecraft:" + name);
        return tag;
    }

    public static void main(String[] args) throws IOException {
        tactics();
        ballistics();
        temporaryTerrain();
        LanBroadcastTest.run();
        SteveJoinAnnouncementTest.run();
        System.out.println("StevePvpTest: " + checks + " checks passed");
    }
}
