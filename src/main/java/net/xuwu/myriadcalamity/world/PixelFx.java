package net.xuwu.myriadcalamity.world;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.network.PixelFxNetwork;
import net.xuwu.myriadcalamity.network.PixelFxNetwork.PixelFxPacket;

public final class PixelFx {
    public static final int NATIVE = 0xFFFFFF;

    @FunctionalInterface
    public interface LocalSpawner {
        void spawn(Kind kind, Mode mode, Vec3 pos, Vec3 motion, float startScale, float endScale,
                   int duration, int rgb, boolean glow);
    }

    private static volatile LocalSpawner localSpawner;

    public enum Kind {
        EXPLOSION(0, "px_explosion", 12),
        SHOCKWAVE_RING(1, "px_shockwave_ring", 10),
        WARNING_RING(2, "px_warning_ring", 8),
        FIRE_BURST(3, "px_fire_burst", 8),
        ICE_SHATTER(4, "px_ice_shatter", 8),
        STEAM_CLASH(5, "px_steam_clash", 8),
        ELECTRIC_SPARK(6, "px_electric_spark", 8),
        PORTAL_RIFT(7, "px_portal_rift", 10),
        SMOKE_PUFF(8, "px_smoke_puff", 8),
        TOMBSTONE_RUNE(9, "px_tombstone_rune", 8);

        private static final Kind[] BY_ID = new Kind[values().length];

        static {
            for (Kind kind : values()) BY_ID[kind.id] = kind;
        }
        public final byte id;
        public final ResourceLocation texture;
        public final int frames;

        Kind(int id, String name, int frames) {
            this.id = (byte) id;
            this.texture = MyriadCalamity.id("textures/effect/pixelfx/" + name + ".png");
            this.frames = frames;
        }

        public static Kind byId(byte id) { return id >= 0 && id < BY_ID.length ? BY_ID[id] : null; }
    }

    public enum Mode {
        BILLBOARD, GROUND_RING, EXPANDING_RING, WALL_RIFT;

        private static final Mode[] BY_ID = values();

        public static Mode byId(byte id) { return id >= 0 && id < BY_ID.length ? BY_ID[id] : null; }
    }

    private PixelFx() {}

    public static void registerClient(LocalSpawner spawner) {
        localSpawner = spawner;
    }

    public static void spawnLocal(Kind kind, Mode mode, Vec3 pos, Vec3 motion, float startScale, float endScale,
                                  int duration, int rgb, boolean glow) {
        LocalSpawner spawner = localSpawner;
        if (spawner != null) {
            spawner.spawn(kind, mode, pos, motion, startScale, endScale, duration, rgb, glow);
        }
    }

    public static void handleClient(PixelFxPacket packet) {
        Kind kind = Kind.byId(packet.kind());
        Mode mode = Mode.byId(packet.mode());
        if (kind == null || mode == null) return;
        spawnLocal(kind, mode, new Vec3(packet.x(), packet.y(), packet.z()),
            new Vec3(packet.vx(), packet.vy(), packet.vz()), packet.startScale(), packet.endScale(),
            packet.durationTicks(), packet.rgb(), packet.additiveGlow());
    }

    public static void emit(ServerLevel level, Kind kind, Vec3 pos, Vec3 vel, float startScale, float endScale,
                            int duration, int rgb, boolean glow) {
        PixelFxNetwork.send(level,
            packet(kind, Mode.BILLBOARD, pos, vel, startScale, endScale, duration, rgb, glow));
    }

    public static void burst(ServerLevel level, Kind kind, Vec3 center, int count, double spreadXZ, double spreadY,
                             double speed, float minScale, float maxScale, int duration, int rgb, boolean glow) {
        if (count <= 0) return;
        var random = level.getRandom();
        for (int i = 0; i < count; i++) {
            Vec3 offset = new Vec3(random.nextDouble() * 2 - 1, random.nextDouble() * 2 - 1, random.nextDouble() * 2 - 1);
            Vec3 pos = center.add(offset.multiply(spreadXZ, spreadY, spreadXZ));
            Vec3 vel = new Vec3(offset.x, Math.abs(offset.y) * .7 + .3, offset.z).normalize().scale(speed);
            float scale = Mth.lerp(random.nextFloat(), minScale, maxScale);
            emit(level, kind, pos, vel, scale, scale * 1.25F, duration, rgb, glow);
        }
    }

    public static void groundRing(ServerLevel level, Kind kind, Vec3 center, float startRadius, float endRadius,
                                  int duration, int rgb, boolean glow) {
        Mode mode = endRadius > startRadius ? Mode.EXPANDING_RING : Mode.GROUND_RING;
        PixelFxNetwork.send(level,
            packet(kind, mode, center, Vec3.ZERO, startRadius, endRadius, duration, rgb, glow));
    }

    public static void wallRift(ServerLevel level, Vec3 pos, Vec3 normal, float scale, int duration) {
        PixelFxNetwork.send(level,
            packet(Kind.PORTAL_RIFT, Mode.WALL_RIFT, pos, normal, scale, scale * 1.15F, duration, NATIVE, true));
    }

    private static PixelFxPacket packet(Kind kind, Mode mode, Vec3 pos, Vec3 motion, float startScale, float endScale,
                                          int duration, int rgb, boolean glow) {
        return new PixelFxPacket(kind.id, (byte) mode.ordinal(), (float) pos.x, (float) pos.y, (float) pos.z,
            (float) motion.x, (float) motion.y, (float) motion.z, startScale, endScale, duration, rgb, glow);
    }
}
