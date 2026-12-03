package net.xuwu.myriadcalamity.entity;

/** Selects an opening from the current fight state. The controller owns motion and cooldowns. */
public final class StevePvpBrain {
    public static final double MELEE_REACH = 3.4;

    public enum Move { MELEE, AXE, SHIELD, ROD, PEARL_APPROACH, PEARL_ESCAPE, WIND_SMASH, BOW, HEAL, WEB, CHASE }

    public record Situation(
        double distance, double heightDifference, double healthFraction,
        boolean targetBlocking, boolean rangedThreat, boolean meleeThreat, boolean trapped,
        boolean dangerousFall, boolean visible, boolean attackReady, boolean shieldReady,
        boolean rodReady, boolean pearlReady, boolean windReady, boolean bowReady,
        boolean healReady, boolean webReady
    ) {}

    private StevePvpBrain() {}

    public static Move choose(Situation state) {
        double distance = state.distance();
        if (state.pearlReady() && (state.trapped() || state.dangerousFall())) return Move.PEARL_ESCAPE;
        if (state.visible() && distance <= MELEE_REACH && state.targetBlocking()) return Move.AXE;
        if (state.shieldReady() && (state.rangedThreat() || (state.meleeThreat() && !state.attackReady()))) {
            return Move.SHIELD;
        }
        if (state.healReady() && state.healthFraction() <= 0.60) {
            if (distance < 5.0 && state.pearlReady()) return Move.PEARL_ESCAPE;
            return Move.HEAL;
        }
        if (state.pearlReady() && (distance > 14.0 || state.heightDifference() > 3.5)) {
            return Move.PEARL_APPROACH;
        }
        if (!state.visible()) return Move.CHASE;
        if (state.webReady() && distance >= 4.0 && distance <= 7.0) return Move.WEB;
        if (state.rodReady() && distance >= 5.0 && distance <= 14.0 && state.heightDifference() < 4.0) {
            return Move.ROD;
        }
        if (state.windReady() && distance >= 2.6 && distance <= 8.0 && Math.abs(state.heightDifference()) <= 3.0) {
            return Move.WIND_SMASH;
        }
        if (distance <= MELEE_REACH) return Move.MELEE;
        if (state.bowReady() && distance <= 34.0 && (distance >= 9.0 || distance > 5.0 && state.heightDifference() > 1.4)) {
            return Move.BOW;
        }
        return Move.CHASE;
    }

    public static boolean isCritical(boolean onGround, double verticalVelocity) {
        return !onGround && verticalVelocity < -0.08;
    }

    /** Height counts from the apex, with diminishing returns and a raw damage cap. */
    public static float smashDamage(float fallDistance) {
        return (float) Math.min(30.0, 8.0 + 7.0 * Math.sqrt(Math.max(0.0F, fallDistance - 1.5F)));
    }

    public static boolean shouldClutch(float fallDistance, boolean smashConnected, double groundDistance) {
        return !smashConnected && fallDistance > 4.5F && groundDistance >= 0.0 && groundDistance <= 1.8;
    }
}
