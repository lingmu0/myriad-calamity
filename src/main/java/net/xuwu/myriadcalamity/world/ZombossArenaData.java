package net.xuwu.myriadcalamity.world;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.entity.Zomboss;

/** Return tickets persist so an interrupted encounter can safely send its challenger home. */
final class ZombossArenaData extends SavedData {
    private static final SavedDataType<ZombossArenaData> TYPE = new SavedDataType<>(
        Identifier.fromNamespaceAndPath(MyriadCalamity.ID, "zomboss_arena"),
        level -> LegacySavedData.load(level, "myriad_calamity_zomboss_arena", ZombossArenaData::load, ZombossArenaData::new),
        level -> CompoundTag.CODEC.xmap(ZombossArenaData::load, ZombossArenaData::save));

    record ReturnPoint(String dimension, Vec3 position, float yaw, float pitch) {}

    boolean built;
    // Combat is transient. After a restart, persisted summons are rejected and players return home.
    Zomboss boss;
    transient UUID victoryPlayer;
    transient int victoryExitTicks;
    final Map<UUID, ReturnPoint> returns = new HashMap<>();
    final Set<BlockPos> tombstoneBases = new HashSet<>();

    boolean inVictoryExit(UUID player) {
        return victoryExitTicks > 0 && player != null && player.equals(victoryPlayer);
    }

    void startVictoryExit(UUID player, int ticks) {
        victoryPlayer = player;
        victoryExitTicks = Math.max(0, ticks);
    }

    void clearVictoryExit() {
        victoryPlayer = null;
        victoryExitTicks = 0;
    }

    boolean tickVictoryExit() {
        return victoryExitTicks > 0 && --victoryExitTicks == 0;
    }

    static ZombossArenaData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    static ZombossArenaData load(CompoundTag tag) {
        ZombossArenaData data = new ZombossArenaData();
        data.built = tag.getBooleanOr("Built", false);
        for (long packed : tag.getLongArray("TombstoneBases").orElse(new long[0])) {
            BlockPos pos = BlockPos.of(packed);
            if (ZombossArena.tombstoneSite(pos)) data.tombstoneBases.add(pos);
        }
        for (Tag value : tag.getListOrEmpty("Returns")) {
            if (!(value instanceof CompoundTag entry)) continue;
            UUID playerId = entry.read("Player", UUIDUtil.CODEC).orElse(null);
            if (playerId == null) continue;
            Vec3 point = new Vec3(entry.getDoubleOr("X", 0.0), entry.getDoubleOr("Y", 0.0), entry.getDoubleOr("Z", 0.0));
            if (!Double.isFinite(point.x) || !Double.isFinite(point.y) || !Double.isFinite(point.z)) continue;
            float yaw = entry.getFloatOr("Yaw", 0F), pitch = entry.getFloatOr("Pitch", 0F);
            data.returns.put(playerId, new ReturnPoint(entry.getStringOr("Dimension", ""), point,
                Float.isFinite(yaw) ? yaw : 0, Float.isFinite(pitch) ? pitch : 0));
        }
        return data;
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("Built", built);
        tag.putLongArray("TombstoneBases", tombstoneBases.stream().mapToLong(BlockPos::asLong).toArray());
        ListTag list = new ListTag();
        returns.forEach((id, point) -> {
            CompoundTag entry = new CompoundTag();
            entry.store("Player", UUIDUtil.CODEC, id);
            entry.putString("Dimension", point.dimension());
            entry.putDouble("X", point.position().x);
            entry.putDouble("Y", point.position().y);
            entry.putDouble("Z", point.position().z);
            entry.putFloat("Yaw", point.yaw());
            entry.putFloat("Pitch", point.pitch());
            list.add(entry);
        });
        tag.put("Returns", list);
        return tag;
    }
}
