package net.xuwu.myriadcalamity.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.xuwu.myriadcalamity.entity.ZombossTombstoneRules;
import net.xuwu.myriadcalamity.world.ZombossArena;

/** The base is deliberately low and leaves the upper, attackable marker unobstructed. */
public final class ZombossTombstoneBlock extends Block {
    private static final MapCodec<ZombossTombstoneBlock> CODEC = simpleCodec(ZombossTombstoneBlock::new);
    private static final VoxelShape BASE = box(1, 0, 1, 15, 16 * ZombossTombstoneRules.BASE_HEIGHT, 15);

    public ZombossTombstoneBlock(Properties properties) { super(properties); }

    @Override protected MapCodec<ZombossTombstoneBlock> codec() { return CODEC; }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return BASE; }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (ZombossArena.hasTombstoneBase(level, pos) && ZombossArena.hasSolidTombstoneSupport(level, pos)) {
            level.scheduleTick(pos, this, 40);
        } else {
            level.removeBlock(pos, false);
        }
    }
}
