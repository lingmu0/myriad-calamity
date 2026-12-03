package net.xuwu.myriadcalamity.item;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.MyriadCalamity;

public final class LanBroadcastItemTest {
    public static void verify() {
        check(MyriadCalamity.LAN_BROADCAST.getId().toString().equals("myriad_calamity:lan_broadcast"), "The deferred item has the namespaced ID");
        for (Difficulty difficulty : Difficulty.values()) {
            check(LanBroadcastItem.canSummon(difficulty) == (difficulty != Difficulty.PEACEFUL), "Only Peaceful blocks the summon");
        }

        Vec3 player = new Vec3(0.5, 64.0, 0.5);
        BlockPos origin = LanBroadcastItem.ahead(player, 0.0F, 6.0);
        BlockPos fallback = LanBroadcastItem.ahead(player, 0.0F, 2.0);
        check(origin.equals(new BlockPos(0, 64, 6)) && fallback.equals(new BlockPos(0, 64, 2)),
            "Air use projects six blocks forward and starts its fallback two blocks from the player");
        check(LanBroadcastItem.ahead(player, 90.0F, 6.0).equals(new BlockPos(-6, 64, 0)), "Spawn projection follows the player's yaw");
        check(LanBroadcastItem.findSpawnSpot(origin, fallback, pos -> true).orElseThrow().equals(origin), "A clear origin is preferred");
        BlockPos raised = origin.above();
        check(LanBroadcastItem.findSpawnSpot(origin, fallback, pos -> pos.equals(raised) || pos.equals(fallback)).orElseThrow().equals(raised),
            "Find ground a block up in the preferred area when the origin is obstructed");
        check(LanBroadcastItem.findSpawnSpot(origin, fallback, fallback::equals).orElseThrow().equals(fallback),
            "An unsafe preferred area falls back near the player");
        check(LanBroadcastItem.findSpawnSpot(origin, fallback, pos -> false).isEmpty(), "No candidate is returned when all space is unsafe");

        BlockState stone = Blocks.STONE.defaultBlockState();
        check(LanBroadcastItem.hasSafeBlocks(blocks(Map.of(origin.below(), stone)), EntityType.ZOMBIE, origin), "Solid ground can support the boss");
        check(!LanBroadcastItem.hasSafeBlocks(blocks(Map.of()), EntityType.ZOMBIE, origin), "Missing ground fails the support check");
        check(!LanBroadcastItem.hasSafeBlocks(blocks(Map.of(origin.below(), Blocks.MAGMA_BLOCK.defaultBlockState())), EntityType.ZOMBIE, origin),
            "Magma cannot serve as safe ground");
        check(!LanBroadcastItem.hasSafeBlocks(blocks(Map.of(origin.below(), stone, origin.above(), Blocks.POWDER_SNOW.defaultBlockState())),
                EntityType.ZOMBIE, origin), "A hazard at head height blocks the summon");
        System.out.println("LanBroadcastItemTest: registry, difficulty and spawn checks passed");
    }

    private static BlockGetter blocks(Map<BlockPos, BlockState> states) {
        return new BlockGetter() {
            @Override public BlockEntity getBlockEntity(BlockPos pos) { return null; }
            @Override public BlockState getBlockState(BlockPos pos) { return states.getOrDefault(pos, Blocks.AIR.defaultBlockState()); }
            @Override public FluidState getFluidState(BlockPos pos) { return getBlockState(pos).getFluidState(); }
            @Override public int getHeight() { return 256; }
            @Override public int getMinBuildHeight() { return 0; }
        };
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
