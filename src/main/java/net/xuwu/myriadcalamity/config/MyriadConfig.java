package net.xuwu.myriadcalamity.config;

import net.neoforged.neoforge.common.ModConfigSpec;
import net.xuwu.myriadcalamity.entity.ZombossTombstoneRules;

/** Common server configuration for the boss encounters. */
public final class MyriadConfig {
    public static final double DEFAULT_DANCER_HEALTH = 480.0D;
    public static final double DEFAULT_DANCER_DAMAGE = 9.0D;
    public static final double DEFAULT_YANG_JIAN_HEALTH = 640.0D;
    public static final double DEFAULT_YANG_JIAN_DAMAGE = 9.0D;
    public static final double DEFAULT_YANG_JIAN_GUARD = 180.0D;
    public static final double DEFAULT_YANG_JIAN_PHASE_2_GUARD = 220.0D;
    public static final double DEFAULT_YANG_JIAN_PHASE_3_GUARD = 260.0D;
    public static final double DEFAULT_YANG_JIAN_PHASE_3_HEALTH_FLOOR = .4D;
    public static final boolean DEFAULT_SHOW_ATTACK_INDICATORS = false;
    public static final double DEFAULT_HOUND_HEALTH = 40.0D;
    public static final double DEFAULT_HOUND_DAMAGE = 5.0D;
    public static final double DEFAULT_DIVINE_DRAGON_HEALTH = 800.0D;
    public static final double DEFAULT_DIVINE_DRAGON_DAMAGE = 10.0D;
    public static final double DEFAULT_ZOMBOSS_HEALTH = 260.0D;
    public static final double DEFAULT_ZOMBOSS_DAMAGE = 12.0D;
    public static final double DEFAULT_ZOMBOSS_SUMMON_HEALTH_MULTIPLIER = 1.0D;
    public static final double DEFAULT_ZOMBOSS_SUMMON_DAMAGE_MULTIPLIER = 1.0D;
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue DANCER_HEALTH;
    public static final ModConfigSpec.DoubleValue DANCER_DAMAGE;
    public static final ModConfigSpec.DoubleValue YANG_JIAN_HEALTH;
    public static final ModConfigSpec.DoubleValue YANG_JIAN_DAMAGE;
    public static final ModConfigSpec.DoubleValue YANG_JIAN_GUARD;
    public static final ModConfigSpec.DoubleValue YANG_JIAN_PHASE_2_GUARD;
    public static final ModConfigSpec.DoubleValue YANG_JIAN_PHASE_3_GUARD;
    public static final ModConfigSpec.DoubleValue YANG_JIAN_PHASE_3_HEALTH_FLOOR;
    public static final ModConfigSpec.BooleanValue SHOW_ATTACK_INDICATORS;
    public static final ModConfigSpec.DoubleValue HOUND_HEALTH;
    public static final ModConfigSpec.DoubleValue HOUND_DAMAGE;
    public static final ModConfigSpec.DoubleValue DIVINE_DRAGON_HEALTH;
    public static final ModConfigSpec.DoubleValue DIVINE_DRAGON_DAMAGE;
    public static final ModConfigSpec.DoubleValue ZOMBOSS_HEALTH;
    public static final ModConfigSpec.DoubleValue ZOMBOSS_DAMAGE;
    public static final ModConfigSpec.DoubleValue ZOMBOSS_SUMMON_HEALTH_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue ZOMBOSS_SUMMON_DAMAGE_MULTIPLIER;
    public static final ModConfigSpec.IntValue ZOMBOSS_SUMMON_LIMIT;
    public static final ModConfigSpec.IntValue ZOMBOSS_TOMBSTONE_LIMIT;
    public static final ModConfigSpec.DoubleValue STEVE_HEALTH;
    public static final ModConfigSpec.DoubleValue STEVE_DAMAGE;
    public static final ModConfigSpec.BooleanValue STEVE_BLOCK_PLACEMENT;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("cogworkDancer");
        DANCER_HEALTH = builder
            .comment("Shared maximum health of a newly summoned Cogwork Dancer pair.")
            .defineInRange("health", DEFAULT_DANCER_HEALTH, 1.0D, 1_000_000.0D);
        DANCER_DAMAGE = builder
            .comment("Base attack damage. Individual moves scale from their normal damage around this value.")
            .defineInRange("damage", DEFAULT_DANCER_DAMAGE, 0.1D, 1_000.0D);
        builder.pop();
        builder.push("yangJian");
        YANG_JIAN_HEALTH = builder.comment("Maximum health for a newly started Yang Jian challenge.")
            .defineInRange("health", DEFAULT_YANG_JIAN_HEALTH, 1.0D, 1_000_000.0D);
        YANG_JIAN_DAMAGE = builder.comment("Base damage for all three phases; each move keeps its own damage multiplier.")
            .defineInRange("damage", DEFAULT_YANG_JIAN_DAMAGE, .1D, 1_000.0D);
        YANG_JIAN_GUARD = builder.comment("P1 defense bar. Exhausting this bar starts the transition to P2.")
            .defineInRange("guard", DEFAULT_YANG_JIAN_GUARD, 1.0D, 1_000_000.0D);
        YANG_JIAN_PHASE_2_GUARD = builder.comment("P2 defense bar restored after the transition. Exhausting it starts P3.")
            .defineInRange("phase2Guard", DEFAULT_YANG_JIAN_PHASE_2_GUARD, 1.0D, 1_000_000.0D);
        YANG_JIAN_PHASE_3_GUARD = builder.comment("P3 defense bar. After it is exhausted, health damage is enabled until the bar recovers.")
            .defineInRange("phase3Guard", DEFAULT_YANG_JIAN_PHASE_3_GUARD, 1.0D, 1_000_000.0D);
        YANG_JIAN_PHASE_3_HEALTH_FLOOR = builder.comment("Minimum fraction of maximum health retained when P3 begins. Higher remaining health is preserved.")
            .defineInRange("phase3HealthFloor", DEFAULT_YANG_JIAN_PHASE_3_HEALTH_FLOOR, 0.0D, 1.0D);
        SHOW_ATTACK_INDICATORS = builder.comment("Show Yang Jian's ground attack ranges, including lightning, sword rain, sweeps and the transition slam.",
                "The attack animations, falling bolts, sword models and traveling shock waves remain visible.")
            .define("showAttackIndicators", DEFAULT_SHOW_ATTACK_INDICATORS);
        HOUND_HEALTH = builder.comment("Maximum health of a newly summoned celestial hound.")
            .defineInRange("houndHealth", DEFAULT_HOUND_HEALTH, 1.0D, 100_000.0D);
        HOUND_DAMAGE = builder.comment("Base celestial hound pounce damage.")
            .defineInRange("houndDamage", DEFAULT_HOUND_DAMAGE, .1D, 1_000.0D);
        builder.pop();
        builder.push("divineDragon");
        DIVINE_DRAGON_HEALTH = builder.comment("Maximum health of the Divine Dragon boss.")
            .defineInRange("health", DEFAULT_DIVINE_DRAGON_HEALTH, 1.0D, 1_000_000.0D);
        DIVINE_DRAGON_DAMAGE = builder.comment("Base damage for the Divine Dragon's wind blades and lightning strikes.")
            .defineInRange("damage", DEFAULT_DIVINE_DRAGON_DAMAGE, .1D, 1_000.0D);
        builder.pop();
        builder.push("zomboss");
        ZOMBOSS_HEALTH = builder.comment("Maximum health for a newly started Dr. Zomboss challenge.")
            .defineInRange("health", DEFAULT_ZOMBOSS_HEALTH, 1.0D, 1_000_000.0D);
        ZOMBOSS_DAMAGE = builder.comment("Base damage for Dr. Zomboss; individual attacks keep their damage ratios.")
            .defineInRange("damage", DEFAULT_ZOMBOSS_DAMAGE, 0.1D, 1_000.0D);
        ZOMBOSS_SUMMON_HEALTH_MULTIPLIER = builder.comment("Health multiplier for newly summoned mobs. Values below 1 leave their health unchanged.")
            .defineInRange("summonHealthMultiplier", DEFAULT_ZOMBOSS_SUMMON_HEALTH_MULTIPLIER, 0.1D, 100.0D);
        ZOMBOSS_SUMMON_DAMAGE_MULTIPLIER = builder.comment("Damage multiplier for mobs summoned by Dr. Zomboss.")
            .defineInRange("summonDamageMultiplier", DEFAULT_ZOMBOSS_SUMMON_DAMAGE_MULTIPLIER, 0.1D, 100.0D);
        ZOMBOSS_SUMMON_LIMIT = builder.comment("Maximum number of living summons in a new Dr. Zomboss challenge. At most one can be a mutant.")
            .defineInRange("summonLimit", 10, 1, 32);
        ZOMBOSS_TOMBSTONE_LIMIT = builder.comment("Maximum number of active tombstones in a new Dr. Zomboss challenge. Set to 0 to disable tombstones.")
            .defineInRange("tombstoneLimit", ZombossTombstoneRules.DEFAULT_LIMIT, 0, 32);
        builder.pop();
        builder.push("steve");
        STEVE_HEALTH = builder.comment("Maximum health of a newly spawned Steve boss.")
            .defineInRange("steveHealth", 220.0, 20.0, 1_000_000.0);
        STEVE_DAMAGE = builder.comment("Multiplier for Steve's PvP attack damage.")
            .defineInRange("steveDamage", 1.0, 0.1, 100.0);
        STEVE_BLOCK_PLACEMENT = builder.comment("Allow Steve to place and automatically restore temporary combat terrain.")
            .define("steveBlockPlacement", true);
        builder.pop();
        SPEC = builder.build();
    }

    public static float dancerHealth() {
        return DANCER_HEALTH.get().floatValue();
    }

    public static float dancerDamage() {
        return DANCER_DAMAGE.get().floatValue();
    }

    /** Keeps the existing per-move ratios while letting one config value tune all dancer attacks. */
    public static float scaleDancerDamage(float normalDamage) {
        return normalDamage * dancerDamage() / (float) DEFAULT_DANCER_DAMAGE;
    }

    public static float yangJianHealth() { return YANG_JIAN_HEALTH.get().floatValue(); }
    public static float yangJianDamage() { return YANG_JIAN_DAMAGE.get().floatValue(); }
    public static float yangJianGuard() { return YANG_JIAN_GUARD.get().floatValue(); }
    public static float yangJianPhase2Guard() { return YANG_JIAN_PHASE_2_GUARD.get().floatValue(); }
    public static float yangJianPhase3Guard() { return YANG_JIAN_PHASE_3_GUARD.get().floatValue(); }
    public static float yangJianPhase3HealthFloor() { return YANG_JIAN_PHASE_3_HEALTH_FLOOR.get().floatValue(); }
    /** Off by default: the fight reads from the boss's own motion instead of painted ground shapes. */
    public static boolean showYangJianAttackIndicators() { return SHOW_ATTACK_INDICATORS.get(); }
    public static float houndHealth() { return HOUND_HEALTH.get().floatValue(); }
    public static float houndDamage() { return HOUND_DAMAGE.get().floatValue(); }
    public static float scaleYangJianDamage(float normalDamage) {
        return normalDamage * yangJianDamage() / (float) DEFAULT_YANG_JIAN_DAMAGE;
    }

    public static float divineDragonHealth() { return DIVINE_DRAGON_HEALTH.get().floatValue(); }
    public static float divineDragonDamage() { return DIVINE_DRAGON_DAMAGE.get().floatValue(); }
    public static float scaleDivineDragonDamage(float normalDamage) {
        return normalDamage * divineDragonDamage() / (float) DEFAULT_DIVINE_DRAGON_DAMAGE;
    }

    public static float zombossHealth() {
        return (float) doubleValue(ZOMBOSS_HEALTH, DEFAULT_ZOMBOSS_HEALTH);
    }

    public static float scaleZombossDamage(float normalDamage) {
        return normalDamage * (float) (doubleValue(ZOMBOSS_DAMAGE, DEFAULT_ZOMBOSS_DAMAGE) / DEFAULT_ZOMBOSS_DAMAGE);
    }

    public static double zombossSummonHealthMultiplier() {
        return doubleValue(ZOMBOSS_SUMMON_HEALTH_MULTIPLIER, DEFAULT_ZOMBOSS_SUMMON_HEALTH_MULTIPLIER);
    }

    public static float zombossSummonDamageMultiplier() {
        return (float) doubleValue(ZOMBOSS_SUMMON_DAMAGE_MULTIPLIER, DEFAULT_ZOMBOSS_SUMMON_DAMAGE_MULTIPLIER);
    }

    public static float steveHealth() { return (float) doubleValue(STEVE_HEALTH, 220.0); }
    public static float steveDamage() { return (float) doubleValue(STEVE_DAMAGE, 1.0); }
    public static boolean steveBlockPlacement() { return !SPEC.isLoaded() || STEVE_BLOCK_PLACEMENT.get(); }

    private static double doubleValue(ModConfigSpec.DoubleValue value, double fallback) {
        return SPEC.isLoaded() ? value.get() : fallback;
    }
    private MyriadConfig() {}
}
