package net.xuwu.myriadcalamity.entity;

/**
 * Pure, deterministic combat rules, phase ratios, geometry and timing constants for
 * Celestial Champion (天体英雄 — 3-Phase Boss).
 *
 * Per user specification, damage scaling is uniform (1.0x) for both players and all mobs.
 */
public final class CelestialChampionCombat {
    public static final int PHASE_1 = 1;
    public static final int PHASE_2 = 2;
    public static final int PHASE_3 = 3;

    // Default 3-phase HP split (320 + 400 + 480 = 1200, proportional to DST's 10000:13000:14000)
    public static final float P1_HEALTH_SHARE = 320.0F / 1200.0F;
    public static final float P2_HEALTH_SHARE = 400.0F / 1200.0F;
    public static final float P3_HEALTH_SHARE = 480.0F / 1200.0F;

    // Uniform damage multiplier across ALL living entities (players and mobs identical)
    public static final float ENTITY_DAMAGE_MULTIPLIER = 1.0F;
    // Phase 3 ascended boss scale (visibly larger and more imposing than Phases 1 & 2)
    public static final float PHASE_3_SCALE = 1.45F;

    // Action states synced to client
    public static final int STATE_SPAWN = 0;
    public static final int STATE_IDLE = 1;
    public static final int STATE_TRANSITION = 2;
    public static final int STATE_DEATH = 3;
    public static final int STATE_TRANSITION_EMERGE = 4;
    // Phase 1
    public static final int STATE_P1_ROLL_WINDUP = 10;
    public static final int STATE_P1_ROLL = 11;
    public static final int STATE_P1_ROLL_SLAM = 12;
    public static final int STATE_P1_TANTRUM = 13;
    public static final int STATE_P1_SHIELD = 14;
    // Phase 2
    public static final int STATE_P2_CHOP = 20;
    public static final int STATE_P2_SPIKE_WALL = 21;
    public static final int STATE_P2_SPIN_WINDUP = 22;
    public static final int STATE_P2_SPIN = 23;
    public static final int STATE_P2_SUMMON_WEDGE = 24;
    public static final int STATE_P2_ANTI_CHEESE = 25;
    // Phase 3
    public static final int STATE_P3_STAB = 30;
    public static final int STATE_P3_TRI_BEAM = 31;
    public static final int STATE_P3_TRI_SWEEP = 32;
    public static final int STATE_P3_TRAPS = 33;
    public static final int STATE_P3_GESTALT_STORM = 34;

    // Timing constants (20 TPS) — two-act DST phase transitions (outgoing rupture + incoming emergence)
    public static final int SPAWN_METEOR_TICKS = 45;
    public static final int P1_TO_P2_BREAK_TICKS = 36;      // 1.8s P1 shell fracture
    public static final int P1_TO_P2_EMERGE_TICKS = 44;     // 2.2s P2 awakening & leg unfurl
    public static final int P1_TO_P2_TRANSITION_TICKS = P1_TO_P2_BREAK_TICKS + P1_TO_P2_EMERGE_TICKS; // 4.0s total
    public static final int P2_TO_P3_BREAK_TICKS = 42;      // 2.1s P2 cage shatter & ascension pillar
    public static final int P2_TO_P3_EMERGE_TICKS = 48;     // 2.4s P3 horn bloom, crown descent & flame ignition
    public static final int P2_TO_P3_TRANSITION_TICKS = P2_TO_P3_BREAK_TICKS + P2_TO_P3_EMERGE_TICKS; // 4.5s total
    public static final int P3_DEATH_TICKS = 70;            // 3.5s

    // Phase 1 timings & cooldowns
    public static final int P1_ROLL_WINDUP_TICKS = 18;
    public static final int P1_ROLL_SEGMENT_TICKS = 22;
    public static final int P1_ROLL_MAX_SEGMENTS = 3;
    public static final int P1_ROLL_SLAM_TICKS = 18;
    public static final int P1_ROLL_CD_TICKS = 160;         // 8.0s
    public static final int P1_TANTRUM_TICKS = 42;          // 3 slams
    public static final int P1_SHIELD_TICKS = 130;          // 6.5s
    public static final int P1_MAX_SHIELDS = 3;             // every 25% HP
    public static final float P1_SEISMIC_WAVE_MAX_RADIUS = 11.5F;
    public static final int P1_SEISMIC_WAVE_TICKS = 18;     // 0.9s expanding earthquake wave

    // Phase 2 timings & cooldowns
    public static final int P2_CHOP_TICKS = 22;
    public static final int P2_SPIKE_WALL_TICKS = 34;
    public static final int P2_SPIKE_CD_TICKS = 300;        // 15s
    public static final int P2_SPIN_WINDUP_TICKS = 20;
    public static final int P2_SPIN_MIN_TICKS = 70;         // 3.5s
    public static final int P2_SPIN_MAX_TICKS = 100;        // 5.0s
    public static final int P2_SPIN_CD_TICKS = 280;         // 14s
    public static final int P2_SUMMON_WEDGE_TICKS = 56;     // 3 slams x 5 small guards
    public static final int P2_SUMMON_CD_TICKS = 400;       // 20s
    public static final int P2_ANTI_CHEESE_TICKS = 28;
    public static final int P2_ANTI_CHEESE_CD_TICKS = 140;

    // Phase 3 timings & cooldowns
    public static final int P3_STAB_TICKS = 26;             // 2 hits
    public static final int P3_BEAM_CHARGE_TICKS = 23;      // 1.15s telegraph (0.7s track + 0.45s lock)
    public static final int P3_BEAM_TOTAL_TICKS = 48;
    public static final int P3_SWEEP_CHARGE_TICKS = 20;
    public static final int P3_SWEEP_TOTAL_TICKS = 50;
    public static final int P3_SECOND_BLAST_DELAY_TICKS = 17; // 0.85s delayed second explosion
    public static final int P3_TRAPS_TICKS = 42;
    public static final int P3_TRAPS_CD_TICKS = 640;        // 32s
    public static final int P3_TRAPS_MAX_ACTIVE_FOR_CAST = 3;
    public static final int P3_STORM_MAX_TICKS = 220;       // 11.0s 3-act Celestial Ascension Supernova
    public static final int P3_STORM_CD_TICKS = 640;        // 32s
    public static final int P3_STORM_ASCEND_END = 24;       // Act 1: 0..23 ascension & star-chart deployment
    public static final int P3_STORM_SUPERNOVA_START = 186; // Act 3: 186..203 supernova convergence charge
    public static final int P3_STORM_SUPERNOVA_DETONATE = 204; // Act 3: blinding hexagram supernova blast
    public static final float P3_STORM_DAMAGE_MULTIPLIER = 0.55F; // 45% ritual damage reduction during channel
    public static final float P3_STORM_DESPERATION_HP = 0.35F;    // 1x guaranteed storm reset below 35% P3 HP
    public static final double P3_STORM_SANCTUARY_RADIUS = 4.2D;  // close-range repulse zone
    public static final double P3_STORM_RADIUS = 18.0D;

    // Drowsiness rules
    public static final int DROWSY_DURATION_TICKS = 160;    // 8s
    public static final int TRANCE_TICKS = 40;              // 2.0s
    public static final int TRANCE_IMMUNITY_TICKS = 120;    // 6.0s

    // Enlightened Crown rules
    public static final float CROWN_HP_THRESHOLD = 0.75F;
    public static final int CROWN_GESTALT_COOLDOWN_TICKS = 30; // 1.5s
    public static final float CROWN_GESTALT_DAMAGE = 6.0F;

    // Tri-beam angle offset (exact DST PI / 5 = 36 degrees)
    public static final double TRI_BEAM_SPREAD_RAD = Math.PI / 5.0D;
    public static final double SWEEP_ARC_RAD = Math.toRadians(75.0D);
    public static final double SWEEP_RING_OFFSET = 4.5D;

    private CelestialChampionCombat() {}

    public static float phaseMaxHealth(float totalConfiguredHealth, int phase) {
        float total = Math.max(30.0F, totalConfiguredHealth);
        return switch (phase) {
            case PHASE_1 -> Math.max(10.0F, Math.round(total * P1_HEALTH_SHARE));
            case PHASE_2 -> Math.max(10.0F, Math.round(total * P2_HEALTH_SHARE));
            default -> Math.max(10.0F, Math.round(total * P3_HEALTH_SHARE));
        };
    }

    /** Uniform move damage scaled by configured base damage (1.0x for both players and mobs). */
    public static float moveDamage(float baseDamage, float multiplier) {
        return Math.max(0.5F, baseDamage * multiplier * ENTITY_DAMAGE_MULTIPLIER);
    }

    /** Phase 1 defensive shell absorbs 80% normally, or 50% when struck with a Pickaxe. */
    public static float shieldDamageMultiplier(boolean isPickaxe) {
        return isPickaxe ? 0.50F : 0.20F;
    }

    /** Phase 3 Ultimate ritual aegis reduces incoming damage by 45% while channeling in the sky-pillar. */
    public static float p3StormDamageMultiplier() {
        return P3_STORM_DAMAGE_MULTIPLIER;
    }

    /** Returns 4 orthogonal rotating cross laser angles (advancing +35 deg each wave) for Phase 3 Ultimate Act 2. */
    public static double[] p3StormCrossAngles(double baseYawRad, int waveIndex) {
        double start = baseYawRad + Math.max(0, waveIndex) * Math.toRadians(35.0D);
        return new double[]{
            start,
            start + Math.PI * 0.5D,
            start + Math.PI,
            start + Math.PI * 1.5D
        };
    }

    /** Returns 6 evenly spaced Hexagram Nova laser angles (every 60 deg) for Phase 3 Ultimate Act 3 finale. */
    public static double[] p3StormSupernovaAngles(double baseYawRad) {
        double[] angles = new double[6];
        for (int i = 0; i < 6; i++) {
            angles[i] = baseYawRad + (Math.PI * 2.0D * i) / 6.0D;
        }
        return angles;
    }

    /** Returns true when Phase 1 has crossed its next 25% HP shell threshold (up to 3 times). */
    public static boolean shouldTriggerP1Shield(float currentHealth, float phase1MaxHealth, int shieldsTriggered) {
        if (shieldsTriggered >= P1_MAX_SHIELDS || phase1MaxHealth <= 0.0F || currentHealth <= 0.0F) return false;
        float thresholdFraction = 1.0F - 0.25F * (shieldsTriggered + 1); // 0.75, 0.50, 0.25
        return (currentHealth / phase1MaxHealth) <= thresholdFraction;
    }

    /** Number of normal sleep gestalts summoned during Phase 1 shell (10..20 scaling with missing HP, matching DST). */
    public static int p1ShellGestaltCount(float healthFraction) {
        float missing = Math.max(0.0F, Math.min(1.0F, 1.0F - healthFraction));
        return 10 + Math.round(missing * 10.0F);
    }

    /** DST alterguardian_phase1 double-spiral angle (3.75*PI omnidirectional sweep around all 360 degrees). */
    public static double p1SpiralGestaltAngle(double baseAngle, int index, int total) {
        return baseAngle + index * ((3.75D * Math.PI) / Math.max(1, total));
    }

    /** Sequential spawn tick during Phase 1 shell so gestalts materialize & lunge in staggered spiral order. */
    public static int p1SpiralGestaltSpawnTick(int index) {
        return 14 + Math.max(0, index) * 3;
    }

    /**
     * Pure deterministic sub-frame meteor height offset above ground (blocks) for Phase 3 Enlightening Meteor Traps.
     * Holds at `dropHeight` during vertical sky-beam telegraph `[0, telegraphTicks)`, accelerates smoothly via
     * quadratic gravity `dropHeight * (1 - u^2)` over `[telegraphTicks, telegraphTicks + fallTicks)`, and clamps to 0.
     */
    public static float trapDropOffsetY(float ageTicks, int telegraphTicks, int fallTicks, float dropHeight) {
        int tele = Math.max(1, telegraphTicks);
        int fall = Math.max(1, fallTicks);
        if (ageTicks < tele) return dropHeight;
        float u = Math.max(0.0F, Math.min(1.0F, (ageTicks - tele) / (float) fall));
        return dropHeight * (1.0F - u * u);
    }

    /** Smooth 5-tick ease-in velocity ramp when a Gestalt launches out of its windup coil (zero abrupt teleport jump). */
    public static float gestaltLungeRamp(float lungeElapsedTicks) {
        if (lungeElapsedTicks <= 0.0F) return 0.0F;
        float u = Math.max(0.0F, Math.min(1.0F, lungeElapsedTicks / 5.0F));
        float smooth = u * u * (3.0F - 2.0F * u);
        return 0.24F + 0.76F * smooth;
    }

    /** Returns the 3 diverging angles (radians) for Phase 3 Tri-Beam: center, +36 deg, -36 deg. */
    public static double[] triBeamAngles(double centerYawRad) {
        return new double[]{
            centerYawRad,
            centerYawRad + TRI_BEAM_SPREAD_RAD,
            centerYawRad - TRI_BEAM_SPREAD_RAD
        };
    }

    /** Returns 2 or 3 concentric sweep radii for Phase 3 Tri-Sweep (matching DST target, +4.5, -4.5 if > 4.75). */
    public static double[] triSweepRadii(double targetDistance) {
        double d = Math.max(3.5D, targetDistance);
        if (d > 4.75D) {
            return new double[]{ d, d + SWEEP_RING_OFFSET, Math.max(2.5D, d - SWEEP_RING_OFFSET) };
        }
        return new double[]{ d, d + SWEEP_RING_OFFSET };
    }

    /**
     * Computes V-shaped chevron offsets (local right X, local forward Z) for Phase 2 Moonglass Spike Wall.
     * Index 0 is center tip, pairs step symmetrically outward and slightly back toward the boss.
     */
    public static double[][] spikeWallLocalOffsets(int count) {
        int n = Math.max(1, count);
        double[][] offsets = new double[n][2];
        offsets[0][0] = 0.0D;
        offsets[0][1] = 0.0D;
        for (int i = 1; i < n; i++) {
            int step = (i + 1) / 2;
            double sign = (i % 2 == 1) ? 1.0D : -1.0D;
            offsets[i][0] = sign * step * 1.45D;
            offsets[i][1] = -step * 0.45D;
        }
        return offsets;
    }

    /** Computes 5-piece V-wedge formation offsets (local right X, local forward Z) for Phase 2 Small Gestalt Guards. */
    public static double[][] gestaltWedgeLocalOffsets(int count) {
        int n = Math.max(1, count);
        double[][] offsets = new double[n][2];
        offsets[0][0] = 0.0D;
        offsets[0][1] = 0.0D;
        for (int i = 1; i < n; i++) {
            int step = (i + 1) / 2;
            double sign = (i % 2 == 1) ? 1.0D : -1.0D;
            offsets[i][0] = sign * step * 2.1D;
            offsets[i][1] = -step * 0.85D;
        }
        return offsets;
    }

    /** Determines whether a target is cheesing on a high pillar or floating over water during Phase 2. */
    public static boolean shouldTriggerAntiCheese(double bossY, double targetY, boolean targetInWater, int cheeseTicks) {
        return ((targetY - bossY) > 3.5D || targetInWater) && cheeseTicks >= 50;
    }

    /** Determines whether Enlightened Crown ally Gestalt can proc for the wearer. */
    public static boolean canCrownProc(float currentHp, float maxHp, long nowTick, long nextReadyTick) {
        return maxHp > 0.0F && (currentHp / maxHp) >= CROWN_HP_THRESHOLD && nowTick >= nextReadyTick;
    }

    public record DrowsinessResult(boolean applied, int newStacks, boolean triggeredTrance) {}

    public static DrowsinessResult nextDrowsinessState(int currentStacks, boolean immune) {
        if (immune || currentStacks >= 3) {
            return new DrowsinessResult(false, currentStacks, false);
        }
        int next = currentStacks + 1;
        if (next >= 3) {
            return new DrowsinessResult(true, 3, true);
        }
        return new DrowsinessResult(true, next, false);
    }

    public static boolean isTransitionState(int state) {
        return state == STATE_TRANSITION || state == STATE_TRANSITION_EMERGE;
    }

    /**
     * Authoritative monotonic action age in ticks locked to the local world tick + partialTick
     * (identical to Divine Dragon / Yang Jian / Cogwork Dancer) — prevents network-packet sawtooth stutter!
     */
    public static float actionAgeTicks(long worldTick, long stateStartTick, float partialTick) {
        return Math.max(0.0F, (worldTick - stateStartTick) + partialTick);
    }

    public static String animationForState(int phase, int state, boolean moving) {
        return animationForState(phase, state, 0, moving);
    }

    public static String animationForState(int phase, int state, int stateTick, boolean moving) {
        if (state == STATE_SPAWN || state == STATE_TRANSITION_EMERGE) return "spawn";
        if (state == STATE_TRANSITION) return phase < PHASE_3 ? "phase_break" : "spawn";
        if (state == STATE_DEATH) return "death";
        if (phase == PHASE_1) {
            return switch (state) {
                case STATE_P1_ROLL_WINDUP -> "roll_windup";
                case STATE_P1_ROLL -> "roll";
                case STATE_P1_ROLL_SLAM -> "roll_slam";
                case STATE_P1_TANTRUM -> "tantrum";
                case STATE_P1_SHIELD -> "shield";
                default -> moving ? "walk" : "idle";
            };
        }
        if (phase == PHASE_2) {
            return switch (state) {
                case STATE_P2_CHOP -> "chop";
                case STATE_P2_SPIKE_WALL, STATE_P2_ANTI_CHEESE -> "spike_stab";
                case STATE_P2_SPIN_WINDUP -> "spin_windup";
                case STATE_P2_SPIN -> "spin";
                case STATE_P2_SUMMON_WEDGE -> "summon_slam";
                default -> moving ? "walk" : "idle";
            };
        }
        return switch (state) {
            case STATE_P3_STAB -> "stab";
            case STATE_P3_TRI_BEAM -> stateTick >= P3_BEAM_CHARGE_TICKS ? "beam_fire" : "beam_charge";
            case STATE_P3_TRI_SWEEP -> "sweep_fire";
            case STATE_P3_TRAPS -> "skybeam";
            case STATE_P3_GESTALT_STORM -> "summon_ritual";
            default -> moving ? "move" : "idle";
        };
    }
}
