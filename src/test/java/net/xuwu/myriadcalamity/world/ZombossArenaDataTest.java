package net.xuwu.myriadcalamity.world;

import java.util.Objects;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Return tickets and confinement remain valid across encounter interruption. */
public final class ZombossArenaDataTest {
    private static int checks;

    private static void check(boolean result, String description) {
        checks++;
        if (!result) throw new AssertionError(description);
    }

    public static void main(String[] args) {
        var data = new ZombossArenaData();
        data.built = true;
        UUID player = new UUID(11, 13), offlinePlayer = new UUID(17, 19);
        data.returns.put(player, new ZombossArenaData.ReturnPoint("minecraft:overworld", new Vec3(4.2, 64, -8.7), 15, -24));
        data.returns.put(offlinePlayer, new ZombossArenaData.ReturnPoint("minecraft:the_nether", new Vec3(-58, 32, 33), -90, 35));
        BlockPos base = new BlockPos(5, ZombossArena.FLOOR, -8);
        data.tombstoneBases.add(base);
        data.startVictoryExit(player, ZombossArena.VICTORY_EXIT_TICKS);
        CompoundTag saved = data.save();
        var loaded = ZombossArenaData.load(saved);
        check(loaded.built && loaded.boss == null, "Restart retains the physical room and clears the live encounter");
        check(loaded.victoryPlayer == null && loaded.victoryExitTicks == 0 && !loaded.inVictoryExit(player),
            "Restart clears the victory countdown while preserving the return ticket");
        check(loaded.returns.equals(data.returns), "Both online and offline challengers retain their original dimensions, coordinates and facing");
        check(loaded.tombstoneBases.equals(data.tombstoneBases), "After restart there is a position to remove for each leftover tombstone base");
        saved.putLongArray("TombstoneBases", new long[] {base.asLong(), base.above().asLong(), new BlockPos(200, ZombossArena.FLOOR, 0).asLong()});
        check(ZombossArenaData.load(saved).tombstoneBases.equals(data.tombstoneBases), "Cleanup can only remove positions on the arena floor");
        check(ZombossArena.canMineTombstone(true, true, true), "The challenger can mine the active tombstone normally, with either a hand or a tool");
        check(!ZombossArena.canMineTombstone(true, false, true) && !ZombossArena.canMineTombstone(true, true, false),
            "The mining exception is limited to tracked tombstone bases and preserves the room's block protection");

        var entries = saved.getListOrEmpty("Returns");
        var invalid = entries.getCompoundOrEmpty(0).copy();
        invalid.store("Player", UUIDUtil.CODEC, new UUID(23, 29));
        invalid.putDouble("Y", Double.NaN);
        entries.add(invalid);
        check(ZombossArenaData.load(saved).returns.equals(data.returns), "A corrupt return point cannot send a player to a non-finite coordinate");

        var room = ZombossArena.ROOM;
        check(ZombossArena.encloses(room), "Entities in contact with arena faces remain within the boundary");
        for (Vec3 shift : new Vec3[] {
                new Vec3(-.01, 0, 0), new Vec3(.01, 0, 0), new Vec3(0, -.01, 0), new Vec3(0, .01, 0),
                new Vec3(0, 0, -.01), new Vec3(0, 0, .01)}) {
            check(!ZombossArena.encloses(room.move(shift)), "A bounding box is rejected if it crosses the room boundary toward " + shift);
        }
        Vec3 clamped = ZombossArena.clamp(new Vec3(200, 200, -200), 2, 0, 5);
        check(ZombossArena.encloses(new AABB(clamped.x - 2, clamped.y, clamped.z - 2,
            clamped.x + 2, clamped.y + 5, clamped.z + 2)), "Confinement accounts for the full width and height of an entity");
        victoryExit(data, player, offlinePlayer);
        bossState();
        check(!ZombossArena.allowsCelestialOrb(ZombossArena.LEVEL),
            "Celestial Orb must be blocked inside Dr. Zomboss's arena dimension");
        check(ZombossArena.allowsCelestialOrb(ResourceKey.create(Registries.DIMENSION, Identifier.withDefaultNamespace("overworld"))),
            "Celestial Orb remains usable in normal dimensions");
        System.out.println("ZombossArenaDataTest: " + checks + " checks passed");
    }

    private static void bossState() {
        // Each row enumerates removed/invalidState as (false,false), (false,true), (true,false), (true,true).
        String v = "victory", i = "interrupted";
        String[][] expected = {
            {null, i, i, i}, {v, v, v, v}, {null, null, v, v}, {null, null, v, v},
            {v, v, v, v}, {v, v, v, v}, {v, v, v, v}, {v, v, v, v}
        };
        for (int flags = 0; flags < 32; flags++) {
            String actual = ZombossArena.resolveBossState((flags & 16) != 0, (flags & 8) != 0, (flags & 4) != 0,
                (flags & 2) != 0, (flags & 1) != 0);
            check(Objects.equals(actual, expected[flags >> 2][flags & 3]), "Boss outcome for flag combination " + flags);
        }
    }

    private static void victoryExit(ZombossArenaData data, UUID victor, UUID other) {
        var returnPoints = java.util.Map.copyOf(data.returns);
        check(ZombossArena.VICTORY_EXIT_TICKS == 400, "Victory stays in the arena for 20 seconds at 20 TPS");
        check(ZombossArena.victoryCountdownSeconds(400) == 20, "The victory countdown starts at 20 seconds");
        check(ZombossArena.victoryCountdownSeconds(381) == 20, "A partial second rounds up before the first update");
        check(ZombossArena.victoryCountdownSeconds(380) == 19, "The first full second elapsed reduces the countdown to 19");
        check(ZombossArena.victoryCountdownSeconds(20) == 1, "The last full second displays as one");
        check(ZombossArena.victoryCountdownSeconds(1) == 1, "The final tick still displays as one second");
        check(data.inVictoryExit(victor) && !data.inVictoryExit(other) && !data.inVictoryExit(null),
            "Only the victor receives the grace period");
        for (int tick = 1; tick < ZombossArena.VICTORY_EXIT_TICKS; tick++) {
            check(!data.tickVictoryExit() && data.inVictoryExit(victor), "Victory exit remains active on tick " + tick);
        }
        check(data.victoryExitTicks == 1 && data.tickVictoryExit(), "The countdown expires on tick 400");
        check(!data.inVictoryExit(victor) && !data.tickVictoryExit() && data.victoryExitTicks == 0,
            "Expiry triggers exactly once and the countdown stops at zero");

        data.startVictoryExit(victor, ZombossArena.VICTORY_EXIT_TICKS);
        data.tickVictoryExit();
        data.clearVictoryExit();
        check(data.victoryPlayer == null && data.victoryExitTicks == 0 && !data.tickVictoryExit(),
            "Using the Challenge Letter clears the pending automatic exit");
        check(data.returns.equals(returnPoints), "Expiry and early cancellation preserve the return points for teleportation");

        data.startVictoryExit(other, -5);
        check(data.victoryExitTicks == 0 && !data.inVictoryExit(other) && !data.tickVictoryExit(),
            "A negative duration starts no active countdown");
    }
}
