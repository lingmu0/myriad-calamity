package net.xuwu.myriadcalamity.world;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.PistonEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.config.MyriadConfig;

/** A per-dimension restoration journal, including blocks waiting in unloaded chunks. */
@EventBusSubscriber(modid = MyriadCalamity.ID)
public final class SteveTemporaryBlocks extends SavedData {
    private static final String LEGACY_FILE = "myriad_calamity_steve_blocks";
    // Suppress neighbor reactions while installing and restoring short-lived combat terrain.
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    private static final SavedDataType<SteveTemporaryBlocks> TYPE = new SavedDataType<>(
        Identifier.fromNamespaceAndPath(MyriadCalamity.ID, "steve_blocks"),
        level -> LegacySavedData.load(level, LEGACY_FILE, SteveTemporaryBlocks::load, SteveTemporaryBlocks::new),
        level -> CompoundTag.CODEC.xmap(SteveTemporaryBlocks::load, SteveTemporaryBlocks::save));
    private final Map<BlockPos, Placement> entries = new HashMap<>();

    record Placement(UUID owner, CompoundTag previous, CompoundTag placed, long expiresAt) {}

    public static boolean place(ServerLevel level, UUID owner, BlockPos pos, BlockState state, int lifetime) {
        if (!MyriadConfig.steveBlockPlacement() || !level.isInWorldBounds(pos)
                || !level.getWorldBorder().isWithinBounds(pos) || !level.hasChunkAt(pos)) return false;
        BlockState previous = level.getBlockState(pos);
        if (!canReplace(previous) || previous == state || !isTemporaryType(state)) return false;
        if (state.is(Blocks.WATER) && !canClutchWithWater(level, pos, previous)) return false;
        var journal = level.getDataStorage().computeIfAbsent(TYPE);
        if (journal.entries.containsKey(pos)) return false;
        int duration = state.is(Blocks.WATER) ? 3 : Math.max(1, lifetime);
        if (!level.setBlock(pos, state, FLAGS)) return false;
        journal.track(pos, new Placement(owner, NbtUtils.writeBlockState(previous), NbtUtils.writeBlockState(state),
            level.getGameTime() + duration));
        return true;
    }

    private static boolean canReplace(BlockState state) {
        return state.isAir() || state.is(Blocks.SHORT_GRASS) || state.is(Blocks.WATER)
            || state.is(Blocks.SNOW) && state.getValue(SnowLayerBlock.LAYERS) == 1;
    }

    private static boolean isTemporaryType(BlockState state) {
        return state.is(Blocks.COBBLESTONE) || state.is(Blocks.COBWEB) || state.is(Blocks.WATER);
    }

    private static boolean canClutchWithWater(ServerLevel level, BlockPos pos, BlockState previous) {
        // A fresh source has five ticks before its first fluid tick. Avoid prior scheduled ticks,
        // lava contact, and other sources that could use this water to regenerate a neighbor.
        if (!previous.isAir() || level.environmentAttributes().getValue(EnvironmentAttributes.WATER_EVAPORATES, pos)
                || level.getFluidTicks().hasScheduledTick(pos, Fluids.WATER)) return false;
        for (BlockPos nearby : BlockPos.betweenClosed(pos.offset(-2, -1, -2), pos.offset(2, 1, 2))) {
            if (!level.hasChunkAt(nearby) || !level.getFluidState(nearby).isEmpty()) return false;
        }
        return true;
    }

    public static void release(ServerLevel level, UUID owner) {
        var journal = existing(level);
        if (journal == null) return;
        journal.markReleased(owner);
        journal.restoreExpired(level);
    }

    private static SteveTemporaryBlocks existing(ServerLevel level) {
        return level.getDataStorage().get(TYPE);
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Pre event) {
        if (event.getLevel() instanceof ServerLevel level) {
            var journal = existing(level);
            if (journal != null) journal.restoreExpired(level);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BreakBlockEvent event) {
        if (event.getLevel() instanceof ServerLevel level) {
            var journal = existing(level);
            if (journal == null) return;
            Placement placement = journal.entries.get(event.getPos());
            if (placement != null && NbtUtils.writeBlockState(event.getState()).equals(placement.placed())
                    && restore(level, event.getPos(), placement)) {
                journal.forget(event.getPos());
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof ServerLevel level) {
            var journal = existing(level);
            if (journal == null || journal.entries.isEmpty()) return;
            if (event instanceof BlockEvent.EntityMultiPlaceEvent multi) {
                for (var snapshot : multi.getReplacedBlockSnapshots()) journal.forget(snapshot.getPos());
            } else {
                journal.forget(event.getPos());
            }
        }
    }

    @SubscribeEvent
    public static void onPiston(PistonEvent.Pre event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        var journal = existing(level);
        if (journal == null || journal.entries.isEmpty()) return;
        if (journal.entries.containsKey(event.getFaceOffsetPos())) {
            event.setCanceled(true);
            return;
        }
        var movement = event.getStructureHelper();
        if (movement == null || !movement.resolve()) return;
        Direction direction = movement.getPushDirection();
        if (movement.getToPush().stream().anyMatch(pos -> journal.entries.containsKey(pos)
                || journal.entries.containsKey(pos.relative(direction)))
                || movement.getToDestroy().stream().anyMatch(journal.entries::containsKey)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (event.getLevel() instanceof ServerLevel level) {
            var journal = existing(level);
            if (journal != null) event.getAffectedBlocks().removeIf(journal.entries::containsKey);
        }
    }

    boolean track(BlockPos pos, Placement placement) {
        if (entries.putIfAbsent(pos.immutable(), placement) != null) return false;
        setDirty();
        return true;
    }

    void markReleased(UUID owner) {
        entries.replaceAll((pos, entry) -> {
            if (!entry.owner().equals(owner) || entry.expiresAt() == Long.MIN_VALUE) return entry;
            setDirty();
            return new Placement(owner, entry.previous(), entry.placed(), Long.MIN_VALUE);
        });
    }

    void forget(BlockPos pos) {
        if (entries.remove(pos) != null) setDirty();
    }

    void expire(long time, Predicate<BlockPos> loaded, BiPredicate<BlockPos, Placement> restore) {
        if (entries.entrySet().removeIf(entry -> entry.getValue().expiresAt() <= time
                && loaded.test(entry.getKey()) && restore.test(entry.getKey(), entry.getValue()))) setDirty();
    }

    private void restoreExpired(ServerLevel level) {
        expire(level.getGameTime(), level::hasChunkAt, (pos, entry) -> restore(level, pos, entry));
    }

    /** A different block at the position belongs to the world now and is left alone. */
    static CompoundTag replacement(CompoundTag current, Placement entry) {
        return current.equals(entry.placed()) ? entry.previous() : current;
    }

    private static boolean restore(ServerLevel level, BlockPos pos, Placement entry) {
        BlockState current = level.getBlockState(pos);
        if (!isTemporaryType(current)) return true;
        CompoundTag encoded = NbtUtils.writeBlockState(current);
        CompoundTag saved = replacement(encoded, entry);
        if (saved == encoded) return true;
        BlockState replacement = NbtUtils.readBlockState(level.registryAccess().lookupOrThrow(Registries.BLOCK), saved);
        if (!canReplace(replacement)) return true;
        if (!replacement.canSurvive(level, pos)) replacement = Blocks.AIR.defaultBlockState();
        if (!level.setBlock(pos, replacement, FLAGS)) return false;
        if (!current.is(Blocks.WATER)) level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(current));
        return true;
    }

    static SteveTemporaryBlocks load(CompoundTag tag) {
        var journal = new SteveTemporaryBlocks();
        for (Tag value : tag.getListOrEmpty("Placements")) {
            if (!(value instanceof CompoundTag saved)) continue;
            UUID owner = saved.read("Owner", UUIDUtil.CODEC).orElse(null);
            var pos = saved.getLong("Pos");
            var previous = saved.getCompound("Previous");
            var placed = saved.getCompound("Placed");
            if (owner != null && pos.isPresent() && previous.isPresent() && placed.isPresent()) {
                journal.entries.put(BlockPos.of(pos.get()),
                    new Placement(owner, previous.get(), placed.get(), saved.getLongOr("Expires", 0L)));
            }
        }
        return journal;
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        ListTag placements = new ListTag();
        entries.forEach((pos, entry) -> {
            CompoundTag saved = new CompoundTag();
            saved.putLong("Pos", pos.asLong());
            saved.store("Owner", UUIDUtil.CODEC, entry.owner());
            saved.put("Previous", entry.previous());
            saved.put("Placed", entry.placed());
            saved.putLong("Expires", entry.expiresAt());
            placements.add(saved);
        });
        tag.put("Placements", placements);
        return tag;
    }
}
