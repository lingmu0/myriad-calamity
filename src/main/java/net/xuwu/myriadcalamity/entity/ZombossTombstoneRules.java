package net.xuwu.myriadcalamity.entity;

import net.minecraft.world.phys.Vec3;

public final class ZombossTombstoneRules {
    public static final int DEFAULT_LIMIT = 6;
    public static final float HEALTH = 80;
    public static final float MARKER_WIDTH = .88F, MARKER_HEIGHT = 1.7F;
    public static final double BASE_HEIGHT = .5, RADIUS = 7.5;

    private ZombossTombstoneRules() {}

    public enum Kind {
        WARDING("warding", 0x58AFF4), HEALING("healing", 0x57D591), FURY("fury", 0xF46444);

        public final String key;
        public final int color;

        Kind(String key, int color) {
            this.key = key;
            this.color = color;
        }
    }

    record Aura(Vec3 center, Kind kind) {}

    public record Effects(int warding, int healing, int fury) {
        public float incoming() { return (float) Math.pow(.8, warding); }
        public float healPerPulse() { return 1.25F * healing; }
        public float outgoing() { return 1 + .25F * fury; }
    }

    static Effects at(Vec3 target, Iterable<Aura> auras) {
        int warding = 0, healing = 0, fury = 0;
        for (Aura aura : auras) {
            if (aura.center.distanceToSqr(target) > RADIUS * RADIUS) continue;
            switch (aura.kind) {
                case WARDING -> warding++;
                case HEALING -> healing++;
                case FURY -> fury++;
            }
        }
        return new Effects(warding, healing, fury);
    }

    static int spawnSlots(int limit, int active) { return Math.min(2, Math.max(0, limit - active)); }

    static boolean active(boolean encounter, boolean basePresent, float health) {
        return encounter && basePresent && health > 0;
    }
}
